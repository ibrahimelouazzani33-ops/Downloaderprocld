package com.ibra.downloader

import android.Manifest
import android.animation.LayoutTransition
import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLConnection
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

val NEON = intArrayOf(0xFF4DA3FF.toInt(), 0xFFFF5C8A.toInt(), 0xFF34D399.toInt(), 0xFFFFB84D.toInt())
val ORANGE = 0xFFFF8A3D.toInt()
val PURPLE = 0xFF8B5CF6.toInt()
val FWC = intArrayOf(NEON[0], ORANGE, PURPLE, NEON[2], NEON[3])
const val CARD = 0x331B2A4A
const val STROKE = 0x664DA3FF
const val GRAY = 0xFF9AA6C0.toInt()
val QV = intArrayOf(144, 240, 360, 480, 720, 1080, 1440, 2160, 4320, -1)
fun al(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)

class QI(val h: Int, val label: String, val sub: String, val on: Boolean)

class KeepAlive : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        val n = Notification.Builder(this, "dl").setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("IBRA Downloader").setContentText("التحميل جارٍ في الخلفية").build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(999, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else startForeground(999, n)
        return START_STICKY
    }
}

// ---------------- الشعار ----------------
class LogoView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = Color.WHITE; strokeWidth = 8f }
    private val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); letterSpacing = 0.1f }
    override fun onDraw(cv: Canvas) {
        cv.scale(width / 130f, width / 130f)
        cv.drawCircle(4f, 6f, 5f, fp)
        cv.drawLine(4f, 16f, 4f, 40f, p)
        cv.drawLine(30f, 3f, 30f, 40f, p)
        cv.drawRoundRect(RectF(30f, 16f, 56f, 40f), 10f, 10f, p)
        val r = Path(); r.moveTo(68f, 40f); r.lineTo(68f, 26f); r.quadTo(68f, 16f, 78f, 16f); r.lineTo(84f, 16f)
        cv.drawPath(r, p)
        cv.drawRoundRect(RectF(96f, 16f, 122f, 40f), 10f, 10f, p)
        cv.drawLine(122f, 16f, 122f, 40f, p)
        val t = "DOWNLOADER PRO"
        tp.textSize = 9f; val m = tp.measureText(t); tp.textSize = 9f * 126f / m
        cv.drawText(t, 0f, 58f, tp)
    }
}

// ---------------- أيقونات متحركة ----------------
class Ico(c: Context, var k: Int, col: Int, sw: Float = 2f) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = col; strokeWidth = sw }
    private var ph = 0f
    var loop = false
        set(v) { field = v; invalidate() }
    fun kind(n: Int) { k = n; invalidate() }
    private fun pl(vararg v: Float): Path {
        val pa = Path(); pa.moveTo(v[0], v[1]); var i = 2
        while (i < v.size) { pa.lineTo(v[i], v[i + 1]); i += 2 }
        return pa
    }
    override fun onDraw(cv: Canvas) {
        cv.scale(width / 24f, height / 24f)
        if (loop) {
            ph += 0.09f
            if (k == 10) cv.rotate(ph * 40f, 12f, 12f) else cv.translate(0f, (Math.sin(ph.toDouble()) * 1.3).toFloat())
            postInvalidateOnAnimation()
        }
        val spk = pl(4f, 9f, 8f, 9f, 12f, 5f, 12f, 19f, 8f, 15f, 4f, 15f).apply { close() }
        when (k) {
            0 -> { cv.drawLine(12f, 4f, 12f, 15f, p); cv.drawPath(pl(7f, 10f, 12f, 15f, 17f, 10f), p); cv.drawLine(5f, 20f, 19f, 20f, p) }
            1 -> { cv.drawRoundRect(RectF(6f, 5f, 18f, 21f), 2f, 2f, p); cv.drawRoundRect(RectF(9f, 3f, 15f, 7f), 1.5f, 1.5f, p) }
            2 -> { cv.drawLine(4f, 7f, 20f, 7f, p); cv.drawRoundRect(RectF(7f, 7f, 17f, 20f), 2f, 2f, p)
                cv.drawLine(10f, 11f, 10f, 16f, p); cv.drawLine(14f, 11f, 14f, 16f, p); cv.drawPath(pl(9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f), p) }
            3 -> { cv.drawLine(9f, 6f, 9f, 18f, p); cv.drawLine(15f, 6f, 15f, 18f, p) }
            4 -> { p.style = Paint.Style.FILL_AND_STROKE; cv.drawPath(pl(8f, 5f, 19f, 12f, 8f, 19f).apply { close() }, p); p.style = Paint.Style.STROKE }
            5 -> { cv.drawLine(6f, 6f, 18f, 18f, p); cv.drawLine(18f, 6f, 6f, 18f, p) }
            6 -> { cv.drawPath(spk, p); cv.drawArc(RectF(8f, 8f, 16f, 16f), -50f, 100f, false, p); cv.drawArc(RectF(5f, 5f, 19f, 19f), -50f, 100f, false, p) }
            7 -> { cv.drawPath(spk, p); cv.drawLine(16f, 9f, 21f, 15f, p); cv.drawLine(21f, 9f, 16f, 15f, p) }
            8 -> cv.drawPath(pl(5f, 12.5f, 10f, 17.5f, 19f, 7f), p)
            9 -> { cv.drawRoundRect(RectF(5f, 11f, 19f, 21f), 2.5f, 2.5f, p); cv.drawArc(RectF(8f, 3f, 16f, 12f), 180f, 180f, false, p)
                cv.drawLine(8f, 7.5f, 8f, 11f, p); cv.drawLine(16f, 7.5f, 16f, 11f, p) }
            10 -> { cv.drawArc(RectF(5f, 5f, 19f, 19f), 40f, 300f, false, p); cv.drawPath(pl(19f, 4f, 19f, 10f, 13f, 10f), p) }
            11 -> { cv.drawCircle(12f, 12f, 8f, p); cv.drawPath(pl(12f, 7f, 12f, 12f, 16f, 14f), p) }
            12 -> { cv.drawOval(RectF(2.5f, 6.5f, 21.5f, 17.5f), p); cv.drawCircle(12f, 12f, 2.6f, p) }
            13 -> { val h = Path(); h.moveTo(12f, 20f); h.cubicTo(3f, 14f, 3f, 7f, 7.5f, 5.5f); h.cubicTo(10f, 4.7f, 11.5f, 6.3f, 12f, 8f)
                h.cubicTo(12.5f, 6.3f, 14f, 4.7f, 16.5f, 5.5f); h.cubicTo(21f, 7f, 21f, 14f, 12f, 20f); cv.drawPath(h, p) }
            14 -> { cv.drawRoundRect(RectF(4f, 6f, 20f, 20f), 2f, 2f, p); cv.drawLine(4f, 11f, 20f, 11f, p)
                cv.drawLine(8f, 3.5f, 8f, 8f, p); cv.drawLine(16f, 3.5f, 16f, 8f, p) }
            15 -> { cv.drawRoundRect(RectF(3f, 5f, 21f, 16f), 2f, 2f, p); cv.drawLine(9f, 20f, 15f, 20f, p); cv.drawLine(12f, 16f, 12f, 20f, p) }
            16 -> { cv.drawCircle(12f, 12f, 8f, p); cv.drawOval(RectF(8f, 4f, 16f, 20f), p); cv.drawLine(4f, 12f, 20f, 12f, p) }
            17 -> { cv.drawCircle(10.5f, 10.5f, 6f, p); cv.drawLine(15f, 15f, 20f, 20f, p) }
            18 -> { cv.drawRoundRect(RectF(3f, 9f, 13f, 15f), 3f, 3f, p); cv.drawRoundRect(RectF(11f, 9f, 21f, 15f), 3f, 3f, p); cv.drawLine(9f, 12f, 15f, 12f, p) }
        }
    }
}

