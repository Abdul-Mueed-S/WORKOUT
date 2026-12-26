package com.evu.workout

import android.content.Context
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.app.Activity
import androidx.core.widget.doAfterTextChanged

class MainActivity : Activity() {

    private var timer: CountDownTimer? = null
    private var day = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        listOf(R.id.btnDay1, R.id.btnDay2, R.id.btnDay3).forEachIndexed { index, id ->
            findViewById<Button>(id).setOnClickListener { showDay(index) }
        }
        showDay(savedInstanceState?.getInt("day") ?: 0)
    }

    private fun showDay(index: Int) {
        day = index
        findViewById<TextView>(R.id.tvTitle).text =
            listOf("Day 1: Push", "Day 2: Pull", "Day 3: Upper body")[index]

        val list = findViewById<LinearLayout>(R.id.exerciseList)
        list.removeAllViews()
        val prefs = getSharedPreferences("log", Context.MODE_PRIVATE)

        workoutDays[index].forEach { ex ->
            val item = layoutInflater.inflate(R.layout.item_exercise, list, false)
            item.findViewById<TextView>(R.id.tvName).text = ex.name
            item.findViewById<TextView>(R.id.tvDetail).text =
                "${ex.sets} sets × ${ex.reps}  •  rest ${ex.rest}s"

            val key = "$index-${ex.name}"
            val log = item.findViewById<EditText>(R.id.etLog)
            log.setText(prefs.getString(key, ""))
            log.doAfterTextChanged { prefs.edit().putString(key, it.toString()).apply() }

            item.findViewById<Button>(R.id.btnRest).setOnClickListener { startRest(ex.rest) }
            list.addView(item)
        }
    }

    private fun startRest(seconds: Int) {
        val tv = findViewById<TextView>(R.id.tvTimer)
        timer?.cancel()
        timer = object : CountDownTimer(seconds * 1000L, 1000L) {
            override fun onTick(ms: Long) {
                tv.text = "Rest: ${(ms + 999) / 1000}s"
            }
            override fun onFinish() {
                tv.text = "Go! Next set"
            }
        }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("day", day)
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}