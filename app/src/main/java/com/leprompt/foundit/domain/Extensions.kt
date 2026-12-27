package com.leprompt.foundit.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

val CAMPUS_DOMAINS = listOf("students.uii.ac.id", "uii.ac.id")

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@([A-Za-z0-9.-]+)$")

/** Extension function: email hanya valid jika berdomain kampus. */
fun String?.isCampusEmail(): Boolean {
    val domain = this?.trim()?.let { EMAIL_REGEX.matchEntire(it) }?.groupValues?.get(1)
        ?: return false
    return domain.lowercase() in CAMPUS_DOMAINS
}

/** "rani.pratiwi@students.uii.ac.id" → "Rani Pratiwi". */
fun String.nameFromEmail(): String =
    substringBefore("@")
        .split('.', '_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.titlecase(Locale.ROOT) } }
        .ifBlank { "Pengguna" }

private val ID: Locale = Locale.forLanguageTag("id-ID")

/** Waktu relatif ringkas: "Baru saja", "5 mnt", "3 jam", "Kemarin", "12 Des". */
fun Long.toRelativeTime(now: Long = System.currentTimeMillis()): String {
    val diff = now - this
    return when {
        diff < TimeUnit.MINUTES.toMillis(1) -> "Baru saja"
        diff < TimeUnit.HOURS.toMillis(1) -> "${TimeUnit.MILLISECONDS.toMinutes(diff)} mnt lalu"
        diff < TimeUnit.DAYS.toMillis(1) -> "${TimeUnit.MILLISECONDS.toHours(diff)} jam lalu"
        diff < TimeUnit.DAYS.toMillis(2) -> "Kemarin"
        diff < TimeUnit.DAYS.toMillis(7) -> "${TimeUnit.MILLISECONDS.toDays(diff)} hari lalu"
        else -> SimpleDateFormat("d MMM", ID).format(this)
    }
}

fun Long.toFullDate(): String = SimpleDateFormat("EEEE, d MMMM yyyy · HH.mm", ID).format(this)

fun Long.toShortDate(): String = SimpleDateFormat("d MMM yyyy", ID).format(this)

fun Long.toClock(): String = SimpleDateFormat("HH.mm", ID).format(this)

fun Long.startOfDay(): Long = Calendar.getInstance().apply {
    timeInMillis = this@startOfDay
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis
