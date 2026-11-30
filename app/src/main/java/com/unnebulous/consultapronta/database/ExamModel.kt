package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.getEnum

data class ExamModel(
	override val id: String = "",
	val name: String = "",
	val category: Utils.ExamCategory? = null,
	val type: String = "",
	val place: String = "",
	val date: Timestamp? = null,
	val status: Utils.ExamStatus? = null,
): BaseDocument {
	object Fields {
		const val NAME = "name"
		const val CATEGORY = "category"
		const val TYPE = "type"
		const val PLACE = "place"
		const val DATE = "date"
		const val STATUS = "status"
	}

	companion object {
		const val COLLECTION_NAME = "exams"
		val collection get() = DatabaseManager.userCollection(COLLECTION_NAME)

		fun fromDocument(doc: DocumentSnapshot) = ExamModel(
			id = doc.id,
			name = doc[Fields.NAME].toString(),
			category = doc.getEnum<Utils.ExamCategory>(Fields.CATEGORY),
			type = doc[Fields.TYPE].toString(),
			place = doc[Fields.PLACE].toString(),
			date = doc.getTimestamp(Fields.DATE),
			status = doc.getEnum<Utils.ExamStatus>(Fields.STATUS),
		)
	}
}
