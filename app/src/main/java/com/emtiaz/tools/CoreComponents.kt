package com.emtiaz.tools

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.animation.LinearInterpolator
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class ScriptItem(
    val id: String,
    var name: String,
    var targetSite: String,
    var code: String,
    var enabled: Boolean
)

data class AccountItem(
    val id: String,
    var name: String,
    var note: String,
    var active: Boolean
)

object StorageManager {
    private const val PREF_NAME = "emtiaz_tools_prefs"
    private const val KEY_UNLOCKED = "is_unlocked"
    private const val KEY_PROXY_HOST = "proxy_host"
    private const val KEY_PROXY_PORT = "proxy_port"
    private const val KEY_PROXY_ON = "proxy_on"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isUnlocked(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_UNLOCKED, false)
    fun setUnlocked(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_UNLOCKED, v).apply()

    fun getProxyHost(ctx: Context): String = prefs(ctx).getString(KEY_PROXY_HOST, "") ?: ""
    fun getProxyPort(ctx: Context): String = prefs(ctx).getString(KEY_PROXY_PORT, "") ?: ""
    fun isProxyOn(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_PROXY_ON, false)

    fun saveProxy(ctx: Context, host: String, port: String, on: Boolean) {
        prefs(ctx).edit()
            .putString(KEY_PROXY_HOST, host.trim())
            .putString(KEY_PROXY_PORT, port.trim())
            .putBoolean(KEY_PROXY_ON, on)
            .apply()
    }

    fun getThreads(ctx: Context, module: String): Int =
        prefs(ctx).getInt("threads_$module", 2).coerceIn(1, 10)

    fun setThreads(ctx: Context, module: String, count: Int) {
        prefs(ctx).edit().putInt("threads_$module", count.coerceIn(1, 10)).apply()
    }

    fun isModuleRunning(ctx: Context, module: String): Boolean =
        prefs(ctx).getBoolean("running_$module", false)

    fun setModuleRunning(ctx: Context, module: String, running: Boolean) {
        prefs(ctx).edit().putBoolean("running_$module", running).apply()
    }

    fun getScripts(ctx: Context, module: String): MutableList<ScriptItem> {
        val raw = prefs(ctx).getString("scripts_$module", "[]") ?: "[]"
        val list = mutableListOf<ScriptItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ScriptItem(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        targetSite = o.optString("targetSite"),
                        code = o.optString("code"),
                        enabled = o.optBoolean("enabled", true)
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    fun saveScripts(ctx: Context, module: String, list: List<ScriptItem>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("targetSite", s.targetSite)
                put("code", s.code)
                put("enabled", s.enabled)
            })
        }
        prefs(ctx).edit().putString("scripts_$module", arr.toString()).apply()
    }

    fun getAccounts(ctx: Context, module: String): MutableList<AccountItem> {
        val raw = prefs(ctx).getString("accounts_$module", "[]") ?: "[]"
        val list = mutableListOf<AccountItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    AccountItem(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        note = o.optString("note"),
                        active = o.optBoolean("active", true)
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    fun saveAccounts(ctx: Context, module: String, list: List<AccountItem>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("note", a.note)
                put("active", a.active)
            })
        }
        prefs(ctx).edit().putString("accounts_$module", arr.toString()).apply()
    }
}

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

fun makeRoundedBg(colorStart: Int, colorEnd: Int, radiusPx: Float, strokeColor: Int = 0, strokeWidth: Int = 0): GradientDrawable {
    return GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(colorStart, colorEnd)
    ).apply {
        cornerRadius = radiusPx
        if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
    }
}

