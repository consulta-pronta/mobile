package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.getEnum

data class Notification(
	override val id: String = "",
	val title: String = "",
	val description: String = "",
	val created_at: Timestamp? = null,
	val accessed: Boolean = false,
	val notification_type: Utils.NotificationType?,
	val notification_scope: Utils.NotificationScope?,
	val data: Map<String, String> = emptyMap()

): BaseDocument {
	object Fields {
		const val TITLE = "title"
		const val DESCRIPTION = "description"
		const val CREATED_AT = "created_at"
		const val ACCESSED = "accessed"
		const val NOTIFICATION_TYPE = "notification_type"
		const val NOTIFICATION_SCOPE = "notification_scope"
		const val DATA = "data"
	}

	fun toMap(): Map<String, Any?> = mapOf(
		Fields.TITLE to title,
		Fields.DESCRIPTION to description,
		Fields.ACCESSED to accessed,
		Fields.NOTIFICATION_TYPE to notification_type.toString().lowercase(),
		Fields.NOTIFICATION_SCOPE to notification_scope.toString().lowercase(),
		Fields.CREATED_AT to FieldValue.serverTimestamp(),
		Fields.DATA to data
	)

	companion object{
		const val COLLECTION_NAME = "notifications"
		val collection get() = DatabaseManager.userCollection(COLLECTION_NAME)

		@Suppress("UNCHECKED_CAST")
		fun fromDocument(doc: DocumentSnapshot) = Notification(
			id = doc.id,
			notification_type = doc.getEnum<Utils.NotificationType>(Fields.NOTIFICATION_TYPE),
			notification_scope = doc.getEnum<Utils.NotificationScope>(Fields.NOTIFICATION_SCOPE),
			created_at = doc.getTimestamp(Fields.CREATED_AT),
			description = doc[Fields.DESCRIPTION].toString(),
			title = doc[Fields.TITLE].toString(),
			accessed = doc[Fields.ACCESSED].toString().toBoolean(),
			data = (doc[Fields.DATA] as Map<String, String>),
		)
	}
}
