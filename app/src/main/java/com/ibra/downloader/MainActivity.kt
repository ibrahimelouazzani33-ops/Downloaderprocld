package com.ibra.downloader

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.*
import android.provider.MediaStore
import android.text.InputType
import android.text.TextUtils
import android.view.*
import android.widget.*
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.net.URLConnection
import java.util.concurrent.Executors
import kotlin.random.Random

val NEON = intArrayOf(0xFF00F5FF.toInt(), 0xFFFF00E6.toInt(), 0xFF7CFF00.toInt(), 0xFFFFE600.toInt())
const val CARD = 0xCC120E24.toInt()
const val STROKE = 0x4400F5FF
const val GRAY = 0xFF9A98B5.toInt()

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

class NeonView(c: Context) : View(c) {
    class P(var x: Float, var y: Float, val v: Float, val s: Float, val t: Int, val col: Int, var r: Float)
    private val ps = List(18) {
        P(Random.nextFloat() * 1080, Random.nextFloat() * 2300, 0.4f + Random.nextFloat() * 1.2f,
            14f + Random.nextFloat() * 30f, Random.nextInt(3), NEON.random(), Random.nextFloat() * 6f)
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
            p.color = q.col; p.alpha = 110; p.setShadowLayer(14f, 0f, 0f, q.col)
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
    @Volatile var state = 0   // 1 running, 2 paused, 3 done, 4 failed/cancelled
    @Volatile var gen = 0
    lateinit var bar: ProgressBar; lateinit var status: TextView
    lateinit var title: TextView; lateinit var pause: TextView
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
    private lateinit var root: FrameLayout; private lateinit var list: LinearLayout
    private lateinit var input: EditText; private lateinit var engine: TextView
    private lateinit var empty: TextView; private lateinit var soundBtn: TextView
    private lateinit var nm: NotificationManager

    // ---------- helpers ----------
    private fun beep(t: Int = ToneGenerator.TONE_PROP_BEEP) { if (!muted) try { tone.startTone(t, 120) } catch (_: Exception) {} }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun shape(c: Int, r: Int, sw: Int = 0, sc: Int = 0) = GradientDrawable().apply {
        setColor(c); cornerRadius = dp(r).toFloat(); if (sw > 0) setStroke(dp(sw), sc) }
    private fun grad(r: Int = 16) = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(NEON[0], NEON[1]))
        .apply { cornerRadius = dp(r).toFloat() }
    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun pill(t: String, bg: Drawable, tc: Int, onClick: () -> Unit) = TextView(this).apply {
        text = t; gravity = Gravity.CENTER; setTextColor(tc); textSize = 14f; typeface = Typeface.DEFAULT_BOLD
        background = bg; setPadding(dp(14), dp(12), dp(14), dp(12)); setOnClickListener { beep(); onClick() } }
    private fun lp(w: Int = -1, h: Int = -2, t: Int = 0, b: Int = 0, s: Int = 0, e: Int = 0, wt: Float = 0f) =
        LinearLayout.LayoutParams(w, h, wt).apply { topMargin = dp(t); bottomMargin = dp(b); marginStart = dp(s); marginEnd = dp(e) }

    private fun paintChips() = chips.forEachIndexed { i, c ->
        val on = i == q
        c.background = if (on) grad(12) else shape(0x22FFFFFF, 12, 1, 0x33FFFFFF)
        c.setTextColor(if (on) Color.BLACK else Color.WHITE)
    }

