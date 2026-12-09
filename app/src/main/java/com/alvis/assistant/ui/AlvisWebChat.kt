package com.alvis.assistant.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.alvis.assistant.chat.ui.ChatViewModel
import com.alvis.assistant.chat.ui.ChatUi
import com.alvis.assistant.chat.ui.ExchangeStatus
import com.alvis.assistant.settings.Prerequisites
import org.json.JSONArray
import org.json.JSONObject

/**
 * ALVIS's original HTML interface hosted inside Android and connected to the
 * same process-wide ChatViewModel used by the native assistant UI.
 *
 * The bridge exposes only chat actions; it does not expose Android Context,
 * files, intents, arbitrary URLs, or shell access to JavaScript.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun AlvisWebChat(
    vm: ChatViewModel,
    check: Prerequisites.Check,
    onOpenNativeChat: () -> Unit,
    onToggleIsland: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val latestCheck = rememberUpdatedState(check)
    val latestOpenNativeChat = rememberUpdatedState(onOpenNativeChat)
    val latestToggleIsland = rememberUpdatedState(onToggleIsland)
    val ui by vm.ui.collectAsState()
    var pageLoaded by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val bridge = remember(vm) {
        AlvisJavascriptBridge(
            viewModel = vm,
            prerequisites = { latestCheck.value },
            openNativeChat = { latestOpenNativeChat.value.invoke() },
            onToggleIsland = { latestToggleIsland.value.invoke() },
        )
    }
    val assetLoader = remember(context) {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { viewContext ->
            WebView(viewContext).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.setSupportMultipleWindows(false)
                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ) = assetLoader.shouldInterceptRequest(request.url)

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean = request.url.host != "appassets.androidplatform.net"

                    override fun onPageFinished(view: WebView, url: String) {
                        pageLoaded = url.startsWith("https://appassets.androidplatform.net/assets/alvis/")
                    }
                }
                addJavascriptInterface(bridge, "AlvisBridge")
                webView = this
                loadUrl("https://appassets.androidplatform.net/assets/alvis/index.html")
            }
        },
        update = { view -> webView = view },
    )

    LaunchedEffect(ui, pageLoaded, webView) {
        val view = webView ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect
        val payload = chatUiJson(ui).toString()
        view.evaluateJavascript(
            "window.AlvisUI && window.AlvisUI.render(JSON.parse(" + JSONObject.quote(payload) + "));",
            null,
        )
    }

    DisposableEffect(webView) {
        onDispose {
            webView?.apply {
                stopLoading()
                removeJavascriptInterface("AlvisBridge")
                destroy()
            }
            webView = null
            pageLoaded = false
        }
    }
}

internal class AlvisJavascriptBridge(
    private val viewModel: ChatViewModel,
    private val prerequisites: () -> Prerequisites.Check,
    private val openNativeChat: () -> Unit,
    private val onToggleIsland: () -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun sendMessage(text: String?) {
        val message = text?.trim()?.takeIf { it.isNotEmpty() }?.take(20_000) ?: return
        main.post { viewModel.send(message, prerequisites()) }
    }

    @JavascriptInterface
    fun newConversation() {
        main.post { viewModel.newConversation() }
    }

    @JavascriptInterface
    fun stop() {
        main.post { viewModel.stopAll() }
    }

    @JavascriptInterface
    fun openNativeChat() {
        main.post { openNativeChat() }
    }

    @JavascriptInterface
    fun toggleIsland() {
        main.post { onToggleIsland.invoke() }
    }
}

private fun chatUiJson(ui: ChatUi): JSONObject {
    val exchanges = JSONArray()
    ui.exchanges.forEach { exchange ->
        val status = when (exchange.status) {
            is ExchangeStatus.Done -> "done"
            is ExchangeStatus.Failed -> "failed"
            is ExchangeStatus.Cancelled -> "cancelled"
            is ExchangeStatus.NeedsInput -> "needs_input"
            is ExchangeStatus.NeedsConfirmation -> "needs_confirmation"
            is ExchangeStatus.NeedsTakeover -> "needs_you"
            is ExchangeStatus.Paused -> "paused"
            is ExchangeStatus.Queued -> "queued"
            else -> "working"
        }
        val response = when (val result = exchange.status) {
            is ExchangeStatus.Done -> result.answer
            is ExchangeStatus.Failed -> result.reason
            is ExchangeStatus.Cancelled -> result.summary ?: "Stopped."
            else -> exchange.deskReply?.takeIf { it.isNotBlank() }
                ?: exchange.draft?.takeIf { it.isNotBlank() }
                ?: exchange.line.takeIf { it.isNotBlank() }
                ?: if (exchange.waitingForModel) "Thinking…" else ""
        }
        exchanges.put(
            JSONObject()
                .put("goal", exchange.goal)
                .put("response", response)
                .put("status", status),
        )
    }
    return JSONObject()
        .put("conversationId", ui.conversationId ?: JSONObject.NULL)
        .put("busy", ui.composer == com.alvis.assistant.chat.ui.ComposerMode.Busy)
        .put("exchanges", exchanges)
}
