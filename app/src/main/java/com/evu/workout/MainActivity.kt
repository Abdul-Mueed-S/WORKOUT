package com.evu.workout

import android.app.Activity
import android.content.ActivityNotFoundException
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import java.time.LocalDate

class MainActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("log", MODE_PRIVATE) }
    private val tabs = listOf(R.id.btnDay1, R.id.btnDay2, R.id.btnDay3)
    private val titles = listOf("Push", "Pull", "Upper body")
    private val labels = listOf("0.33", "0.66", "0.99")
    private var day = 0
    private var timer: CountDownTimer? = null
    private var restEnd = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.WorkoutTheme)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        removeOldSets()

        tabs.forEachIndexed { i, id ->
            findViewById<Button>(id).setOnClickListener { showDay(i) }
        }

        val menu = findViewById<Toolbar>(R.id.toolbar).menu
        menu.add("Training tips").setOnMenuItemClickListener { showTips(); true }
        menu.add("Share this day").setOnMenuItemClickListener { shareDay(); true }
        menu.add("Reset today’s sets").setOnMenuItemClickListener { confirmReset(); true }

        findViewById<View>(R.id.timerBar).setOnClickListener { stopRest() }

        showDay(savedInstanceState?.getInt("day") ?: prefs.getInt("lastDay", 0))
        val end = savedInstanceState?.getLong("restEnd") ?: 0L
        if (end > SystemClock.elapsedRealtime()) startRest(end - SystemClock.elapsedRealtime())
    }

    // Refresh when returning, so set counts reset on a new date
    override fun onRestart() {
        super.onRestart()
        showDay(day)
    }

    // Delete set counts from earlier dates so storage doesn't keep growing
    private fun removeOldSets() {
        val today = "done-${LocalDate.now()}"
        val edit = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith("done-") && !it.startsWith(today) }
            .forEach { edit.remove(it) }
        edit.apply()
    }

    private fun doneKey(ex: Exercise) = "done-${LocalDate.now()}-$day-${ex.name}"

    private fun showDay(index: Int) {
        day = index
        prefs.edit().putInt("lastDay", index).apply()

        tabs.forEachIndexed { i, id ->
            val b = findViewById<Button>(id)
            b.backgroundTintList = ColorStateList.valueOf(getColor(if (i == day) R.color.accent else R.color.card))
            b.setTextColor(getColor(if (i == day) R.color.on_accent else R.color.text))
        }
        findViewById<TextView>(R.id.tvTitle).text = "${labels[day]}: ${titles[day]}"

        val list = findViewById<LinearLayout>(R.id.exerciseList)
        list.removeAllViews()

        workoutDays[day].forEach { ex ->
            val item = layoutInflater.inflate(R.layout.item_exercise, list, false)
            item.findViewById<TextView>(R.id.tvName).text = ex.name
            item.findViewById<TextView>(R.id.tvDetail).text =
                "${ex.sets} sets × ${ex.reps}  •  rest ${ex.rest}s"

            item.findViewById<Button>(R.id.btnVideo).setOnClickListener { openVideo(ex.name) }

            val logKey = "$day-${ex.name}"
            val log = item.findViewById<EditText>(R.id.etLog)
            log.setText(prefs.getString(logKey, ""))
            log.doAfterTextChanged { prefs.edit().putString(logKey, it.toString()).apply() }

            val button = item.findViewById<Button>(R.id.btnSet)
            fun refresh() {
                val done = prefs.getInt(doneKey(ex), 0)
                button.isEnabled = done < ex.sets
                button.text = if (done < ex.sets) "Set done ($done/${ex.sets})" else "Completed ✓"
            }
            button.setOnClickListener {
                prefs.edit().putInt(doneKey(ex), prefs.getInt(doneKey(ex), 0) + 1).apply()
                refresh()
                updateProgress()
                startRest(ex.rest * 1000L)
            }
            refresh()
            list.addView(item)
        }
        updateProgress()
    }

    private fun updateProgress() {
        val total = workoutDays[day].sumOf { it.sets }
        val done = workoutDays[day].sumOf { prefs.getInt(doneKey(it), 0) }
        findViewById<ProgressBar>(R.id.progress).apply {
            max = total
            progress = done
        }
        findViewById<TextView>(R.id.tvProgress).text = "$done of $total sets done today"
    }

    private fun startRest(ms: Long) {
        val bar = findViewById<TextView>(R.id.timerBar)
        timer?.cancel()
        restEnd = SystemClock.elapsedRealtime() + ms
        bar.visibility = View.VISIBLE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        timer = object : CountDownTimer(ms, 250L) {
            override fun onTick(left: Long) {
                bar.text = "Rest ${(left + 999) / 1000}s  •  tap to skip"
            }
            override fun onFinish() {
                bar.text = "Go! Start your next set"
                bar.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }.start()
    }

    private fun stopRest() {
        timer?.cancel()
        restEnd = 0L
        findViewById<View>(R.id.timerBar).visibility = View.GONE
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // Opens a YouTube search for the exercise
    private fun openVideo(name: String) {
        val query = name.substringBefore(" (") + " exercise proper form"
        val url = "https://www.youtube.com/results?search_query=" + Uri.encode(query)
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No app found to open videos", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showTips() {
        AlertDialog.Builder(this)
            .setTitle("Training tips")
            .setMessage("Warm up for 5 minutes.\n\nStop a set when you can’t do another rep with good form.\n\nWithout a spotter, keep 1 rep left on barbell presses.\n\nWhen you reach the top of the rep range on all sets, add a little weight.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun shareDay() {
        val text = "${labels[day]}: ${titles[day]}\n" +
                workoutDays[day].joinToString("\n") { "• ${it.name}: ${it.sets} × ${it.reps}" }
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, "Share workout"))
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setMessage("Reset today’s completed sets for this day?")
            .setPositiveButton("Reset") { _, _ ->
                val edit = prefs.edit()
                workoutDays[day].forEach { edit.remove(doneKey(it)) }
                edit.apply()
                stopRest()
                showDay(day)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("day", day)
        outState.putLong("restEnd", restEnd)
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}