    // ---------- UI ----------
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW))
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        root = FrameLayout(this); root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.addView(NeonView(this))
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(46), dp(16), dp(28)) }

        // header
        col.addView(tv("IBRA DOWNLOADER", 28f, NEON[0], true).apply {
            gravity = Gravity.CENTER; setShadowLayer(22f, 0f, 0f, NEON[0]) }, lp())
        col.addView(tv("PRO  v2.0", 13f, NEON[1], true).apply {
            gravity = Gravity.CENTER; letterSpacing = 0.4f; setShadowLayer(14f, 0f, 0f, NEON[1]) }, lp(t = 2))
        engine = tv("⏳ جاري تهيئة المحرك…", 12f, NEON[3]).apply {
            gravity = Gravity.CENTER; background = shape(0x33FFFFFF, 20); setPadding(dp(14), dp(6), dp(14), dp(6)) }
        col.addView(engine, lp(w = -2, t = 12).apply { gravity = Gravity.CENTER_HORIZONTAL })

        // input card
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = shape(CARD, 20, 1, STROKE); setPadding(dp(14), dp(12), dp(14), dp(14)) }
        card.addView(tv("روابط الفيديو (حتى 10)", 12f, GRAY))
        input = EditText(this).apply {
            hint = "الصق الروابط هنا، رابط في كل سطر"; setHintTextColor(0x66FFFFFF); setTextColor(Color.WHITE)
            textSize = 14f; background = null; minLines = 4; gravity = Gravity.START or Gravity.TOP
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START; isSingleLine = false
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_VARIATION_URI
        }
        card.addView(input, lp(t = 4))
        val r1 = LinearLayout(this)
        r1.addView(pill("📋  لصق", shape(0x3300F5FF, 12, 1, NEON[0]), NEON[0]) {
            val t = getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text
            if (!t.isNullOrBlank()) input.append((if (input.text.isEmpty()) "" else "\n") + t)
        }, lp(w = 0, wt = 1f, e = 8))
        r1.addView(pill("🗑  مسح", shape(0x33FF00E6, 12, 1, NEON[1]), NEON[1]) { input.setText("") }, lp(w = 0, wt = 1f))
        card.addView(r1, lp(t = 6))
        col.addView(card, lp(t = 18))

        // quality
        col.addView(tv("الجودة", 12f, GRAY), lp(t = 16, b = 6))
        val qr = LinearLayout(this)
        listOf("4K", "1080p", "720p", "MP3").forEachIndexed { i, n ->
            val c = pill(n, shape(0, 12), Color.WHITE) { q = i; paintChips() }
            chips.add(c); qr.addView(c, lp(w = 0, wt = 1f, e = if (i < 3) 8 else 0))
        }
        paintChips(); col.addView(qr)

        // download button
        col.addView(pill("⬇   ابدأ التحميل", grad(16), Color.BLACK) { startAll() }.apply {
            textSize = 17f; setPadding(dp(14), dp(16), dp(14), dp(16)) }, lp(t = 18))

        // downloads header
        val hr = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        hr.addView(tv("التحميلات", 16f, Color.WHITE, true), lp(w = 0, wt = 1f))
        soundBtn = pill("🔊", shape(0x22FFFFFF, 12, 1, 0x33FFFFFF), Color.WHITE) {
            muted = !muted; soundBtn.text = if (muted) "🔇" else "🔊" }
        hr.addView(soundBtn, lp(w = -2))
        col.addView(hr, lp(t = 24, b = 8))
        empty = tv("لا توجد تحميلات بعد", 13f, GRAY).apply { gravity = Gravity.CENTER; setPadding(0, dp(20), 0, dp(20)) }
        col.addView(empty, lp())
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(list, lp())

        scroll.addView(col); root.addView(scroll); setContentView(root)

        // engine init + auto update
        pool.execute {
            try { YoutubeDL.getInstance().init(application); FFmpeg.getInstance().init(application) }
            catch (e: Exception) { ui.post { engine.text = "❌ فشل تهيئة المحرك: " + (e.message ?: "").take(80) }; return@execute }
            ui.post { engine.text = "⬆ جاري تحديث المحرك…" }
            val msg = updateEngine()
            ready = true
            ui.post { engine.text = msg }
        }
        welcome()
    }

    private fun updateEngine(): String = try {
        val yd = YoutubeDL.getInstance()
        val ms = yd.javaClass.methods.filter { it.name == "updateYoutubeDL" }
        val one = ms.firstOrNull { it.parameterCount == 1 }
        val res: Any? = if (one != null) one.invoke(yd, application) else {
            val m = ms.first { it.parameterCount == 2 }
            val ct = m.parameterTypes[1]
            val ch: Any? = ct.enumConstants?.firstOrNull { it.toString().contains("STABLE", true) }
                ?: try { Class.forName(ct.name + "\$STABLE").getField("INSTANCE").get(null) } catch (_: Exception) { null }
            m.invoke(yd, application, ch)
        }
        "✔ المحرك جاهز" + (if (res != null) " ($res)" else "")
    } catch (e: Exception) { "⚠ المحرك جاهز (تعذر التحديث)" }

    private fun welcome() {
        val d = Dialog(this)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = shape(0xFF14102B.toInt(), 24, 2, NEON[0]); setPadding(dp(22), dp(26), dp(22), dp(22)) }
        box.addView(tv("👋", 40f, Color.WHITE).apply { gravity = Gravity.CENTER }, lp())
        box.addView(tv("IBRA DOWNLOADER PRO", 18f, NEON[0], true).apply { gravity = Gravity.CENTER }, lp(t = 8))
        box.addView(tv("إبراهيم الوزاني كيسلم عليك ، تبرع ليا معا راسك", 16f, Color.WHITE).apply { gravity = Gravity.CENTER }, lp(t = 14, b = 20))
        box.addView(pill("مرحبا بسلامك اخي ابراهيم وشكرا", grad(14), Color.BLACK) { d.dismiss(); fireworks() })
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

    // ---------- downloads ----------
    private fun startAll() {
        if (!ready) { Toast.makeText(this, "المحرك قيد التحديث، انتظر لحظات", Toast.LENGTH_SHORT).show(); return }
        val urls = input.text.lines().map { it.trim() }.filter { it.startsWith("http") }.take(10)
        if (urls.isEmpty()) { Toast.makeText(this, "الصق رابطاً صالحاً أولاً", Toast.LENGTH_SHORT).show(); return }
        input.setText(""); empty.visibility = View.GONE
        urls.forEach { addJob(Job(it, ++counter)) }
    }

    private fun addJob(j: Job) {
        jobs.add(j)
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = shape(CARD, 18, 1, STROKE); setPadding(dp(14), dp(12), dp(14), dp(12)) }
        val short = j.url.removePrefix("https://").removePrefix("http://").removePrefix("www.").take(60)
        j.title = tv("⏳  $short", 14f, Color.WHITE, true).apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
        card.addView(j.title, lp())
        j.bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; isIndeterminate = true
            indeterminateTintList = ColorStateList.valueOf(NEON[0])
            progressTintList = ColorStateList.valueOf(NEON[0])
            progressBackgroundTintList = ColorStateList.valueOf(0x33FFFFFF) }
        card.addView(j.bar, lp(h = dp(6), t = 10))
        j.status = tv("جاري التحضير…", 12f, NEON[0]); card.addView(j.status, lp(t = 6))
        val r = LinearLayout(this)
        j.pause = pill("⏸ إيقاف", shape(0x33FFE600, 12, 1, NEON[3]), NEON[3]) {
            if (j.state == 1) { j.state = 2; YoutubeDL.getInstance().destroyProcessById(j.pid)
                j.pause.text = "▶ استئناف"; j.status.text = "متوقف مؤقتاً"; refreshService() }
            else if (j.state == 2) { j.pause.text = "⏸ إيقاف"; run(j) }
        }.apply { setPadding(dp(14), dp(8), dp(14), dp(8)) }
        val cancel = pill("✖ إلغاء", shape(0x33FF00E6, 12, 1, NEON[1]), NEON[1]) {
            if (j.state == 1 || j.state == 2) {
                j.state = 4; YoutubeDL.getInstance().destroyProcessById(j.pid); nm.cancel(j.n)
                File(getExternalFilesDir(null), "dl/${j.pid}").deleteRecursively()
                j.bar.isIndeterminate = false; j.status.text = "تم الإلغاء"; j.pause.isEnabled = false; refreshService()
            }
        }.apply { setPadding(dp(14), dp(8), dp(14), dp(8)) }
        r.addView(j.pause, lp(w = -2, e = 8)); r.addView(cancel, lp(w = -2))
        card.addView(r, lp(t = 10))
        list.addView(card, 0, lp(b = 10))
        run(j)
    }

    private fun refreshService() {
        val it = Intent(this, KeepAlive::class.java)
        try { if (jobs.any { it.state == 1 }) startForegroundService(it) else stopService(it) } catch (_: Exception) {}
    }

    private fun notif(j: Job, p: Int, done: Boolean) {
        val nb = Notification.Builder(this, "dl").setContentTitle("IBRA Downloader").setOnlyAlertOnce(true)
        if (done) nb.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentText("اكتمل التحميل ✔")
        else nb.setSmallIcon(android.R.drawable.stat_sys_download).setContentText("$p%").setProgress(100, p, false).setOngoing(true)
        nm.notify(j.n, nb.build())
    }

    private fun exec(j: Job, dir: File, alt: Boolean, g: Int) {
        val r = YoutubeDLRequest(j.url)
        r.addOption("-o", dir.absolutePath + "/%(title).80s.%(ext)s")
        r.addOption("--no-mtime"); r.addOption("--no-playlist"); r.addOption("--no-warnings")
        r.addOption("-c"); r.addOption("-N", "4")
        if (alt) r.addOption("--extractor-args", "youtube:player_client=android_vr")
        when (q) {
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
                if (dest != null) j.title.text = "🎬  " + File(dest.trim()).nameWithoutExtension
                if (pr >= 0) {
                    j.bar.isIndeterminate = false; j.bar.progress = pr.toInt()
                    val e = if (eta > 0) "  •  ⏱ %d:%02d".format(eta / 60, eta % 60) else ""
                    j.status.text = "${pr.toInt()}%" + (if (sp.isNotEmpty()) "  •  $sp" else "") + e
                    notif(j, pr.toInt(), false)
                }
            }
        }
    }

    private fun run(j: Job) {
        j.state = 1; val g = ++j.gen; refreshService()
        pool.execute {
            val dir = File(getExternalFilesDir(null), "dl/${j.pid}").apply { mkdirs() }
            val isYt = Regex("youtube\\.com|youtu\\.be").containsMatchIn(j.url)
            var err: Exception? = null
            for (alt in if (isYt) listOf(false, true) else listOf(false)) {
                try { exec(j, dir, alt, g); err = null; break }
                catch (e: Exception) { err = e; if (j.gen != g || j.state != 1) return@execute }
            }
            if (j.gen != g || j.state != 1) return@execute
            if (err != null) {
                val m = err.message ?: ""
                val line = m.lines().lastOrNull { it.contains("ERROR") } ?: m.lines().lastOrNull { it.isNotBlank() } ?: "خطأ غير معروف"
                val friendly = when {
                    line.contains("Unsupported URL", true) -> "الرابط غير مدعوم"
                    line.contains("Sign in", true) || line.contains("confirm you", true) -> "المنصة تطلب تسجيل الدخول أو تحقق بشري"
                    line.contains("resolve", true) || line.contains("Unable to download webpage", true) -> "تحقق من اتصال الإنترنت"
                    line.contains("private", true) || line.contains("unavailable", true) -> "الفيديو خاص أو غير متاح"
                    else -> "فشل التحميل"
                }
                ui.post { j.state = 4; j.bar.isIndeterminate = false
                    j.status.setTextColor(NEON[1]); j.status.text = "❌ $friendly\n" + line.replace("ERROR:", "").trim().take(110)
                    j.pause.isEnabled = false; nm.cancel(j.n); refreshService() }
                return@execute
            }
            try { save(dir) } catch (e: Exception) { ui.post { j.status.text = "❌ تعذر الحفظ: " + (e.message ?: "").take(80) }; return@execute }
            ui.post { j.state = 3; j.bar.isIndeterminate = false; j.bar.progress = 100
                j.status.setTextColor(NEON[2]); j.status.text = "✔ تم الحفظ في Download/IBRA_Downloader"
                j.pause.isEnabled = false; notif(j, 100, true); beep(ToneGenerator.TONE_CDMA_CONFIRM); refreshService() }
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
