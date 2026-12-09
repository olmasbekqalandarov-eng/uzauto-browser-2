package com.uzauto.browser

import android.content.Context
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var activePresentation: AutoWebPresentation? = null
    private lateinit var statusText: TextView
    private lateinit var bookmarksContainer: LinearLayout

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshSecondaryDisplays()
        override fun onDisplayRemoved(displayId: Int) = dismissPresentation()
        override fun onDisplayChanged(displayId: Int) = refreshSecondaryDisplays()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val scrollRoot = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#121212"))
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        statusText = TextView(this).apply {
            text = "Holat: Tashqi ekran kutilmoqda..."
            textSize = 16f
            setTextColor(Color.parseColor("#4CAF50"))
            setPadding(0, 0, 0, 24)
        }

        val titleInput = EditText(this).apply {
            hint = "Sayt nomi (masalan: Sevimli TV)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val urlInput = EditText(this).apply {
            hint = "Havola (masalan: https://www.youtube.com)"
            setText("https://www.youtube.com")
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 24)
        }

        val openButton = Button(this).apply {
            text = "Ekranda ochish"
            setOnClickListener {
                val url = urlInput.text.toString().trim()
                if (url.isNotEmpty()) {
                    openUrlOnDisplay(url)
                }
            }
        }

        val saveButton = Button(this).apply {
            text = "Xatcho'pga saqlash"
            setOnClickListener {
                val url = urlInput.text.toString().trim()
                val title = titleInput.text.toString().trim()
                if (url.isNotEmpty()) {
                    BookmarkManager.addBookmark(this@MainActivity, title, url)
                    titleInput.text.clear()
                    renderBookmarksList()
                    activePresentation?.reloadBookmarkButtons()
                }
            }
        }

        buttonRow.addView(openButton)
        buttonRow.addView(saveButton)

        val listHeader = TextView(this).apply {
            text = "Saqlangan xatcho'plar (Bookmarks):"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 12, 0, 12)
        }

        bookmarksContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        layout.addView(statusText)
        layout.addView(titleInput)
        layout.addView(urlInput)
        layout.addView(buttonRow)
        layout.addView(listHeader)
        layout.addView(bookmarksContainer)

        scrollRoot.addView(layout)setContentView(scrollRoot)

        renderBookmarksList()

        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayManager.registerDisplayListener(displayListener, null)
        refreshSecondaryDisplays()
    }

    private fun renderBookmarksList() {
        bookmarksContainer.removeAllViews()
        val list = BookmarkManager.getBookmarks(this)
        for (item in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor("#1E1E1E"))
                setPadding(16, 12, 16, 12)
                val params = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 12)
                }
                layoutParams = params
            }

            val label = TextView(this).apply {
                text = "${item.title}
${item.url}"
                setTextColor(Color.WHITE)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { openUrlOnDisplay(item.url) }
            }

            val deleteBtn = Button(this).apply {
                text = "O'chirish"
                setOnClickListener {
                    BookmarkManager.removeBookmark(this@MainActivity, item.url)
                    renderBookmarksList()
                    activePresentation?.reloadBookmarkButtons()
                }
            }

            row.addView(label)
            row.addView(deleteBtn)
            bookmarksContainer.addView(row)
        }
    }

    private fun openUrlOnDisplay(url: String) {
        if (activePresentation != null) {
            activePresentation?.loadNewUrl(url)
        } else {
            refreshSecondaryDisplays(url)
        }
    }

    private fun refreshSecondaryDisplays(targetUrl: String = "https://www.youtube.com") {
        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val displays = displayManager.displays

        val secondaryDisplay = displays.firstOrNull { display ->
            display.displayId != Display.DEFAULT_DISPLAY
        }

        if (secondaryDisplay != null) {
            statusText.text = "Holat: Tashqi ekran faol (ID: ${secondaryDisplay.displayId})"
            if (activePresentation == null) {
                activePresentation = AutoWebPresentation(this, secondaryDisplay, targetUrl)
                activePresentation?.show()
            } else {
                activePresentation?.loadNewUrl(targetUrl)
            }
        } else {
            statusText.text = "Holat: Qo'shimcha ekran ulanmagan (telefon ekrani faol)"
        }
    }

    private fun dismissPresentation() {
        activePresentation?.dismiss()
        activePresentation = null
    }

    override fun onDestroy() {
        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayManager.unregisterDisplayListener(displayListener)
        dismissPresentation()
        super.onDestroy()
    }
}
