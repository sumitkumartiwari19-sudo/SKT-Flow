package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Adsterra320x50Banner(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val htmlContent = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=320, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                * {
                    box-sizing: border-box;
                }
                html, body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    background: transparent;
                    overflow: hidden;
                    display: flex;
                    justify-content: center;
                    align-items: center;
                    text-align: center;
                }
                iframe {
                    border: none !important;
                    margin: 0 auto !important;
                    display: block !important;
                    max-width: 100% !important;
                }
            </style>
        </head>
        <body>
            <script type="text/javascript">
                atOptions = {
                    'key' : '4b8bd7de81fd659167f217eddd6933df',
                    'format' : 'iframe',
                    'height' : 50,
                    'width' : 320,
                    'params' : {}
                };
            </script>
            <script type="text/javascript" src="https://www.highperformanceformat.com/4b8bd7de81fd659167f217eddd6933df/invoke.js"></script>
        </body>
        </html>
        """.trimIndent()
    }

    var webViewRef: WebView? = remember { null }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(4000)
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.run {
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeAllViews()
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF111827),
            shadowElevation = 2.dp,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(320.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F1420)),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(0)

                            setLayerType(WebView.LAYER_TYPE_HARDWARE, null)

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                loadsImagesAutomatically = true
                                javaScriptCanOpenWindowsAutomatically = true
                                setSupportMultipleWindows(true)
                                allowFileAccess = true
                                allowContentAccess = true
                                mediaPlaybackRequiresUserGesture = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                loadWithOverviewMode = true
                                useWideViewPort = true
                            }

                            try {
                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)
                            } catch (e: Exception) {
                                Log.e("AdDebug320x50", "CookieManager init exception: ${e.message}")
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    Log.d(
                                        "AdDebug320x50",
                                        "JS Console [${consoleMessage?.messageLevel()}]: ${consoleMessage?.message()} (${consoleMessage?.sourceId()}:${consoleMessage?.lineNumber()})"
                                    )
                                    return true
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    Log.d("AdDebug320x50", "Page started loading: $url")
                                    isLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    Log.d("AdDebug320x50", "Page finished loading: $url")
                                    isLoading = false
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val reqUrl = request?.url?.toString() ?: ""
                                    if (reqUrl.contains("4b8bd7de81fd659167f217eddd6933df") || reqUrl.contains("highperformanceformat")) {
                                        Log.d("AdDebug320x50", "Adsterra 320x50 script/resource requested: $reqUrl")
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString() ?: return false
                                    Log.d("AdDebug320x50", "shouldOverrideUrlLoading: $url")

                                    if (request.isForMainFrame == true &&
                                        !url.startsWith("https://www.highperformanceformat.com") &&
                                        !url.startsWith("about:") &&
                                        !url.startsWith("data:")) {
                                        return try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            ctx.startActivity(intent)
                                            true
                                        } catch (e: Exception) {
                                            Log.e("AdDebug320x50", "Error opening ad click in browser: ${e.message}")
                                            false
                                        }
                                    }
                                    return false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    Log.e(
                                        "AdDebug320x50",
                                        "WebView Resource Error: ${error?.description} (code ${error?.errorCode}), URL: ${request?.url}"
                                    )
                                    isLoading = false
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    Log.e(
                                        "AdDebug320x50",
                                        "HTTP Error: ${errorResponse?.statusCode} ${errorResponse?.reasonPhrase}, URL: ${request?.url}"
                                    )
                                    isLoading = false
                                }
                            }

                            loadDataWithBaseURL(
                                "https://www.highperformanceformat.com/",
                                htmlContent,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    update = {
                        // Empty update block to prevent unnecessary re-instantiation during recomposition
                    }
                )

                AnimatedVisibility(
                    visible = isLoading,
                    exit = fadeOut(animationSpec = tween(300))
                ) {
                    AdShimmerPlaceholder(
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 10.dp
                    )
                }
            }
        }
    }
}
