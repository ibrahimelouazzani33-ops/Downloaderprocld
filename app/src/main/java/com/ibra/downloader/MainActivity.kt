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
import android.text.InputType
import android.text.TextUtils
import android.view.*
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

val NEON = intArrayOf(0xFF00F5FF.toInt(), 0xFFFF00E6.toInt(), 0xFF7CFF00.toInt(), 0xFFFFE600.toInt())
const val CARD = 0xE6141028.toInt()
const val STROKE = 0x3300F5FF
const val GRAY = 0xFF9A98B5.toInt()
fun al(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)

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

class Ico(c: Context, var k: Int, col: Int, sw: Float = 2f) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = col; strokeWidth = sw }
    fun kind(n: Int) { k = n; invalidate() }
    private fun pl(vararg v: Float): Path {
        val pa = Path(); pa.moveTo(v[0], v[1]); var i = 2
        while (i < v.size) { pa.lineTo(v[i], v[i + 1]); i += 2 }
        return pa
    }
    override fun onDraw(cv: Canvas) {
        cv.scale(width / 24f, height / 24f)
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
        }
    }
}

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
            if (rr > l) { fp.shader = LinearGradient(l, 0f, rr, 0f, NEON[0], NEON[1], Shader.TileMode.CLAMP); cv.drawRoundRect(l, 0f, rr, h, r, r, fp) }
            postInvalidateOnAnimation(); return
        }
        cur += (tgt - cur) * 0.12f
        if (abs(tgt - cur) > 0.001f) postInvalidateOnAnimation()
        fp.shader = LinearGradient(0f, 0f, w, 0f, NEON[0], NEON[1], Shader.TileMode.CLAMP)
        cv.drawRoundRect(0f, 0f, max(h, cur * w), h, r, r, fp)
    }
}

