package com.emtiaz.tools

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.ProfileStore
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.util.concurrent.Executor

class ProxyActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvNotice: TextView

    @SuppressLint("RequiresFeature")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0A0E17")
        window.navigationBarColor = Color.parseColor("#0A0E17")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0E17"))
            setPadding(dp(18), dp(20), dp(18), dp(24))
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(20))
        }
        val btnBack = Button(this).apply {
            text = "Back"
            setTextColor(Color.WHITE)
            background = makeRoundedBg(Color.parseColor("#1E293B"), Color.parseColor("#1E293B"), dp(10).toFloat())
            setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = "Proxy Connect"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#10B981"))
            setPadding(dp(14), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        tvStatus = TextView(this).apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
        topBar.addView(btnBack)
        topBar.addView(title)
        topBar.addView(tvStatus)
        root.addView(topBar)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = makeRoundedBg(
                Color.parseColor("#111827"), Color.parseColor("#0F172A"),
                dp(16).toFloat(), Color.parseColor("#1E293B"), dp(1)
            )
            setPadding(dp(16), dp(18), dp(16), dp(18))
        }

        val etHost = EditText(this).apply {
            hint = "Proxy Host (e.g. 192.168.1.10)"
            setText(StorageManager.getProxyHost(this@ProxyActivity))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
        }
        val etPort = EditText(this).apply {
            hint = "Proxy Port (e.g. 8080)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(StorageManager.getProxyPort(this@ProxyActivity))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
        }
        card.addView(etHost)
        card.addView(etPort)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(16), 0, 0)
        }

        val btnConnect = Button(this).apply {
            text = "Connect"
            setTextColor(Color.WHITE)
            background = makeRoundedBg(Color.parseColor("#10B981"), Color.parseColor("#059669"), dp(10).toFloat())
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) }
            setOnClickListener {
                val h = etHost.text.toString().trim()
                val p = etPort.text.toString().trim()
                if (h.isEmpty() || p.isEmpty()) {
                    Toast.makeText(this@ProxyActivity, "Enter Host and Port", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                    tvNotice.text = "Your phone WebView does not support Proxy Override."
                    tvNotice.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                try {
                    val cfg = ProxyConfig.Builder().addProxyRule("$h:$p").build()
                    ProxyController.getInstance().setProxyOverride(
                        cfg,
                        Executor { cmd -> runOnUiThread(cmd) },
                        Runnable {
                            StorageManager.saveProxy(this@ProxyActivity, h, p, true)
                            updateStatusUi()
                            tvNotice.text = "Proxy Connected: $h:$p"
                            tvNotice.setTextColor(Color.parseColor("#34D399"))
                            tvNotice.visibility = View.VISIBLE
                        }
                    )
                } catch (e: Exception) {
                    tvNotice.text = "Proxy failed: ${e.message}"
                    tvNotice.setTextColor(Color.parseColor("#F87171"))
                    tvNotice.visibility = View.VISIBLE
                }
            }
        }

        val btnDisconnect = Button(this).apply {
            text = "Disconnect"
            setTextColor(Color.WHITE)
            background = makeRoundedBg(Color.parseColor("#EF4444"), Color.parseColor("#B91C1C"), dp(10).toFloat())
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
            setOnClickListener {
                StorageManager.saveProxy(
                    this@ProxyActivity,
                    etHost.text.toString(),
                    etPort.text.toString(),
                    false
                )
                if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                    ProxyController.getInstance().clearProxyOverride(
                        Executor { cmd -> runOnUiThread(cmd) },
                        Runnable {
                            updateStatusUi()
                            tvNotice.text = "Proxy Disconnected"
                            tvNotice.setTextColor(Color.parseColor("#94A3B8"))
                            tvNotice.visibility = View.VISIBLE
                        }
                    )
                } else {
                    updateStatusUi()
                }
            }
        }

        btnRow.addView(btnConnect)
        btnRow.addView(btnDisconnect)
        card.addView(btnRow)

        tvNotice = TextView(this).apply {
            textSize = 13f
            setPadding(0, dp(14), 0, 0)
            visibility = if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) View.GONE else View.VISIBLE
            text = if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) "" else "Notice: Your phone WebView does not support Proxy Override."
            setTextColor(Color.parseColor("#FBBF24"))
        }
        card.addView(tvNotice)

        root.addView(card)
        setContentView(root)
        updateStatusUi()
    }

    private fun updateStatusUi() {
        val on = StorageManager.isProxyOn(this)
        tvStatus.text = if (on) "ON" else "OFF"
        tvStatus.background = makeRoundedBg(
            if (on) Color.parseColor("#10B981") else Color.parseColor("#475569"),
            if (on) Color.parseColor("#059669") else Color.parseColor("#334155"),
            dp(10).toFloat()
        )
    }
}

