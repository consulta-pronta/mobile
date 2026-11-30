package com.unnebulous.consultapronta.utils.extensions

import android.content.Context
import android.text.SpannableStringBuilder
import android.util.Log
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import com.google.firebase.firestore.DocumentSnapshot
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.utils.Utils.stringToEnum
import com.unnebulous.consultapronta.database.Symptom
import java.util.Locale.getDefault

fun Context.clearCache() {
	try {
		cacheDir.deleteRecursively()
	} catch (e: Exception) {
		e.printStackTrace()
		Log.e("ErroPronto", getString(R.string.failed_to_delete_cache), e)
	}
}

@ColorInt
fun Context.getThemeColor(@AttrRes attrRes: Int): Int {
	val typedValue = TypedValue()
	theme.resolveAttribute(attrRes, typedValue, true)
	return typedValue.data
}

inline fun <reified T: Enum<T>> DocumentSnapshot.getEnum(field: String): T? {
	return stringToEnum<T>(get(field).toString())
}

fun String.capitalizeFix(): String = lowercase().replaceFirstChar {
	if (it.isLowerCase()) it.titlecase(getDefault()) else it.toString()
}

suspend fun List<Symptom>.mergedHistoric() = this + flatMap { it.getHistoric() }

fun List<Symptom>.getIntensityAverage() =
	map { it.intensity }.average().let { value ->
		if (value.isNaN()) 0.0 else value
	}

fun List<Symptom>.getAreaMap() = groupBy { it.place }

fun List<Symptom>.getMostAffectArea() =
	getAreaMap().maxByOrNull { it.value.size }?.key

fun String.toEditable() = SpannableStringBuilder(this)