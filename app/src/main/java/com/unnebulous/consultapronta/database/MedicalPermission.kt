package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.getEnum

data class MedicalPermission(
	override val id: String = "",
	val status: Utils.MedicalAccessStatus? = Utils.MedicalAccessStatus.REVOKED,
	val permissions: Map<String, Boolean>? = emptyMap(),
	val professional_id: String? = "",
	val created_at: Timestamp? = null,
	val granted_at: Timestamp? = null,
	val revoked_at: Timestamp? = null
): BaseDocument {
	object Fields {
		const val STATUS = "status"
		const val PERMISSIONS = "permissions"
		const val PROFESSIONAL_ID = "professional_id"
		const val CREATED_AT = "created_at"
		const val GRANTED_AT = "granted_at"
		const val REVOKED_AT = "revoked_at"
	}
	companion object {
		const val COLLECTION_NAME = "medicalPermissions"
		val collection get() = DatabaseManager.userCollection(COLLECTION_NAME)

		data class FormData(
			val status: Utils.MedicalAccessStatus?,
			val permissions: Map<String, Boolean>?,
			val professional_id: String?,
			val created_at: Timestamp? = null,
			var granted_at: Any? = null,
			var revoked_at: Any? = null
		) {
			fun toMap(): Map<String, Any?> = mapOf(
				Fields.STATUS to status.toString().lowercase(),
				Fields.PERMISSIONS to permissions,
				Fields.PROFESSIONAL_ID to professional_id,
				Fields.CREATED_AT to created_at,
				Fields.GRANTED_AT to granted_at,
				Fields.REVOKED_AT to revoked_at
			)

			fun new(): Map<String, Any?> = mapOf(
				Fields.STATUS to status.toString().lowercase(),
				Fields.PERMISSIONS to permissions,
				Fields.PROFESSIONAL_ID to professional_id,
				Fields.CREATED_AT to FieldValue.serverTimestamp(),
				Fields.GRANTED_AT to granted_at,
				Fields.REVOKED_AT to revoked_at
			)
		}

		@Suppress("UNCHECKED_CAST")
		fun fromDocument(doc: DocumentSnapshot) = MedicalPermission(
			id = doc.id,
			status = doc.getEnum<Utils.MedicalAccessStatus>(Fields.STATUS),
			permissions = (doc[Fields.PERMISSIONS] as Map<String, Boolean>),
			professional_id = doc[Fields.PROFESSIONAL_ID].toString(),
			created_at = doc.getTimestamp(Fields.CREATED_AT),
			granted_at = doc.getTimestamp(Fields.GRANTED_AT),
			revoked_at = doc.getTimestamp(Fields.REVOKED_AT)
		)
	}
}
