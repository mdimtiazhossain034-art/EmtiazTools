package com.emtiaz.tools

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
import android.webkit.URLUtil
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.mozilla.geckoview.*
import java.io.File
import java.io.FileOutputStream

class ProxyActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvNotice: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0A0E17")
        window.navigationBarColor = Color.parseColor("#0A0E17")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0E17"))
            setPadding(dp(18), dp(20), dp(18), dp(24))
        }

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
            hint = "HTTP Proxy Host (e.g. 192.168.1.10)"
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
                if (h.isEmpty() || p.toIntOrNull() == null) {
                    Toast.makeText(this@ProxyActivity, "Enter valid Host and Port", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                StorageManager.saveProxy(this@ProxyActivity, h, p, true)
                GeckoRuntimeHolder.ensureReady(this@ProxyActivity)
                updateStatusUi()
                tvNotice.text = "HTTP Proxy Active: $h:$p"
                tvNotice.setTextColor(Color.parseColor("#34D399"))
                tvNotice.visibility = View.VISIBLE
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
                updateStatusUi()
                tvNotice.text = "Proxy Disconnected"
                tvNotice.setTextColor(Color.parseColor("#94A3B8"))
                tvNotice.visibility = View.VISIBLE
            }
        }

        btnRow.addView(btnConnect)
        btnRow.addView(btnDisconnect)
        card.addView(btnRow)

        tvNotice = TextView(this).apply {
            textSize = 13f
            setPadding(0, dp(14), 0, 0)
            visibility = View.GONE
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
    private var desktopMode = false
    private var startUrl = "https://www.meta.ai"

    private val tabCards = mutableListOf<LinearLayout>()
    private val geckoViews = mutableListOf<GeckoView>()
    private val geckoSessions = mutableListOf<GeckoSession>()
    private lateinit var gridContainer: LinearLayout
    private lateinit var scrollView: ScrollView
    private var maximizedIndex: Int? = null

    private var pendingFileResult: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>? = null
    private var pendingFilePrompt: GeckoSession.PromptDelegate.FilePrompt? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val res = pendingFileResult
        val prompt = pendingFilePrompt
        pendingFileResult = null
        pendingFilePrompt = null
        if (res == null || prompt == null) return@registerForActivityResult

        val uri = result.data?.data
        if (result.resultCode == RESULT_OK && uri != null) {
            Thread {
                try {
                    val tempFile = File(cacheDir, "upload_${System.currentTimeMillis()}")
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { out -> input.copyTo(out) }
                    }
                    val fileUri = Uri.fromFile(tempFile)
                    runOnUiThread {
                        res.complete(prompt.confirm(this@WorkspaceActivity, fileUri))
                    }
                } catch (_: Exception) {
                    runOnUiThread { res.complete(prompt.dismiss()) }
                }
            }.start()
        } else {
            res.complete(prompt.dismiss())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0A0E17")
        window.navigationBarColor = Color.parseColor("#0A0E17")

        moduleKey = intent.getStringExtra("module") ?: "meta_ai"
        threadCount = intent.getIntExtra("threads", 1).coerceIn(1, 10)
        desktopMode = intent.getBooleanExtra("desktop", false)
        startUrl = intent.getStringExtra("url") ?: "https://www.meta.ai"

        GeckoRuntimeHolder.currentModule = moduleKey
        GeckoRuntimeHolder.currentZoom = when {
            threadCount == 1 && !desktopMode -> 0.90
            threadCount == 1 && desktopMode -> 0.65
            desktopMode -> 0.50
            else -> 0.65
        }
        val runtime = GeckoRuntimeHolder.ensureReady(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0E17"))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val modLabel = if (moduleKey == "instagram") "Instagram" else "Meta AI"
        val modeLabel = if (desktopMode) "Desktop" else "Phone"
        val tvModName = TextView(this).apply {
            text = "$modLabel ($threadCount Tabs | $modeLabel)"
            textSize = 15f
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

        buildGridTabs(runtime)
        scrollView.addView(gridContainer)
        root.addView(scrollView)
        setContentView(root)
    }

    private fun buildGridTabs(runtime: GeckoRuntime) {
        val cols = if (threadCount == 1) 1 else 2
        val normalHeight = if (threadCount == 1) dp(560) else dp(380)
        var currentRow: LinearLayout? = null

        val customUa = if (desktopMode) {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:132.0) Gecko/20100101 Firefox/132.0"
        } else {
            "Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0"
        }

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

            val sessionSettings = GeckoSessionSettings.Builder()
                .contextId("emtiaz_${moduleKey}_tab_${i + 1}")
                .userAgentMode(
                    if (desktopMode) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                    else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
                )
                .userAgentOverride(customUa)
                .usePrivateMode(false)
                .build()

            val session = GeckoSession(sessionSettings)
            val geckoView = GeckoView(this).apply {
                setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
                )
            }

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
            var canBack = false
            var canFwd = false
            val btnB = navBtn("<") { if (canBack) session.goBack() }
            val btnF = navBtn(">") { if (canFwd) session.goForward() }
            val btnR = navBtn("R") { session.reload() }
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
                setOnClickListener { loadInputUrl(session, etUrl.text.toString()) }
            }
            etUrl.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    loadInputUrl(session, etUrl.text.toString())
                    true
                } else false
            }
            addrBar.addView(etUrl)
            addrBar.addView(btnGo)
            card.addView(addrBar)

            val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3))
            }
            card.addView(progressBar)

            session.navigationDelegate = object : GeckoSession.NavigationDelegate {
                override fun onLocationChange(
                    s: GeckoSession,
                    url: String?,
                    perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                    hasUserGesture: Boolean
                ) {
                    if (url != null) etUrl.setText(url)
                }

                override fun onCanGoBack(s: GeckoSession, canGoBack: Boolean) {
                    canBack = canGoBack
                }

                override fun onCanGoForward(s: GeckoSession, canGoForward: Boolean) {
                    canFwd = canGoForward
                }
            }

            session.progressDelegate = object : GeckoSession.ProgressDelegate {
                override fun onProgressChange(s: GeckoSession, progress: Int) {
                    progressBar.progress = progress
                    progressBar.visibility = if (progress in 1..99) View.VISIBLE else View.GONE
                }
            }

            session.contentDelegate = object : GeckoSession.ContentDelegate {
                override fun onExternalResponse(s: GeckoSession, response: WebResponse) {
                    try {
                        val url = response.uri
                        val fileName = URLUtil.guessFileName(url, null, null)
                        val req = DownloadManager.Request(Uri.parse(url)).apply {
                            setTitle(fileName)
                            setDescription("Downloading...")
                            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            try {
                                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                            } catch (_: SecurityException) {
                                setDestinationInExternalFilesDir(this@WorkspaceActivity, Environment.DIRECTORY_DOWNLOADS, fileName)
                            }
                        }
                        val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        dm.enqueue(req)
                        Toast.makeText(this@WorkspaceActivity, "Downloading: $fileName", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                        Toast.makeText(this@WorkspaceActivity, "Download failed", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            session.promptDelegate = object : GeckoSession.PromptDelegate {
                override fun onFilePrompt(
                    s: GeckoSession,
                    prompt: GeckoSession.PromptDelegate.FilePrompt
                ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                    pendingFileResult?.complete(pendingFilePrompt?.dismiss())
                    val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                    pendingFileResult = result
                    pendingFilePrompt = prompt
                    try {
                        val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                        }
                        fileChooserLauncher.launch(pickIntent)
                    } catch (_: Exception) {
                        pendingFileResult = null
                        pendingFilePrompt = null
                        result.complete(prompt.dismiss())
                    }
                    return result
                }
            }

            session.open(runtime)
            geckoView.setSession(session)
            session.loadUri(startUrl)

            card.addView(geckoView)
            tabCards.add(card)
            geckoViews.add(geckoView)
            geckoSessions.add(session)
            currentRow?.addView(card)
        }
    }

    private fun toggleMaximize(index: Int) {
        if (maximizedIndex == index) {
            maximizedIndex = null
            val normalHeight = if (threadCount == 1) dp(560) else dp(380)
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

    private fun loadInputUrl(session: GeckoSession, raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        val target = when {
            q.startsWith("http://") || q.startsWith("https://") -> q
            q.contains(".") && !q.contains(" ") -> "https://$q"
            else -> "https://www.google.com/search?q=${Uri.encode(q)}"
        }
        session.loadUri(target)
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
        cleanupSessions()
        finish()
    }

    private fun cleanupSessions() {
        geckoViews.forEach {
            try { it.releaseSession() } catch (_: Exception) {}
        }
        geckoSessions.forEach {
            try { it.close() } catch (_: Exception) {}
        }
        geckoViews.clear()
        geckoSessions.clear()
    }

    override fun onDestroy() {
        cleanupSessions()
        super.onDestroy()
    }
}
