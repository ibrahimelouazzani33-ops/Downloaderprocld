package com.ibra.downloader

import android.Manifest
import android.app.*
import android.content.*
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.*
import android.provider.MediaStore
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

class NeonView(c: Context) : View(c) {
    class P(var x: Float, var y: Float, val v: Float, val s: Float, val t: Int, val col: Int, var r: Float)
    private val ps = List(28) {
        P(Random.nextFloat() * 1080, Random.nextFloat() * 2200, 0.6f + Random.nextFloat() * 1.6f,
            16f + Random.nextFloat() * 36f, Random.nextInt(3), NEON.random(), Random.nextFloat() * 6f)
    }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f }
    override fun onDraw(cv: Canvas) {
        cv.drawColor(0xFF05010F.toInt())
        for (q in ps) {
            q.y -= q.v; q.r += 0.012f
            if (q.y < -100) { q.y = height + 100f; q.x = Random.nextFloat() * width }
            p.color = q.col; p.setShadowLayer(20f, 0f, 0f, q.col)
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
            repeat(60) { val a = Random.nextFloat() * 6.283f; val sp0 = 2f + Random.nextFloat() * 8f
                sp.add(S(cx, cy, Math.cos(a.toDouble()).toFloat() * sp0, Math.sin(a.toDouble()).toFloat() * sp0, 1f, col)) }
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
    val pid = "ibra$n"; var state = 0
    lateinit var bar: ProgressBar; lateinit var status: TextView; lateinit var pause: Button
}

class MainActivity : Activity() {
    private val pool = Executors.newFixedThreadPool(10)
    private val ui = Handler(Looper.getMainLooper())
    private var counter = 0; private var muted = false; private var ready = false
    private val tone by lazy { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }
    private lateinit var root: FrameLayout; private lateinit var list: LinearLayout
    private lateinit var input: EditText; private lateinit var quality: Spinner
    private lateinit var nm: NotificationManager

    private fun beep(t: Int = ToneGenerator.TONE_PROP_BEEP) { if (!muted) try { tone.startTone(t, 120) } catch (_: Exception) {} }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun btn(t: String, col: Int, f: () -> Unit) = Button(this).apply {
        text = t; setTextColor(Color.BLACK); setBackgroundColor(col); setOnClickListener { beep(); f() }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW))
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        root = FrameLayout(this); root.addView(NeonView(this))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(40), dp(14), dp(14)) }
        col.addView(TextView(this).apply { text = "🚀 IBRA DOWNLOADER PRO v2.0"; textSize = 22f
            setTextColor(NEON[0]); setShadowLayer(18f, 0f, 0f, NEON[0]); gravity = Gravity.CENTER })
        input = EditText(this).apply { hint = "الصق حتى 10 روابط (رابط في كل سطر)"; setHintTextColor(0x88FFFFFF.toInt())
            setTextColor(Color.WHITE); setBackgroundColor(0x33FFFFFF); minLines = 4; gravity = Gravity.TOP }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val row = LinearLayout(this)
        row.addView(btn("📋 لصق", NEON[2]) {
            val cm = getSystemService(ClipboardManager::class.java)
            val t = cm.primaryClip?.getItemAt(0)?.text
            if (!t.isNullOrBlank()) input.append((if (input.text.isEmpty()) "" else "\n") + t)
        })
        quality = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
            listOf("أعلى جودة (4K)", "1080p", "720p", "MP3")) }
        row.addView(quality, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(btn("🔊", NEON[3]) { muted = !muted })
        col.addView(row)
        col.addView(btn("⬇ تحميل الكل", NEON[1]) { startAll() })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(ScrollView(this).apply { addView(list) })
        root.addView(col); setContentView(root)

        pool.execute { try { YoutubeDL.getInstance().init(application); FFmpeg.getInstance().init(application); ready = true }
            catch (e: Exception) { ui.post { Toast.makeText(this, "Init error: ${e.message}", Toast.LENGTH_LONG).show() } } }

        AlertDialog.Builder(this).setTitle("IBRA DOWNLOADER PRO")
            .setMessage("إبراهيم الوزاني كيسلم عليك ، تبرع ليا معا راسك").setCancelable(false)
            .setPositiveButton("مرحبا بسلامك اخي ابراهيم وشكرا") { _, _ ->
                val fw = FireworksView(this); root.addView(fw)
                beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD)
                ui.postDelayed({ beep(ToneGenerator.TONE_CDMA_CONFIRM) }, 700)
                ui.postDelayed({ root.removeView(fw) }, 6500)
            }.show()
    }

    private fun startAll() {
        if (!ready) { Toast.makeText(this, "جاري التهيئة... أعد المحاولة بعد ثوان", Toast.LENGTH_SHORT).show(); return }
        val urls = input.text.lines().map { it.trim() }.filter { it.startsWith("http") }.take(10)
        if (urls.isEmpty()) { Toast.makeText(this, "لا توجد روابط صالحة", Toast.LENGTH_SHORT).show(); return }
        input.setText("")
        urls.forEach { addJob(Job(it, ++counter)) }
    }

    private fun addJob(j: Job) {
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0x44000000)
            setPadding(dp(10), dp(8), dp(10), dp(8)) }
        card.addView(TextView(this).apply { text = j.url; setTextColor(Color.WHITE); maxLines = 1 })
        j.bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); card.addView(j.bar)
        j.status = TextView(this).apply { text = "..."; setTextColor(NEON[0]) }; card.addView(j.status)
        val r = LinearLayout(this)
        j.pause = btn("⏸ إيقاف", NEON[3]) {
            if (j.state == 1) { j.state = 2; YoutubeDL.getInstance().destroyProcessById(j.pid); j.pause.text = "▶ استئناف"; j.status.text = "متوقف" }
            else if (j.state == 2) { j.pause.text = "⏸ إيقاف"; run(j) }
        }
        r.addView(j.pause)
        r.addView(btn("✖ إلغاء", NEON[1]) {
            j.state = 4; YoutubeDL.getInstance().destroyProcessById(j.pid); nm.cancel(j.n)
            File(getExternalFilesDir(null), "dl/${j.pid}").deleteRecursively(); j.status.text = "أُلغي"
        })
        card.addView(r)
        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        run(j)
    }

    private fun notif(j: Job, p: Int, done: Boolean) {
        val nb = Notification.Builder(this, "dl").setContentTitle("IBRA Downloader").setOnlyAlertOnce(true)
        if (done) nb.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentText("اكتمل التحميل ✔")
        else nb.setSmallIcon(android.R.drawable.stat_sys_download).setContentText("$p%").setProgress(100, p, false).setOngoing(true)
        nm.notify(j.n, nb.build())
    }

    private fun run(j: Job) {
        j.state = 1
        pool.execute {
            try {
                val dir = File(getExternalFilesDir(null), "dl/${j.pid}").apply { mkdirs() }
                val r = YoutubeDLRequest(j.url)
                r.addOption("-o", dir.absolutePath + "/%(title).80s.%(ext)s")
                r.addOption("--no-mtime"); r.addOption("--no-playlist"); r.addOption("-c")
                when (quality.selectedItemPosition) {
                    0 -> r.addOption("-f", "bv*+ba/b")
                    1 -> r.addOption("-f", "bv*[height<=1080]+ba/b[height<=1080]/b")
                    2 -> r.addOption("-f", "bv*[height<=720]+ba/b[height<=720]/b")
                    else -> { r.addOption("-x"); r.addOption("--audio-format", "mp3") }
                }
                YoutubeDL.getInstance().execute(r, j.pid) { pr, _, line ->
                    val sp = Regex("at\\s+(\\S+/s)").find(line)?.groupValues?.get(1) ?: ""
                    ui.post { if (j.state == 1) { j.bar.progress = pr.toInt(); j.status.text = "${pr.toInt()}%  $sp"; notif(j, pr.toInt(), false) } }
                }
                if (j.state != 1) return@execute
                save(dir)
                ui.post { j.state = 3; j.bar.progress = 100; j.status.text = "✔ تم الحفظ في Download/IBRA_Downloader"
                    j.pause.isEnabled = false; notif(j, 100, true); beep(ToneGenerator.TONE_CDMA_CONFIRM) }
            } catch (e: Exception) {
                if (j.state == 1) ui.post { j.state = 4; j.status.text = "❌ " + (e.message ?: "خطأ").take(120); nm.cancel(j.n) }
            }
        }
    }

    private fun save(dir: File) {
        dir.listFiles()?.filter { !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }?.forEach { f ->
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