// ---------------- شريط التقدم ----------------
class Bar(c: Context) : View(c) {
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
    private val fp = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cur = 0f; private var tgt = 0f; private var ph = 0f
    var indet = true
        set(v) { field = v; invalidate() }
    fun prog(p: Float) { tgt = p.coerceIn(0f, 1f); indet = false }
    override fun onDraw(cv: Canvas) {
        val h = height.toFloat(); val w = width.toFloat(); val r = h / 2
        cv.drawRoundRect(0f, 0f, w, h, r, r, tp)
        if (indet) {
            ph += 0.012f; if (ph > 1.3f) ph = 0f
            val e = ph * w; val l = max(0f, e - w * 0.3f); val rr = min(w, e)
            if (rr > l) { fp.shader = LinearGradient(l, 0f, rr, 0f, NEON[0], PURPLE, Shader.TileMode.CLAMP); cv.drawRoundRect(l, 0f, rr, h, r, r, fp) }
            postInvalidateOnAnimation(); return
        }
        cur += (tgt - cur) * 0.12f
        if (abs(tgt - cur) > 0.001f) postInvalidateOnAnimation()
        fp.shader = LinearGradient(0f, 0f, w, 0f, NEON[0], PURPLE, Shader.TileMode.CLAMP)
        cv.drawRoundRect(0f, 0f, max(h, cur * w), h, r, r, fp)
    }
}

// ---------------- مؤشر المراحل ----------------
class StepsView(c: Context) : View(c) {
    var step = 0
    private val d = resources.displayMetrics.density
    private val labels = listOf("تحليل", "تحميل", "معالجة", "حفظ")
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 3f * d; strokeCap = Paint.Cap.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * d; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private var t = 0f
    override fun onDraw(cv: Canvas) {
        t += 0.08f
        val w = width.toFloat(); val pad = 36f * d; val gap = (w - 2 * pad) / 3f; val cy = 17f * d; val r = 11f * d
        fun cx(i: Int) = w - pad - i * gap
        for (i in 0..2) { line.color = if (i < step) NEON[0] else 0x33FFFFFF; cv.drawLine(cx(i + 1) + r, cy, cx(i) - r, cy, line) }
        for (i in 0..3) {
            val x = cx(i)
            when {
                i < step -> {
                    fill.color = NEON[0]; cv.drawCircle(x, cy, r, fill); ring.color = Color.WHITE
                    val pa = Path(); pa.moveTo(x - 4.5f * d, cy); pa.lineTo(x - 1.2f * d, cy + 3.5f * d); pa.lineTo(x + 5f * d, cy - 3.5f * d)
                    cv.drawPath(pa, ring)
                }
                i == step -> {
                    val g = r + (4f + 3f * Math.sin(t.toDouble()).toFloat()) * d
                    fill.color = al(NEON[0], 0x44); cv.drawCircle(x, cy, g, fill)
                    fill.color = 0xFF10244A.toInt(); cv.drawCircle(x, cy, r, fill)
                    ring.color = NEON[0]; cv.drawCircle(x, cy, r, ring)
                    txt.color = Color.WHITE; txt.textSize = 12f * d; cv.drawText("${i + 1}", x, cy + 4.2f * d, txt)
                }
                else -> {
                    fill.color = 0x22FFFFFF; cv.drawCircle(x, cy, r, fill)
                    txt.color = GRAY; txt.textSize = 12f * d; cv.drawText("${i + 1}", x, cy + 4.2f * d, txt)
                }
            }
            txt.color = if (i <= step) Color.WHITE else GRAY; txt.textSize = 10f * d
            cv.drawText(labels[i], x, 48f * d, txt)
        }
        postInvalidateOnAnimation()
    }
}

// ---------------- الخلفية: أشعة ضوء ----------------
class RaysView(c: Context) : View(c) {
    private val cols = intArrayOf(NEON[0], ORANGE, PURPLE, 0xFF22D3EE.toInt())
    private val n = 16
    private val ang = FloatArray(n) { Random.nextFloat() * 360f }
    private val spd = FloatArray(n) { (Random.nextFloat() - 0.5f) * 0.05f }
    private val ph = FloatArray(n) { Random.nextFloat() * 6.28f }
    private val wd = FloatArray(n) { 2f + Random.nextFloat() * 9f }
    private val ln = FloatArray(n) { 0.5f + Random.nextFloat() * 0.9f }
    private val cl = IntArray(n) { cols.random() }
    private var sh: Array<Shader?> = arrayOfNulls(n)
    private var blobs: Array<Shader?> = arrayOfNulls(3)
    private var br = 0f
    private val bg = Paint(); private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private var t = 0f
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        bg.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF070B1A.toInt(), 0xFF02030A.toInt(), Shader.TileMode.CLAMP)
        val big = max(w, h).toFloat()
        for (i in 0 until n) { val l = big * ln[i]; sh[i] = LinearGradient(0f, 0f, l, 0f, cl[i], cl[i] and 0x00FFFFFF, Shader.TileMode.CLAMP) }
        br = w * 0.75f
        val bc = intArrayOf(ORANGE, PURPLE, NEON[0])
        for (i in 0..2) blobs[i] = RadialGradient(0f, 0f, br, al(bc[i], 0x55), al(bc[i], 0), Shader.TileMode.CLAMP)
    }
    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        cv.drawPaint(bg); t += 0.01f
        p.style = Paint.Style.FILL
        for (i in 0..2) {
            p.shader = blobs[i]
            cv.save()
            cv.translate(w * (0.15f + 0.35f * i + 0.06f * Math.sin((t + i).toDouble()).toFloat()), h * (0.25f + 0.25f * i + 0.04f * Math.cos((t * 1.3f + i).toDouble()).toFloat()))
            cv.drawCircle(0f, 0f, br, p); cv.restore()
        }
        p.style = Paint.Style.STROKE
        for (i in 0 until n) {
            ang[i] += spd[i]
            p.shader = sh[i]; p.strokeWidth = wd[i]
            p.alpha = (45 + 35 * Math.sin((t * 2f + ph[i]).toDouble())).toInt().coerceIn(0, 255)
            cv.save(); cv.translate(w * 0.5f, h * 0.62f); cv.rotate(ang[i])
            cv.drawLine(0f, 0f, max(w, h) * ln[i], 0f, p); cv.restore()
        }
        postInvalidateOnAnimation()
    }
}

class FireworksView(c: Context) : View(c) {
    class S(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val col: Int)
    private val sp = ArrayList<S>()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0
    override fun onDraw(cv: Canvas) {
        if (t++ % 25 == 0 && t < 200) {
            val cx = Random.nextFloat() * width; val cy = Random.nextFloat() * height * 0.6f; val col = FWC.random()
            repeat(60) { val a = Random.nextFloat() * 6.283f; val s0 = 2f + Random.nextFloat() * 8f
                sp.add(S(cx, cy, Math.cos(a.toDouble()).toFloat() * s0, Math.sin(a.toDouble()).toFloat() * s0, 1f, col)) }
        }
        val it = sp.iterator()
        while (it.hasNext()) {
            val s = it.next(); s.x += s.vx; s.y += s.vy; s.vy += 0.12f; s.life -= 0.012f
            if (s.life <= 0) { it.remove(); continue }
            p.color = s.col; p.alpha = (s.life * 255).toInt(); cv.drawCircle(s.x, s.y, 5f, p)
        }
        if (sp.isNotEmpty() || t < 200) postInvalidateOnAnimation()
    }
}

class Job(val url: String, val n: Int) {
    val pid = "ibra$n"
    var id = System.currentTimeMillis() + n
    @Volatile var state = 0      // 1 running, 2 paused, 3 done, 4 failed
    @Volatile var gen = 0
    var name = ""; var msg = ""; var auth = false
    var q = 1080; var stage = 0
    var thumb: Bitmap? = null
    var direct: String? = null; var ref = ""; var hdrCookie = ""
    lateinit var card: View; lateinit var bar: Bar; lateinit var status: TextView
    lateinit var title: TextView; lateinit var act: LinearLayout
    lateinit var steps: StepsView; lateinit var thumbView: ImageView
}