class NeonView(c: Context) : View(c) {
    class P(var x: Float, var y: Float, val v: Float, val s: Float, val t: Int, val col: Int, var r: Float)
    private val ps = List(16) {
        P(Random.nextFloat() * 1080, Random.nextFloat() * 2300, 0.4f + Random.nextFloat() * 1.1f,
            14f + Random.nextFloat() * 28f, Random.nextInt(3), NEON.random(), Random.nextFloat() * 6f)
    }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
    private val bg = Paint()
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        bg.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF0D0724.toInt(), 0xFF030109.toInt(), Shader.TileMode.CLAMP)
    }
    override fun onDraw(cv: Canvas) {
        cv.drawPaint(bg)
        for (q in ps) {
            q.y -= q.v; q.r += 0.01f
            if (q.y < -100) { q.y = height + 100f; q.x = Random.nextFloat() * width }
            p.color = q.col; p.alpha = 90
            cv.save(); cv.rotate(q.r * 57f, q.x, q.y)
            when (q.t) {
                0 -> cv.drawCircle(q.x, q.y, q.s, p)
                1 -> cv.drawRect(q.x - q.s, q.y - q.s, q.x + q.s, q.y + q.s, p)
                else -> { val pa = Path(); pa.moveTo(q.x, q.y - q.s); pa.lineTo(q.x + q.s, q.y + q.s)
                    pa.lineTo(q.x - q.s, q.y + q.s); pa.close(); cv.drawPath(pa, p) }
            }
            cv.restore()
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
            val cx = Random.nextFloat() * width; val cy = Random.nextFloat() * height * 0.6f; val col = NEON.random()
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
    var name = ""; var msg = ""; var auth = false; var q = 0
    var direct: String? = null; var ref = ""; var hdrCookie = ""
    lateinit var card: View; lateinit var bar: Bar; lateinit var status: TextView
    lateinit var title: TextView; lateinit var act: LinearLayout
}

class MainActivity : Activity() {
    private val pool = Executors.newFixedThreadPool(10)
    private val ui = Handler(Looper.getMainLooper())
    private val jobs = ArrayList<Job>()
    private var counter = 0; private var muted = false
    @Volatile private var ready = false
    private var q = 0
    private val chips = ArrayList<TextView>()
    private val tone by lazy { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }
    private val ua: String by lazy { WebSettings.getDefaultUserAgent(this).replace("; wv", "").replace("Version/4.0 ", "") }
    private lateinit var root: FrameLayout; private lateinit var list: LinearLayout
    private lateinit var input: EditText; private lateinit var engTxt: TextView; private lateinit var engDot: View
    private lateinit var empty: LinearLayout; private lateinit var sIco: Ico
    private lateinit var nm: NotificationManager

    // ---------- helpers ----------
    private fun beep(t: Int = ToneGenerator.TONE_PROP_BEEP) { if (!muted) try { tone.startTone(t, 120) } catch (_: Exception) {} }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun shape(c: Int, r: Int, sw: Int = 0, sc: Int = 0) = GradientDrawable().apply {
        setColor(c); cornerRadius = dp(r).toFloat(); if (sw > 0) setStroke(dp(sw), sc) }
    private fun grad(r: Int = 16) = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(NEON[0], NEON[1]))
        .apply { cornerRadius = dp(r).toFloat() }
    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun lp(w: Int = -1, h: Int = -2, t: Int = 0, b: Int = 0, s: Int = 0, e: Int = 0, wt: Float = 0f) =
        LinearLayout.LayoutParams(w, h, wt).apply { topMargin = dp(t); bottomMargin = dp(b); marginStart = dp(s); marginEnd = dp(e) }
    private fun safe(s: String) = s.replace(Regex("[^\\p{L}\\p{N} _.-]"), "").trim().take(80).ifEmpty { "video" }

    @SuppressLint("ClickableViewAccessibility")
    private fun press(v: View) {
        v.setOnTouchListener { x, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> x.animate().scaleX(.95f).scaleY(.95f).setDuration(80).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> x.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
            }
            false
        }
    }

    private fun btn(k: Int, label: String, col: Int, filled: Boolean = false, onClick: () -> Unit): LinearLayout {
        val fg = if (filled) Color.BLACK else col
        val l = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; isClickable = true
            background = if (filled) grad(14) else shape(al(col, 0x22), 14, 1, al(col, 0x88))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener { beep(); onClick() }
        }
        l.addView(Ico(this, k, fg), LinearLayout.LayoutParams(dp(20), dp(20)))
        if (label.isNotEmpty()) l.addView(tv(label, 14f, fg, true), lp(w = -2, s = 8))
        press(l); return l
    }
    private fun sm(b: LinearLayout) = b.apply { setPadding(dp(10), dp(8), dp(10), dp(8)) }

    private fun paintChips() = chips.forEachIndexed { i, c ->
        val on = i == q
        c.background = if (on) grad(12) else null
        c.setTextColor(if (on) Color.BLACK else Color.WHITE)
    }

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
        return n to NEON[abs(n.hashCode()) % 4]
    }
    private fun shortUrl(u: String) = u.removePrefix("https://").removePrefix("http://").removePrefix("www.").take(60)

    // ---------- UI ----------
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW))
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        root = FrameLayout(this); root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.addView(NeonView(this))
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(44), dp(16), dp(28)) }

        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val logo = FrameLayout(this).apply { background = grad(14) }
        logo.addView(Ico(this, 0, Color.BLACK, 2.4f), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        head.addView(logo, lp(w = dp(44), h = dp(44), e = 12))
        val tcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tcol.addView(tv("IBRA DOWNLOADER", 19f, Color.WHITE, true))
        val st = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        engDot = View(this); engTxt = tv("", 12f, GRAY)
        st.addView(engDot, lp(w = dp(8), h = dp(8), e = 6)); st.addView(engTxt)
        tcol.addView(st, lp(t = 2))
        head.addView(tcol, lp(w = 0, wt = 1f))
        sIco = Ico(this, 6, Color.WHITE)
        val sb = FrameLayout(this).apply { background = shape(0x22FFFFFF, 14, 1, 0x33FFFFFF); isClickable = true
            setOnClickListener { muted = !muted; sIco.kind(if (muted) 7 else 6) } }
        sb.addView(sIco, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)); press(sb)
        val kb = FrameLayout(this).apply { background = shape(0x22FFFFFF, 14, 1, 0x33FFFFFF); isClickable = true
            setOnClickListener { beep(); openBrowser(loginUrl("https://www.youtube.com"), saveUrls("https://www.youtube.com")) } }
        kb.addView(Ico(this, 9, NEON[3]), FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)); press(kb)
        head.addView(kb, lp(w = dp(44), h = dp(44), s = 8)); head.addView(sb, lp(w = dp(44), h = dp(44), s = 8))
        col.addView(head)
        setEngine("جاري تهيئة المحرك…", NEON[3])

        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = shape(CARD, 20, 1, STROKE); setPadding(dp(14), dp(12), dp(14), dp(14)) }
        card.addView(tv("روابط الفيديو (حتى 10)", 12f, GRAY))
        input = EditText(this).apply {
            hint = "الصق الروابط هنا، رابط في كل سطر"; setHintTextColor(0x66FFFFFF); setTextColor(Color.WHITE)
            textSize = 14f; background = null; minLines = 3; gravity = Gravity.START or Gravity.TOP
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START; isSingleLine = false
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_VARIATION_URI }
        card.addView(input, lp(t = 4))
        val r1 = LinearLayout(this)
        r1.addView(btn(1, "لصق", NEON[0]) {
            val t = getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text
            if (!t.isNullOrBlank()) input.append((if (input.text.isEmpty()) "" else "\n") + t)
        }, lp(w = 0, wt = 1f, e = 8))
        r1.addView(btn(2, "مسح", NEON[1]) { input.setText("") }, lp(w = 0, wt = 1f))
        card.addView(r1, lp(t = 8))
        col.addView(card, lp(t = 18))

        col.addView(tv("الجودة", 12f, GRAY), lp(t = 16, b = 6))
        val qr = LinearLayout(this).apply { background = shape(0x22FFFFFF, 14, 1, 0x33FFFFFF); setPadding(dp(4), dp(4), dp(4), dp(4)) }
        listOf("4K", "1080p", "720p", "MP3").forEachIndexed { i, n ->
            val c = tv(n, 14f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(11), 0, dp(11))
                setOnClickListener { q = i; paintChips() } }
            chips.add(c); qr.addView(c, lp(w = 0, wt = 1f))
        }
        paintChips(); col.addView(qr)

        col.addView(btn(0, "ابدأ التحميل", Color.BLACK, true) { startAll() }.apply {
            setPadding(dp(14), dp(16), dp(14), dp(16)) }, lp(t = 18))

        val hr = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        hr.addView(tv("التحميلات", 17f, Color.WHITE, true), lp(w = 0, wt = 1f))
        hr.addView(btn(2, "مسح السجل", NEON[1]) { confirmClear() }.apply { setPadding(dp(12), dp(8), dp(12), dp(8)) }, lp(w = -2))
        col.addView(hr, lp(t = 26, b = 10))

        empty = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, dp(30), 0, dp(30)) }
        empty.addView(Ico(this, 0, al(GRAY, 0x88), 1.6f), LinearLayout.LayoutParams(dp(52), dp(52)))
        empty.addView(tv("لا توجد تحميلات بعد", 13f, GRAY), lp(w = -2, t = 10))
        col.addView(empty, lp())
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            layoutTransition = LayoutTransition().apply { enableTransitionType(LayoutTransition.CHANGING) } }
        col.addView(list, lp())

        scroll.addView(col); root.addView(scroll); setContentView(root)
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
            background = shape(0xFF14102B.toInt(), 24, 2, NEON[0]); setPadding(dp(22), dp(26), dp(22), dp(22)) }
        val lg = FrameLayout(this).apply { background = grad(18) }
        lg.addView(Ico(this, 0, Color.BLACK, 2.4f), FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER))
        box.addView(lg, lp(w = dp(64), h = dp(64)))
        box.addView(tv("IBRA DOWNLOADER PRO", 18f, NEON[0], true).apply { gravity = Gravity.CENTER }, lp(t = 14))
        box.addView(tv("إبراهيم الوزاني كيسلم عليك ، تبرع ليا معا راسك", 16f, Color.WHITE).apply { gravity = Gravity.CENTER }, lp(t = 12, b = 20))
        box.addView(btn(8, "مرحبا بسلامك اخي ابراهيم وشكرا", Color.BLACK, true) { d.dismiss(); fireworks() })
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
            setBackgroundColor(0xFF0D0724.toInt()) }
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

    // ---------- sniffer: يلتقط رابط الفيديو المباشر من المتصفح ----------
    @SuppressLint("SetJavaScriptEnabled")
    private fun sniff(j: Job) {
        val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val found = java.util.Collections.synchronizedList(ArrayList<String>())
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(0xFF0D0724.toInt()) }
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
        val (pn, pc) = plat(j.url); j.q = q
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = shape(CARD, 18, 1, STROKE); setPadding(dp(14), dp(12), dp(14), dp(12)) }
        card.addView(tv("●  $pn", 11f, pc, true))
        j.title = tv("", 14f, Color.WHITE, true).apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
        card.addView(j.title, lp(t = 4))
        j.bar = Bar(this); card.addView(j.bar, lp(h = dp(6), t = 10))
        j.status = tv("", 12f, NEON[0]); card.addView(j.status, lp(t = 6))
        j.act = LinearLayout(this); card.addView(j.act, lp(t = 10))
        j.card = card; list.addView(card, 0, lp(b = 10)); jobs.add(j)
    }

    private fun render(j: Job) {
        j.title.text = if (j.name.isNotEmpty()) j.name else shortUrl(j.url)
        j.act.removeAllViews()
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
    private fun startAll() {
        if (!ready) { toast("المحرك قيد التحديث، انتظر لحظات"); return }
        val urls = input.text.lines().map { it.trim() }.filter { it.startsWith("http") }.take(10)
        if (urls.isEmpty()) { toast("الصق رابطاً صالحاً أولاً"); return }
        input.setText("")
        urls.forEach { val j = Job(it, ++counter); buildCard(j); updateEmpty(); run(j) }
    }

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
        when (j.q) {
            0 -> { r.addOption("-f", "bv*+ba/b"); r.addOption("--merge-output-format", "mp4") }
            1 -> { r.addOption("-f", "bv*[height<=1080]+ba/b[height<=1080]/b"); r.addOption("--merge-output-format", "mp4") }
            2 -> { r.addOption("-f", "bv*[height<=720]+ba/b[height<=720]/b"); r.addOption("--merge-output-format", "mp4") }
            else -> { r.addOption("-x"); r.addOption("--audio-format", "mp3"); r.addOption("--audio-quality", "0") }
        }
        YoutubeDL.getInstance().execute(r, j.pid) { pr, eta, line ->
            val sp = Regex("at\\s+(\\S+/s)").find(line)?.groupValues?.get(1) ?: ""
            val dest = Regex("Destination:\\s+(.+)").find(line)?.groupValues?.get(1)
            ui.post {
                if (j.gen != g || j.state != 1) return@post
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
        j.state = 1; val g = ++j.gen; j.status.text = ""; j.bar.indet = true; render(j); refreshService()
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
                val low = raw.lowercase()
                val (fr, auth) = when {
                    "not a bot" in low || "sign in" in low || "confirm you" in low -> "المنصة تطلب تحققاً بشرياً أو تسجيل دخول" to true
                    "403" in low || "forbidden" in low -> "الموقع حجب الطلب (403). جرّب زر التقاط" to true
                    "unsupported url" in low -> "الرابط غير مدعوم. جرّب زر التقاط" to false
                    "private" in low || "unavailable" in low || "removed" in low -> "الفيديو خاص أو غير متاح" to false
                    "resolve" in low || "timed out" in low || "connection" in low || "network" in low -> "تحقق من اتصال الإنترنت" to false
                    else -> ("فشل التحميل: " + raw.replace("ERROR:", "").trim().take(80)) to false
                }
                ui.post { j.state = 4; j.msg = fr; j.auth = auth; j.direct = null; render(j); pushHist(j); nm.cancel(j.n); refreshService() }
                return@execute
            }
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
