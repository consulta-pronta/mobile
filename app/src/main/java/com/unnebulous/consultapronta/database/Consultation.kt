package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.unnebulous.consultapronta.utils.extensions.getEnum

data class Consultation(
	override val id: String = "",
	val professional_id: String = "",
	val patient_id: String = "",
	val motivation: String = "",
	val details: String? = "",
	val date_time: Timestamp? = null,
	val hospital: String = "",
	val status: ConsultationStatus = ConsultationStatus.SOLICITADO_PACIENTE
): BaseDocument {
	object Fields {
		const val PROFESSIONAL_ID = "professional_id"
		const val PATIENT_ID = "patient_id"
		const val MOTIVATION = "motivation"
		const val DETAILS = "details"
		const val DATE_TIME = "date_time"
		const val HOSPITAL = "hospital"
		const val STATUS = "status"
	}
	companion object {
		const val COLLECTION_NAME = "consultation"
		val collection get() = DatabaseManager.userCollection(COLLECTION_NAME)

		enum class ConsultationStatus {
			SOLICITADO_PACIENTE, SOLICITADO_PROFISSIONAL, MARCADA, NEGADA
		}

		fun fromDocument(doc: DocumentSnapshot) = Consultation(
			id = doc.id,
			professional_id = doc[Fields.PROFESSIONAL_ID].toString(),
			patient_id = doc[Fields.PATIENT_ID].toString(),
			motivation = doc[Fields.MOTIVATION].toString(),
			details = doc[Fields.DETAILS].toString(),
			date_time = doc.getTimestamp(Fields.DATE_TIME),
			hospital = doc[Fields.HOSPITAL].toString(),
			status = doc.getEnum<ConsultationStatus>(Fields.STATUS)!!
		)

		data class FormData(
			val professional_id: String,
			val patient_id: String,
			val motivation: String,
			val details: String?,
			val date_time: Timestamp?,
			val hospital: String,
			val status: ConsultationStatus
		) {
			fun toMap(): Map<String, Any?> = mapOf(
				Fields.PROFESSIONAL_ID to professional_id,
				Fields.PATIENT_ID to patient_id,
				Fields.MOTIVATION to motivation,
				Fields.DETAILS to details,
				Fields.DATE_TIME to date_time,
				Fields.HOSPITAL to hospital,
				Fields.STATUS to status.toString().lowercase()
			)
		}
	}
}
