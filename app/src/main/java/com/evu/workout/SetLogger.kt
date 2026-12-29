package com.evu.workout

import android.app.Activity
import android.app.AlertDialog
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.text.InputType
import android.view.View
import android.widget.*
import java.time.LocalDate

private val presets = listOf("2", "3", "4", "5", "6", "10", "20")

private fun number(v: Double) = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()

// Builds the weight, reps and set buttons for one exercise
fun Activity.buildLogger(
    box: LinearLayout,
    prefs: SharedPreferences,
    day: Int,
    ex: Exercise,
    onSetsChanged: (added: Boolean) -> Unit
) {
    val id = "$day-${ex.name}"
    val today = LocalDate.now()
    val weights = prefs.getString("w-$id", "")!!.split(",")
        .mapNotNull { it.toDoubleOrNull() }.toMutableList()
    var reps = prefs.getInt("r-$id", ex.reps.takeWhile { it.isDigit() }.toIntOrNull() ?: 10)

    fun label() = TextView(this).apply { setTextColor(getColor(R.color.text)) }
    fun row() = LinearLayout(this).also { box.addView(it) }
    fun LinearLayout.button(title: String) = Button(context).also {
        it.text = title
        it.isAllCaps = false
        addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    val total = label().apply { textSize = 18f }
    box.addView(total)
    box.addView(label().apply {
        text = "Hold a weight to add it, tap to remove it"
        setTextColor(getColor(R.color.muted))
    })

    val chips = mutableListOf<Pair<Button, String>>()
    fun renderWeights() {
        total.text =
            if (weights.isEmpty()) "Weight: none / bodyweight"
            else "Weight: ${number(weights.sum())} kg  (${weights.joinToString(" + ") { number(it) }})"
        chips.forEach { (button, preset) ->
            val count = weights.count {
                if (preset == "Custom") number(it) !in presets else number(it) == preset
            }
            button.text = if (count > 0) "$preset ×$count" else preset
            button.backgroundTintList = ColorStateList.valueOf(getColor(if (count > 0) R.color.accent else R.color.bg))
            button.setTextColor(getColor(if (count > 0) R.color.on_accent else R.color.text))
        }
        prefs.edit().putString("w-$id", weights.joinToString(",")).apply()
    }

    fun addCustom() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Weight in kg"
        }
        AlertDialog.Builder(this).setTitle("Custom weight").setView(input)
            .setPositiveButton("Add") { _, _ ->
                val value = input.text.toString().toDoubleOrNull()
                if (value != null && value > 0) {
                    weights.add(value)
                    renderWeights()
                }
            }
            .setNegativeButton("Cancel", null).show()
    }

    (presets + "Custom").chunked(4).forEach { group ->
        val line = row()
        group.forEach { preset ->
            val button = line.button(preset)
            chips.add(button to preset)
            button.setOnLongClickListener {
                if (preset == "Custom") addCustom()
                else {
                    weights.add(preset.toDouble())
                    renderWeights()
                }
                true
            }
            button.setOnClickListener {
                val index = weights.indexOfLast {
                    if (preset == "Custom") number(it) !in presets else number(it) == preset
                }
                if (index >= 0) weights.removeAt(index)
                renderWeights()
            }
        }
    }

    val repRow = row()
    val minus = repRow.button("−")
    val count = label().apply {
        gravity = android.view.Gravity.CENTER
        textSize = 18f
    }
    repRow.addView(count, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 2f))
    val plus = repRow.button("+")
    fun setReps(value: Int) {
        reps = value.coerceIn(1, 100)
        count.text = "$reps reps"
        prefs.edit().putInt("r-$id", reps).apply()
    }
    minus.setOnClickListener { setReps(reps - 1) }
    plus.setOnClickListener { setReps(reps + 1) }
    val quick = row()
    listOf(6, 8, 10, 12, 15, 20).forEach { n ->
        quick.button("$n").setOnClickListener { setReps(n) }
    }

    val logged = label()
    box.addView(logged)
    val actions = row()
    val undo = actions.button("Undo set")
    val done = actions.button("")

    val doneKey = "done-$today-$id"
    val setsKey = "sets-$today-$id"
    fun entries() = prefs.getString(setsKey, "")!!.split(", ").filter { it.isNotEmpty() }
    fun renderSets() {
        val n = prefs.getInt(doneKey, 0)
        logged.text = if (entries().isEmpty()) "" else "Today: ${entries().joinToString(", ")}"
        done.isEnabled = n < ex.sets
        done.text = if (n < ex.sets) "Log set ${n + 1}/${ex.sets}" else "Completed ✓"
        undo.visibility = if (n > 0) View.VISIBLE else View.GONE
    }
    fun save(list: List<String>, n: Int) {
        val text = list.joinToString(", ")
        val edit = prefs.edit().putInt(doneKey, n).putString(setsKey, text)
        if (text.isEmpty()) edit.remove("hist-$today-$id") else edit.putString("hist-$today-$id", text)
        edit.apply()
        renderSets()
    }
    done.setOnClickListener {
        val load = if (weights.isEmpty()) "BW" else "${number(weights.sum())}kg"
        save(entries() + "$load×$reps", prefs.getInt(doneKey, 0) + 1)
        onSetsChanged(true)
    }
    undo.setOnClickListener {
        save(entries().dropLast(1), (prefs.getInt(doneKey, 0) - 1).coerceAtLeast(0))
        onSetsChanged(false)
    }

    row().button("Records & chart").setOnClickListener { showRecords(prefs, ex) }

    renderWeights()
    setReps(reps)
    renderSets()
}