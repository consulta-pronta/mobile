package com.unnebulous.consultapronta.database

data class Professional(
	val id: String = "",
	val name: String? = "",
	val crm: String? = "",
	val uf: String? = "",
	val email: String? = "",
	val phoneNumber: String? = "",
	val speciality: String? = "",
	val operationArea: String? = ""
) {
	object Fields {
		const val PROFESSIONAL_DATA = "professional_data"
		const val CRM = "$PROFESSIONAL_DATA.crm"
		const val UF = "$PROFESSIONAL_DATA.UF"
		const val SPECIALITY = "$PROFESSIONAL_DATA.speciality"
		const val OPERATION_AREA = "$PROFESSIONAL_DATA.operation_area"
	}
}
