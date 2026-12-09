package com.uzauto.browser

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout

class AutoWebPresentation(
    outerContext: Context,display: Display,
    private val initialUrl: String = "https://www.youtube.com"
) : Presentation(outerContext, display) {

    private lateinit var webView: WebView
    private lateinit var bookmarksRow: LinearLayout
    private lateinit var topBar: LinearLayout
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var isZoomed = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val rootLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#161616"))
            setPadding(12, 8, 12, 8)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val btnBack = createControlButton("◀️ Orqaga", "#2B2B2B") {
            if (webView.canGoBack()) webView.goBack()
        }
        val btnForward = createControlButton("Oldinga ▶️", "#2B2B2B") {
            if (webView.canGoForward()) webView.goForward()
        }
        val btnReload = createControlButton("↻", "#2B2B2B") {
            webView.reload()
        }
        val btnPlayPause = createControlButton("⏯️ Pley/Pauza", "#1E4620") {
            webView.evaluateJavascript(
                "(function(){var v=document.querySelector('video');if(v){if(v.paused)v.play();else v.pause();}})();",
                null
            )
        }
        val btnVolDown = createControlButton("🔉 -", "#2B2B2B") {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
        }
        val btnVolUp = createControlButton("🔊 +", "#2B2B2B") {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
        }
        val btnZoom = createControlButton("🔍 Masshtab", "#2B2B2B") {
            isZoomed = !isZoomed
            webView.setInitialScale(if (isZoomed) 130 else 100)
        }
        val btnSaveBookmark = createControlButton("★ Saqlash", "#5C4300") {
            val currentUrl = webView.url ?: return@createControlButton
            val currentTitle = webView.title ?: ""
            BookmarkManager.addBookmark(context, currentTitle, currentUrl)
            reloadBookmarkButtons()
        }

        topBar.addView(btnBack)
        topBar.addView(btnForward)
        topBar.addView(btnReload)
        topBar.addView(btnPlayPause)
        topBar.addView(btnVolDown)
        topBar.addView(btnVolUp)
        topBar.addView(btnZoom)
        topBar.addView(btnSaveBookmark)

        val bookmarksScroll = HorizontalScrollView(context).apply {
            setBackgroundColor(Color.parseColor("#101010"))
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        bookmarksRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12, 6, 12, 6)
        }
        bookmarksScroll.addView(bookmarksRow)
        reloadBookmarkButtons()

        val contentContainer = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        webView = WebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.userAgentString =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    if (url != null && !url.startsWith("http")) {
                        return true
                    }
                    return false
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (customView != null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    customView = view
                    customViewCallback = callback
                    topBar.visibility = View.GONE
                    bookmarksScroll.visibility = View.GONE
                    webView.visibility = View.GONE
                    contentContainer.addView(
                        customView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }

                override fun onHideCustomView() {
                    customView?.let {
                        contentContainer.removeView(it)
                    }
                    customView = null
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                    webView.visibility = View.VISIBLE
                    topBar.visibility = View.VISIBLE
                    bookmarksScroll.visibility = View.VISIBLE
                }
            }

            loadUrl(initialUrl)
        }

        contentContainer.addView(webView)
        rootLayout.addView(topBar)
        rootLayout.addView(bookmarksScroll)
        rootLayout.addView(contentContainer)
        setContentView(rootLayout)
    }

    fun reloadBookmarkButtons() {
        bookmarksRow.removeAllViews()
        val list = BookmarkManager.getBookmarks(context)
        for (item in list) {
            val chip = createControlButton(item.title, "#222831") {
                webView.loadUrl(item.url)
            }
            bookmarksRow.addView(chip)
        }
    }

    private fun createControlButton(text: String, bgHex: String, onClick: () -> Unit): Button {
        return Button(context).apply {
            this.text = text
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor(bgHex))
            setPadding(20, 10, 20, 10)
            gravity = Gravity.CENTER
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(6, 0, 6, 0)
            }
            layoutParams = params
            setOnClickListener { onClick() }
        }
    }

    fun loadNewUrl(url: String) {
        val formatted = if (url.startsWith("http://") || url.startsWith("https://")) {
            url
        } else {
            "https://$url"
        }
        webView.loadUrl(formatted)
    }

    override fun dismiss() {
        webView.destroy()
        super.dismiss()
    }
}
