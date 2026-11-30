package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.unnebulous.consultapronta.utils.extensions.mergedHistoric
import kotlinx.coroutines.tasks.await

data class Symptom(
	override val id: String = "",
	val title: String = "",
	val description: String = "",
	val date_time: Timestamp? = null,
	val place: String = "",
	val intensity: Int = 0,
	val created_at: Timestamp? = null
): BaseDocument {
	object Fields {
		const val TITLE = "title"
		const val DESCRIPTION = "description"
		const val DATE_TIME = "date_time"
		const val PLACE = "place"
		const val INTENSITY = "intensity"
		const val CREATED_AT = "created_at"
	}

	val historicCollection get() = collection.document(id).collection(HISTORIC_COLLECTION_NAME)

	suspend fun getHistoric(): List<Symptom> {
		val queryResult = historicCollection.get().await()
		return queryResult.documents.mapNotNull { fromDocument(it) }
	}

	fun toFormData() = FormData(
		title = title,
		description = description,
		date_time = date_time,
		place = place,
		intensity = intensity,
	)

	companion object {
		const val COLLECTION_NAME = "symptom"
		const val HISTORIC_COLLECTION_NAME = "historic"
		val collection get() = DatabaseManager.userCollection(COLLECTION_NAME)

		fun fromDocument(doc: DocumentSnapshot) = Symptom(
			id = doc.id,
			title = doc[Fields.TITLE].toString(),
			description = doc[Fields.DESCRIPTION].toString(),
			date_time = doc.getTimestamp(Fields.DATE_TIME),
			place = doc[Fields.PLACE].toString(),
			intensity = doc[Fields.INTENSITY].toString().toInt(),
			created_at = doc.getTimestamp(Fields.CREATED_AT),
		)

		suspend fun getBetweenDates(
			start: Timestamp,
			end: Timestamp,
			deep: Boolean = false
		): List<Symptom> {
			val queryResult = collection
				.whereGreaterThanOrEqualTo(Fields.DATE_TIME, start)
				.whereLessThanOrEqualTo(Fields.DATE_TIME, end)
				.get()
				.await()

			var list = queryResult.documents.map { fromDocument(it) }
			if (deep) { list = list.mergedHistoric() }

			return list.sortedByDescending { it.date_time }
		}

		data class FormData(
			val title: String,
			val description: String,
			val date_time: Timestamp?,
			val place: String,
			val intensity: Int,
		) {
			fun toMap(): Map<String, Any?> = mapOf(
				Fields.TITLE to title,
				Fields.DESCRIPTION to description,
				Fields.DATE_TIME to date_time,
				Fields.PLACE to place,
				Fields.INTENSITY to intensity,
				Fields.CREATED_AT to FieldValue.serverTimestamp(),
			)
		}
	}
}
