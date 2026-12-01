package com.unnebulous.consultapronta.utils.extensions

import android.content.Context
import com.google.firebase.Timestamp
import com.unnebulous.consultapronta.R
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

fun Timestamp.toSimpleDate(context: Context): String {
	val date = toDate()
	val locale = Locale.forLanguageTag(context.getString(R.string.language_tag))

	return SimpleDateFormat(context.getString(R.string.pattern2), locale).format(date)
}

fun Timestamp.toISODate(context: Context): String {
	val date = toDate()
	val locale = Locale.forLanguageTag(context.getString(R.string.language_tag))

	return SimpleDateFormat(context.getString(R.string.pattern3), locale).format(date)
}

fun Timestamp.diffSeconds(other: Timestamp) = abs(seconds - other.seconds)

fun Timestamp.diffDays(other: Timestamp) = diffSeconds(other) / (24 * 3600)

fun Timestamp.toBrazilianLocale(context: Context): String {
	val date = toDate()
	val locale = Locale.forLanguageTag(context.getString(R.string.language_tag))

	return SimpleDateFormat(context.getString(R.string.pattern1), locale).format(date)
}

fun Timestamp.toLocalDateTime(): LocalDateTime =
	toDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()