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
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.widget.*
import java.time.LocalDate

class MainActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("log", MODE_PRIVATE) }
    private val tabs = listOf(R.id.btnDay1, R.id.btnDay2, R.id.btnDay3)
    private val titles = listOf("Upper A", "Upper B", "Upper C")
    private val labels = listOf("0.33", "0.66", "0.99")
    private var day = 0
    private val expanded = HashSet<String>()
    private var timer: CountDownTimer? = null
    private var restEnd = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.WorkoutTheme)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        savedInstanceState?.getStringArrayList("expanded")?.let { expanded.addAll(it) }

        tabs.forEachIndexed { i, id ->
            findViewById<Button>(id).setOnClickListener { showDay(i) }
        }

        val menu = findViewById<Toolbar>(R.id.toolbar).menu
        menu.add("Progress").apply {
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            setOnMenuItemClickListener { showProgress(); true }
        }
        menu.add("Export backup").setOnMenuItemClickListener { pickFile(true); true }
        menu.add("Restore backup").setOnMenuItemClickListener { pickFile(false); true }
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

        list.addView(warmupCard())

        workoutDays[day].forEach { ex ->
            val item = layoutInflater.inflate(R.layout.item_exercise, list, false)
            item.findViewById<TextView>(R.id.tvName).text = ex.name
            item.findViewById<TextView>(R.id.tvDetail).text =
                "Superset ${ex.pair}  •  ${ex.sets} sets × ${ex.reps}  •  rest ${ex.rest}s${previousLog(ex)}${overloadHint(prefs, ex)}"

            val name = item.findViewById<TextView>(R.id.tvName)
            collapsible("$day-${ex.name}", name, item.findViewById(R.id.body), ex.name)

            item.findViewById<Button>(R.id.btnVideo).setOnClickListener { openVideo(ex.name) }

            buildLogger(item.findViewById(R.id.body), prefs, day, ex) { added ->
                updateProgress()
                if (added) {
                    startRest(ex.rest * 1000L)
                    goToPartner(ex)
                } else stopRest()
            }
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

    // Tapping the header shows or hides the body
    private fun collapsible(key: String, header: TextView, body: View, title: String) {
        fun render() {
            val open = key in expanded
            body.visibility = if (open) View.VISIBLE else View.GONE
            header.text = (if (open) "▾ " else "▸ ") + title
        }
        header.minHeight = dp(48)
        header.gravity = Gravity.CENTER_VERTICAL
        header.setOnClickListener {
            if (!expanded.remove(key)) expanded.add(key)
            render()
        }
        render()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun warmupCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.card)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        val header = TextView(this).apply {
            textSize = 18f
            setTextColor(getColor(R.color.text))
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        warmups[day].forEach { (step, amount) ->
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            val label = TextView(this).apply {
                text = "$step: $amount"
                setTextColor(getColor(R.color.text))
            }
            val video = Button(this).apply {
                text = "▶ Video"
                setOnClickListener { openVideo(step) }
            }
            row.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(video)
            body.addView(row)
        }

        card.addView(header)
        card.addView(body)
        collapsible("$day-warmup", header, body, "Warm-up (5 min)")
        return card
    }

    // Superset flow: open and scroll to the paired exercise if it has sets left
    private fun goToPartner(ex: Exercise) {
        val partner = workoutDays[day].firstOrNull {
            it.pair == ex.pair && it != ex && prefs.getInt(doneKey(it), 0) < it.sets
        } ?: return
        expanded.remove("$day-${ex.name}")
        expanded.add("$day-${partner.name}")
        showDay(day)
        val list = findViewById<LinearLayout>(R.id.exerciseList)
        val position = workoutDays[day].indexOf(partner) + 1 // after the warm-up card
        list.post {
            (list.parent as ScrollView).smoothScrollTo(0, list.getChildAt(position).top)
        }
    }

    private fun pickFile(export: Boolean) {
        val action = if (export) Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT
        val intent = Intent(action).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(if (export) "application/json" else "*/*")
        if (export) intent.putExtra(Intent.EXTRA_TITLE, "workout-backup-${LocalDate.now()}.json")
        startActivityForResult(intent, if (export) 1 else 2)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        if (requestCode == 1) exportBackup(prefs, uri)
        else AlertDialog.Builder(this)
            .setMessage("Restoring replaces all current data. Continue?")
            .setPositiveButton("Restore") { _, _ ->
                if (restoreBackup(prefs, uri)) showDay(day)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun previousLog(ex: Exercise): String {
        val suffix = "-$day-${ex.name}"
        val today = "hist-${LocalDate.now()}"
        val key = prefs.all.keys
            .filter { it.startsWith("hist-") && it.endsWith(suffix) && !it.startsWith(today) }
            .maxOrNull() ?: return ""
        return "\nLast time (${key.substring(5, 15)}): ${prefs.getString(key, "")}"
    }

    private fun showProgress() {
        // Keys look like done-2026-12-26-0-Exercise name
        val sessions = prefs.all
            .filterKeys { it.startsWith("done-") }
            .entries
            .groupBy({ it.key.substring(5, 17) }, { it.value as Int })
            .mapValues { it.value.sum() }
            .filterValues { it > 0 }

        val today = LocalDate.now()
        val monday = today.minusDays(today.dayOfWeek.value - 1L).toString()
        val thisWeek = sessions.keys.count { it.substring(0, 10) >= monday }

        val history = sessions.keys.sortedDescending().take(10).joinToString("\n") { key ->
            val d = key.substring(11).toInt()
            "${key.substring(0, 10)}  •  ${labels[d]}  •  ${sessions[key]}/${workoutDays[d].sumOf { it.sets }} sets"
        }

        AlertDialog.Builder(this)
            .setTitle("Your progress")
            .setMessage(
                "This week: $thisWeek of 3 sessions\n" +
                        "All sessions: ${sessions.size}\n" +
                        "Total sets: ${sessions.values.sum()}\n\n" +
                        "Recent sessions\n" + history.ifEmpty { "None yet. Finish a set to start." }
            )
            .setPositiveButton("OK", null)
            .show()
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
                workoutDays[day].forEach {
                    val id = "${LocalDate.now()}-$day-${it.name}"
                    edit.remove("done-$id").remove("sets-$id").remove("hist-$id")
                }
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
        outState.putStringArrayList("expanded", ArrayList(expanded))
        outState.putLong("restEnd", restEnd)
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}