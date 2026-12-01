package com.unnebulous.consultapronta.database

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.getEnum

data class User(
	override val id: String = "",
	val email: String = "",
	val name: String = "",
	val phone: String = "",
	val cpf: String = "",
	val address: String = "",
	val biological_sex: String = "",
	val gender: String = "",
	val user_type: Utils.UserType? = Utils.UserType.PACIENTE,
	val birth_date: String = "",
	val contact_forms: Map<String, String> = emptyMap(),
	val created_at: Timestamp? = null,
): BaseDocument {
	object Fields {
		const val EMAIL = "email"
		const val NAME = "name"
		const val PHONE = "phone"
		const val CPF = "cpf"
		const val ADDRESS = "address"
		const val BIOLOGICAL_SEX = "biological_sex"
		const val GENDER = "gender"
		const val USER_TYPE = "user_type"
		const val BIRTH_DATE = "birth_date"
		const val CONTACT_FORMS = "contact_forms"
		const val CREATED_AT = "created_at"
	}

	companion object {
		const val COLLECTION_NAME = "users"

		@Suppress("UNCHECKED_CAST")
		fun fromDocument(doc: DocumentSnapshot): User? {
			if (!doc.exists()) { return null }

			return User(
				id = doc.id,
				email = doc[Fields.EMAIL].toString(),
				name = doc[Fields.NAME].toString(),
				phone = doc[Fields.PHONE].toString(),
				cpf = doc[Fields.CPF].toString(),
				address = doc[Fields.ADDRESS].toString(),
				biological_sex = doc[Fields.BIOLOGICAL_SEX].toString(),
				gender = doc[Fields.GENDER].toString(),
				birth_date = doc[Fields.BIRTH_DATE].toString(),
				user_type = doc.getEnum<Utils.UserType>(Fields.USER_TYPE),
				contact_forms = doc[Fields.CONTACT_FORMS] as Map<String, String>,
				created_at = doc.getTimestamp(Fields.CREATED_AT),
			)
		}

		data class FormData(
			var email: String,
			var name: String,
			var phone: String,
			var cpf: String,
			var address: String,
			val biological_sex: String,
			val gender: String,
			var user_type: Utils.UserType,
			val birth_date: String,
			val contact_forms: Map<String, String>,
			var created_at: Timestamp,
		) {
			fun toMap() = mapOf(
				Fields.EMAIL to email,
				Fields.NAME to name,
				Fields.PHONE to phone,
				Fields.CPF to cpf,
				Fields.ADDRESS to address,
				Fields.BIOLOGICAL_SEX to biological_sex,
				Fields.GENDER to gender,
				Fields.USER_TYPE to user_type.toString().lowercase(),
				Fields.BIRTH_DATE to birth_date,
				Fields.CONTACT_FORMS to contact_forms,
				Fields.CREATED_AT to created_at
			)
		}
	}
}
