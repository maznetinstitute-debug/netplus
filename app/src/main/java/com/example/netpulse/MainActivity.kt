package com.example.netpulse

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var cm: ConnectivityManager
    private lateinit var status: TextView
    private lateinit var down: TextView
    private lateinit var up: TextView
    private lateinit var history: TextView
    private lateinit var graph: TrafficGraph
    private var lastRx = -1L
    private var lastTx = -1L
    private var lastTime = 0L
    private var previous: String? = null
    private val events = ArrayDeque<String>()
    private val tick = object : Runnable {
        override fun run() { sample(); handler.postDelayed(this, 1000) }
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()
    private fun label(s: String, size: Float, color: Int = Color.WHITE): TextView = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); setPadding(0, dp(5), 0, dp(5))
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cm = getSystemService(ConnectivityManager::class.java)
        val scroll = ScrollView(this).apply { setBackgroundColor(0xff101827.toInt()) }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20),dp(32),dp(20),dp(24)); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        scroll.addView(root)
        root.addView(label("NetPulse", 32f).apply { setTypeface(typeface, android.graphics.Typeface.BOLD) })
        root.addView(label("داشبورد اتصال و مصرف شبکه", 16f, 0xff9caec6.toInt()))
        status = label("در حال بررسی اتصال…", 20f); root.addView(status)
        down = label("دریافت: —", 20f); root.addView(down)
        up = label("ارسال: —", 20f); root.addView(up)
        root.addView(label("نمودار نرخ دریافت (۳۰ ثانیه اخیر)", 15f, 0xff9caec6.toInt()))
        graph = TrafficGraph(this); root.addView(graph, LinearLayout.LayoutParams(-1, dp(150)))
        root.addView(label("تاریخچه تغییر اتصال", 20f))
        history = label("", 15f, 0xffc7d5e8.toInt()); root.addView(history)
        root.addView(Button(this).apply { text = "پاک کردن تاریخچه"; setOnClickListener { events.clear(); renderHistory() } })
        root.addView(label("نرخ‌ها بر اساس شمارنده‌های کل دستگاه هستند؛ فقط هنگام باز بودن برنامه به‌روز می‌شوند. این ابزار آنتی‌ویروس نیست.", 13f, 0xff9caec6.toInt()))
        setContentView(scroll)
    }
    override fun onStart() { super.onStart(); lastTime = 0; handler.post(tick) }
    override fun onStop() { handler.removeCallbacks(tick); super.onStop() }
    private fun renderHistory() { history.text = if (events.isEmpty()) "رویدادی ثبت نشده" else events.joinToString("\n") }
    private fun sample() {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val state = when {
            caps == null -> "قطع"
            !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> "شبکه محلی"
            !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> "اینترنت تأیید نشده"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "وای‌فای"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "داده همراه"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "اترنت"
            else -> "متصل"
        }
        status.text = "وضعیت: $state"
        status.setTextColor(if (state == "قطع") 0xffff7979.toInt() else 0xff60d9b2.toInt())
        if (previous != state) {
            val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            events.addFirst("$time  •  $state"); while (events.size > 20) events.removeLast()
            previous = state; renderHistory()
        }
        val rx = TrafficStats.getTotalRxBytes(); val tx = TrafficStats.getTotalTxBytes(); val now = SystemClock.elapsedRealtime()
        if (lastTime > 0 && rx >= lastRx && tx >= lastTx && lastRx >= 0 && lastTx >= 0 && now > lastTime) {
            val seconds = (now - lastTime) / 1000.0
            val r = (rx - lastRx) / seconds; val t = (tx - lastTx) / seconds
            down.text = "دریافت: ${formatRate(r)}"; up.text = "ارسال: ${formatRate(t)}"; graph.add(r)
        } else { down.text = "دریافت: —"; up.text = "ارسال: —" }
        lastRx = rx; lastTx = tx; lastTime = now
    }
    private fun formatRate(bytes: Double): String = when {
        bytes >= 1048576 -> String.format(Locale.US, "%.2f MiB/s", bytes / 1048576)
        bytes >= 1024 -> String.format(Locale.US, "%.1f KiB/s", bytes / 1024)
        else -> String.format(Locale.US, "%.0f B/s", bytes)
    }
}

class TrafficGraph(context: android.content.Context) : View(context) {
    private val values = ArrayDeque<Double>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun add(value: Double) { values.addLast(value.coerceAtLeast(0.0)); while (values.size > 30) values.removeFirst(); invalidate() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xff19263a.toInt())
        paint.color = 0xff33455f.toInt(); paint.strokeWidth = 1f
        for (i in 1..3) { val y = height * i / 4f; canvas.drawLine(0f,y,width.toFloat(),y,paint) }
        val max = (values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
        paint.color = 0xff53c6ff.toInt(); paint.strokeWidth = 3f
        var px = 0f; var py = height.toFloat()
        values.forEachIndexed { i, v ->
            val x = width * i / 29f; val y = (height - 8 - (height - 16) * v / max).toFloat()
            if (i > 0) canvas.drawLine(px,py,x,y,paint)
            px = x; py = y
        }
    }
}
