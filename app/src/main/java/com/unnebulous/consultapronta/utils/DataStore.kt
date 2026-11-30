package com.unnebulous.consultapronta.utils

import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "accessibility_settings")

class DataStore(val context: Context) {

	private val dataStore = context.dataStore

	companion object {
		private val HIGH_CONTRAST_KEY = booleanPreferencesKey("high_contrast")
		private val BOLD_TEXT_KEY = booleanPreferencesKey("bold_text")
	}

	fun isHighContrastEnabled(): Flow<Boolean> = dataStore.data.map { preferences ->
		preferences[HIGH_CONTRAST_KEY] ?: false
	}

	suspend fun setHighContrastEnabled(enabled: Boolean) {
		dataStore.edit { preferences ->
			preferences[HIGH_CONTRAST_KEY] = enabled
		}
	}

	fun isBoldTextEnabled(): Flow<Boolean> = dataStore.data.map { preferences ->
		preferences[BOLD_TEXT_KEY] ?: false
	}

	suspend fun setBoldTextEnabled(enabled: Boolean) {
		dataStore.edit { preferences ->
			preferences[BOLD_TEXT_KEY] = enabled
		}
	}

	fun applyBoldTextToScreen(view: View, isBold: Boolean) {
		if (view is TextView) {
			val currentStyle = view.typeface?.style ?: Typeface.NORMAL
			val isAlreadyBold = currentStyle == Typeface.BOLD || currentStyle == Typeface.BOLD_ITALIC

			if (isBold && !isAlreadyBold) {
				val newStyle = if (currentStyle == Typeface.ITALIC) Typeface.BOLD_ITALIC else Typeface.BOLD
				view.setTypeface(view.typeface, newStyle)
			} else if (!isBold && isAlreadyBold) {
				val newStyle = if (currentStyle == Typeface.BOLD_ITALIC) Typeface.ITALIC else Typeface.NORMAL
				view.setTypeface(view.typeface, newStyle)
			}
		} else if (view is ViewGroup) {
			for (i in 0 until view.childCount) {
				applyBoldTextToScreen(view.getChildAt(i), isBold)
			}
		}
	}
}
