package com.unnebulous.consultapronta.utils.extensions

import android.content.Context
import com.google.firebase.Timestamp
import com.unnebulous.consultapronta.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime

fun LocalDateTime.toBrazillianFullDateAndTime(context: Context): String {
	val month = when (this.month) {
		Month.JANUARY -> context.getString(R.string.jan)
		Month.FEBRUARY -> context.getString(R.string.fev)
		Month.MARCH -> context.getString(R.string.mar)
		Month.APRIL -> context.getString(R.string.abr)
		Month.MAY -> context.getString(R.string.ma)
		Month.JUNE -> context.getString(R.string.jun)
		Month.JULY -> context.getString(R.string.jul)
		Month.AUGUST -> context.getString(R.string.ago)
		Month.SEPTEMBER -> context.getString(R.string.set)
		Month.OCTOBER -> context.getString(R.string.out)
		Month.NOVEMBER -> context.getString(R.string.nov)
		Month.DECEMBER -> context.getString(R.string.dez)
	}

	val hour = if (hour >= 10) {
		hour.toString()
	} else {
		context.getString(R.string.hour_format, hour)
	}

	val minute = if (minute >= 10) {
		minute.toString()
	} else {
		context.getString(R.string.minute_format, minute)
	}

	return context.getString(R.string.date_format, dayOfMonth, month, year, hour, minute)
}

fun LocalDateTime.toFirestoreTimestamp() =
	Timestamp(atZone(ZoneId.systemDefault()).toInstant())

fun LocalDate.toLocalDateTime(): LocalDateTime = LocalDateTime.of(this, LocalTime.MIDNIGHT)

fun LocalDate.toEpochMilli(): Long =
	ZonedDateTime
		.of(this.toLocalDateTime(), ZoneId.systemDefault())
		.toInstant()
		.toEpochMilli()