class MainActivity : Activity() {
    private val pool = Executors.newFixedThreadPool(10)
    private val ui = Handler(Looper.getMainLooper())
    private val jobs = ArrayList<Job>()
    private var counter = 0; private var muted = false
    @Volatile private var ready = false
    private var scanGen = 0
    private val tone by lazy { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }
    private val ua: String by lazy { WebSettings.getDefaultUserAgent(this).replace("; wv", "").replace("Version/4.0 ", "") }
    private lateinit var root: FrameLayout; private lateinit var list: LinearLayout
    private lateinit var input: EditText; private lateinit var engTxt: TextView; private lateinit var engDot: View
    private lateinit var empty: LinearLayout; private lateinit var sIco: Ico
    private lateinit var dash: LinearLayout; private lateinit var scrollV: ScrollView; private lateinit var dlHead: View
    private lateinit var nm: NotificationManager

    // ---------- helpers ----------
    private fun beep(t: Int = ToneGenerator.TONE_PROP_BEEP) { if (!muted) try { tone.startTone(t, 120) } catch (_: Exception) {} }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun shape(c: Int, r: Int, sw: Int = 0, sc: Int = 0) = GradientDrawable().apply {
        setColor(c); cornerRadius = dp(r).toFloat(); if (sw > 0) setStroke(dp(sw), sc) }
    private fun grad(r: Int = 16) = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(0xFF63B3FF.toInt(), 0xFF2563EB.toInt()))
        .apply { cornerRadius = dp(r).toFloat() }
    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun lp(w: Int = -1, h: Int = -2, t: Int = 0, b: Int = 0, s: Int = 0, e: Int = 0, wt: Float = 0f) =
        LinearLayout.LayoutParams(w, h, wt).apply { topMargin = dp(t); bottomMargin = dp(b); marginStart = dp(s); marginEnd = dp(e) }
    private fun safe(s: String) = s.replace(Regex("[^\\p{L}\\p{N} _.-]"), "").trim().take(80).ifEmpty { "video" }
    private fun rounded(r: Int) = object : ViewOutlineProvider() {
        override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, dp(r).toFloat()) } }
    private fun qLabel(h: Int) = when (h) { 2160 -> "4K"; 4320 -> "8K"; -1 -> "MP3"; else -> "${h}p" }
    private fun fmtDur(s: Long): String { val h = s / 3600; val m = (s % 3600) / 60; val x = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, x) else "%d:%02d".format(m, x) }
    private fun fmtNum(n: Long): String = when { n < 0 -> "—"; n >= 1_000_000_000L -> "%.1fB".format(n / 1e9)
        n >= 1_000_000L -> "%.1fM".format(n / 1e6); n >= 1000L -> "%.1fK".format(n / 1e3); else -> n.toString() }
    private fun fmtSize(b: Long): String = if (b <= 0) "—" else if (b >= 1073741824L) "%.2f GB".format(b / 1073741824.0) else "%.1f MB".format(b / 1048576.0)
    private fun firstUrl(s: String): String? = Regex("https?://\\S+").find(s)?.value

    @SuppressLint("ClickableViewAccessibility")
    private fun press(v: View) {
        v.setOnTouchListener { x, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> x.animate().scaleX(.94f).scaleY(.94f).setDuration(80).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> x.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }
            false
        }
    }

    private fun btn(k: Int, label: String, col: Int, filled: Boolean = false, loop: Boolean = false, onClick: () -> Unit): LinearLayout {
        val fg = if (filled) Color.WHITE else col
        val l = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; isClickable = true
            background = if (filled) grad(24) else shape(al(col, 0x22), 24, 1, al(col, 0x88))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            if (filled && Build.VERSION.SDK_INT >= 28) { elevation = dp(8).toFloat(); outlineSpotShadowColor = NEON[0]; outlineAmbientShadowColor = NEON[0] }
            setOnClickListener { beep(); onClick() }
        }
        val ic = Ico(this, k, fg); ic.loop = loop
        l.addView(ic, LinearLayout.LayoutParams(dp(20), dp(20)))
        if (label.isNotEmpty()) l.addView(tv(label, 14f, fg, true), lp(w = -2, s = 8))
        press(l); return l
    }
    private fun sm(b: LinearLayout) = b.apply { setPadding(dp(10), dp(8), dp(10), dp(8)) }

    private fun setEngine(t: String, c: Int) { engTxt.text = t; engDot.background = shape(c, 10) }

    private fun plat(u: String): Pair<String, Int> {
        val h = (Uri.parse(u).host ?: "").removePrefix("www.").removePrefix("m.")
        val n = when {
            "youtu" in h -> "YouTube"
            "tiktok" in h -> "TikTok"
            "instagram" in h -> "Instagram"
            "facebook" in h || "fb." in h -> "Facebook"
            "twitter" in h || h == "x.com" -> "X"
            else -> h.substringBeforeLast('.').substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifEmpty { "Web" }
        }
        return n to intArrayOf(NEON[0], ORANGE, PURPLE, NEON[2])[abs(n.hashCode()) % 4]
    }
    private fun shortUrl(u: String) = u.removePrefix("https://").removePrefix("http://").removePrefix("www.").take(60)

    // ---------- UI ----------
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW))
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        root = FrameLayout(this); root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.addView(RaysView(this))
        scrollV = ScrollView(this).apply { isFillViewport = true }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(44), dp(16), dp(28)) }

        // header
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val tcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tcol.addView(LogoView(this), lp(w = dp(112), h = dp(112 * 60 / 130)))
        val st = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        engDot = View(this); engTxt = tv("", 12f, GRAY)
        st.addView(engDot, lp(w = dp(8), h = dp(8), e = 6)); st.addView(engTxt)
        tcol.addView(st, lp(t = 8))
        head.addView(tcol, lp(w = 0, wt = 1f))
        sIco = Ico(this, 6, Color.WHITE)
        val sb = FrameLayout(this).apply { background = shape(0x22FFFFFF, 16, 1, 0x44FFFFFF); isClickable = true
            setOnClickListener { muted = !muted; sIco.kind(if (muted) 7 else 6) } }
        sb.addView(sIco, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)); press(sb)
        val kb = FrameLayout(this).apply { background = shape(0x22FFFFFF, 16, 1, 0x44FFFFFF); isClickable = true
            setOnClickListener { beep(); openBrowser(loginUrl("https://www.youtube.com"), saveUrls("https://www.youtube.com")) } }
        kb.addView(Ico(this, 9, NEON[3]), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)); press(kb)
        head.addView(kb, lp(w = dp(46), h = dp(46), s = 8)); head.addView(sb, lp(w = dp(46), h = dp(46), s = 8))
        col.addView(head)
        setEngine("جاري تهيئة المحرك…", NEON[3])

        // ---- شريط الرابط ----
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = shape(CARD, 24, 1, STROKE); setPadding(dp(12), dp(12), dp(12), dp(12)) }
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL
            background = shape(0x22FFFFFF, 18, 1, 0x44FFFFFF); setPadding(dp(12), 0, dp(6), 0) }
        row.addView(Ico(this, 18, GRAY), LinearLayout.LayoutParams(dp(20), dp(20)))
        input = EditText(this).apply {
            hint = "الصق رابط الفيديو هنا"; setHintTextColor(0x66FFFFFF); setTextColor(Color.WHITE)
            textSize = 14f; background = null; isSingleLine = true; maxLines = 1
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(8), dp(14), dp(8), dp(14))
            setOnEditorActionListener { _, _, _ -> openScan(); true }
        }
        row.addView(input, lp(w = 0, wt = 1f))
        val clr = FrameLayout(this).apply { isClickable = true; visibility = View.GONE
            setOnClickListener { scanGen++; input.setText(""); showIdle() } }
        clr.addView(Ico(this, 5, GRAY), FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER))
        row.addView(clr, lp(w = dp(36), h = dp(36)))
        val pst = FrameLayout(this).apply { background = shape(al(NEON[0], 0x33), 14, 1, al(NEON[0], 0x88)); isClickable = true
            setOnClickListener {
                beep()
                val t = getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()
                if (t.isNullOrBlank()) toast("الحافظة فارغة")
                else { input.setText(firstUrl(t) ?: t.trim()); openScan() }
            } }
        pst.addView(Ico(this, 1, NEON[0]), FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER)); press(pst)
        row.addView(pst, lp(w = dp(40), h = dp(40), s = 4))
        card.addView(row)
        val scan = btn(17, "فحص الجودات المتوفرة", Color.WHITE, true, true) { openScan() }
        scan.visibility = View.GONE
        card.addView(scan, lp(t = 10))
        col.addView(card, lp(t = 16))
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val str = s?.toString() ?: ""
                clr.visibility = if (str.isEmpty()) View.GONE else View.VISIBLE
                val has = firstUrl(str) != null
                if (has && scan.visibility != View.VISIBLE) { scan.alpha = 0f; scan.visibility = View.VISIBLE; scan.animate().alpha(1f).setDuration(250).start() }
                else if (!has) scan.visibility = View.GONE
            }
        })

        // ---- لوحة الفيديو (الصفحة الرئيسية) ----
        dash = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(dash, lp(t = 16))
        showIdle()

        // ---- التحميلات ----
        val hr = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        hr.addView(tv("التحميلات", 17f, Color.WHITE, true), lp(w = 0, wt = 1f))
        hr.addView(btn(2, "مسح السجل", NEON[1]) { confirmClear() }.apply { setPadding(dp(12), dp(8), dp(12), dp(8)) }, lp(w = -2))
        dlHead = hr
        col.addView(hr, lp(t = 26, b = 10))

        empty = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, dp(24), 0, dp(24)) }
        empty.addView(Ico(this, 0, al(GRAY, 0x88), 1.6f).apply { loop = true }, LinearLayout.LayoutParams(dp(44), dp(44)))
        empty.addView(tv("لا توجد تحميلات بعد", 13f, GRAY), lp(w = -2, t = 10))
        col.addView(empty, lp())
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            layoutTransition = LayoutTransition().apply { enableTransitionType(LayoutTransition.CHANGING) } }
        col.addView(list, lp())

        scrollV.addView(col); root.addView(scrollV); setContentView(root)
        loadHistory()

        pool.execute {
            try { YoutubeDL.getInstance().init(application); FFmpeg.getInstance().init(application) }
            catch (e: Exception) { ui.post { setEngine("فشل تهيئة المحرك", NEON[1]) }; return@execute }
            ui.post { setEngine("جاري تحديث المحرك…", NEON[3]) }
            val ok = updateEngine()
            ready = true
            ui.post { if (ok) setEngine("المحرك جاهز ومحدّث", NEON[2]) else setEngine("المحرك جاهز", NEON[3]) }
        }
        welcome()
    }

    private fun updateEngine(): Boolean = try {
        val yd = YoutubeDL.getInstance()
        val ms = yd.javaClass.methods.filter { it.name == "updateYoutubeDL" }
        val one = ms.firstOrNull { it.parameterCount == 1 }
        if (one != null) one.invoke(yd, application) else {
            val m = ms.first { it.parameterCount == 2 }
            val ct = m.parameterTypes[1]
            var ch: Any? = null
            for (nme in listOf("NIGHTLY", "STABLE")) {
                ch = ct.enumConstants?.firstOrNull { it.toString().contains(nme, true) }
                    ?: try { Class.forName(ct.name + "\$" + nme).getField("INSTANCE").get(null) } catch (_: Exception) { null }
                if (ch != null) break
            }
            m.invoke(yd, application, ch)
        }
        true
    } catch (e: Exception) { false }

    private fun welcome() {
        val d = Dialog(this)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER_HORIZONTAL
            background = shape(0xFF0B1226.toInt(), 28, 2, NEON[0]); setPadding(dp(22), dp(30), dp(22), dp(22)) }
        box.addView(LogoView(this), lp(w = dp(190), h = dp(190 * 60 / 130)))
        box.addView(tv("إبراهيم الوزاني كيسلم عليك ، تبرع ليا معا راسك", 16f, Color.WHITE).apply { gravity = Gravity.CENTER }, lp(t = 22, b = 22))
        box.addView(btn(8, "مرحبا بسلامك اخي ابراهيم وشكرا", Color.WHITE, true) { d.dismiss(); fireworks() })
        d.setContentView(box); d.setCancelable(false)
        d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.window?.setLayout((resources.displayMetrics.widthPixels * 0.88).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        d.show()
    }

    private fun fireworks() {
        val fw = FireworksView(this); root.addView(fw)
        beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD)
        ui.postDelayed({ beep(ToneGenerator.TONE_CDMA_CONFIRM) }, 700)
        ui.postDelayed({ root.removeView(fw) }, 6500)
    }

    // ---------- cookies / browser ----------
    private val cookieFile get() = File(filesDir, "cookies.txt")
    private fun hostRoot(h: String) = h.split('.').takeLast(2).joinToString(".")
    private fun loginUrl(u: String): String {
        val h = Uri.parse(u).host ?: ""
        return if (h.contains("youtu")) "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fwww.youtube.com%2F" else u
    }
    private fun saveUrls(u: String): List<String> {
        val h = Uri.parse(u).host ?: ""
        val l = mutableListOf(u, "https://$h", "https://" + hostRoot(h))
        if (h.contains("youtu") || h.contains("google"))
            l.addAll(listOf("https://www.youtube.com", "https://youtube.com", "https://accounts.google.com", "https://www.google.com"))
        return l
    }

    private fun saveCookies(urls: List<String>) {
        val cm = CookieManager.getInstance(); cm.flush()
        val sp = getSharedPreferences("c", 0)
        val o = JSONObject(sp.getString("m", "{}") ?: "{}")
        for (u in urls) {
            val ck = cm.getCookie(u) ?: continue
            val host = Uri.parse(u).host ?: continue
            val dom = "." + hostRoot(host)
            val inner = o.optJSONObject(dom) ?: JSONObject()
            ck.split(";").forEach { p -> val i = p.indexOf('='); if (i > 0) inner.put(p.substring(0, i).trim(), p.substring(i + 1).trim()) }
            o.put(dom, inner)
        }
        sp.edit().putString("m", o.toString()).apply()
        val sb = StringBuilder("# Netscape HTTP Cookie File\n")
        val dk = o.keys()
        while (dk.hasNext()) {
            val d = dk.next(); val m = o.getJSONObject(d); val kk = m.keys()
            while (kk.hasNext()) { val k = kk.next(); sb.append("$d\tTRUE\t/\tTRUE\t2147483647\t$k\t${m.getString(k)}\n") }
        }
        cookieFile.writeText(sb.toString())
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun openBrowser(start: String, save: List<String>, then: () -> Unit = {}) {
        val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(0xFF070B1A.toInt()) }
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(36), dp(12), dp(10)) }
        bar.addView(tv("أكمل التحقق أو سجّل الدخول ثم اضغط تم", 13f, Color.WHITE), lp(w = 0, wt = 1f))
        val wv = WebView(this)
        bar.addView(btn(5, "", NEON[1]) { d.dismiss() }, lp(w = -2, e = 8))
        bar.addView(btn(8, "تم", NEON[2], true) { saveCookies(save); toast("تم حفظ الجلسة"); d.dismiss(); then() }, lp(w = -2))
        box.addView(bar); box.addView(wv, lp(h = 0, wt = 1f))
        wv.settings.javaScriptEnabled = true; wv.settings.domStorageEnabled = true; wv.settings.userAgentString = ua
        val cm = CookieManager.getInstance(); cm.setAcceptCookie(true); cm.setAcceptThirdPartyCookies(wv, true)
        wv.webViewClient = WebViewClient(); wv.loadUrl(start)
        d.setContentView(box); d.setOnDismissListener { wv.destroy() }; d.show()
    }

    // ---------- التقاط رابط الفيديو من المتصفح ----------
    @SuppressLint("SetJavaScriptEnabled")
    private fun sniff(j: Job) {
        val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val found = java.util.Collections.synchronizedList(ArrayList<String>())
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(0xFF070B1A.toInt()) }
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(36), dp(12), dp(10)) }
        val info = tv("أكّد العمر إن طُلب، ثم شغّل الفيديو ليتم التقاطه", 13f, Color.WHITE)
        bar.addView(info, lp(w = 0, wt = 1f))
        val wv = WebView(this)
        val go = btn(0, "تحميل", NEON[2], true) {
            val pick = found.lastOrNull { ".m3u8" in it.lowercase() && "master" in it.lowercase() }
                ?: found.lastOrNull { ".m3u8" in it.lowercase() } ?: found.lastOrNull()
            if (pick != null) {
                j.direct = pick; j.ref = wv.url ?: j.url
                j.hdrCookie = CookieManager.getInstance().getCookie(pick) ?: CookieManager.getInstance().getCookie(j.ref) ?: ""
                val t = (wv.title ?: "").trim()
                if (t.isNotEmpty()) j.name = safe(t)
                saveCookies(saveUrls(j.url))
                d.dismiss(); run(j)
            }
        }.apply { visibility = View.GONE }
        bar.addView(btn(5, "", NEON[1]) { d.dismiss() }, lp(w = -2, e = 8))
        bar.addView(go, lp(w = -2))
        box.addView(bar); box.addView(wv, lp(h = 0, wt = 1f))
        wv.settings.javaScriptEnabled = true; wv.settings.domStorageEnabled = true; wv.settings.userAgentString = ua
        wv.settings.mediaPlaybackRequiresUserGesture = true
        val cm = CookieManager.getInstance(); cm.setAcceptCookie(true); cm.setAcceptThirdPartyCookies(wv, true)
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val u = request?.url?.toString() ?: return null
                val l = u.lowercase().substringBefore('?')
                if ((l.endsWith(".m3u8") || l.endsWith(".mp4")) && !found.contains(u)) {
                    found.add(u)
                    ui.post { go.visibility = View.VISIBLE; info.text = "تم التقاط الفيديو ✔ اضغط تحميل" }
                }
                return null
            }
        }
        wv.loadUrl(j.url)
        d.setContentView(box); d.setOnDismissListener { wv.destroy() }; d.show()
    }

    // ---------- لوحة الفيديو (inline) ----------
    private fun showIdle() {
        dash.removeAllViews()
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = shape(CARD, 24, 1, STROKE); setPadding(dp(20), dp(36), dp(20), dp(36)) }
        val ic = FrameLayout(this).apply { background = shape(al(NEON[0], 0x22), 40, 1, al(NEON[0], 0x66)) }
        ic.addView(Ico(this, 17, NEON[0], 2f).apply { loop = true }, FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER))
        l.addView(ic, lp(w = dp(80), h = dp(80)))
        l.addView(tv("الصق رابط فيديو للبدء", 16f, Color.WHITE, true), lp(w = -2, t = 16))
        l.addView(tv("ستظهر هنا الصورة المصغرة والتفاصيل وكل الجودات المتوفرة", 12f, GRAY).apply { gravity = Gravity.CENTER }, lp(t = 6))
        dash.addView(l)
    }

    private fun openScan() {
        if (!ready) { toast("المحرك قيد التحديث، انتظر لحظات"); return }
        val u = firstUrl(input.text.toString())
        if (u == null) { toast("الصق رابطاً صالحاً أولاً"); return }
        try { getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(input.windowToken, 0) } catch (_: Exception) {}
        input.clearFocus()
        scan(u)
    }

    private fun fetchInfo(url: String): JSONObject {
        val r = YoutubeDLRequest(url)
        r.addOption("--dump-single-json"); r.addOption("--no-playlist"); r.addOption("--no-warnings"); r.addOption("--skip-download")
        if (cookieFile.exists() && cookieFile.length() > 40) { r.addOption("--cookies", cookieFile.absolutePath); r.addOption("--user-agent", ua) }
        val res = YoutubeDL.getInstance().execute(r, "inf${System.nanoTime()}") { _, _, _ -> }
        val out = res.out
        return JSONObject(out.substring(out.indexOf('{')))
    }

    private fun getBmp(u: String, ref: String): Bitmap? = try {
        val c = java.net.URL(u).openConnection() as java.net.HttpURLConnection
        c.setRequestProperty("User-Agent", ua); if (ref.isNotEmpty()) c.setRequestProperty("Referer", ref)
        c.connectTimeout = 8000; c.readTimeout = 8000
        c.inputStream.use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) { null }

    private fun friendly(raw: String): Pair<String, Boolean> {
        val low = raw.lowercase()
        return when {
            "not a bot" in low || "sign in" in low || "confirm you" in low -> "المنصة تطلب تحققاً بشرياً أو تسجيل دخول" to true
            "403" in low || "forbidden" in low -> "الموقع حجب الطلب (403). جرّب زر التقاط" to true
            "unsupported url" in low -> "الرابط غير مدعوم. جرّب زر التقاط" to false
            "private" in low || "unavailable" in low || "removed" in low -> "الفيديو خاص أو غير متاح" to false
            "resolve" in low || "timed out" in low || "connection" in low || "network" in low -> "تحقق من اتصال الإنترنت" to false
            else -> ("فشل: " + raw.replace("ERROR:", "").trim().take(80)) to false
        }
    }

    private fun scan(url: String) {
        val g = ++scanGen
        dash.removeAllViews()
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = shape(CARD, 24, 1, STROKE); setPadding(dp(20), dp(40), dp(20), dp(40)) }
        l.addView(Ico(this, 17, NEON[0], 2f).apply { loop = true }, LinearLayout.LayoutParams(dp(52), dp(52)))
        l.addView(tv("جاري فحص الفيديو…", 15f, Color.WHITE, true), lp(w = -2, t = 14))
        l.addView(tv("يتم جلب الجودات والتفاصيل", 12f, GRAY), lp(w = -2, t = 4))
        l.addView(Bar(this), lp(h = dp(6), t = 18, s = 30, e = 30))
        dash.addView(l)
        pool.execute {
            try {
                val info = fetchInfo(url)
                var th = info.optString("thumbnail", "")
                if (!th.startsWith("http")) {
                    val a = info.optJSONArray("thumbnails")
                    th = if (a != null && a.length() > 0) a.getJSONObject(a.length() - 1).optString("url", "") else ""
                }
                val bmp = if (th.startsWith("http")) getBmp(th, url) else null
                ui.post { if (g == scanGen) fillDash(url, info, bmp) }
            } catch (e: Exception) {
                val m = e.message ?: ""
                val raw = m.lines().lastOrNull { it.contains("ERROR") } ?: m.lines().lastOrNull { it.isNotBlank() } ?: "خطأ"
                ui.post { if (g == scanGen) showErr(url, raw) }
            }
        }
    }

    private fun showErr(url: String, raw: String) {
        dash.removeAllViews()
        val (fr, auth) = friendly(raw)
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = shape(CARD, 24, 1, STROKE); setPadding(dp(20), dp(30), dp(20), dp(30)) }
        val ic = FrameLayout(this).apply { background = shape(al(NEON[1], 0x22), 40, 1, al(NEON[1], 0x88)) }
        ic.addView(Ico(this, 5, NEON[1], 2.2f), FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
        l.addView(ic, lp(w = dp(80), h = dp(80)))
        l.addView(tv(fr, 15f, Color.WHITE, true).apply { gravity = Gravity.CENTER }, lp(t = 16))
        l.addView(tv(raw.replace("ERROR:", "").trim().take(140), 11f, GRAY).apply { gravity = Gravity.CENTER }, lp(t = 6))
        val r = LinearLayout(this).apply { gravity = Gravity.CENTER }
        r.addView(sm(btn(10, "إعادة", NEON[0]) { scan(url) }), lp(w = -2, e = 6))
        if (auth) r.addView(sm(btn(9, "تحقق", NEON[3]) { openBrowser(loginUrl(url), saveUrls(url)) { scan(url) } }), lp(w = -2, e = 6))
        r.addView(sm(btn(4, "التقاط", NEON[2]) {
            val j = Job(url, ++counter); j.q = 1080; buildCard(j); updateEmpty()
            j.state = 4; j.msg = "افتح الفيديو في المتصفح ليتم التقاطه"; render(j); sniff(j)
        }), lp(w = -2))
        l.addView(r, lp(t = 20)); dash.addView(l)
    }

    private fun fillDash(url: String, info: JSONObject, bmp: Bitmap?) {
        dash.removeAllViews()
        val body = dash
        val title = info.optString("title", "")
        val upl = info.optString("uploader", "").let { if (it.isEmpty() || it == "null") info.optString("channel", "") else it }.let { if (it == "null") "" else it }
        val dur = info.optDouble("duration", 0.0).toLong()
        val views = if (info.isNull("view_count")) -1L else info.optLong("view_count", -1L)
        val likes = if (info.isNull("like_count")) -1L else info.optLong("like_count", -1L)
        val dt = info.optString("upload_date", "").let { if (it.length == 8) "${it.substring(0, 4)}/${it.substring(4, 6)}/${it.substring(6)}" else "—" }
        val src = info.optString("extractor_key", "").ifEmpty { info.optString("extractor", "") }
        val desc = info.optString("description", "").let { if (it == "null") "" else it }
        val fm = info.optJSONArray("formats") ?: JSONArray()

        // تحليل الصيغ
        var audioBest = 0L; var aCodec = ""; var vCodec = ""; var topFps = 0; var bestH = 0
        val sizes = HashMap<Int, Long>(); val fpsM = HashMap<Int, Int>()
        for (i in 0 until fm.length()) {
            val f = fm.getJSONObject(i)
            val vc = f.optString("vcodec", "none"); val ac = f.optString("acodec", "none")
            if (vc == "none" && ac != "none" && ac != "null") {
                val fs = f.optLong("filesize", 0L).let { if (it > 0) it else f.optLong("filesize_approx", 0L) }
                audioBest = max(audioBest, fs); if (aCodec.isEmpty()) aCodec = ac.substringBefore('.')
            }
        }
        for (i in 0 until fm.length()) {
            val f = fm.getJSONObject(i)
            val h = f.optInt("height", 0)
            val vc = f.optString("vcodec", "none"); val ac = f.optString("acodec", "none")
            if (vc != "none" && h > 0) {
                val fs = f.optLong("filesize", 0L).let { if (it > 0) it else f.optLong("filesize_approx", 0L) }
                val tot = if (fs > 0) fs + (if (ac == "none") audioBest else 0L) else 0L
                sizes[h] = max(sizes[h] ?: 0L, tot)
                val fp = f.optDouble("fps", 0.0).toInt(); fpsM[h] = max(fpsM[h] ?: 0, fp); topFps = max(topFps, fp)
                if (h >= bestH) { bestH = h; vCodec = vc.substringBefore('.') }
            }
        }
        val realH = sizes.keys.toList().sorted()
        val unknown = realH.isEmpty()

        // تقسيم الجودات إلى الفئات القياسية 144..8K
        val avail = HashSet<Int>(); val bSize = HashMap<Int, Long>(); val bFps = HashMap<Int, Int>()
        var prev = 0
        for (s in QV) {
            if (s < 0) continue
            val inB = realH.filter { x -> x > prev && x <= s }
            if (inB.isNotEmpty()) {
                val top = inB.last()
                avail.add(s); bSize[s] = sizes[top] ?: 0L; bFps[s] = fpsM[top] ?: 0
            }
            prev = s
        }
        val items = ArrayList<QI>()
        if (unknown) items.add(QI(4320, "أفضل جودة", "تلقائي", true))
        else for (s in QV) {
            if (s < 0) continue
            val on = avail.contains(s)
            val sub = if (on) fmtSize(bSize[s] ?: 0L) + (if ((bFps[s] ?: 0) > 30) " • ${bFps[s]}fps" else "") else "غير متاح"
            items.add(QI(s, qLabel(s), sub, on))
        }
        items.add(QI(-1, "MP3", "~" + fmtSize(audioBest), true))
        val avl = QV.filter { x -> x > 0 && avail.contains(x) }
        var sel = if (unknown) 4320 else (avl.filter { x -> x <= 1080 }.maxOrNull() ?: avl.minOrNull() ?: -1)

        // الصورة المصغرة
        val sw = resources.displayMetrics.widthPixels - dp(32)
        val tf = FrameLayout(this).apply { clipToOutline = true; outlineProvider = rounded(22); background = shape(0x22FFFFFF, 22, 1, STROKE) }
        val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; if (bmp != null) setImageBitmap(bmp) }
        tf.addView(iv, FrameLayout.LayoutParams(-1, -1))
        if (bmp == null) tf.addView(Ico(this, 4, al(Color.WHITE, 0x88), 1.6f), FrameLayout.LayoutParams(dp(48), dp(48), Gravity.CENTER))
        if (dur > 0) tf.addView(tv(fmtDur(dur), 12f, Color.WHITE, true).apply { background = shape(0xCC000000.toInt(), 8)
            setPadding(dp(8), dp(3), dp(8), dp(3)) }, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(10), 0, dp(10), dp(10)) })
        body.addView(tf, lp(h = sw * 9 / 16))
        body.addView(tv(title.ifEmpty { shortUrl(url) }, 17f, Color.WHITE, true).apply { maxLines = 3; ellipsize = TextUtils.TruncateAt.END }, lp(t = 14))
        if (upl.isNotEmpty()) body.addView(tv(upl + (if (src.isNotEmpty()) "  •  $src" else ""), 12f, GRAY), lp(t = 4))

        // الإحصائيات
        fun stat(k: Int, label: String, value: String, c: Int): LinearLayout {
            val box = LinearLayout(this)
            box.gravity = Gravity.CENTER_VERTICAL; box.background = shape(CARD, 18, 1, STROKE); box.setPadding(dp(12), dp(12), dp(12), dp(12))
            box.addView(Ico(this, k, c), LinearLayout.LayoutParams(dp(24), dp(24)))
            val c2 = LinearLayout(this); c2.orientation = LinearLayout.VERTICAL
            c2.addView(tv(label, 11f, GRAY))
            c2.addView(tv(value, 14f, Color.WHITE, true).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            box.addView(c2, lp(w = 0, wt = 1f, s = 10))
            return box
        }
        val stats = listOf(
            stat(11, "المدة", if (dur > 0) fmtDur(dur) else "—", NEON[0]),
            stat(12, "المشاهدات", fmtNum(views), PURPLE),
            stat(13, "الإعجابات", fmtNum(likes), NEON[1]),
            stat(14, "تاريخ الرفع", dt, ORANGE),
            stat(15, "أعلى دقة", if (bestH > 0) qLabel(bestH) + (if (topFps > 30) " • ${topFps}fps" else "") else "—", NEON[2]),
            stat(16, "المصدر", src.ifEmpty { "—" }, NEON[3]))
        for (pair in stats.chunked(2)) {
            val r = LinearLayout(this)
            pair.forEachIndexed { i, v -> r.addView(v, lp(w = 0, wt = 1f, e = if (i == 0) 8 else 0)) }
            body.addView(r, lp(t = 10))
        }

        // الجودات
        body.addView(tv("اختر الجودة", 15f, Color.WHITE, true), lp(t = 22, b = 8))
        val chipV = ArrayList<Pair<LinearLayout, QI>>()
        var dlTxt: TextView? = null
        fun paint() {
            for (pr in chipV) {
                val v = pr.first; val qi = pr.second; val on = qi.h == sel && qi.on
                v.background = if (on) grad(18) else shape(0x22FFFFFF, 18, 1, 0x44FFFFFF)
                (v.getChildAt(0) as TextView).setTextColor(Color.WHITE)
                (v.getChildAt(1) as TextView).setTextColor(if (on) Color.WHITE else GRAY)
                v.alpha = if (qi.on) 1f else 0.35f
            }
            dlTxt?.text = if (sel == 4320 && unknown) "تحميل بأفضل جودة متاحة" else "تحميل بجودة " + qLabel(sel)
        }
        for (rowItems in items.chunked(3)) {
            val r = LinearLayout(this)
            rowItems.forEachIndexed { i, item ->
                val c = LinearLayout(this)
                c.orientation = LinearLayout.VERTICAL; c.gravity = Gravity.CENTER
                c.setPadding(dp(6), dp(12), dp(6), dp(12))
                c.addView(tv(item.label, 16f, Color.WHITE, true).apply { gravity = Gravity.CENTER })
                c.addView(tv(item.sub, 10f, GRAY).apply { gravity = Gravity.CENTER })
                if (item.on) {
                    c.isClickable = true
                    val chosen = item.h
                    c.setOnClickListener { beep(); sel = chosen; paint() }
                    press(c)
                }
                chipV.add(Pair(c, item))
                r.addView(c, lp(w = 0, wt = 1f, e = if (i < 2) 8 else 0))
            }
            repeat(3 - rowItems.size) { r.addView(View(this), lp(w = 0, wt = 1f)) }
            body.addView(r, lp(b = 8))
        }

        // تفاصيل تقنية
        val det = LinearLayout(this)
        det.orientation = LinearLayout.VERTICAL; det.background = shape(CARD, 20, 1, STROKE); det.setPadding(dp(14), dp(10), dp(14), dp(10))
        fun drow(a: String, b: String) {
            val r = LinearLayout(this); r.setPadding(0, dp(7), 0, dp(7))
            r.addView(tv(a, 12f, GRAY), lp(w = 0, wt = 1f)); r.addView(tv(b, 13f, Color.WHITE, true)); det.addView(r)
        }
        drow("القناة / الناشر", upl.ifEmpty { "—" })
        drow("ترميز الفيديو", vCodec.ifEmpty { "—" })
        drow("ترميز الصوت", aCodec.ifEmpty { "—" })
        drow("أعلى FPS", if (topFps > 0) topFps.toString() else "—")
        drow("عدد الصيغ المتاحة", fm.length().toString())
        body.addView(det, lp(t = 14))
        if (desc.isNotBlank()) {
            body.addView(tv("الوصف", 15f, Color.WHITE, true), lp(t = 18, b = 6))
            body.addView(tv(desc.trim().take(400), 12f, GRAY).apply { maxLines = 6; ellipsize = TextUtils.TruncateAt.END
                background = shape(CARD, 18, 1, STROKE); setPadding(dp(14), dp(12), dp(14), dp(12)) }, lp())
        }

        val dl = btn(0, "", Color.WHITE, true, true) {
            val j = Job(url, ++counter); j.q = sel; j.name = title.take(80); j.thumb = bmp
            buildCard(j); updateEmpty(); run(j); toast("بدأ التحميل")
            scrollV.post { scrollV.smoothScrollTo(0, dlHead.top) }
        }
        dl.setPadding(dp(14), dp(16), dp(14), dp(16))
        val dlLabel = tv("", 14f, Color.WHITE, true)
        dl.addView(dlLabel, lp(w = -2, s = 8))
        dlTxt = dlLabel
        paint()
        body.addView(dl, lp(t = 20))
    }

    // ---------- history ----------
    private fun hist() = JSONArray(getSharedPreferences("h", 0).getString("a", "[]") ?: "[]")
    private fun saveHist(a: JSONArray) = getSharedPreferences("h", 0).edit().putString("a", a.toString()).apply()
    private fun dropHist(id: Long) {
        val a = hist(); val b = JSONArray()
        for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.getLong("id") != id) b.put(o) }
        saveHist(b)
    }
    private fun pushHist(j: Job) {
        dropHist(j.id)
        val a = hist()
        a.put(JSONObject().put("id", j.id).put("u", j.url).put("t", j.name).put("s", j.state).put("m", j.msg).put("a", j.auth))
        val b = JSONArray(); for (i in max(0, a.length() - 100) until a.length()) b.put(a.get(i))
        saveHist(b)
    }
    private fun loadHistory() {
        val a = hist()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val j = Job(o.getString("u"), ++counter)
            j.id = o.getLong("id"); j.name = o.optString("t"); j.state = o.optInt("s", 3); j.msg = o.optString("m"); j.auth = o.optBoolean("a")
            buildCard(j); render(j)
        }
        updateEmpty()
    }
    private fun confirmClear() {
        AlertDialog.Builder(this).setTitle("مسح السجل").setMessage("سيتم مسح التحميلات المنتهية والفاشلة من القائمة. الفيديوهات المحملة لن تُحذف.")
            .setPositiveButton("مسح") { _, _ ->
                val it = jobs.iterator()
                while (it.hasNext()) { val j = it.next(); if (j.state == 3 || j.state == 4) { list.removeView(j.card); it.remove() } }
                saveHist(JSONArray()); updateEmpty(); toast("تم مسح السجل")
            }.setNegativeButton("إلغاء", null).show()
    }
    private fun updateEmpty() { empty.visibility = if (jobs.isEmpty()) View.VISIBLE else View.GONE }

    // ---------- cards ----------
    private fun buildCard(j: Job) {
        val (pn, pc) = plat(j.url)
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = shape(CARD, 22, 1, STROKE); setPadding(dp(14), dp(12), dp(14), dp(12))
            alpha = 0f; translationY = dp(18).toFloat() }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        j.thumbView = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true; outlineProvider = rounded(12); visibility = View.GONE }
        top.addView(j.thumbView, lp(w = dp(84), h = dp(54), e = 12))
        val tc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tc.addView(tv("●  $pn", 11f, pc, true))
        j.title = tv("", 14f, Color.WHITE, true).apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
        tc.addView(j.title, lp(t = 4))
        top.addView(tc, lp(w = 0, wt = 1f)); card.addView(top)
        if (j.thumb != null) { j.thumbView.setImageBitmap(j.thumb); j.thumbView.visibility = View.VISIBLE }
        j.steps = StepsView(this); card.addView(j.steps, lp(h = dp(58), t = 8))
        j.bar = Bar(this); card.addView(j.bar, lp(h = dp(6), t = 8))
        j.status = tv("", 12f, NEON[0]); card.addView(j.status, lp(t = 6))
        j.act = LinearLayout(this); card.addView(j.act, lp(t = 10))
        j.card = card; list.addView(card, 0, lp(b = 10)); jobs.add(j)
        card.animate().alpha(1f).translationY(0f).setDuration(320).start()
    }

    private fun render(j: Job) {
        j.title.text = if (j.name.isNotEmpty()) j.name else shortUrl(j.url)
        j.act.removeAllViews()
        j.steps.visibility = if (j.state == 1 || j.state == 2) View.VISIBLE else View.GONE
        j.steps.step = j.stage
        when (j.state) {
            1 -> { j.bar.visibility = View.VISIBLE; j.status.setTextColor(NEON[0]); if (j.status.text.isEmpty()) j.status.text = "جاري التحضير…"
                j.act.addView(btn(3, "إيقاف", NEON[3]) { pause(j) }, lp(w = -2, e = 8))
                j.act.addView(btn(5, "إلغاء", NEON[1]) { cancel(j) }, lp(w = -2)) }
            2 -> { j.bar.visibility = View.VISIBLE; j.status.setTextColor(NEON[3]); j.status.text = "متوقف مؤقتاً"
                j.act.addView(btn(4, "استئناف", NEON[2]) { run(j) }, lp(w = -2, e = 8))
                j.act.addView(btn(5, "إلغاء", NEON[1]) { cancel(j) }, lp(w = -2)) }
            3 -> { j.bar.visibility = View.GONE; j.status.setTextColor(NEON[2]); j.status.text = "تم الحفظ في Download/IBRA_Downloader"
                j.act.addView(btn(2, "حذف", NEON[1]) { remove(j) }, lp(w = -2)) }
            else -> { j.bar.visibility = View.GONE; j.status.setTextColor(NEON[1]); j.status.text = j.msg
                if (j.auth) j.act.addView(sm(btn(9, "تحقق", NEON[3]) {
                    openBrowser(loginUrl(j.url), saveUrls(j.url)) { run(j) } }), lp(w = -2, e = 6))
                j.act.addView(sm(btn(4, "التقاط", NEON[2]) { sniff(j) }), lp(w = -2, e = 6))
                j.act.addView(sm(btn(10, "إعادة", NEON[0]) { run(j) }), lp(w = -2, e = 6))
                j.act.addView(sm(btn(2, "", NEON[1]) { remove(j) }), lp(w = -2)) }
        }
    }

    private fun pause(j: Job) { j.state = 2; YoutubeDL.getInstance().destroyProcessById(j.pid); render(j); refreshService() }
    private fun cancel(j: Job) {
        j.state = 5; YoutubeDL.getInstance().destroyProcessById(j.pid); nm.cancel(j.n)
        File(getExternalFilesDir(null), "dl/${j.pid}").deleteRecursively()
        list.removeView(j.card); jobs.remove(j); updateEmpty(); refreshService()
    }
    private fun remove(j: Job) { dropHist(j.id); list.removeView(j.card); jobs.remove(j); updateEmpty() }

    // ---------- downloads ----------
    private fun refreshService() {
        val it = Intent(this, KeepAlive::class.java)
        try { if (jobs.any { j -> j.state == 1 }) startForegroundService(it) else stopService(it) } catch (_: Exception) {}
    }

    private fun notif(j: Job, p: Int, done: Boolean) {
        val nb = Notification.Builder(this, "dl").setContentTitle("IBRA Downloader").setOnlyAlertOnce(true)
        if (done) nb.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentText("اكتمل التحميل ✔")
        else nb.setSmallIcon(android.R.drawable.stat_sys_download).setContentText("$p%").setProgress(100, p, false).setOngoing(true)
        nm.notify(j.n, nb.build())
    }

    private fun exec(j: Job, dir: File, alt: Boolean, g: Int) {
        val dUrl = j.direct
        val r = YoutubeDLRequest(dUrl ?: j.url)
        val outName = if (dUrl != null) safe(j.name.ifBlank { "video" }) else "%(title).80s"
        r.addOption("-o", dir.absolutePath + "/" + outName + ".%(ext)s")
        r.addOption("--no-mtime"); r.addOption("--no-playlist"); r.addOption("--no-warnings")
        r.addOption("-c"); r.addOption("-N", "4")
        if (dUrl != null) {
            r.addOption("--user-agent", ua)
            if (j.ref.isNotEmpty()) r.addOption("--referer", j.ref)
            if (j.hdrCookie.isNotEmpty()) r.addOption("--add-header", "Cookie:" + j.hdrCookie)
        } else if (cookieFile.exists() && cookieFile.length() > 40) {
            r.addOption("--cookies", cookieFile.absolutePath); r.addOption("--user-agent", ua)
        }
        if (alt) r.addOption("--extractor-args", "youtube:player_client=android_vr")
        val h = j.q
        if (h < 0) { r.addOption("-x"); r.addOption("--audio-format", "mp3"); r.addOption("--audio-quality", "0") }
        else { r.addOption("-f", "bv*[height<=$h]+ba/b[height<=$h]/b"); r.addOption("--merge-output-format", "mp4") }
        YoutubeDL.getInstance().execute(r, j.pid) { pr, eta, line ->
            val sp = Regex("at\\s+(\\S+/s)").find(line)?.groupValues?.get(1) ?: ""
            val dest = Regex("Destination:\\s+(.+)").find(line)?.groupValues?.get(1)
            val stg = when {
                "[Merger]" in line || "[ExtractAudio]" in line || "[VideoRemuxer]" in line || "[Fixup" in line -> 2
                pr >= 0 -> 1
                else -> -1
            }
            ui.post {
                if (j.gen != g || j.state != 1) return@post
                if (stg > j.stage) { j.stage = stg; j.steps.step = stg }
                if (dest != null) { j.name = File(dest.trim()).nameWithoutExtension; j.title.text = j.name }
                if (pr >= 0) {
                    j.bar.prog(pr / 100f)
                    val e = if (eta > 0) "  •  %d:%02d".format(eta / 60, eta % 60) else ""
                    j.status.text = "${pr.toInt()}%" + (if (sp.isNotEmpty()) "  •  $sp" else "") + e
                    notif(j, pr.toInt(), false)
                }
            }
        }
    }

    private fun run(j: Job) {
        j.state = 1; val g = ++j.gen; j.stage = 0; j.status.text = ""; j.bar.indet = true; render(j); refreshService()
        pool.execute {
            val dir = File(getExternalFilesDir(null), "dl/${j.pid}").apply { mkdirs() }
            val isYt = Regex("youtube\\.com|youtu\\.be").containsMatchIn(j.url)
            val hasCk = cookieFile.exists() && cookieFile.length() > 40
            var err: Exception? = null
            for (alt in if (isYt && !hasCk) listOf(false, true) else listOf(false)) {
                try { exec(j, dir, alt, g); err = null; break }
                catch (e: Exception) { err = e; if (j.gen != g || j.state != 1) return@execute }
            }
            if (j.gen != g || j.state != 1) return@execute
            if (err != null) {
                val m = err.message ?: ""
                val raw = m.lines().lastOrNull { it.contains("ERROR") } ?: m.lines().lastOrNull { it.isNotBlank() } ?: "خطأ غير معروف"
                val (fr, auth) = friendly(raw)
                ui.post { j.state = 4; j.msg = fr; j.auth = auth; j.direct = null; render(j); pushHist(j); nm.cancel(j.n); refreshService() }
                return@execute
            }
            ui.post { j.stage = 3; j.steps.step = 3 }
            try { save(dir) } catch (e: Exception) {
                ui.post { j.state = 4; j.msg = "تعذر الحفظ: " + (e.message ?: "").take(60); j.auth = false; render(j); pushHist(j); refreshService() }
                return@execute
            }
            ui.post { j.state = 3; render(j); pushHist(j); notif(j, 100, true); beep(ToneGenerator.TONE_CDMA_CONFIRM); refreshService() }
        }
    }

    private fun save(dir: File) {
        val files = dir.listFiles()?.filter { !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") && !it.name.endsWith(".temp") }
        if (files.isNullOrEmpty()) throw Exception("لا يوجد ملف ناتج")
        files.forEach { f ->
            val cv = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, f.name)
                put(MediaStore.Downloads.MIME_TYPE, URLConnection.guessContentTypeFromName(f.name) ?: "application/octet-stream")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/IBRA_Downloader")
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv) ?: return@forEach
            contentResolver.openOutputStream(uri)?.use { o -> f.inputStream().use { it.copyTo(o) } }
        }
        dir.deleteRecursively()
    }
}
