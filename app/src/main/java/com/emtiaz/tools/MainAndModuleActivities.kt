package com.emtiaz.tools

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var tvProxyStatus: TextView
    private lateinit var tvUnlockStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0A0E17")
        window.navigationBarColor = Color.parseColor("#0A0E17")

        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0A0E17"))
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(28), dp(18), dp(24))
        }

        val logoView = EngineLogoView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(130), dp(130))
        }
        container.addView(logoView)

        val titleView = ShimmerTitleView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42)
            ).apply { topMargin = dp(6); bottomMargin = dp(24) }
        }
        container.addView(titleView)

        val settingsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = makeRoundedBg(
                Color.parseColor("#111827"),
                Color.parseColor("#0F172A"),
                dp(20).toFloat(),
                Color.parseColor("#1E293B"),
                dp(1)
            )
            setPadding(dp(16), dp(20), dp(16), dp(22))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        settingsBox.addView(TextView(this).apply {
            text = "Browser Settings"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E2E8F0"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(18))
        })

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }

        val cardInstagram = buildDashBox(
            title = "Instagram",
            subtitle = "Multi-Tab Tool",
            c1 = Color.parseColor("#EC4899"),
            c2 = Color.parseColor("#9D174D")
        )
        cardInstagram.setOnClickListener {
            if (!checkUnlockedOrWarn()) return@setOnClickListener
            startActivity(Intent(this, ModuleActivity::class.java).putExtra("module", "instagram"))
        }

        val cardMetaAi = buildDashBox(
            title = "Meta AI",
            subtitle = "Multi-Tab Tool",
            c1 = Color.parseColor("#06B6D4"),
            c2 = Color.parseColor("#1E40AF")
        )
        cardMetaAi.setOnClickListener {
            if (!checkUnlockedOrWarn()) return@setOnClickListener
            startActivity(Intent(this, ModuleActivity::class.java).putExtra("module", "meta_ai"))
        }

        row1.addView(cardInstagram, boxParams(rightMargin = dp(7)))
        row1.addView(cardMetaAi, boxParams(leftMargin = dp(7)))
        settingsBox.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val (cardProxy, proxyBadge) = buildDashBoxWithStatus(
            title = "Proxy Connect",
            statusText = "OFF",
            c1 = Color.parseColor("#10B981"),
            c2 = Color.parseColor("#0F766E")
        )
        tvProxyStatus = proxyBadge
        cardProxy.setOnClickListener {
            if (!checkUnlockedOrWarn()) return@setOnClickListener
            startActivity(Intent(this, ProxyActivity::class.java))
        }

        val (cardUnlock, unlockBadge) = buildDashBoxWithStatus(
            title = "Unlock",
            statusText = "Locked",
            c1 = Color.parseColor("#EF4444"),
            c2 = Color.parseColor("#991B1B")
        )
        tvUnlockStatus = unlockBadge
        cardUnlock.setOnClickListener {
            if (StorageManager.isUnlocked(this)) {
                Toast.makeText(this, "Unlocked", Toast.LENGTH_SHORT).show()
            } else {
                showUnlockDialog()
            }
        }

        row2.addView(cardProxy, boxParams(rightMargin = dp(7)))
        row2.addView(cardUnlock, boxParams(leftMargin = dp(7)))
        settingsBox.addView(row2)

        container.addView(settingsBox)
        root.addView(container)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refreshDashboardStatus()
    }

    private fun refreshDashboardStatus() {
        tvProxyStatus.text = if (StorageManager.isProxyOn(this)) "ON" else "OFF"
        tvUnlockStatus.text = if (StorageManager.isUnlocked(this)) "Unlocked" else "Locked"
    }

    private fun checkUnlockedOrWarn(): Boolean {
        if (!StorageManager.isUnlocked(this)) {
            Toast.makeText(this, "Unlock first", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun showUnlockDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        val input = EditText(this).apply {
            hint = "Enter unlock code"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#94A3B8"))
        }
        val errText = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#F87171"))
            textSize = 13f
            visibility = View.GONE
            setPadding(0, dp(6), 0, 0)
        }
        layout.addView(input)
        layout.addView(errText)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Unlock EMTIAZ TOOLS")
            .setView(layout)
            .setPositiveButton("Unlock", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val entered = input.text.toString().trim()
                if (entered == "emtiaz12") {
                    StorageManager.setUnlocked(this, true)
                    refreshDashboardStatus()
                    Toast.makeText(this, "Unlocked", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                } else {
                    errText.text = "Invalid code. Locked."
                    errText.visibility = View.VISIBLE
                }
            }
        }
        dialog.show()
    }

    private fun boxParams(leftMargin: Int = 0, rightMargin: Int = 0): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, dp(138), 1f).apply {
            this.leftMargin = leftMargin
            this.rightMargin = rightMargin
        }
    }

    private fun buildDashBox(title: String, subtitle: String, c1: Int, c2: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = makeRoundedBg(c1, c2, dp(16).toFloat())
            setPadding(dp(12), dp(16), dp(12), dp(16))
            addView(TextView(context).apply {
                text = title
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = subtitle
                textSize = 12f
                setTextColor(Color.parseColor("#E2E8F0"))
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            })
        }
    }

    private fun buildDashBoxWithStatus(title: String, statusText: String, c1: Int, c2: Int): Pair<LinearLayout, TextView> {
        lateinit var badge: TextView
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = makeRoundedBg(c1, c2, dp(16).toFloat())
            setPadding(dp(12), dp(16), dp(12), dp(16))
            addView(TextView(context).apply {
                text = title
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })
            badge = TextView(context).apply {
                text = statusText
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = makeRoundedBg(Color.parseColor("#44000000"), Color.parseColor("#44000000"), dp(10).toFloat())
                setPadding(dp(12), dp(4), dp(12), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }
            addView(badge)
        }
        return box to badge
    }
}

