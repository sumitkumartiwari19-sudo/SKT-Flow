package com.example.data.repository

import android.util.Log
import com.example.data.local.MusicDao
import com.example.data.local.LyricsCache
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

sealed class LyricsResult {
    data class Success(val lyrics: String, val isSynced: Boolean, val source: String, val album: String? = null) : LyricsResult()
    data class NotFound(val album: String? = null) : LyricsResult()
    data class Error(val message: String) : LyricsResult()
}

@JsonClass(generateAdapter = true)
data class LrclibResponse(
    val id: Long?,
    val name: String?,
    val trackName: String?,
    val artistName: String?,
    val albumName: String?,
    val syncedLyrics: String?,
    val plainLyrics: String?
)

@JsonClass(generateAdapter = true)
data class LyricsOvhResponse(
    val lyrics: String?
)

interface LrclibService {
    @GET("api/search")
    suspend fun searchLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String? = null
    ): retrofit2.Response<List<LrclibResponse>>
}

interface LyricsOvhService {
    @GET("v1/{artist}/{title}")
    suspend fun getLyrics(
        @Path("artist") artist: String,
        @Path("title") title: String
    ): retrofit2.Response<LyricsOvhResponse>
}

class LyricsRepository(
    private val musicDao: MusicDao,
    private val okHttpClient: OkHttpClient
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val lrclibService = Retrofit.Builder()
        .baseUrl("https://lrclib.net/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .client(okHttpClient)
        .build()
        .create(LrclibService::class.java)

    private val lyricsOvhService = Retrofit.Builder()
        .baseUrl("https://api.lyrics.ovh/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .client(okHttpClient)
        .build()
        .create(LyricsOvhService::class.java)

    fun cleanSongTitle(rawTitle: String): Pair<String, String> {
        var title = rawTitle

        // Remove junk patterns like (Official Video), [Lyrics], etc.
        val junkPatterns = listOf(
            "\\(?\\s*(?i)official\\s+video\\s*\\)?",
            "\\[\\s*(?i)official\\s+video\\s*\\]",
            "\\(?\\s*(?i)official\\s+audio\\s*\\)?",
            "\\[\\s*(?i)official\\s+audio\\s*\\]",
            "\\(?\\s*(?i)official\\s+music\\s+video\\s*\\)?",
            "\\(?\\s*(?i)music\\s+video\\s*\\)?",
            "\\(?\\s*(?i)video\\s+song\\s*\\)?",
            "\\[\\s*(?i)video\\s+song\\s*\\]",
            "\\(?\\s*(?i)audio\\s+song\\s*\\)?",
            "\\[\\s*(?i)audio\\s+song\\s*\\]",
            "\\(?\\s*(?i)full\\s+song\\s*\\)?",
            "\\[\\s*(?i)full\\s+song\\s*\\]",
            "\\(?\\s*(?i)full\\s+video\\s*\\)?",
            "\\[\\s*(?i)full\\s+video\\s*\\]",
            "\\(?\\s*(?i)full\\s+audio\\s*\\)?",
            "\\[\\s*(?i)full\\s+audio\\s*\\]",
            "\\(?\\s*(?i)lyric(s)?\\s+video\\s*\\)?",
            "\\[\\s*(?i)lyric(s)?\\s+video\\s*\\]",
            "\\(?\\s*(?i)lyrical\\s+video\\s*\\)?",
            "\\[\\s*(?i)lyrical\\s+video\\s*\\]",
            "\\(?\\s*(?i)lyrical\\s*\\)?",
            "\\[\\s*(?i)lyrical\\s*\\]",
            "\\(?\\s*(?i)lyrics\\s*\\)?",
            "\\[\\s*(?i)lyrics\\s*\\]",
            "\\(?\\s*(?i)lyric\\s*\\)?",
            "\\[\\s*(?i)lyric\\s*\\]",
            "\\(?\\s*(?i)official\\s*\\)?",
            "\\[\\s*(?i)official\\s*\\]",
            "\\(?\\s*(?i)hd\\s*\\)?",
            "\\[\\s*(?i)hd\\s*\\]",
            "\\(?\\s*(?i)4k\\s*\\)?",
            "\\[\\s*(?i)4k\\s*\\]",
            "\\(?\\s*(?i)video\\s*\\)?",
            "\\[\\s*(?i)video\\s*\\]",
            "\\(?\\s*(?i)audio\\s*\\)?",
            "\\[\\s*(?i)audio\\s*\\]",
            "\\(?\\s*(?i)visualizer\\s*\\)?",
            "\\[\\s*(?i)visualizer\\s*\\]",
            "\\bHD\\b",
            "\\b4K\\b"
        )
        for (pattern in junkPatterns) {
            title = title.replace(Regex(pattern), "")
        }

        // Clean empty brackets/parentheses
        title = title.replace(Regex("\\(\\s*\\)"), "")
            .replace(Regex("\\[\\s*\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

        var extractedArtist = ""
        var cleanedTitle = title

        // Delimiter detection and split
        val hyphenParts = title.split(Regex("\\s+[-]\\s+"))
        if (hyphenParts.size >= 2) {
            extractedArtist = hyphenParts[0].trim()
            cleanedTitle = hyphenParts[1].trim()
        } else {
            val pipeParts = title.split(Regex("\\s*\\|\\s*"))
            if (pipeParts.size >= 2) {
                cleanedTitle = pipeParts[0].trim()
                for (i in 1 until pipeParts.size) {
                    val p = pipeParts[i].trim()
                    if (isLikelyArtist(p)) {
                        extractedArtist = p
                        break
                    }
                }
            }
        }

        if (cleanedTitle.contains("|")) {
            val pipeParts = cleanedTitle.split(Regex("\\s*\\|\\s*"))
            cleanedTitle = pipeParts[0].trim()
            if (extractedArtist.isBlank()) {
                for (i in 1 until pipeParts.size) {
                    val p = pipeParts[i].trim()
                    if (isLikelyArtist(p)) {
                        extractedArtist = p
                        break
                    }
                }
            }
        }

        // Clean featuring patterns from cleaned title and artist
        val featCleanPatterns = listOf(
            "\\(?\\s*(?i)feat(uring)?\\.?\\s+.*?\\)?",
            "\\[\\s*(?i)feat(uring)?\\.?\\s+.*?\\]",
            "\\(?\\s*(?i)ft\\.?\\s+.*?\\)?",
            "\\[\\s*(?i)ft\\.?\\s+.*?\\]"
        )
        for (pattern in featCleanPatterns) {
            cleanedTitle = cleanedTitle.replace(Regex(pattern), "")
            extractedArtist = extractedArtist.replace(Regex(pattern), "")
        }

        // Exclude movie cast names or label keywords from extracted artist
        val nonArtistKeywords = listOf(
            "akshay kumar", "salman khan", "shah rukh khan", "srk", "ranbir kapoor", "ranveer singh",
            "deepika padukone", "katrina kaif", "alia bhatt", "varun dhawan", "kriti sanon", "kiara advani",
            "hrithik roshan", "aamir khan", "tiger shroff", "shraddha kapoor", "vicky kaushal", "kartik aaryan",
            "t-series", "tseries", "zee music", "yrf", "sony music", "tips music", "saregama", "shemaroo",
            "official", "video", "audio", "lyrics", "teaser", "promo", "trailer"
        )

        val artistLower = extractedArtist.lowercase()
        if (nonArtistKeywords.any { artistLower.contains(it) }) {
            extractedArtist = ""
        }

        cleanedTitle = cleanedTitle.trim()
            .removeSuffix("-").removeSuffix("|").removeSuffix("~").removeSuffix(":").trim()
        extractedArtist = extractedArtist.trim()
            .removeSuffix("-").removeSuffix("|").removeSuffix("~").removeSuffix(":").trim()

        return Pair(cleanedTitle, extractedArtist)
    }

    private fun isLikelyArtist(part: String): Boolean {
        val lower = part.lowercase()
        val blacklistedKeywords = listOf(
            "official", "video", "audio", "lyrics", "teaser", "promo", "trailer",
            "hd", "4k", "full song", "akshay kumar", "salman khan", "shah rukh khan",
            "deepika padukone", "katrina kaif", "alia bhatt"
        )
        if (blacklistedKeywords.any { lower.contains(it) }) return false
        val words = part.split(Regex("\\s+")).size
        return words in 1..4
    }

    private fun isFuzzyMatch(targetTitle: String, resultTitle: String?): Boolean {
        if (resultTitle.isNullOrBlank()) return false
        val cleanTarget = targetTitle.lowercase().replace(Regex("[^a-zA-Z0-9\\s]"), "").replace(Regex("\\s+"), " ").trim()
        val cleanResult = resultTitle.lowercase().replace(Regex("[^a-zA-Z0-9\\s]"), "").replace(Regex("\\s+"), " ").trim()
        
        if (cleanTarget.contains(cleanResult) || cleanResult.contains(cleanTarget)) {
            return true
        }
        
        val targetWords = cleanTarget.split(" ").filter { it.length > 2 }.toSet()
        val resultWords = cleanResult.split(" ").filter { it.length > 2 }.toSet()
        if (targetWords.isNotEmpty() && resultWords.isNotEmpty()) {
            val common = targetWords.intersect(resultWords)
            val ratio = common.size.toFloat() / minOf(targetWords.size, resultWords.size)
            if (ratio >= 0.5f) {
                return true
            }
        }
        return false
    }

    private suspend fun fetchAlbumFromNewPipe(videoId: String): String? = withContext(Dispatchers.IO) {
        try {
            val service = org.schabi.newpipe.extractor.ServiceList.YouTube
            val videoUrl = "https://www.youtube.com/watch?v=$videoId"
            val streamInfo = org.schabi.newpipe.extractor.stream.StreamInfo.getInfo(service, videoUrl)
            val description = streamInfo.description?.content ?: ""
            val regexPatterns = listOf(
                Regex("(?i)album\\s*:\\s*([^\\n\\r]+)"),
                Regex("(?i)album\\s*-\\s*([^\\n\\r]+)"),
                Regex("(?i)provided to youtube by.*?\\s+([^\\n\\r]+)\\s+·")
            )
            for (pattern in regexPatterns) {
                val match = pattern.find(description)
                if (match != null) {
                    val albumName = match.groupValues[1].trim()
                    if (albumName.isNotBlank() && albumName.length < 100) {
                        Log.d("LyricsRepo", "Successfully extracted album: '$albumName' from YT description of videoId: $videoId")
                        return@withContext albumName
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("LyricsRepo", "Failed to fetch album from NewPipe description", e)
        }
        null
    }

    suspend fun fetchLyrics(title: String, artist: String): LyricsResult {
        val dummySongId = "$artist - $title".lowercase()
        return fetchLyrics(dummySongId, title, artist)
    }

    suspend fun fetchLyrics(songId: String, title: String, artist: String): LyricsResult = withContext(Dispatchers.IO) {
        // Log raw YouTube input title
        Log.d("LyricsRepo", "[LYRICS FETCH] RAW INPUT YouTube Title: '$title', Artist: '$artist', SongId: '$songId'")

        try {
            // 1. Check local cache first
            val cached = musicDao.getCachedLyrics(songId)
            if (cached != null) {
                Log.d("LyricsRepo", "Found cached lyrics for songId: $songId from ${cached.source} (Album: ${cached.album})")
                if (cached.lyrics.isNotBlank()) {
                    return@withContext LyricsResult.Success(
                        lyrics = cached.lyrics,
                        isSynced = cached.isSynced,
                        source = cached.source,
                        album = cached.album
                    )
                } else {
                    return@withContext LyricsResult.NotFound(album = cached.album)
                }
            }
        } catch (e: Exception) {
            Log.e("LyricsRepo", "Cache check failed with exception", e)
        }

        // Clean query variables
        val (cleanedTitle, extractedArtist) = cleanSongTitle(title)
        val finalArtist = if (artist.isBlank() || artist.lowercase() in listOf("various artists", "t-series", "zee music", "yrf", "sony music", "tips", "saregama")) {
            extractedArtist.ifBlank { artist }
        } else {
            artist
        }

        val searchTitle = cleanedTitle.ifBlank { title }
        val searchArtist = finalArtist.ifBlank { artist }

        Log.d("LyricsRepo", "[LYRICS FETCH] cleanSongTitle() output -> Cleaned Title: '$searchTitle', Extracted Artist: '$extractedArtist', Final Search Artist: '$searchArtist'")

        // 3. Temporarily execute the hardcoded manual test call on every lyrics load to verify API connectivity (Tera Fitoor + Arijit Singh)
        try {
            Log.d("LyricsRepo", "[TEST CALL] Triggering manual test query for 'Tera Fitoor' by 'Arijit Singh' directly to lrclib.net...")
            val testResponse = lrclibService.searchLyrics("Tera Fitoor", "Arijit Singh")
            val testCode = testResponse.code()
            val testRequestUrl = testResponse.raw().request.url.toString()
            Log.d("LyricsRepo", "[TEST CALL] Request URL: $testRequestUrl")
            Log.d("LyricsRepo", "[TEST CALL] HTTP Response Code: $testCode")
            val testRawBody = try {
                val source = testResponse.raw().body?.source()
                source?.request(Long.MAX_VALUE)
                source?.buffer?.clone()?.readUtf8() ?: "Null body"
            } catch (ex: Exception) {
                "Error reading raw body: ${ex.message}"
            }
            Log.d("LyricsRepo", "[TEST CALL] HTTP Raw Response Body:\n$testRawBody")
        } catch (e: Exception) {
            Log.e("LyricsRepo", "[TEST CALL] Failed with exception (network/parsing error/timeout)", e)
        }

        var matchFound: LrclibResponse? = null
        var foundSource = "None"
        var foundAlbum: String? = null

        // Helper function to extract raw body safely from response
        fun getRawBodyString(response: retrofit2.Response<*>): String {
            return try {
                val source = response.raw().body?.source()
                source?.request(Long.MAX_VALUE)
                source?.buffer?.clone()?.readUtf8() ?: "Empty body"
            } catch (ex: Exception) {
                "Error reading raw body: ${ex.message}"
            }
        }

        // Attempt 1: cleaned title + cleaned artist
        if (matchFound == null && searchTitle.isNotBlank() && searchArtist.isNotBlank()) {
            val urlStr = "https://lrclib.net/api/search?track_name=${java.net.URLEncoder.encode(searchTitle, "UTF-8")}&artist_name=${java.net.URLEncoder.encode(searchArtist, "UTF-8")}"
            Log.d("LyricsRepo", "Attempt 1: Sending request to lrclib.net. Intended URL: $urlStr")
            try {
                val response = lrclibService.searchLyrics(trackName = searchTitle, artistName = searchArtist)
                val actualUrl = response.raw().request.url.toString()
                val code = response.code()
                val rawBody = getRawBodyString(response)
                Log.d("LyricsRepo", "Attempt 1: Actual URL: $actualUrl")
                Log.d("LyricsRepo", "Attempt 1: Response Code: $code")
                Log.d("LyricsRepo", "Attempt 1: Raw Response Body:\n$rawBody")

                if (response.isSuccessful) {
                    val results = response.body() ?: emptyList()
                    for (res in results) {
                        if (isFuzzyMatch(searchTitle, res.trackName ?: res.name)) {
                            matchFound = res
                            foundSource = "lrclib_attempt1"
                            foundAlbum = res.albumName
                            Log.d("LyricsRepo", "Attempt 1 Match Found: '${res.trackName ?: res.name}' by '${res.artistName}' (Album: ${res.albumName})")
                            break
                        }
                    }
                } else {
                    Log.e("LyricsRepo", "Attempt 1 API call unsuccessful. Code: $code")
                }
            } catch (e: Exception) {
                Log.e("LyricsRepo", "Attempt 1 threw exception (network/JSON/timeout/etc.)", e)
            }
        }

        // Attempt 2: cleaned title only (without artist)
        if (matchFound == null && searchTitle.isNotBlank()) {
            val urlStr = "https://lrclib.net/api/search?track_name=${java.net.URLEncoder.encode(searchTitle, "UTF-8")}"
            Log.d("LyricsRepo", "Attempt 2: Sending request to lrclib.net. Intended URL: $urlStr")
            try {
                val response = lrclibService.searchLyrics(trackName = searchTitle, artistName = null)
                val actualUrl = response.raw().request.url.toString()
                val code = response.code()
                val rawBody = getRawBodyString(response)
                Log.d("LyricsRepo", "Attempt 2: Actual URL: $actualUrl")
                Log.d("LyricsRepo", "Attempt 2: Response Code: $code")
                Log.d("LyricsRepo", "Attempt 2: Raw Response Body:\n$rawBody")

                if (response.isSuccessful) {
                    val results = response.body() ?: emptyList()
                    for (res in results) {
                        if (isFuzzyMatch(searchTitle, res.trackName ?: res.name)) {
                            matchFound = res
                            foundSource = "lrclib_attempt2"
                            foundAlbum = res.albumName
                            Log.d("LyricsRepo", "Attempt 2 Match Found: '${res.trackName ?: res.name}' by '${res.artistName}' (Album: ${res.albumName})")
                            break
                        }
                    }
                } else {
                    Log.e("LyricsRepo", "Attempt 2 API call unsuccessful. Code: $code")
                }
            } catch (e: Exception) {
                Log.e("LyricsRepo", "Attempt 2 threw exception (network/JSON/timeout/etc.)", e)
            }
        }

        // Attempt 3: first 4-5 words of cleaned title only (without artist)
        val shortTitle = searchTitle.split(" ").take(5).joinToString(" ")
        if (matchFound == null && shortTitle.isNotBlank() && shortTitle != searchTitle) {
            val urlStr = "https://lrclib.net/api/search?track_name=${java.net.URLEncoder.encode(shortTitle, "UTF-8")}"
            Log.d("LyricsRepo", "Attempt 3: Sending request to lrclib.net. Intended URL: $urlStr")
            try {
                val response = lrclibService.searchLyrics(trackName = shortTitle, artistName = null)
                val actualUrl = response.raw().request.url.toString()
                val code = response.code()
                val rawBody = getRawBodyString(response)
                Log.d("LyricsRepo", "Attempt 3: Actual URL: $actualUrl")
                Log.d("LyricsRepo", "Attempt 3: Response Code: $code")
                Log.d("LyricsRepo", "Attempt 3: Raw Response Body:\n$rawBody")

                if (response.isSuccessful) {
                    val results = response.body() ?: emptyList()
                    for (res in results) {
                        if (isFuzzyMatch(shortTitle, res.trackName ?: res.name)) {
                            matchFound = res
                            foundSource = "lrclib_attempt3"
                            foundAlbum = res.albumName
                            Log.d("LyricsRepo", "Attempt 3 Match Found: '${res.trackName ?: res.name}' by '${res.artistName}' (Album: ${res.albumName})")
                            break
                        }
                    }
                } else {
                    Log.e("LyricsRepo", "Attempt 3 API call unsuccessful. Code: $code")
                }
            } catch (e: Exception) {
                Log.e("LyricsRepo", "Attempt 3 threw exception (network/JSON/timeout/etc.)", e)
            }
        }

        if (matchFound != null) {
            val synced = matchFound.syncedLyrics
            val plain = matchFound.plainLyrics
            val finalLyrics = when {
                !synced.isNullOrBlank() -> synced
                !plain.isNullOrBlank() -> plain
                else -> ""
            }
            
            // Extracted album name from lrclib.net. If null, fall back to NewPipe description parsing!
            val album = foundAlbum?.trim()?.ifBlank { null } ?: fetchAlbumFromNewPipe(songId)
            Log.d("LyricsRepo", "Lrclib match found! Album resolved as: '$album' (lrclib returned: '$foundAlbum')")
            
            if (finalLyrics.isNotBlank()) {
                saveToCache(songId, title, artist, finalLyrics, isSynced = !synced.isNullOrBlank(), source = foundSource, album = album)
                return@withContext LyricsResult.Success(finalLyrics, isSynced = !synced.isNullOrBlank(), source = foundSource, album = album)
            }
        }

        // Fallback to lyrics.ovh
        if (searchArtist.isNotBlank() && searchTitle.isNotBlank()) {
            val urlStr = "https://api.lyrics.ovh/v1/${java.net.URLEncoder.encode(searchArtist, "UTF-8")}/${java.net.URLEncoder.encode(searchTitle, "UTF-8")}"
            Log.d("LyricsRepo", "Trying lyrics.ovh fallback. Intended URL: $urlStr")
            try {
                val response = lyricsOvhService.getLyrics(artist = searchArtist, title = searchTitle)
                val actualUrl = response.raw().request.url.toString()
                val code = response.code()
                val rawBody = getRawBodyString(response)
                Log.d("LyricsRepo", "lyrics.ovh fallback: Actual URL: $actualUrl")
                Log.d("LyricsRepo", "lyrics.ovh fallback: Response Code: $code")
                Log.d("LyricsRepo", "lyrics.ovh fallback: Raw Response Body:\n$rawBody")

                if (response.isSuccessful) {
                    val plain = response.body()?.lyrics
                    if (!plain.isNullOrBlank()) {
                        val album = fetchAlbumFromNewPipe(songId)
                        Log.d("LyricsRepo", "lyrics.ovh matched successfully! Album fallback resolved as: '$album'")
                        saveToCache(songId, title, artist, plain, isSynced = false, source = "lyrics.ovh", album = album)
                        return@withContext LyricsResult.Success(plain, isSynced = false, source = "lyrics.ovh", album = album)
                    } else {
                        Log.d("LyricsRepo", "lyrics.ovh body or lyrics field was empty/null")
                    }
                } else {
                    Log.e("LyricsRepo", "lyrics.ovh call unsuccessful. Code: $code")
                }
            } catch (e: Exception) {
                Log.e("LyricsRepo", "lyrics.ovh fallback threw exception", e)
            }
        }

        // None worked, save blank lyrics as "negative cache" but keep the album info if found!
        val album = foundAlbum?.trim()?.ifBlank { null } ?: fetchAlbumFromNewPipe(songId)
        Log.d("LyricsRepo", "No lyrics found by any service. Caching blank/negative entry. Album is: '$album'")
        try {
            saveToCache(songId, title, artist, "", isSynced = false, source = "None", album = album)
        } catch (e: Exception) {
            Log.e("LyricsRepo", "Failed to write negative cache", e)
        }

        return@withContext LyricsResult.NotFound(album)
    }

    private suspend fun saveToCache(
        songId: String,
        title: String,
        artist: String,
        lyrics: String,
        isSynced: Boolean,
        source: String,
        album: String? = null
    ) {
        try {
            val cacheEntity = LyricsCache(
                songId = songId,
                title = title,
                artist = artist,
                lyrics = lyrics,
                isSynced = isSynced,
                source = source,
                timestamp = System.currentTimeMillis(),
                album = album
            )
            musicDao.insertLyrics(cacheEntity)
            Log.d("LyricsRepo", "Successfully cached lyrics and album for songId: $songId source: $source, Album: $album")
        } catch (e: Exception) {
            Log.e("LyricsRepo", "Error writing to database cache", e)
        }
    }
}