class WorkspaceActivity : AppCompatActivity() {

    private var moduleKey = "meta_ai"
    private var threadCount = 1
    private var startUrl = "https://www.meta.ai"

    private val tabCards = mutableListOf<LinearLayout>()
    private val webViews = mutableListOf<WebView>()
    private lateinit var gridContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private var maximizedIndex: Int? = null

    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        pendingFileCallback?.onReceiveValue(uris)
        pendingFileCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0A0E17")
        window.navigationBarColor = Color.parseColor("#0A0E17")

        moduleKey = intent.getStringExtra("module") ?: "meta_ai"
        threadCount = intent.getIntExtra("threads", 1).coerceIn(1, 10)
        startUrl = intent.getStringExtra("url") ?: "https://www.meta.ai"

        applySavedProxyIfEnabled()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0E17"))
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val tvModName = TextView(this).apply {
            text = if (moduleKey == "instagram") "Instagram ($threadCount Tabs)" else "Meta AI ($threadCount Tabs)"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnStop = Button(this).apply {
            text = "STOP"
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = makeRoundedBg(Color.parseColor("#EF4444"), Color.parseColor("#B91C1C"), dp(8).toFloat())
            setOnClickListener { stopAndClose() }
        }
        topBar.addView(tvModName)
        topBar.addView(btnStop)
        root.addView(topBar)

        // Honest Multi-Profile Support Notice
        val multiProfileSupported = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
        if (!multiProfileSupported) {
            root.addView(TextView(this).apply {
                text = "Notice: Your phone WebView does not support separate tab sessions; tabs may share cookies."
                textSize = 12f
                setTextColor(Color.parseColor("#FDE047"))
                setBackgroundColor(Color.parseColor("#422006"))
                setPadding(dp(12), dp(6), dp(12), dp(6))
            })
        }

        scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            isFillViewport = true
        }

        gridContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(6), dp(6), dp(12))
        }

        buildGridTabs(multiProfileSupported)
        scrollView.addView(gridContainer)
        root.addView(scrollView)
        setContentView(root)
    }

    @SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
    private fun buildGridTabs(multiProfileSupported: Boolean) {
        val cols = if (threadCount == 1) 1 else 2
        val normalHeight = if (threadCount == 1) dp(560) else dp(370)
        var currentRow: LinearLayout? = null

        for (i in 0 until threadCount) {
            if (i % cols == 0) {
                currentRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                }
                gridContainer.addView(currentRow)
            }

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = makeRoundedBg(
                    Color.parseColor("#111827"), Color.parseColor("#111827"),
                    dp(10).toFloat(), Color.parseColor("#334155"), dp(1)
                )
                layoutParams = LinearLayout.LayoutParams(0, normalHeight, 1f).apply {
                    if (cols == 2 && i % 2 == 0) marginEnd = dp(6)
                }
            }

            // Create WebView & assign separate profile BEFORE any navigation
            val webView = WebView(this)
            if (multiProfileSupported) {
                val pName = "emtiaz_${moduleKey}_tab_${i + 1}"
                ProfileStore.getInstance().getOrCreateProfile(pName)
                WebViewCompat.setProfile(webView, pName)
            }

            webView.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                useWideViewPort = true
                loadWithOverviewMode = true
            }

            // Toolbar: Tab #, Back, Forward, Reload, Maximize/Restore
            val navBar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#1E293B"))
                setPadding(dp(6), dp(4), dp(6), dp(4))
            }
            val tvTabNum = TextView(this).apply {
                text = "#${i + 1}"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#38BDF8"))
                setPadding(dp(4), 0, dp(6), 0)
            }
            val btnB = navBtn("<") { if (webView.canGoBack()) webView.goBack() }
            val btnF = navBtn(">") { if (webView.canGoForward()) webView.goForward() }
            val btnR = navBtn("R") { webView.reload() }
            val btnMax = navBtn("Max") { toggleMaximize(i) }

            navBar.addView(tvTabNum)
            navBar.addView(btnB)
            navBar.addView(btnF)
            navBar.addView(btnR)
            navBar.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            })
            navBar.addView(btnMax)
            card.addView(navBar)

            // Address / Search Bar
            val addrBar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#0F172A"))
                setPadding(dp(6), dp(3), dp(6), dp(3))
            }
            val etUrl = EditText(this).apply {
                setText(startUrl)
                textSize = 12f
                setSingleLine(true)
                imeOptions = EditorInfo.IME_ACTION_GO
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#64748B"))
                hint = "URL or search..."
                background = null
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btnGo = TextView(this).apply {
                text = "Go"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#38BDF8"))
                setPadding(dp(8), dp(4), dp(4), dp(4))
                setOnClickListener { loadInputUrl(webView, etUrl.text.toString()) }
            }
            etUrl.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    loadInputUrl(webView, etUrl.text.toString())
                    true
                } else false
            }
            addrBar.addView(etUrl)
            addrBar.addView(btnGo)
            card.addView(addrBar)

            // Loading Progress Bar
            val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3))
            }
            card.addView(progressBar)

            // WebView Clients
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (url != null) {
                        etUrl.setText(url)
                        injectMatchingScripts(view, url)
                    }
                }
            }

            webView.webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressBar.progress = newProgress
                    progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = filePathCallback
                    return try {
                        val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                        }
                        fileChooserLauncher.launch(intent)
                        true
                    } catch (e: Exception) {
                        pendingFileCallback = null
                        false
                    }
                }
            }

            webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                try {
                    val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                    val req = DownloadManager.Request(Uri.parse(url)).apply {
                        setMimeType(mimeType)
                        addRequestHeader("User-Agent", userAgent)
                        setTitle(fileName)
                        setDescription("Downloading file...")
                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        try {
                            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        } catch (_: SecurityException) {
                            setDestinationInExternalFilesDir(this@WorkspaceActivity, Environment.DIRECTORY_DOWNLOADS, fileName)
                        }
                    }
                    val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    dm.enqueue(req)
                    Toast.makeText(this, "Downloading: $fileName", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Download failed", Toast.LENGTH_SHORT).show()
                }
            }

            webView.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            card.addView(webView)
            webView.loadUrl(startUrl)

            tabCards.add(card)
            webViews.add(webView)
            currentRow?.addView(card)
        }
    }

    private fun toggleMaximize(index: Int) {
        if (maximizedIndex == index) {
            maximizedIndex = null
            val normalHeight = if (threadCount == 1) dp(560) else dp(370)
            for (r in 0 until gridContainer.childCount) {
                gridContainer.getChildAt(r).visibility = View.VISIBLE
            }
            tabCards.forEach { card ->
                card.visibility = View.VISIBLE
                card.layoutParams = (card.layoutParams as LinearLayout.LayoutParams).apply {
                    height = normalHeight
                }
            }
        } else {
            maximizedIndex = index
            val maxH = (scrollView.height - dp(16)).coerceAtLeast(dp(560))
            tabCards.forEachIndexed { idx, card ->
                val parentRow = card.parent as ViewGroup
                if (idx == index) {
                    parentRow.visibility = View.VISIBLE
                    card.visibility = View.VISIBLE
                    card.layoutParams = (card.layoutParams as LinearLayout.LayoutParams).apply {
                        height = maxH
                    }
                } else {
                    card.visibility = View.GONE
                    val hasTarget = (0 until parentRow.childCount).any {
                        parentRow.getChildAt(it) == tabCards[index]
                    }
                    parentRow.visibility = if (hasTarget) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun loadInputUrl(webView: WebView, raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        val target = when {
            q.startsWith("http://") || q.startsWith("https://") -> q
            q.contains(".") && !q.contains(" ") -> "https://$q"
            else -> "https://www.google.com/search?q=${Uri.encode(q)}"
        }
        webView.loadUrl(target)
    }

    private fun injectMatchingScripts(webView: WebView?, url: String) {
        val scripts = StorageManager.getScripts(this, moduleKey)
        scripts.forEach { s ->
            val target = s.targetSite.trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .trimEnd('/')
            if (s.enabled && target.isNotEmpty() && url.contains(target, ignoreCase = true)) {
                webView?.evaluateJavascript(s.code, null)
            }
        }
    }

    @SuppressLint("RequiresFeature")
    private fun applySavedProxyIfEnabled() {
        if (!StorageManager.isProxyOn(this)) return
        val h = StorageManager.getProxyHost(this)
        val p = StorageManager.getProxyPort(this)
        if (h.isNotEmpty() && p.isNotEmpty() && WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            try {
                val cfg = ProxyConfig.Builder().addProxyRule("$h:$p").build()
                ProxyController.getInstance().setProxyOverride(
                    cfg,
                    Executor { cmd -> runOnUiThread(cmd) },
                    Runnable {}
                )
            } catch (_: Exception) {}
        }
    }

    private fun navBtn(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 12f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        background = makeRoundedBg(Color.parseColor("#334155"), Color.parseColor("#334155"), dp(6).toFloat())
        setPadding(dp(8), dp(4), dp(8), dp(4))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(4) }
        setOnClickListener { onClick() }
    }

    private fun stopAndClose() {
        StorageManager.setModuleRunning(this, moduleKey, false)
        webViews.forEach { it.destroy() }
        finish()
    }

    override fun onDestroy() {
        webViews.forEach {
            try { it.destroy() } catch (_: Exception) {}
        }
        super.onDestroy()
    }
}