class ModuleActivity : AppCompatActivity() {

    private var moduleKey = "meta_ai"
    private var isInstagram = false
    private var accentStart = 0
    private var accentEnd = 0
    private var selectedThreads = 2
    private var desktopMode = false

    private val threadButtons = mutableListOf<TextView>()
    private lateinit var btnPhoneMode: TextView
    private lateinit var btnDesktopMode: TextView
    private lateinit var scriptsContainer: LinearLayout
    private lateinit var accountsContainer: LinearLayout
    private lateinit var btnOnOff: Button

    private val pickXpiLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@registerForActivityResult
        Toast.makeText(this, "Installing .xpi...", Toast.LENGTH_SHORT).show()
        GeckoRuntimeHolder.installXpiUri(
            this,
            uri,
            onDone = { addon ->
                if (addon != null) {
                    val list = StorageManager.getAddons(this, moduleKey)
                    list.removeAll { it.id == addon.id }
                    list.add(addon)
                    StorageManager.saveAddons(this, moduleKey, list)
                    renderScripts()
                    Toast.makeText(this, "Installed: ${addon.name}", Toast.LENGTH_SHORT).show()
                }
            },
            onErr = { err -> Toast.makeText(this, "Failed: $err", Toast.LENGTH_LONG).show() }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0A0E17")
        window.navigationBarColor = Color.parseColor("#0A0E17")

        moduleKey = intent.getStringExtra("module") ?: "meta_ai"
        isInstagram = moduleKey == "instagram"
        accentStart = if (isInstagram) Color.parseColor("#EC4899") else Color.parseColor("#06B6D4")
        accentEnd = if (isInstagram) Color.parseColor("#9D174D") else Color.parseColor("#1D4ED8")
        selectedThreads = StorageManager.getThreads(this, moduleKey)
        desktopMode = StorageManager.isDesktopMode(this, moduleKey)

        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0A0E17"))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(28))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(16))
        }
        val btnBack = Button(this).apply {
            text = "Back"
            setTextColor(Color.WHITE)
            background = makeRoundedBg(Color.parseColor("#1E293B"), Color.parseColor("#1E293B"), dp(10).toFloat())
            setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = if (isInstagram) "Instagram" else "Meta AI"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(accentStart)
            setPadding(dp(14), 0, 0, 0)
        }
        topBar.addView(btnBack)
        topBar.addView(title)
        content.addView(topBar)

