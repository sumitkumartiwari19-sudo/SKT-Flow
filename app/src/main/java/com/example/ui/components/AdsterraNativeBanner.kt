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
fun AdsterraNativeBanner(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val htmlContent = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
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
                    color: #ffffff;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                }
                #container-a1bc82c99871220794f2cf2022a4debe {
                    width: 100%;
                    height: 100%;
                    display: flex;
                    justify-content: center;
                    align-items: center;
                    text-align: center;
                }
                #container-a1bc82c99871220794f2cf2022a4debe > * {
                    max-width: 100%;
                }
            </style>
        </head>
        <body>
            <div id="container-a1bc82c99871220794f2cf2022a4debe"></div>
            <script async="async" data-cfasync="false" src="https://pl30782610.effectivecpmnetwork.com/a1bc82c99871220794f2cf2022a4debe/invoke.js"></script>
            <script>
                window.addEventListener('load', function() {
                    console.log('[AdDebug JS] Window load event fired.');
                    setTimeout(function() {
                        var container = document.getElementById('container-a1bc82c99871220794f2cf2022a4debe');
                        if (container) {
                            var hasContent = container.children.length > 0 || container.innerHTML.trim().length > 0;
                            console.log('[AdDebug JS] Adsterra Container Inspection: hasContent=' + hasContent + ', childCount=' + container.children.length + ', innerHTMLLength=' + container.innerHTML.length);
                            if (!hasContent) {
                                console.warn('[AdDebug JS] Container is empty. Adsterra server returned no creative or no matching ad fill for this session/geo.');
                            }
                        } else {
                            console.error('[AdDebug JS] Container element #container-a1bc82c99871220794f2cf2022a4debe missing from DOM.');
                        }
                    }, 3000);
                });
            </script>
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF111827),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0F1420)), // Container dark background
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
                            setBackgroundColor(0) // Transparent background to blend into app UI

                            // Hardware acceleration for WebView rendering
                            setLayerType(WebView.LAYER_TYPE_HARDWARE, null)

                            // Configure WebSettings - Enable JavaScript & DOM Storage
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

                            // Enable cookies for ad network frequency capping & targeting
                            try {
                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)
                            } catch (e: Exception) {
                                Log.e("AdDebug", "CookieManager initialization exception: ${e.message}")
                            }

                            // Log WebSettings state for debugging
                            Log.d("AdDebug", "--- Adsterra WebSettings Verification ---")
                            Log.d("AdDebug", "JS enabled: ${settings.javaScriptEnabled}")
                            Log.d("AdDebug", "DOM storage: ${settings.domStorageEnabled}")
                            Log.d("AdDebug", "Mixed content: ${settings.mixedContentMode}")
                            Log.d("AdDebug", "UserAgent: ${settings.userAgentString}")

                            // Attach WebChromeClient for JS Console logs
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    Log.d(
                                        "AdDebug",
                                        "JS Console [${consoleMessage?.messageLevel()}]: ${consoleMessage?.message()} (${consoleMessage?.sourceId()}:${consoleMessage?.lineNumber()})"
                                    )
                                    return true
                                }
                            }

                            // Attach WebViewClient for lifecycle, resource & error logging
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    Log.d("AdDebug", "Page started loading: $url")
                                    isLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    Log.d("AdDebug", "Page finished loading: $url")
                                    isLoading = false
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val reqUrl = request?.url?.toString() ?: ""
                                    if (reqUrl.contains("effectivecpmnetwork") || reqUrl.contains("a1bc82c99871220794f2cf2022a4debe")) {
                                        Log.d("AdDebug", "Adsterra script/resource requested: $reqUrl")
                                    } else {
                                        Log.d("AdDebug", "WebView resource request: $reqUrl")
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString() ?: return false
                                    Log.d("AdDebug", "shouldOverrideUrlLoading: $url (isMainFrame=${request.isForMainFrame})")
                                    
                                    // Do NOT intercept internal ad scripts, sub-iframes, or ad network domains
                                    if (request.isForMainFrame == true && 
                                        !url.startsWith("https://pl30782610.effectivecpmnetwork.com") &&
                                        !url.startsWith("about:") && 
                                        !url.startsWith("data:")) {
                                        return try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            ctx.startActivity(intent)
                                            true
                                        } catch (e: Exception) {
                                            Log.e("AdDebug", "Error opening ad click in browser: ${e.message}")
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
                                        "AdDebug",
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
                                        "AdDebug",
                                        "HTTP Error: ${errorResponse?.statusCode} ${errorResponse?.reasonPhrase}, URL: ${request?.url}"
                                    )
                                    isLoading = false
                                }
                            }

                            // Load HTML with base URL matching Adsterra script domain
                            loadDataWithBaseURL(
                                "https://pl30782610.effectivecpmnetwork.com/",
                                htmlContent,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )

                AnimatedVisibility(
                    visible = isLoading,
                    exit = fadeOut(animationSpec = tween(300))
                ) {
                    AdShimmerPlaceholder(
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 16.dp
                    )
                }
            }
        }
    }
}


