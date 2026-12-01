package com.unnebulous.consultapronta.database

object Patient {
	object Fields {
		const val PATIENT_DATA = "patient_data"
		const val ALLERGIES = "$PATIENT_DATA.allergies"
		const val BLOOD_TYPE = "$PATIENT_DATA.blood_type"
		const val FAMILY_HISTORY = "$PATIENT_DATA.family_history"
		const val HEIGHT = "$PATIENT_DATA.height"
		const val WEIGHT = "$PATIENT_DATA.weight"
	}
}