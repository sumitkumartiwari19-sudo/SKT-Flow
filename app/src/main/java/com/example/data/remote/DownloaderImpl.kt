package com.example.data.remote

import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException

class DownloaderImpl(private val client: OkHttpClient) : Downloader() {

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val url = request.url()
        val method = request.httpMethod()
        val headers = request.headers()
        val body = request.dataToSend()

        val builder = okhttp3.Request.Builder().url(url)

        headers?.forEach { (key, values) ->
            values.forEach { value ->
                builder.addHeader(key, value)
            }
        }

        // Always set a realistic User-Agent if none exists to prevent 403 Forbidden errors from YouTube
        if (headers?.containsKey("User-Agent") != true) {
            builder.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36")
        }

        if ("POST".equals(method, ignoreCase = true)) {
            val requestBody = body?.toRequestBody() ?: "".toByteArray().toRequestBody()
            builder.post(requestBody)
        } else {
            builder.get()
        }

        val okRequest = builder.build()
        client.newCall(okRequest).execute().use { response ->
            val responseCode = response.code
            val responseMessage = response.message
            val responseBody = response.body?.string() ?: ""

            val responseHeaders = mutableMapOf<String, List<String>>()
            response.headers.names().forEach { name ->
                responseHeaders[name] = response.headers(name)
            }

            return Response(responseCode, responseMessage, responseHeaders, responseBody, url)
        }
    }
}
