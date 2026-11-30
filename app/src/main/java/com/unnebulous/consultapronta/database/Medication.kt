package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.getEnum

data class Medication(
	override val id: String = "",
	val name: String = "",
	val route: Utils.MedicationRoute? = null,
	val dose_value: Double = 0.0,
	val dose_unit: Utils.MedicationDoseUnit? = null,
	val frequency_value: Double = 0.0,
	val frequency_unit: Utils.MedicationFrequencyUnit? = null,
	val duration_days: Int = 0,
	val custom_instructions: String = "",
	val notes: String = "",
	val taken_dates: Map<String, Boolean> = emptyMap(),
	val registered_in: Timestamp? = null,
): BaseDocument {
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

	fun wasTakenOn(date: String) = taken_dates[date]?: false

	companion object {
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
			val custom_instructions: String,
			val notes: String,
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
			)
		}
	}
}
