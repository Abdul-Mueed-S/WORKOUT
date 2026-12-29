package com.evu.workout

import android.app.Activity
import android.app.AlertDialog
import android.content.SharedPreferences
import android.net.Uri
import android.widget.Toast
import org.json.JSONObject
import java.time.LocalDate

private data class LoggedSet(val kg: Double, val reps: Int)

private val pattern = Regex("""(?:(\d+(?:\.\d+)?)kg|BW)×(\d+)""")

private fun parse(text: String) = pattern.findAll(text)
    .map { LoggedSet(it.groupValues[1].toDoubleOrNull() ?: 0.0, it.groupValues[2].toInt()) }
    .toList()

// Logged sets for one exercise, keyed by date (and session tab)
private fun history(prefs: SharedPreferences, name: String) = prefs.all.keys
    .filter { it.startsWith("hist-") && it.substring(18) == name }
    .sorted()
    .map { it.substring(5, 15) to parse(prefs.getString(it, "")!!) }
    .filter { it.second.isNotEmpty() }

fun overloadHint(prefs: SharedPreferences, ex: Exercise): String {
    val today = LocalDate.now().toString()
    val last = history(prefs, ex.name).lastOrNull { it.first < today }?.second ?: return ""
    val top = ex.reps.substringAfter("-", "").takeWhile { it.isDigit() }.toIntOrNull()
    return when {
        top == null -> "\n💡 Beat ${last.maxOf { it.reps }} reps"
        last.size >= ex.sets && last.all { it.reps >= top } -> "\n💡 Add a little weight today"
        else -> "\n💡 Same weight, aim for more reps (up to $top)"
    }
}

fun Activity.showRecords(prefs: SharedPreferences, ex: Exercise) {
    val days = history(prefs, ex.name)
    val message = if (days.isEmpty()) "No sets logged yet." else {
        val all = days.flatMap { it.second }
        val weighted = all.any { it.kg > 0 }
        val best = all.maxWith(compareBy<LoggedSet> { it.kg }.thenBy { it.reps })
        // Estimated one-rep max (Epley) for weights, reps for bodyweight
        fun score(s: LoggedSet) = if (weighted) s.kg * (1 + s.reps / 30.0) else s.reps.toDouble()
        val points = days.takeLast(8).map { (date, sets) -> date to sets.maxOf { score(it) } }
        val max = points.maxOf { it.second }.coerceAtLeast(1.0)
        val chart = points.joinToString("\n") { (date, value) ->
            "${date.substring(5)}  ${"▇".repeat((value / max * 12).toInt().coerceAtLeast(1))} ${value.toInt()}"
        }
        val record = if (weighted) "${best.kg} kg × ${best.reps}" else "${best.reps} reps"
        "Best set: $record\n\n" +
                (if (weighted) "Estimated 1-rep max (kg)" else "Most reps") + "\n" + chart
    }
    AlertDialog.Builder(this).setTitle(ex.name).setMessage(message)
        .setPositiveButton("OK", null).show()
}

fun Activity.exportBackup(prefs: SharedPreferences, uri: Uri) {
    try {
        val json = JSONObject()
        prefs.all.forEach { (key, value) -> json.put(key, value) }
        contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toString().toByteArray()) }
        Toast.makeText(this, "Backup saved", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(this, "Backup failed", Toast.LENGTH_LONG).show()
    }
}

fun Activity.restoreBackup(prefs: SharedPreferences, uri: Uri): Boolean {
    return try {
        val json = JSONObject(contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() })
        val edit = prefs.edit().clear()
        json.keys().forEach { key ->
            when (val value = json.get(key)) {
                is Int -> edit.putInt(key, value)
                is String -> edit.putString(key, value)
            }
        }
        edit.apply()
        Toast.makeText(this, "Backup restored", Toast.LENGTH_SHORT).show()
        true
    } catch (e: Exception) {
        Toast.makeText(this, "Not a valid backup file", Toast.LENGTH_LONG).show()
        false
    }
}