class EngineLogoView(context: Context) : View(context) {
    private var gearAngle = 0f
    private data class Spark(var angle: Float, var dist: Float, var speed: Float, var size: Float, var alpha: Int)
    private val sparks = List(18) {
        Spark(
            angle = Random.nextFloat() * 360f,
            dist = Random.nextFloat(),
            speed = 0.015f + Random.nextFloat() * 0.025f,
            size = 2.5f + Random.nextFloat() * 4f,
            alpha = 180 + Random.nextInt(75)
        )
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gearPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1120") }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaintE = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
        color = Color.parseColor("#FFD700")
    }
    private val textPaintT = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        color = Color.parseColor("#38BDF8")
    }

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 4500L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            gearAngle = it.animatedValue as Float
            sparks.forEach { sp ->
                sp.dist += sp.speed
                if (sp.dist > 1f) {
                    sp.dist = 0f
                    sp.angle = Random.nextFloat() * 360f
                }
            }
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animator.isStarted) animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxR = minOf(cx, cy) * 0.92f
        val gearOuterR = maxR * 0.78f
        val gearInnerR = gearOuterR * 0.78f
        val coreR = gearInnerR * 0.78f

        // Fire spark glow halo
        glowPaint.shader = RadialGradient(
            cx, cy, maxR,
            intArrayOf(Color.parseColor("#55FF5500"), Color.parseColor("#22FF9900"), Color.TRANSPARENT),
            floatArrayOf(0.55f, 0.8f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, maxR, glowPaint)

        // Shooting engine sparks around gear
        sparks.forEach { sp ->
            val rad = Math.toRadians(sp.angle.toDouble())
            val r = gearInnerR + (maxR - gearInnerR) * sp.dist
            val sx = cx + (cos(rad) * r).toFloat()
            val sy = cy + (sin(rad) * r).toFloat()
            val fade = ((1f - sp.dist) * sp.alpha).toInt().coerceIn(0, 255)
            sparkPaint.color = if (sp.dist < 0.5f) Color.argb(fade, 255, 190, 40) else Color.argb(fade, 255, 85, 0)
            canvas.drawCircle(sx, sy, sp.size * (1f - sp.dist * 0.5f), sparkPaint)
        }

        // Rotating metallic gear wheel
        canvas.save()
        canvas.rotate(gearAngle, cx, cy)
        gearPaint.shader = LinearGradient(
            cx - gearOuterR, cy - gearOuterR, cx + gearOuterR, cy + gearOuterR,
            intArrayOf(Color.parseColor("#E2E8F0"), Color.parseColor("#64748B"), Color.parseColor("#CBD5E1")),
            null, Shader.TileMode.CLAMP
        )
        val teethCount = 12
        val toothW = gearOuterR * 0.22f
        for (i in 0 until teethCount) {
            canvas.save()
            canvas.rotate(i * (360f / teethCount), cx, cy)
            canvas.drawRoundRect(
                cx - toothW / 2f, cy - gearOuterR,
                cx + toothW / 2f, cy - gearInnerR + 6f,
                4f, 4f, gearPaint
            )
            canvas.restore()
        }
        canvas.drawCircle(cx, cy, gearInnerR, gearPaint)
        canvas.restore()

        // Inner fiery metallic rim & core
        rimPaint.color = Color.parseColor("#FF6B00")
        canvas.drawCircle(cx, cy, coreR + 3f, rimPaint)
        canvas.drawCircle(cx, cy, coreR, corePaint)

        // Static crisp ET letters in center
        val textSize = coreR * 0.92f
        textPaintE.textSize = textSize
        textPaintT.textSize = textSize
        val yOffset = cy - (textPaintE.descent() + textPaintE.ascent()) / 2f
        canvas.drawText("E", cx - 2f, yOffset, textPaintE)
        canvas.drawText("T", cx + 2f, yOffset, textPaintT)
    }
}

class ShimmerTitleView(context: Context) : View(context) {
    private var shimmerX = -0.5f
    private val part1 = "EMTIAZ "
    private val part2 = "TOOLS"

    private val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.08f
    }
    private val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.08f
    }
    private val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.08f
    }

    private val anim = ValueAnimator.ofFloat(-0.4f, 1.4f).apply {
        duration = 2400L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            shimmerX = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!anim.isStarted) anim.start()
    }

    override fun onDetachedFromWindow() {
        anim.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, context.dp(42))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val ts = context.dp(24).toFloat()
        p1.textSize = ts
        p2.textSize = ts
        shimmerPaint.textSize = ts

        val w1 = p1.measureText(part1)
        val w2 = p2.measureText(part2)
        val totalW = w1 + w2
        val startX = (width - totalW) / 2f
        val y = height / 2f - (p1.descent() + p1.ascent()) / 2f

        p1.shader = LinearGradient(
            startX, 0f, startX + w1, 0f,
            Color.WHITE, Color.parseColor("#FFD700"),
            Shader.TileMode.CLAMP
        )
        p2.shader = LinearGradient(
            startX + w1, 0f, startX + totalW, 0f,
            Color.parseColor("#38BDF8"), Color.parseColor("#A855F7"),
            Shader.TileMode.CLAMP
        )

        canvas.drawText(part1, startX, y, p1)
        canvas.drawText(part2, startX + w1, y, p2)

        val sweepCenter = startX + totalW * shimmerX
        val sweepW = totalW * 0.25f
        shimmerPaint.shader = LinearGradient(
            sweepCenter - sweepW, 0f, sweepCenter + sweepW, 0f,
            intArrayOf(Color.TRANSPARENT, Color.parseColor("#88FFFFFF"), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawText(part1 + part2, startX, y, shimmerPaint)
    }
}
