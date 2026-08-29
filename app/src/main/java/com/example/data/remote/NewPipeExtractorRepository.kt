package com.example.data.remote

import android.util.Log
import android.util.LruCache
import com.example.data.model.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchExtractor
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.AudioStream
import java.io.IOException

sealed class Resource<out T> {
    data class Success<out T>(val data: T) : Resource<T>()
    data class Error(val message: String, val exception: Throwable? = null) : Resource<Nothing>()
    object Loading : Resource<Nothing>()
}

data class StreamData(
    val url: String,
    val mimeType: String?
)

class NewPipeExtractorRepository {

    companion object {
        @Volatile
        private var INSTANCE: NewPipeExtractorRepository? = null

        fun getInstance(): NewPipeExtractorRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NewPipeExtractorRepository().also { INSTANCE = it }
            }
        }
    }

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val ongoingExtractions = mutableMapOf<String, Deferred<Resource<StreamData>>>()
    private val extractionMutex = Mutex()

    // High-performance LRU in-memory caches
    private val streamUrlMemoryCache = LruCache<String, Pair<StreamData, Long>>(150)
    private val genreSongsMemoryCache = LruCache<String, Pair<List<Song>, Long>>(30)
    private val relatedSongsMemoryCache = LruCache<String, Pair<List<Song>, Long>>(60)

    suspend fun searchGenreSongs(section: String, query: String): Resource<List<Song>> = withContext(Dispatchers.IO) {
        val cacheKey = section.trim().lowercase()
        val cached = synchronized(genreSongsMemoryCache) { genreSongsMemoryCache.get(cacheKey) }
        if (cached != null && (System.currentTimeMillis() - cached.second < 20 * 60 * 1000L)) {
            Log.d("ExtractorRepo", "Returning in-memory cached genre songs for section: $section (${cached.first.size} songs)")
            return@withContext Resource.Success(cached.first)
        }

        val subQueries = when (section) {
            "Bollywood" -> listOf("bollywood songs 2026", "bollywood hit songs", "bollywood romantic songs", "bollywood dance songs")
            "Punjabi" -> listOf("punjabi pop hits 2026", "punjabi bhangra songs", "punjabi romantic songs", "punjabi latest songs")
            "Bhojpuri" -> listOf("bhojpuri hits 2026", "bhojpuri dance songs", "bhojpuri romantic songs", "bhojpuri new songs")
            "Devotional" -> listOf("devotional bhajan hindi", "morning bhajan", "sacred mantras healing", "krishna bhajan songs")
            "Lofi" -> listOf("lofi hip hop chill beats", "hindi lofi mix", "aesthetic study lofi", "late night sleep lofi")
            "Romance" -> listOf("romantic hindi bollywood songs", "love songs hindi", "acoustic romantic songs", "bollywood retro love hits")
            "Relax" -> listOf("relaxing ambient soundscapes", "peaceful sleep music", "deep focus ambient", "nature sounds relaxation")
            "Feel Good" -> listOf("happy feel good energetic songs", "feel good hindi songs", "upbeat positive vibing tracks", "workout energetic songs")
            "Aesthetic Songs" -> listOf("aesthetic lofi retro", "vintage aesthetic songs", "dreamy indie pop", "chill retro aesthetic songs")
            "Morning Chill" -> listOf("morning acoustic chill beats", "sunny morning acoustic", "coffee shop morning acoustics", "peaceful morning chill")
            "Party Anthems" -> listOf("party club dance hits hindi punjabi", "edm party hits 2026", "dance party anthems hindi", "high energy party mix")
            else -> listOf(query, "$query official audio", "$query songs", "$query hits")
        }

        class SearchState(val subQuery: String) {
            var extractor: SearchExtractor? = null
            var nextPage: org.schabi.newpipe.extractor.Page? = null
            var pagesFetched = 0
            var finished = false
        }

        val excludeKeywords = listOf(
            "jukebox", "top 10", "top 20", "top 30", "top 50", "top 100",
            "nonstop", "non-stop", "mashup", "compilation", "collection",
            "video jukebox", "audio jukebox", "best of", "full album", "complete album",
            "live stream", "full show", "concert"
        )

        fun getFilteredSongsCount(streams: List<org.schabi.newpipe.extractor.stream.StreamInfoItem>): Int {
            return streams.distinctBy { item ->
                val url = item.getUrl() ?: ""
                url.substringAfter("v=").substringBefore("&").substringBefore("?")
            }.count { item ->
                val title = item.getName() ?: ""
                val duration = item.getDuration()
                val lowerTitle = title.lowercase()
                duration <= 600 && excludeKeywords.none { lowerTitle.contains(it) }
            }
        }

        try {
            Log.d("ExtractorRepo", "Starting genre search for section: $section with ${subQueries.size} sub-queries")
            val allStreams = mutableListOf<org.schabi.newpipe.extractor.stream.StreamInfoItem>()

            // 1. Initial parallel search for all sub-queries
            val deferredInit = subQueries.map { subQuery ->
                async {
                    try {
                        val service = ServiceList.YouTube
                        val searchExtractor = service.getSearchExtractor(subQuery)
                        searchExtractor.fetchPage()
                        val page = searchExtractor.initialPage
                        Pair(searchExtractor, page)
                    } catch (e: Exception) {
                        Log.e("ExtractorRepo", "Initial search failed for subQuery: $subQuery", e)
                        null
                    }
                }
            }

            val initResults = deferredInit.awaitAll()
            val states = mutableListOf<SearchState>()

            initResults.forEachIndexed { idx, pair ->
                val q = subQueries[idx]
                val state = SearchState(q)
                if (pair != null) {
                    state.extractor = pair.first
                    state.nextPage = pair.second.nextPage
                    state.pagesFetched = 1
                    
                    pair.second.items.forEach { item ->
                        if (item.getInfoType() == org.schabi.newpipe.extractor.InfoItem.InfoType.STREAM) {
                            allStreams.add(item as org.schabi.newpipe.extractor.stream.StreamInfoItem)
                        }
                    }
                } else {
                    state.finished = true
                }
                states.add(state)
            }

            // 2. Loop to fetch additional pages across all active sub-queries if we don't have 100+ valid results yet
            var loopCount = 0
            val maxLoops = 6 // Up to 6 more pages per query (giving up to 7 pages total)

            while (loopCount < maxLoops) {
                val currentValid = getFilteredSongsCount(allStreams)
                if (currentValid >= 110) {
                    Log.d("ExtractorRepo", "Stopping loop: already have $currentValid valid songs (loop $loopCount)")
                    break
                }

                val activeStates = states.filter { !it.finished && it.nextPage != null }
                if (activeStates.isEmpty()) {
                    Log.d("ExtractorRepo", "No active queries left for pagination (loop $loopCount)")
                    break
                }

                Log.d("ExtractorRepo", "Paging loop $loopCount: currently have $currentValid valid, fetching page from ${activeStates.size} active queries")

                val deferredPages = activeStates.map { state ->
                    async {
                        try {
                            val nextPageItems = state.extractor!!.getPage(state.nextPage)
                            state.nextPage = nextPageItems.nextPage
                            state.pagesFetched++
                            if (nextPageItems.items.isEmpty()) {
                                state.finished = true
                            }
                            nextPageItems.items
                        } catch (e: Exception) {
                            Log.e("ExtractorRepo", "Failed to fetch page ${state.pagesFetched} for ${state.subQuery}", e)
                            state.finished = true
                            emptyList()
                        }
                    }
                }

                val pageResults = deferredPages.awaitAll()
                pageResults.flatten().forEach { item ->
                    if (item.getInfoType() == org.schabi.newpipe.extractor.InfoItem.InfoType.STREAM) {
                        allStreams.add(item as org.schabi.newpipe.extractor.stream.StreamInfoItem)
                    }
                }

                loopCount++
            }

            // 3. Map to Song model, apply duration, keyword exclusions, and distinct logic
            val songs = allStreams.mapNotNull { item ->
                val title = item.getName() ?: ""
                val duration = item.getDuration()
                val lowerTitle = title.lowercase()

                // Relaxed duration filter: 10 minutes (600 seconds)
                if (duration > 600) {
                    return@mapNotNull null
                }

                // Keyword exclusion
                if (excludeKeywords.any { lowerTitle.contains(it) }) {
                    return@mapNotNull null
                }

                // Extract stable VideoId
                val url = item.getUrl() ?: ""
                val videoId = url.substringAfter("v=").substringBefore("&").substringBefore("?")
                if (videoId.isEmpty() || videoId.contains("youtube.com")) {
                    return@mapNotNull null
                }

                // Clean artist name
                val channelName = item.getUploaderName() ?: ""
                val artist = extractArtistFromTitle(title, channelName)

                Song(
                    videoId = videoId,
                    title = cleanSongTitle(title),
                    artist = artist,
                    thumbnailUrl = secureUrl(item.getThumbnails()?.firstOrNull()?.getUrl()),
                    durationSeconds = duration
                )
            }.distinctBy { it.videoId }

            Log.d("ExtractorRepo", "Finished genre search. Filtered and deduplicated to ${songs.size} unique songs")
            val resultSongs = songs.take(150)
            if (resultSongs.isNotEmpty()) {
                synchronized(genreSongsMemoryCache) {
                    genreSongsMemoryCache.put(cacheKey, Pair(resultSongs, System.currentTimeMillis()))
                }
            }
            Resource.Success(resultSongs)
        } catch (e: Exception) {
            Log.e("ExtractorRepo", "Genre search failed for section: $section", e)
            Resource.Error(e.message ?: "Failed to search genre songs", e)
        }
    }

    private fun extractArtistFromTitle(title: String, channelName: String): String {
        val cleanedChannel = channelName
            .replace(" - Topic", "")
            .replace("VEVO", "")
            .replace("Music", "")
            .replace("Records", "")
            .trim()

        // Common Indian label names to ignore as "artist" where possible
        val isBigLabel = listOf("t-series", "t series", "zee music", "yrf", "sony music", "tips", "speed records", "saregama", "shemaroo", "venus")
            .any { cleanedChannel.lowercase().contains(it) }

        val parts = title.split(Regex("[-|]"))
        if (parts.size >= 2) {
            val cleanParts = parts.map { part ->
                part.replace(Regex("\\(.*\\)"), "")
                    .replace(Regex("\\[.*\\]"), "")
                    .trim()
            }.filter { it.isNotEmpty() }

            if (cleanParts.size >= 2) {
                val part1 = cleanParts[0]
                val part2 = cleanParts[1]

                // If second part explicitly contains singer indicators
                if (part2.contains("ft.", ignoreCase = true) || part2.contains("feat", ignoreCase = true)) {
                    return part2
                }

                // If channel is a giant label, use parts from the title
                if (isBigLabel) {
                    // Title format often is: Song Name | Movie/Album | Singer
                    if (cleanParts.size >= 3) {
                        return cleanParts[2]
                    }
                    return part2
                }

                return part2
            }
        }

        return if (isBigLabel) {
            // Big labels often put the main singer or movie name in brackets/parentheses, but if none found:
            "Various Artists"
        } else {
            cleanedChannel.ifEmpty { "Various Artists" }
        }
    }

    private fun cleanSongTitle(title: String): String {
        var cleaned = title
        val junkPatterns = listOf(
            "(?i)official\\s+video",
            "(?i)official\\s+audio",
            "(?i)video\\s+song",
            "(?i)audio\\s+song",
            "(?i)full\\s+video",
            "(?i)full\\s+audio",
            "(?i)lyrical\\s+video",
            "(?i)lyric\\s+video",
            "(?i)music\\s+video",
            "(?i)hd\\s+video",
            "(?i)4k\\s+video",
            "(?i)official\\s+lyric\\s+video",
            "(?i)official\\s+music\\s+video",
            "(?i)high\\s+quality",
            "(?i)hq\\s+audio",
            "\\bHD\\b",
            "\\b4K\\b"
        )
        for (pattern in junkPatterns) {
            cleaned = cleaned.replace(Regex(pattern), "")
        }
        cleaned = cleaned
            .replace(Regex("\\(\\s*\\)"), "")
            .replace(Regex("\\[\\s*\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

        cleaned = cleaned.trim().removeSuffix("-").removeSuffix("|").trim()
        return cleaned
    }

    fun cleanAndFilterStreamItems(items: List<org.schabi.newpipe.extractor.InfoItem>, filterIndividual: Boolean = false): List<Song> {
        return items.mapNotNull { item ->
            if (item.getInfoType() == org.schabi.newpipe.extractor.InfoItem.InfoType.STREAM) {
                val streamItem = item as org.schabi.newpipe.extractor.stream.StreamInfoItem
                val title = streamItem.getName() ?: ""
                val uploaderName = streamItem.getUploaderName() ?: ""
                val duration = streamItem.getDuration()

                if (filterIndividual) {
                    // 1. Duration filter: 1-10 minutes (60 to 600 seconds)
                    if (duration < 60 || duration > 600) {
                        return@mapNotNull null
                    }

                    // 2. Title filter: exclude mashups, compilations, mixes etc.
                    val titleLower = title.lowercase()
                    val hasJunkWords = listOf(
                        "jukebox", "compilation", "mashup", "mix", "top hits", "trending song", 
                        "best of", "nonstop", "audio jukebox", "hits 20", "top 25", "top 10", 
                        "full album", "non-stop", "all songs", "lofi collection", "relaxing songs", 
                        "study music", "slowed + reverb", "slowed", "reverb", "non stop", "lounge"
                    ).any { titleLower.contains(it) }
                    if (hasJunkWords) {
                        return@mapNotNull null
                    }

                    // 3. Channel/uploader name check
                    val uploaderLower = uploaderName.lowercase()
                    val isWhitelistedChannel = listOf(
                        "t-series", "tseries", "sony music", "zeemusic", "zee music", "saregama", 
                        "times music", "speed records", "yrf", "yash raj", "eros", "tips", "venus", 
                        "desimelodies", "desi melodies", "speedrecords", "shemaroo", "aditya music", 
                        "lahari music", "apna punjab", "geet mp3", "jass records", "white hill", 
                        "vyrl", "play dmf", "desi music factory", "humble music", "diljit", "arijit", 
                        "shubh", "sidhu", "moose wala", "dhillon", "aujla", "badshah", "honey singh", 
                        "mangeshkar", "kishore", "burman", "rafi", "bhosle", "sonu nigam", "shreya", 
                        "sunidhi", "atif aslam", "armaan", "vyrloriginals", "saregamapunjabi"
                    ).any { uploaderLower.contains(it) }

                    val hasGenericUploaderKeyword = listOf(
                        "rhythm", "hits", "trending", "compilation", "mashup", "jukebox", "mix", 
                        "best of", "top music", "playlist", "collection", "vibes", "relaxing", 
                        "aesthetic", "dynamic", "music hits", "greatest", "all time", "timeflow", 
                        "chords", "beats", "loop", "soundtrack", "cinema", "movie status", "lyrics channel", 
                        "bass boosted", "slowed", "reverb"
                    ).any { uploaderLower.contains(it) }

                    if (hasGenericUploaderKeyword && !isWhitelistedChannel) {
                        return@mapNotNull null
                    }
                }

                val url = streamItem.getUrl() ?: ""
                val videoId = url.substringAfter("v=").substringBefore("&").substringBefore("?")
                if (videoId.isEmpty() || videoId.contains("youtube.com")) {
                    return@mapNotNull null
                }

                // Clean title and artist for beautiful card display!
                val cleanTitle = cleanSongTitle(title)
                val artist = extractArtistFromTitle(title, uploaderName)

                Song(
                    videoId = videoId,
                    title = cleanTitle,
                    artist = artist,
                    thumbnailUrl = secureUrl(streamItem.getThumbnails()?.firstOrNull()?.getUrl()),
                    durationSeconds = duration
                )
            } else null
        }
    }

    suspend fun getAutocompleteSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val service = ServiceList.YouTube
            val suggestionExtractor = service.getSuggestionExtractor()
            suggestionExtractor.suggestionList(query) ?: emptyList()
        } catch (e: Exception) {
            Log.e("ExtractorRepo", "Failed to fetch suggestions for $query", e)
            emptyList()
        }
    }

    suspend fun searchSongs(
        query: String, 
        filterIndividual: Boolean = false, 
        desiredCount: Int = 100
    ): Resource<List<Song>> = withContext(Dispatchers.IO) {
        try {
            Log.d("ExtractorRepo", "Starting search for query: $query (filterIndividual=$filterIndividual, desiredCount=$desiredCount)")
            val service = ServiceList.YouTube
            val searchExtractor = service.getSearchExtractor(query)
            searchExtractor.fetchPage()
            
            val allItems = mutableListOf<org.schabi.newpipe.extractor.InfoItem>()
            allItems.addAll(searchExtractor.initialPage.items)
            
            var nextPage = searchExtractor.initialPage.nextPage
            var pagesFetched = 1
            val maxPages = 12 // Up to 12 pages for reaching target of 50-200 songs
            
            while (nextPage != null && pagesFetched < maxPages) {
                val currentSongs = cleanAndFilterStreamItems(allItems, filterIndividual).distinctBy { it.videoId }
                if (currentSongs.size >= desiredCount) {
                    break
                }
                Log.d("ExtractorRepo", "Search paging for query: $query (page $pagesFetched), current valid count: ${currentSongs.size}")
                try {
                    val nextPageItems = searchExtractor.getPage(nextPage)
                    if (nextPageItems == null || nextPageItems.items.isNullOrEmpty()) {
                        break
                    }
                    allItems.addAll(nextPageItems.items)
                    nextPage = nextPageItems.nextPage
                    pagesFetched++
                } catch (e: Exception) {
                    Log.e("ExtractorRepo", "Failed to fetch search page $pagesFetched for query: $query", e)
                    break
                }
            }
            
            val songs = cleanAndFilterStreamItems(allItems, filterIndividual).distinctBy { it.videoId }
            Log.d("ExtractorRepo", "Search returned ${songs.size} songs for query: $query (fetched $pagesFetched pages)")
            Resource.Success(songs.take(desiredCount))
        } catch (e: Exception) {
            Log.e("ExtractorRepo", "Search failed for query: $query", e)
            Resource.Error(e.message ?: "Failed to search songs", e)
        }
    }

    fun searchSongsProgressive(
        query: String,
        filterIndividual: Boolean = false,
        targetCount: Int = 200,
        maxPages: Int = 15
    ): Flow<List<Song>> = flow {
        try {
            Log.d("ExtractorRepo", "Starting progressive search for query: $query (filterIndividual=$filterIndividual, targetCount=$targetCount)")
            val service = ServiceList.YouTube
            val searchExtractor = service.getSearchExtractor(query)
            searchExtractor.fetchPage()
            
            val allItems = mutableListOf<org.schabi.newpipe.extractor.InfoItem>()
            allItems.addAll(searchExtractor.initialPage.items)
            
            var currentSongs = cleanAndFilterStreamItems(allItems, filterIndividual).distinctBy { it.videoId }
            emit(currentSongs)
            
            var nextPage = searchExtractor.initialPage.nextPage
            var pagesFetched = 1
            
            while (nextPage != null && pagesFetched < maxPages && currentSongs.size < targetCount) {
                Log.d("ExtractorRepo", "Progressive search page $pagesFetched for query: $query, valid size: ${currentSongs.size}")
                try {
                    val nextPageItems = searchExtractor.getPage(nextPage)
                    if (nextPageItems == null || nextPageItems.items.isNullOrEmpty()) {
                        break
                    }
                    allItems.addAll(nextPageItems.items)
                    nextPage = nextPageItems.nextPage
                    pagesFetched++
                    
                    currentSongs = cleanAndFilterStreamItems(allItems, filterIndividual).distinctBy { it.videoId }
                    emit(currentSongs)
                } catch (e: Exception) {
                    Log.e("ExtractorRepo", "Failed to fetch progressive search page $pagesFetched for query: $query", e)
                    break
                }
            }
        } catch (e: Exception) {
            Log.e("ExtractorRepo", "Progressive search failed for query: $query", e)
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Extracts the streaming URL for the given videoId, preventing duplicate concurrent extractions,
     * and implementing strong retry logic with exponential backoff.
     */
    suspend fun extractStreamUrl(videoId: String, forDownload: Boolean = false): Resource<StreamData> {
        val cacheKey = if (forDownload) "${videoId}_dl" else videoId

        // Fast-path: return cached stream URL if valid (< 3 hours old)
        if (!forDownload) {
            val cached = synchronized(streamUrlMemoryCache) { streamUrlMemoryCache.get(videoId) }
            if (cached != null && (System.currentTimeMillis() - cached.second < 3 * 3600 * 1000L)) {
                Log.d("ExtractorRepo", "Returning fast in-memory cached stream URL for videoId: $videoId")
                return Resource.Success(cached.first)
            }
        }

        val deferred = extractionMutex.withLock {
            ongoingExtractions[cacheKey] ?: repositoryScope.async {
                performStreamExtraction(videoId, forDownload)
            }.also { 
                ongoingExtractions[cacheKey] = it 
                Log.d("ExtractorRepo", "Coalesced/Registered fresh extraction deferred task for cacheKey: $cacheKey")
            }
        }
        
        val result = try {
            deferred.await()
        } finally {
            extractionMutex.withLock {
                if (ongoingExtractions[cacheKey] == deferred) {
                    ongoingExtractions.remove(cacheKey)
                    Log.d("ExtractorRepo", "Removed coalesced extraction deferred task for cacheKey: $cacheKey")
                }
            }
        }

        if (result is Resource.Success && !forDownload) {
            synchronized(streamUrlMemoryCache) {
                streamUrlMemoryCache.put(videoId, Pair(result.data, System.currentTimeMillis()))
            }
        }

        return result
    }

    private suspend fun performStreamExtraction(videoId: String, forDownload: Boolean = false): Resource<StreamData> {
        val maxAttempts = 6
        var currentDelay = 1000L
        var lastException: Exception? = null

        for (attempt in 1..maxAttempts) {
            try {
                Log.d("ExtractorRepo", "Attempting stream extraction (attempt $attempt of $maxAttempts, forDownload=$forDownload) for videoId: $videoId")
                val service = ServiceList.YouTube
                val videoUrl = "https://www.youtube.com/watch?v=$videoId"
                
                // Get stream information
                val streamInfo = StreamInfo.getInfo(service, videoUrl)
                val audioStreams = streamInfo.audioStreams
                
                if (audioStreams.isNullOrEmpty()) {
                    throw IOException("No audio streams returned by NewPipe Extractor")
                }

                // Choose the best/most-stable audio stream (highest quality if forDownload)
                val bestAudioStream = selectBestAudioStream(audioStreams, forDownload)
                    ?: throw IOException("No valid/usable audio stream URL found")

                val streamUrl = secureUrl(bestAudioStream.url)
                val mimeType = bestAudioStream.format?.mimeType
                val bitrate = bestAudioStream.bitrate

                Log.d("ExtractorRepo", "Successfully extracted stream URL on attempt $attempt: " +
                        "videoId=$videoId, forDownload=$forDownload, URL=$streamUrl, mimeType=$mimeType, bitrate=$bitrate, format=${bestAudioStream.format}")

                return Resource.Success(StreamData(streamUrl, mimeType))
            } catch (e: Exception) {
                lastException = e
                val errorMessage = e.message ?: ""
                Log.e("ExtractorRepo", "Stream extraction failed on attempt $attempt of $maxAttempts for videoId: $videoId. " +
                        "Error: ${e.javaClass.simpleName} - $errorMessage", e)

                val isReloadError = errorMessage.contains("The page needs to be reloaded", ignoreCase = true) ||
                                    errorMessage.contains("reloaded", ignoreCase = true) ||
                                    errorMessage.contains("reload", ignoreCase = true)

                val isTransientOrHttp = errorMessage.contains("403", ignoreCase = true) ||
                                        errorMessage.contains("410", ignoreCase = true) ||
                                        errorMessage.contains("429", ignoreCase = true) ||
                                        errorMessage.contains("Too Many Requests", ignoreCase = true) ||
                                        errorMessage.contains("Forbidden", ignoreCase = true) ||
                                        e is IOException ||
                                        e is java.net.SocketTimeoutException ||
                                        e is java.net.UnknownHostException

                val shouldRetry = isReloadError || isTransientOrHttp || attempt < maxAttempts

                if (shouldRetry && attempt < maxAttempts) {
                    Log.w("ExtractorRepo", "Waiting ${currentDelay}ms before retry attempt ${attempt + 1}...")
                    try {
                        delay(currentDelay)
                    } catch (de: CancellationException) {
                        Log.w("ExtractorRepo", "Extraction cancelled during backoff delay")
                        throw de
                    }
                    currentDelay *= 2
                } else {
                    break
                }
            }
        }

        // All attempts failed
        val finalErrorMessage = lastException?.message ?: "Failed to extract streaming URL"
        Log.e("ExtractorRepo", "All stream extraction attempts failed for videoId: $videoId. Final error: $finalErrorMessage", lastException)

        val isReloadError = finalErrorMessage.contains("The page needs to be reloaded", ignoreCase = true) ||
                            finalErrorMessage.contains("reloaded", ignoreCase = true) ||
                            finalErrorMessage.contains("reload", ignoreCase = true)

        val userFriendlyMessage = if (isReloadError) {
            "Unable to load this song right now, try another"
        } else {
            finalErrorMessage.ifEmpty { "Failed to extract streaming URL" }
        }

        return Resource.Error(userFriendlyMessage, lastException)
    }

    suspend fun getRelatedSongs(videoId: String, filterIndividual: Boolean = false): Resource<List<Song>> = withContext(Dispatchers.IO) {
        val cached = synchronized(relatedSongsMemoryCache) { relatedSongsMemoryCache.get(videoId) }
        if (cached != null && (System.currentTimeMillis() - cached.second < 30 * 60 * 1000L)) {
            Log.d("ExtractorRepo", "Returning in-memory cached related songs for videoId: $videoId")
            return@withContext Resource.Success(cached.first)
        }

        try {
            Log.d("ExtractorRepo", "Fetching related songs for videoId: $videoId (filterIndividual=$filterIndividual)")
            val service = ServiceList.YouTube
            val videoUrl = "https://www.youtube.com/watch?v=$videoId"
            
            val streamInfo = StreamInfo.getInfo(service, videoUrl)
            val relatedItems = streamInfo.relatedItems
            
            if (relatedItems == null) {
                return@withContext Resource.Success(emptyList())
            }
            
            val songs = cleanAndFilterStreamItems(relatedItems, filterIndividual)
            Log.d("ExtractorRepo", "Fetched ${songs.size} related songs for videoId: $videoId")
            if (songs.isNotEmpty()) {
                synchronized(relatedSongsMemoryCache) {
                    relatedSongsMemoryCache.put(videoId, Pair(songs, System.currentTimeMillis()))
                }
            }
            Resource.Success(songs)
        } catch (e: Exception) {
            Log.w("ExtractorRepo", "Failed to fetch related songs for videoId: $videoId: ${e.javaClass.simpleName} - ${e.message}")
            Resource.Error("Failed to fetch related songs: ${e.message}", e)
        }
    }

    suspend fun extractPlaylist(
        playlistUrl: String,
        onProgress: (Int) -> Unit
    ): Resource<Pair<String, List<Song>>> = withContext(Dispatchers.IO) {
        try {
            Log.d("ExtractorRepo", "Starting playlist extraction for: $playlistUrl")
            val service = ServiceList.YouTube
            val playlistExtractor = service.getPlaylistExtractor(playlistUrl)
            playlistExtractor.fetchPage()
            
            val playlistName = playlistExtractor.name ?: "Imported Playlist"
            val allItems = mutableListOf<org.schabi.newpipe.extractor.InfoItem>()
            
            val initialPage = playlistExtractor.initialPage
            if (initialPage != null) {
                allItems.addAll(initialPage.items)
            }
            
            var loadedSongs = cleanAndFilterStreamItems(allItems, filterIndividual = false).distinctBy { it.videoId }
            onProgress(loadedSongs.size)
            
            var nextPage = initialPage?.nextPage
            var pagesFetched = 1
            val maxPages = 15
            
            while (nextPage != null && pagesFetched < maxPages && loadedSongs.size < 300) {
                Log.d("ExtractorRepo", "Fetching playlist page $pagesFetched, current size: ${loadedSongs.size}")
                try {
                    val nextPageItems = playlistExtractor.getPage(nextPage)
                    if (nextPageItems == null || nextPageItems.items.isNullOrEmpty()) {
                        break
                    }
                    allItems.addAll(nextPageItems.items)
                    nextPage = nextPageItems.nextPage
                    pagesFetched++
                    
                    loadedSongs = cleanAndFilterStreamItems(allItems, filterIndividual = false).distinctBy { it.videoId }
                    onProgress(loadedSongs.size)
                } catch (e: Exception) {
                    Log.e("ExtractorRepo", "Failed to fetch playlist page $pagesFetched", e)
                    break
                }
            }
            
            val finalSongs = loadedSongs.take(300)
            Log.d("ExtractorRepo", "Finished playlist extraction: name=$playlistName, count=${finalSongs.size}")
            Resource.Success(Pair(playlistName, finalSongs))
        } catch (e: Exception) {
            Log.e("ExtractorRepo", "Playlist extraction failed for $playlistUrl", e)
            Resource.Error(e.message ?: "Failed to extract playlist", e)
        }
    }

    suspend fun extractSingleSong(videoUrl: String): Resource<Song> = withContext(Dispatchers.IO) {
        try {
            Log.d("ExtractorRepo", "Starting single song extraction for: $videoUrl")
            val service = ServiceList.YouTube
            val streamInfo = StreamInfo.getInfo(service, videoUrl)
            val title = cleanSongTitle(streamInfo.name ?: "")
            val artist = extractArtistFromTitle(streamInfo.name ?: "", streamInfo.uploaderName ?: "")
            val url = streamInfo.url ?: ""
            val videoId = url.substringAfter("v=").substringBefore("&").substringBefore("?")
            val finalVideoId = if (videoId.isNotEmpty() && !videoId.contains("youtube.com")) {
                videoId
            } else {
                videoUrl.substringAfter("youtu.be/").substringBefore("?").substringBefore("/")
            }
            val song = Song(
                videoId = finalVideoId,
                title = title,
                artist = artist,
                thumbnailUrl = secureUrl(streamInfo.thumbnails?.firstOrNull()?.url),
                durationSeconds = streamInfo.duration
            )
            Log.d("ExtractorRepo", "Successfully extracted single song: $song")
            Resource.Success(song)
        } catch (e: Exception) {
            Log.e("ExtractorRepo", "Single song extraction failed for $videoUrl", e)
            Resource.Error(e.message ?: "Failed to extract song info", e)
        }
    }

    /**
     * Filters, scores, and returns the best audio stream.
     * When forDownload is true, selects the stream with the highest bitrate for high-quality audio downloads.
     * Otherwise prefers stable 128kbps streams for fast streaming.
     */
    private fun selectBestAudioStream(audioStreams: List<AudioStream>, forDownload: Boolean = false): AudioStream? {
        val validStreams = audioStreams.filter { !it.url.isNullOrBlank() }
        if (validStreams.isEmpty()) return null

        if (forDownload) {
            // For download: Quality priority — select the audio-only stream with the HIGHEST bitrate
            val highestQualityStream = validStreams.maxByOrNull { it.bitrate }
            if (highestQualityStream != null) {
                Log.d("ExtractorRepo", "Selected highest bitrate audio stream for download: bitrate=${highestQualityStream.bitrate}, format=${highestQualityStream.format}")
                return highestQualityStream
            }
        }

        val targetBitrate = 128000

        // 1. Prefer stable Opus/WebM streams closest to 128kbps
        val opusStreams = validStreams.filter { stream ->
            val suffix = stream.format?.suffix?.lowercase() ?: ""
            val mime = stream.format?.mimeType?.lowercase() ?: ""
            suffix == "opus" || mime.contains("opus")
        }
        if (opusStreams.isNotEmpty()) {
            return opusStreams.minByOrNull { kotlin.math.abs(it.bitrate - targetBitrate) }
        }

        // 2. Prefer standard WebM streams closest to 128kbps
        val webmStreams = validStreams.filter { stream ->
            val suffix = stream.format?.suffix?.lowercase() ?: ""
            val mime = stream.format?.mimeType?.lowercase() ?: ""
            suffix == "webm" || mime.contains("webm")
        }
        if (webmStreams.isNotEmpty()) {
            return webmStreams.minByOrNull { kotlin.math.abs(it.bitrate - targetBitrate) }
        }

        // 3. Prefer stable M4A/AAC streams closest to 128kbps
        val m4aStreams = validStreams.filter { stream ->
            val suffix = stream.format?.suffix?.lowercase() ?: ""
            val mime = stream.format?.mimeType?.lowercase() ?: ""
            suffix == "m4a" || mime.contains("mp4") || mime.contains("aac")
        }
        if (m4aStreams.isNotEmpty()) {
            return m4aStreams.minByOrNull { kotlin.math.abs(it.bitrate - targetBitrate) }
        }

        // 4. Fall back to the stream closest to 128kbps
        return validStreams.minByOrNull { kotlin.math.abs(it.bitrate - targetBitrate) }
    }

    private fun secureUrl(url: String?): String {
        val u = url ?: ""
        return when {
            u.startsWith("//") -> "https:$u"
            u.startsWith("http://") -> "https:${u.substring(7)}"
            else -> u
        }
    }
}