        // 1. Threads (1 - 10)
        val threadsCard = sectionCard()
        threadsCard.addView(sectionTitle("1. Threads (Separate Sessions)"))
        threadsCard.addView(TextView(this).apply {
            text = "Select 1 to 10 tabs. Powered by GeckoView with isolated session cookies."
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 0, 0, dp(10))
        })

        for (rowIdx in 0..1) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            for (colIdx in 1..5) {
                val num = rowIdx * 5 + colIdx
                val pill = TextView(this).apply {
                    text = num.toString()
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                        marginEnd = if (colIdx < 5) dp(6) else 0
                    }
                    setOnClickListener {
                        selectedThreads = num
                        StorageManager.setThreads(this@ModuleActivity, moduleKey, num)
                        updateThreadSelection()
                    }
                }
                threadButtons.add(pill)
                row.addView(pill)
            }
            threadsCard.addView(row)
        }
        updateThreadSelection()
        content.addView(threadsCard)

        // 2. Browser Mode (Phone / Desktop)
        val modeCard = sectionCard()
        modeCard.addView(sectionTitle("2. Browser Mode"))
        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, 0)
        }
        btnPhoneMode = TextView(this).apply {
            text = "Phone Mode"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(8) }
            setOnClickListener {
                desktopMode = false
                StorageManager.setDesktopMode(this@ModuleActivity, moduleKey, false)
                updateModeSelection()
            }
        }
        btnDesktopMode = TextView(this).apply {
            text = "Desktop Mode"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
            setOnClickListener {
                desktopMode = true
                StorageManager.setDesktopMode(this@ModuleActivity, moduleKey, true)
                updateModeSelection()
            }
        }
        modeRow.addView(btnPhoneMode)
        modeRow.addView(btnDesktopMode)
        modeCard.addView(modeRow)
        updateModeSelection()
        content.addView(modeCard)

        // 3. Extensions / Scripts & .xpi
        val scriptsCard = sectionCard()
        scriptsCard.addView(sectionTitle("3. Extensions / Scripts"))
        val extActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(8))
        }
        val btnAddScript = smallActionBtn("+ Add Script", accentStart) { showScriptDialog(null) }
        val btnAddXpi = smallActionBtn("+ Add .xpi", Color.parseColor("#7C3AED")) { showInstallXpiDialog() }
        extActions.addView(btnAddScript, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(8) })
        extActions.addView(btnAddXpi, LinearLayout.LayoutParams(0, dp(40), 1f))
        scriptsCard.addView(extActions)

        scriptsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scriptsCard.addView(scriptsContainer)
        content.addView(scriptsCard)

        // 4. Browser Control (ON/OFF)
        val powerCard = sectionCard()
        powerCard.addView(sectionTitle("4. Browser Control"))
        btnOnOff = Button(this).apply {
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
            ).apply { topMargin = dp(8) }
            setOnClickListener {
                val currentlyOn = StorageManager.isModuleRunning(this@ModuleActivity, moduleKey)
                if (!currentlyOn) {
                    StorageManager.setModuleRunning(this@ModuleActivity, moduleKey, true)
                    updateOnOffButton()
                    val targetUrl = if (isInstagram) "https://www.instagram.com" else "https://www.meta.ai"
                    startActivity(
                        Intent(this@ModuleActivity, WorkspaceActivity::class.java)
                            .putExtra("module", moduleKey)
                            .putExtra("threads", selectedThreads)
                            .putExtra("desktop", desktopMode)
                            .putExtra("url", targetUrl)
                    )
                } else {
                    StorageManager.setModuleRunning(this@ModuleActivity, moduleKey, false)
                    updateOnOffButton()
                    Toast.makeText(this@ModuleActivity, "Tabs stopped (OFF)", Toast.LENGTH_SHORT).show()
                }
            }
        }
        powerCard.addView(btnOnOff)
        content.addView(powerCard)

        // 5. Your Accounts Table
        val accCard = sectionCard()
        accCard.addView(sectionTitle("5. Your Accounts"))
        val accActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(10))
        }
        val btnAddAcc = smallActionBtn("+ Add", accentStart) { showAddAccountDialog() }
        val btnCopyAcc = smallActionBtn("Copy", Color.parseColor("#2563EB")) { copyAccountsToClipboard() }
        val btnClearAcc = smallActionBtn("Clear", Color.parseColor("#DC2626")) { confirmClearAccounts() }

        accActions.addView(btnAddAcc, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(6) })
        accActions.addView(btnCopyAcc, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(6) })
        accActions.addView(btnClearAcc, LinearLayout.LayoutParams(0, dp(40), 1f))
        accCard.addView(accActions)

        accountsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        accCard.addView(accountsContainer)
        content.addView(accCard)

        root.addView(content)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        updateOnOffButton()
        renderScripts()
        renderAccounts()
    }

    private fun updateThreadSelection() {
        threadButtons.forEachIndexed { idx, tv ->
            val num = idx + 1
            tv.background = if (num == selectedThreads) {
                makeRoundedBg(accentStart, accentEnd, dp(8).toFloat())
            } else {
                makeRoundedBg(Color.parseColor("#1E293B"), Color.parseColor("#1E293B"), dp(8).toFloat())
            }
        }
    }

    private fun updateModeSelection() {
        btnPhoneMode.background = if (!desktopMode) {
            makeRoundedBg(accentStart, accentEnd, dp(10).toFloat())
        } else {
            makeRoundedBg(Color.parseColor("#1E293B"), Color.parseColor("#1E293B"), dp(10).toFloat())
        }
        btnDesktopMode.background = if (desktopMode) {
            makeRoundedBg(accentStart, accentEnd, dp(10).toFloat())
        } else {
            makeRoundedBg(Color.parseColor("#1E293B"), Color.parseColor("#1E293B"), dp(10).toFloat())
        }
    }

    private fun updateOnOffButton() {
        val on = StorageManager.isModuleRunning(this, moduleKey)
        btnOnOff.text = if (on) "STATUS: ON (Tap to Turn OFF)" else "STATUS: OFF (Tap to Turn ON)"
        btnOnOff.background = if (on) {
            makeRoundedBg(Color.parseColor("#10B981"), Color.parseColor("#047857"), dp(12).toFloat())
        } else {
            makeRoundedBg(accentStart, accentEnd, dp(12).toFloat())
        }
    }

    private fun showInstallXpiDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(4))
        }
        val etUrl = EditText(this).apply {
            hint = "Paste .xpi URL (or pick file below)"
        }
        layout.addView(etUrl)

        AlertDialog.Builder(this)
            .setTitle("Install Firefox .xpi Extension")
            .setView(layout)
            .setPositiveButton("Install URL") { _, _ ->
                val url = etUrl.text.toString().trim()
                if (url.isEmpty()) {
                    Toast.makeText(this, "Enter URL or pick file", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                Toast.makeText(this, "Installing .xpi...", Toast.LENGTH_SHORT).show()
                GeckoRuntimeHolder.installXpiUrl(
                    this,
                    url,
                    onDone = { addon ->
                        if (addon != null) {
                            val list = StorageManager.getAddons(this, moduleKey)
                            list.removeAll { it.id == addon.id }
                            list.add(addon)
                            StorageManager.saveAddons(this, moduleKey, list)
                            renderScripts()
                            Toast.makeText(this, "Installed: ${addon.name}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onErr = { err -> Toast.makeText(this, "Failed: $err", Toast.LENGTH_LONG).show() }
                )
            }
            .setNeutralButton("Pick .xpi File") { _, _ ->
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                pickXpiLauncher.launch(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun renderScripts() {
        scriptsContainer.removeAllViews()
        val list = StorageManager.getScripts(this, moduleKey)
        val addons = StorageManager.getAddons(this, moduleKey)

        if (list.isEmpty() && addons.isEmpty()) {
            scriptsContainer.addView(TextView(this).apply {
                text = "No scripts or .xpi add-ons added yet."
                textSize = 13f
                setTextColor(Color.parseColor("#64748B"))
            })
            return
        }

        list.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = makeRoundedBg(Color.parseColor("#0F172A"), Color.parseColor("#0F172A"), dp(10).toFloat())
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            info.addView(TextView(this).apply {
                text = item.name
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            info.addView(TextView(this).apply {
                text = "Script | Site: ${item.targetSite}"
                textSize = 12f
                setTextColor(Color.parseColor("#94A3B8"))
            })
            val toggle = Switch(this).apply {
                isChecked = item.enabled
                setOnCheckedChangeListener { _, isChecked ->
                    item.enabled = isChecked
                    StorageManager.saveScripts(this@ModuleActivity, moduleKey, list)
                }
            }
            val btnEdit = TextView(this).apply {
                text = "Edit"
                setTextColor(Color.parseColor("#38BDF8"))
                setPadding(dp(10), dp(6), dp(8), dp(6))
                setOnClickListener { showScriptDialog(item) }
            }
            val btnDel = TextView(this).apply {
                text = "Del"
                setTextColor(Color.parseColor("#F87171"))
                setPadding(dp(6), dp(6), dp(4), dp(6))
                setOnClickListener {
                    list.removeAll { it.id == item.id }
                    StorageManager.saveScripts(this@ModuleActivity, moduleKey, list)
                    renderScripts()
                }
            }
            row.addView(info)
            row.addView(toggle)
            row.addView(btnEdit)
            row.addView(btnDel)
            scriptsContainer.addView(row)
        }

        addons.forEach { addon ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = makeRoundedBg(Color.parseColor("#1E1B4B"), Color.parseColor("#0F172A"), dp(10).toFloat())
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            info.addView(TextView(this).apply {
                text = addon.name
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            info.addView(TextView(this).apply {
                text = ".xpi Extension Installed"
                textSize = 12f
                setTextColor(Color.parseColor("#C4B5FD"))
            })
            val btnDel = TextView(this).apply {
                text = "Del"
                setTextColor(Color.parseColor("#F87171"))
                setPadding(dp(8), dp(6), dp(4), dp(6))
                setOnClickListener {
                    GeckoRuntimeHolder.uninstallAddon(this@ModuleActivity, addon.id) {
                        addons.removeAll { it.id == addon.id }
                        StorageManager.saveAddons(this@ModuleActivity, moduleKey, addons)
                        renderScripts()
                    }
                }
            }
            row.addView(info)
            row.addView(btnDel)
            scriptsContainer.addView(row)
        }
    }

    private fun showScriptDialog(existing: ScriptItem?) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(4))
        }
        val etName = EditText(this).apply {
            hint = "Script Name"
            setText(existing?.name ?: "")
        }
        val etSite = EditText(this).apply {
            hint = "Target Website (e.g. meta.ai or instagram.com)"
            setText(existing?.targetSite ?: if (isInstagram) "instagram.com" else "meta.ai")
        }
        val etCode = EditText(this).apply {
            hint = "JavaScript Code"
            minLines = 4
            gravity = Gravity.TOP
            setText(existing?.code ?: "")
        }
        layout.addView(etName)
        layout.addView(etSite)
        layout.addView(etCode)

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Add Script" else "Edit Script")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val n = etName.text.toString().trim()
                val s = etSite.text.toString().trim()
                val c = etCode.text.toString()
                if (n.isEmpty() || s.isEmpty() || c.isBlank()) {
                    Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val list = StorageManager.getScripts(this, moduleKey)
                if (existing == null) {
                    list.add(ScriptItem(UUID.randomUUID().toString(), n, s, c, true))
                } else {
                    list.find { it.id == existing.id }?.apply {
                        name = n; targetSite = s; code = c
                    }
                }
                StorageManager.saveScripts(this, moduleKey, list)
                renderScripts()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun renderAccounts() {
        accountsContainer.removeAllViews()
        val list = StorageManager.getAccounts(this, moduleKey)
        if (list.isEmpty()) {
            accountsContainer.addView(TextView(this).apply {
                text = "No accounts added yet."
                textSize = 13f
                setTextColor(Color.parseColor("#64748B"))
            })
            return
        }
        list.forEachIndexed { idx, acc ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = makeRoundedBg(Color.parseColor("#0F172A"), Color.parseColor("#0F172A"), dp(10).toFloat())
                setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val tvSerial = TextView(this).apply {
                text = "${idx + 1}."
                setTextColor(accentStart)
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 0, dp(10), 0)
            }
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            info.addView(TextView(this).apply {
                text = acc.name
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            if (acc.note.isNotBlank()) {
                info.addView(TextView(this).apply {
                    text = acc.note
                    textSize = 12f
                    setTextColor(Color.parseColor("#94A3B8"))
                })
            }
            val statusPill = TextView(this).apply {
                text = if (acc.active) "Active" else "Paused"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = makeRoundedBg(
                    if (acc.active) Color.parseColor("#10B981") else Color.parseColor("#64748B"),
                    if (acc.active) Color.parseColor("#059669") else Color.parseColor("#475569"),
                    dp(8).toFloat()
                )
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    acc.active = !acc.active
                    StorageManager.saveAccounts(this@ModuleActivity, moduleKey, list)
                    renderAccounts()
                }
            }
            val btnDel = TextView(this).apply {
                text = "X"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F87171"))
                setPadding(dp(12), dp(4), dp(4), dp(4))
                setOnClickListener {
                    list.removeAll { it.id == acc.id }
                    StorageManager.saveAccounts(this@ModuleActivity, moduleKey, list)
                    renderAccounts()
                }
            }
            row.addView(tvSerial)
            row.addView(info)
            row.addView(statusPill)
            row.addView(btnDel)
            accountsContainer.addView(row)
        }
    }

    private fun showAddAccountDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(4))
        }
        val etName = EditText(this).apply { hint = "Account Name" }
        val etNote = EditText(this).apply { hint = "Note (optional)" }
        layout.addView(etName)
        layout.addView(etNote)

        AlertDialog.Builder(this)
            .setTitle("Add Account")
            .setView(layout)
            .setPositiveButton("Add") { _, _ ->
                val n = etName.text.toString().trim()
                val nt = etNote.text.toString().trim()
                if (n.isEmpty()) {
                    Toast.makeText(this, "Enter account name", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val list = StorageManager.getAccounts(this, moduleKey)
                list.add(AccountItem(UUID.randomUUID().toString(), n, nt, true))
                StorageManager.saveAccounts(this, moduleKey, list)
                renderAccounts()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun copyAccountsToClipboard() {
        val list = StorageManager.getAccounts(this, moduleKey)
        if (list.isEmpty()) {
            Toast.makeText(this, "List is empty", Toast.LENGTH_SHORT).show()
            return
        }
        val sb = StringBuilder()
        list.forEachIndexed { idx, a ->
            val st = if (a.active) "Active" else "Paused"
            sb.append("${idx + 1}. ${a.name} | ${a.note} | $st\n")
        }
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Your Accounts", sb.toString().trim()))
        Toast.makeText(this, "Copied all accounts", Toast.LENGTH_SHORT).show()
    }

    private fun confirmClearAccounts() {
        val list = StorageManager.getAccounts(this, moduleKey)
        if (list.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Clear All?")
            .setMessage("Are you sure you want to delete all account entries?")
            .setPositiveButton("Clear") { _, _ ->
                StorageManager.saveAccounts(this, moduleKey, emptyList())
                renderAccounts()
                Toast.makeText(this, "Cleared", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun sectionCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = makeRoundedBg(
            Color.parseColor("#111827"), Color.parseColor("#0F172A"),
            dp(14).toFloat(), Color.parseColor("#1E293B"), dp(1)
        )
        setPadding(dp(14), dp(14), dp(14), dp(14))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) }
    }

    private fun sectionTitle(txt: String): TextView = TextView(this).apply {
        text = txt
        textSize = 16f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        setPadding(0, 0, 0, dp(4))
    }

    private fun smallActionBtn(txt: String, bg: Int, onClick: () -> Unit): Button = Button(this).apply {
        text = txt
        textSize = 13f
        setTextColor(Color.WHITE)
        background = makeRoundedBg(bg, bg, dp(8).toFloat())
        setOnClickListener { onClick() }
    }
}
