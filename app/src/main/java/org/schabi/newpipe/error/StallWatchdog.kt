package org.schabi.newpipe.error

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject

/**
 * Finds out WHY the screen freezes (for example when pressing Back): while the app is in the foreground a
 * background thread pings the main thread every 250 ms. If the ping is not answered for 1 s, it copies the
 * main thread's live stack (a few samples) into a small separate log (max 5 entries, stack text capped).
 * Shown at the end of drawer > Recent errors and included in "Copy all". Foreground only; stops when the app pauses.
 */
object StallWatchdog {
    private const val PREFS = "stall_log"
    private const val KEY = "items"
    private const val MAX_ENTRIES = 5
    private const val STALL_MS = 1000L
    private const val MAX_FRAMES = 30

    @Volatile private var running = false
    private var thread: Thread? = null
    private var lastTopFrame = ""
    private var lastRecorded = 0L

    @JvmStatic
    @Synchronized
    fun start(context: Context) {
        if (running) return
        running = true
        val app = context.applicationContext
        thread = Thread({ loop(app) }, "stall-watchdog").apply {
            isDaemon = true
            start()
        }
    }

    @JvmStatic
    @Synchronized
    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
    }

    private fun loop(app: Context) {
        val mainLooper = Looper.getMainLooper()
        val mainThread = mainLooper.thread
        val handler = Handler(mainLooper)
        try {
            while (running) {
                val ack = java.util.concurrent.atomic.AtomicBoolean(false)
                handler.post { ack.set(true) }
                val started = SystemClock.uptimeMillis()
                while (!ack.get() && running && SystemClock.uptimeMillis() - started < STALL_MS) {
                    Thread.sleep(50)
                }
                if (!ack.get() && running) {
                    // stalled for >= 1 s: take samples of what the main thread is doing
                    val samples = ArrayList<String>()
                    samples.add(format(mainThread.stackTrace))
                    var n = 0
                    while (!ack.get() && running && n < 3) {
                        Thread.sleep(400)
                        if (!ack.get()) samples.add(format(mainThread.stackTrace))
                        n++
                    }
                    while (!ack.get() && running && SystemClock.uptimeMillis() - started < 60_000) {
                        Thread.sleep(100)
                    }
                    val totalMs = SystemClock.uptimeMillis() - started
                    record(app, totalMs, samples)
                }
                Thread.sleep(250)
            }
        } catch (e: InterruptedException) {
            // stopped
        } catch (e: Throwable) {
            // diagnostics must never crash the app
        }
    }

    private fun format(stack: Array<StackTraceElement>): String =
        stack.take(MAX_FRAMES).joinToString("\n") { "  at $it" }

    @Synchronized
    private fun record(app: Context, totalMs: Long, samples: List<String>) {
        try {
            val top = samples.firstOrNull()?.lineSequence()?.firstOrNull().orEmpty()
            val now = System.currentTimeMillis()
            if (top == lastTopFrame && now - lastRecorded < 60_000) return // same stall, avoid flooding
            lastTopFrame = top
            lastRecorded = now
            val detail = samples.mapIndexed { i, s -> "sample ${i + 1}:\n$s" }.joinToString("\n\n").take(6000)
            val entry = JSONObject().put("t", now).put("ms", totalMs).put("d", detail)
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val old = JSONArray(prefs.getString(KEY, "[]"))
            val updated = JSONArray().put(entry)
            var i = 0
            while (i < old.length() && updated.length() < MAX_ENTRIES) {
                updated.put(old.get(i)); i++
            }
            prefs.edit().putString(KEY, updated.toString()).apply()
        } catch (ignored: Throwable) {
        }
    }

    /** Text for the Recent errors dialog / clipboard; empty if there were no stalls. */
    @JvmStatic
    fun report(context: Context, withDetail: Boolean): String = try {
        val arr = JSONArray(
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]")
        )
        if (arr.length() == 0) {
            ""
        } else {
            val sb = StringBuilder("\n\n==== UI stalls (screen frozen >= 1 s) ====")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val whenText = android.text.format.DateFormat.format("yyyy-MM-dd HH:mm:ss", java.util.Date(o.optLong("t")))
                sb.append("\n\n$whenText  froze for ${o.optLong("ms") / 1000.0}s")
                val d = o.optString("d")
                sb.append("\n").append(if (withDetail) d else d.lineSequence().take(4).joinToString("\n"))
            }
            sb.toString()
        }
    } catch (e: Exception) {
        ""
    }

    @JvmStatic
    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
