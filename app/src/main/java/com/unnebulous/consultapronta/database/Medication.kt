package com.unnebulous.consultapronta.database

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.getEnum
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale
import kotlinx.coroutines.tasks.await
import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class MedicationScheduledDose(
	val key: String,
	val time: String,
	var taken: Boolean
): Serializable

data class Medication(
	override val id: String = "",
	val name: String = "",
	val route: Utils.MedicationRoute? = null,
	val dose_value: Double = 0.0,
	val dose_unit: Utils.MedicationDoseUnit? = null,
	val frequency_value: Double = 0.0,
	val frequency_unit: Utils.MedicationFrequencyUnit? = null,
	val duration_days: Int = 0,
	val start_at: Timestamp? = null,
	val custom_instructions: String = "",
	val notes: String = "",
	val taken_dates: Map<String, Boolean> = emptyMap(),
	val registered_in: Timestamp? = null,
	val prescribed_by: String = "",
): BaseDocument, Serializable {

	object Fields {
		const val NAME = "name"
		const val ROUTE = "route"
		const val DOSE_VALUE = "dose_value"
		const val DOSE_UNIT = "dose_unit"
		const val FREQUENCY_VALUE = "frequency_value"
		const val FREQUENCY_UNIT = "frequency_unit"
		const val DURATION_DAYS = "duration_days"
		const val CUSTOM_INSTRUCTIONS = "custom_instructions"
		const val NOTES = "notes"
		const val TAKEN_DATES = "taken_dates"
		const val REGISTERED_IN = "registered_in"
	}
	val doseLogsCollection get() = collection.document(id).collection(DOSE_LOGS_COLLECTION)

	fun listenDoseLogs(
		selectedDate: String,
		onSuccess: (Map<String, Boolean>) -> Unit,
		onError: ((Exception) -> Unit)? = null
	): ListenerRegistration? {
		if (id.isBlank()) return null
		return try {
			val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
			val dayStart = dateFormat.parse(selectedDate) ?: Date()
			val calendar = Calendar.getInstance().apply {
				time = dayStart
				set(Calendar.HOUR_OF_DAY, 0)
				set(Calendar.MINUTE, 0)
				set(Calendar.SECOND, 0)
				set(Calendar.MILLISECOND, 0)
			}
			val startTime = Timestamp(calendar.time)
			calendar.add(Calendar.DAY_OF_YEAR, 1)
			val endTime = Timestamp(calendar.time)

			doseLogsCollection
				.whereGreaterThanOrEqualTo("scheduled_at", startTime)
				.whereLessThan("scheduled_at", endTime)
				.addSnapshotListener { snapshot, error ->
					if (error != null) {
						onError?.invoke(error)
						return@addSnapshotListener
					}
					val statuses = mutableMapOf<String, Boolean>()
					if (snapshot != null) {
						for (doc in snapshot.documents) {
							statuses[doc.id] = (doc.getString("status") == "taken")
						}
					}
					onSuccess(statuses)
				}
		} catch (e: Exception) {
			onError?.invoke(e)
			null
		}
	}

	suspend fun updateDoseLog(doseKey: String, taken: Boolean) {
		if (id.isBlank() || doseKey.isBlank()) return
		val doseRef = doseLogsCollection.document(doseKey)
		val timeMillis = parseISOKey(doseKey)
		val scheduledAt = if (timeMillis > 0) Timestamp(Date(timeMillis)) else Timestamp.now()

		if (taken) {
			val data = mapOf(
				"scheduled_at" to scheduledAt,
				"status" to "taken",
				"taken_at" to FieldValue.serverTimestamp()
			)
			doseRef.set(data).await()
		} else {
			doseRef.delete().await()
		}

		val legacyDateKey = try {
			val date = Date(timeMillis)
			SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date)
		} catch (e: Exception) {
			""
		}
		if (legacyDateKey.isNotBlank() && taken_dates.containsKey(legacyDateKey)) {
			try {
				collection.document(id).update("taken_dates.$legacyDateKey", FieldValue.delete()).await()
			} catch (e: Exception) {
				""
			}
		}
	}

	fun wasTakenOn(date: String) = taken_dates[date] ?: false

	fun hasLegacyDailyMark(selectedDate: String): Boolean {
		return taken_dates[selectedDate] == true || taken_dates["$selectedDate "] == true
	}

	private fun parseISOKey(key: String): Long {
		return try {
			val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
				timeZone = TimeZone.getTimeZone("UTC")
			}
			isoFormat.parse(key)?.time ?: 0L
		} catch (e: Exception) {
			0L
		}
	}

	fun getSchedule(
		selectedDate: String,
		doseStatuses: Map<String, Boolean> = emptyMap()
	): List<MedicationScheduledDose> {
		val start = start_at?.toDate() ?: return emptyList()
		if (frequency_value <= 0) return emptyList()

		val endCalendar = Calendar.getInstance()
		endCalendar.time = start
		endCalendar.add(Calendar.DAY_OF_YEAR, if (duration_days > 0) duration_days else 3650)
		val end = endCalendar.time

		val doses = mutableListOf<MedicationScheduledDose>()
		var current = start

		val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
			timeZone = TimeZone.getTimeZone("UTC")
		}
		val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
		val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
		val legacyFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.getDefault())

		val stepUnit = frequency_unit
		val stepVal = if (frequency_value > 0) frequency_value else 1.0

		while (current.before(end)) {
			val currentDateKey = dateFormat.format(current)
			if (currentDateKey == selectedDate) {
				val key = isoFormat.format(current)
				val legacyKey = legacyFormat.format(current)

				val taken = doseStatuses[key]
					?: doseStatuses[legacyKey]
					?: taken_dates[key]
					?: taken_dates[legacyKey]
					?: taken_dates[currentDateKey]
					?: false

				doses.add(MedicationScheduledDose(key = key, time = timeFormat.format(current), taken = taken))
			}
			val nextCalendar = Calendar.getInstance()
			nextCalendar.time = current
			val stepInt = stepVal.toInt().coerceAtLeast(1)
			when (stepUnit) {
				Utils.MedicationFrequencyUnit.MINUTO -> nextCalendar.add(Calendar.MINUTE, stepInt)
				Utils.MedicationFrequencyUnit.HORA -> nextCalendar.add(Calendar.HOUR_OF_DAY, stepInt)
				Utils.MedicationFrequencyUnit.DIA -> nextCalendar.add(Calendar.DAY_OF_YEAR, stepInt)
				Utils.MedicationFrequencyUnit.SEMANA -> nextCalendar.add(Calendar.WEEK_OF_YEAR, stepInt)
				Utils.MedicationFrequencyUnit.MES -> nextCalendar.add(Calendar.MONTH, stepInt)
				null -> nextCalendar.add(Calendar.HOUR_OF_DAY, stepInt)
			}
			val next = nextCalendar.time
			if (!next.after(current)) break
			current = next
		}

		if (doses.size == 1 && hasLegacyDailyMark(selectedDate) && !doses[0].taken) {
			doses[0].taken = true
		}

		return doses
	}

	fun getHighlightedDoseKey(
		doses: List<MedicationScheduledDose>,
		now: Long = System.currentTimeMillis()
	): String? {
		if (doses.isEmpty()) return null

		val upcomingUntaken = doses.firstOrNull { !it.taken && parseISOKey(it.key) >= now }
		if (upcomingUntaken != null) return upcomingUntaken.key

		val nextUntaken = doses.firstOrNull { !it.taken }
		if (nextUntaken != null) return nextUntaken.key

		val upcomingDose = doses.firstOrNull { parseISOKey(it.key) >= now }
		return upcomingDose?.key ?: doses.lastOrNull()?.key
	}

	fun getDoseHighlightLabel(
		dose: MedicationScheduledDose,
		now: Long = System.currentTimeMillis()
	): String {
		val doseTime = parseISOKey(dose.key)
		if (doseTime >= now) return "Próxima dose"
		return if (dose.taken) "Última dose" else "Dose pendente"
	}

	fun getDoseString(): String {
		val unitStr = dose_unit?.unit ?: ""
		val valInt = dose_value.toInt()
		val valStr = if (dose_value == valInt.toDouble()) valInt.toString() else dose_value.toString()
		return "$valStr $unitStr".trim()
	}

	fun getFrequencyString(): String {
		val unitStr = if (frequency_value.toInt() > 1) {
			frequency_unit?.plural?.lowercase() ?: ""
		} else {
			frequency_unit?.display?.lowercase() ?: ""
		}
		val valInt = frequency_value.toInt()
		val valStr = if (frequency_value == valInt.toDouble()) valInt.toString() else frequency_value.toString()
		return "$valStr $unitStr".trim()
	}

	fun getEndDate(): Date? {
		val start = start_at?.toDate() ?: return null
		if (duration_days <= 0) return null
		val calendar = Calendar.getInstance()
		calendar.time = start
		calendar.add(Calendar.DAY_OF_YEAR, duration_days)
		return calendar.time
	}

	fun getPeriodString(context: Context): String {
		val start = start_at ?: return "Não informado"
		val end = getEndDate() ?: return "Não informado"
		val calendar = Calendar.getInstance()
		calendar.time = end
		calendar.add(Calendar.DAY_OF_YEAR, -1)
		val lastDayTimestamp = Timestamp(calendar.time)

		return "${start.toBrazilianLocale(context)} até ${lastDayTimestamp.toBrazilianLocale(context)}"
	}

	companion object {
		const val DOSE_LOGS_COLLECTION = "dose_logs"
		const val COLLECTION_NAME = "medications"
		val collection get() = DatabaseManager.userCollection(COLLECTION_NAME)

		@Suppress("UNCHECKED_CAST")
		fun fromDocument(doc: DocumentSnapshot) = Medication(
			id = doc.id,
			name = doc[Fields.NAME].toString(),

			route = doc.getEnum<Utils.MedicationRoute>(Fields.ROUTE),
			dose_value = doc[Fields.DOSE_VALUE].toString().toDouble(),
			dose_unit = doc.getEnum<Utils.MedicationDoseUnit>(Fields.DOSE_UNIT),
			frequency_value = doc[Fields.FREQUENCY_VALUE].toString().toDouble(),
			frequency_unit = doc.getEnum<Utils.MedicationFrequencyUnit>(Fields.FREQUENCY_UNIT),
			duration_days = doc[Fields.DURATION_DAYS].toString().toInt(),
			start_at = doc.getTimestamp("start_at"),
			custom_instructions = doc[Fields.CUSTOM_INSTRUCTIONS].toString(),
			notes = doc[Fields.NOTES].toString(),

			taken_dates = (doc[Fields.TAKEN_DATES] as? Map<String, Boolean>)?: emptyMap(),
			registered_in = doc.getTimestamp(Fields.REGISTERED_IN),
		)

		data class FormData(
			val name: String,
			val route: Utils.MedicationRoute,
			val dose: Pair<Double, Utils.MedicationDoseUnit>,
			val frequency: Pair<Double, Utils.MedicationFrequencyUnit>,
			val duration_days: Int,
			val start_at: Timestamp? = null,
			val custom_instructions: String,
			val notes: String,
			val prescribed_by: String = "",
		) {
			fun toMap() = mapOf(
				Fields.NAME to name,
				Fields.ROUTE to route.toString().lowercase(),
				Fields.DOSE_VALUE to dose.first,
				Fields.DOSE_UNIT to dose.second.toString().lowercase(),
				Fields.FREQUENCY_VALUE to frequency.first,
				Fields.FREQUENCY_UNIT to frequency.second.toString().lowercase(),
				Fields.DURATION_DAYS to duration_days,
				Fields.CUSTOM_INSTRUCTIONS to custom_instructions,
				Fields.NOTES to notes,
				Fields.REGISTERED_IN to FieldValue.serverTimestamp(),
				"start_at" to (start_at ?: FieldValue.serverTimestamp()),
				"prescribed_by" to prescribed_by
			)
		}
	}
}