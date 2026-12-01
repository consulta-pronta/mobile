package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue

data class Report(
	override val id: String = "",
	val title: String = "",
	val professionals: List<String> = emptyList(),
	val removed_symptoms: List<String> = emptyList(),
	val period_start: Timestamp? = null,
	val period_end: Timestamp? = null,
	val created_at: Timestamp? = null,

	@get:Exclude
	val owner_id: String = ""

) : BaseDocument {
	object Fields {
		const val TITLE = "title"
		const val PROFESSIONALS = "professionals"
		const val REMOVED_SYMPTOMS = "removed_symptoms"
		const val PERIOD_START = "period_start"
		const val PERIOD_END = "period_end"
		const val CREATED_AT = "created_at"
	}

	suspend fun getSymptomsList(): List<Symptom> {
		if (period_start == null || period_end == null) {
			return emptyList()
		}

		return Symptom.getBetweenDates(
			period_start,
			period_end,
			deep = true
		).filter {
			!removed_symptoms.contains(it.id)
		}
	}

	data class FormData(
		var title: String = "",
		var professionals: List<String> = emptyList(),
		var removed_symptoms: List<String> = emptyList(),
		var period_start: Timestamp? = null,
		var period_end: Timestamp? = null
	) {
		fun toMap(): Map<String, Any?> = mapOf(
			Fields.TITLE to title,
			Fields.PROFESSIONALS to professionals,
			Fields.REMOVED_SYMPTOMS to removed_symptoms,
			Fields.PERIOD_START to period_start,
			Fields.PERIOD_END to period_end,
			Fields.CREATED_AT to FieldValue.serverTimestamp()
		)
	}

	companion object {
		const val COLLECTION_NAME = "reports"

		val collection get() = DatabaseManager.userCollection(COLLECTION_NAME)

		fun fromDocument(doc: DocumentSnapshot): Report? {
			if (!doc.exists()) return null

			return doc.toObject(Report::class.java)?.copy(
				id = doc.id,
				owner_id = doc.reference.parent.parent?.id.orEmpty()
			)
		}
	}
}
