package com.unnebulous.consultapronta.utils

import android.content.Context
import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.utils.extensions.capitalizeFix
import com.unnebulous.consultapronta.utils.extensions.toEpochMilli
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.enums.enumEntries
import kotlin.text.forEach

object Utils {
	// TODO: move enums to respective classes

	const val CPF_MASK = "###.###.###-##"
	const val PHONE_MASK = "(##) #####-####"
	const val SKELETON_OPACITY = 0.6f
	const val ERROR = "ERROR"

	enum class UserType { PACIENTE, PROFISSIONAL }

	enum class NavbarButton(val id: String) {
		FIRST("first_element"),
		SECOND("second_element"),
		MAIN("main_button"),
		FOURTH("fourth_element"),
		FIFTH("fifth_element"),
	}

	enum class HeaderType { COMPACT, TITLED }

	enum class NotificationType { ACESSO, AVISO, ALTERACAO, SOLICITACAO }
	enum class NotificationScope { CONSULTA, MEDICAMENTO, RELATORIO }

	enum class SelectOptionItemType { RADIO, CHECKBOX, COMPLETE }

	enum class SnackBarType { INFO, SUCCESS, WARNING, DANGER }

	/* TODO: Mudar para inglês */
	enum class ExamCategory { LABORATORIAL, IMAGEM, FUNCIONAL, PREVENTIVO }

	enum class ExamStatus { SOLICITADO, TRIAGEM, LIBERADO, PENDENTE }

	enum class MedicationRoute {
		ORAL, SUBLINGUAL, INJETAVEL, EXTERNO, INALATORIO, RETAL, OFTALMICO, OFTOLOGICO;

		val display get() = when (this) {
			INJETAVEL -> "Injetável"
			INALATORIO -> "Inalatório"
			OFTALMICO -> "Oftálmico"
			OFTOLOGICO -> "Oftológico"
			else -> this.toString().capitalizeFix()
		}

		companion object {
			fun fromDisplay(value: String) =
				entries.firstOrNull { it.display == value }
		}
	}

	enum class MedicationDoseUnit {
		MILIGRAMA, GRAMA, MICROGRAMA, MILILITRO, UNIDADE_INTERNACIONAL, TABLETE;

		val display get() = when (this) {
			UNIDADE_INTERNACIONAL -> "Un. Internacional"
			else -> this.toString().capitalizeFix()
		}

		val unit get() = when (this) {
			MILIGRAMA -> "mg"
			GRAMA -> "g"
			MICROGRAMA -> "mcg"
			MILILITRO -> "mL"
			UNIDADE_INTERNACIONAL -> "UI"
			TABLETE -> "un."
		}

		companion object {
			fun fromDisplay(value: String) =
				entries.firstOrNull { it.display == value }
		}
	}

	enum class MedicationFrequencyUnit {
		MINUTO, HORA, DIA, SEMANA, MES;

		val display get() = when (this) {
			MES -> "Mês"
			else -> this.toString().capitalizeFix()
		}

		val plural get() = when (this) {
			MINUTO -> "Minutos"
			HORA -> "Horas"
			DIA -> "Dias"
			SEMANA -> "Semanas"
			MES -> "Meses"
		}

		companion object {
			fun fromDisplay(value: String) =
				entries.firstOrNull { it.display == value }
		}
	}

	enum class UF {
		AC, AL, AP, AM,
		BA,	CE, DF, ES,
		GO, MA,	MT,	MS,
		MG,	PA,	PB, PR,
		PE,	PI,	RJ,	RN,
		RS,	RO,	RR,	SC,
		SP,	SE,	TO
	}

	enum class BLOODTYPE {
		A_P, B_P, AB_P, O_P,
		A_M, B_M, AB_M, O_M;

		val display get() = run {
			val thisAsString = this.toString()
			val indexOfLastNameCharacter = thisAsString.indexOf('_') - 1
			val name = thisAsString.substring(0..indexOfLastNameCharacter)

			if (thisAsString[thisAsString.lastIndex] == 'M') {
				"$name-"
			} else {
				"$name+"
			}
		}
	}

	enum class MedicalAccessStatus { ACTIVE, REVOKED, PENDING }

	fun showDatePicker(fragment: Fragment, isDateValidatorPointBackward: Boolean = true, defaultDate: LocalDate? = LocalDate.now(), onDateSelected: (LocalDate) -> Unit) {
		var defaultDate = defaultDate

		val validator = if (isDateValidatorPointBackward) {
			DateValidatorPointBackward.now()
		} else {
			DateValidatorPointForward.now()
		}

		if (defaultDate == null) {
			defaultDate = LocalDate.now()
		}

		val constraintBuilder = CalendarConstraints.Builder()
			.setValidator(validator)

		var dateAsLong = MaterialDatePicker.todayInUtcMilliseconds()

		if (!defaultDate.isEqual(LocalDate.now())) {
			dateAsLong = defaultDate.toEpochMilli()
		}

		val datePicker = MaterialDatePicker.Builder.datePicker()
			.setTitleText(fragment.getString(R.string.date_picker_title))
			.setSelection(dateAsLong)
			.setCalendarConstraints(constraintBuilder.build())
			.build()

		datePicker.addOnPositiveButtonClickListener { selection ->
			val date = Instant.ofEpochMilli(selection)
				.atZone(ZoneOffset.UTC)
				.toLocalDate()

			onDateSelected(date)
		}

		datePicker.show(fragment.parentFragmentManager, "date_picker")
	}

	fun showTimePicker(fragment: Fragment, defaultTime: LocalTime? = LocalTime.now(), onTimeSelected: (LocalTime) -> Unit) {
		var defaultTime = defaultTime

		val clockFormat = if (DateFormat.is24HourFormat(fragment.requireContext())) {
			TimeFormat.CLOCK_24H
		} else {
			TimeFormat.CLOCK_12H
		}

		if (defaultTime == null) {
			defaultTime = LocalTime.now()
		}

		val timePicker = MaterialTimePicker.Builder()
			.setTitleText(fragment.getString(R.string.time_picker_title))
			.setTimeFormat(clockFormat)
			.setInputMode(MaterialTimePicker.INPUT_MODE_CLOCK)
			.setHour(defaultTime.hour)
			.setMinute(defaultTime.minute)
			.build()

		timePicker.addOnPositiveButtonClickListener {
			val time = LocalTime.of(timePicker.hour, timePicker.minute)
			onTimeSelected(time)
		}

		timePicker.show(fragment.parentFragmentManager, "time_picker")
	}

	fun buildCpfMask(): MaskWatcher = MaskWatcher(CPF_MASK, true)
	fun buildPhoneMask(): MaskWatcher = MaskWatcher(PHONE_MASK)

	class MaskWatcher(
		private val mask: String,
		private val isCPF: Boolean = false
	) : TextWatcher {
		private var isUpdating: Boolean = false
		private var old = ""

		override fun afterTextChanged(s: Editable?) {}

		override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

		override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
			val str = unmask(s.toString())
			var mascara = ""

			if (isCPF) {
				str.forEachIndexed { index, ch ->
					if (!ch.isDigit()) {
						val endIndex = index + 1
						val lastLetterIndex = str.length - 1
						(s as? Editable?)?.removeRange(index, (if (endIndex <= lastLetterIndex) endIndex else lastLetterIndex))
					}
				}
			}

			if (isUpdating) {
				old = str
				isUpdating = false
				return
			}
			Log.i("InfoPronta", "s = \"$s\"\nold = \"$old\"")

			Log.i("InfoPronta", "mascara antes")
			var i = 0
			for (m in mask.toCharArray()) {
				if (i >= str.length) break

				if (m != '#') {
					mascara += m
					continue
				}
				try {
					mascara += str[i]
				} catch (e: Exception) {
					break
				}
				i++
			}
			Log.i("InfoPronta", "mascara depois")

			isUpdating = true
			Log.i("InfoPronta", "fim")
			(s as? Editable)?.replace(0, s.length, mascara)
		}
	}

	fun unmask(s: String): String {
		return s.replace("[^0-9]*".toRegex(), "")
	}

	fun applyMask(mask: String, value: String, placeholder: Regex = "#".toRegex()) = run {
		var i = 0
		mask.replace(placeholder) { value.getOrNull(i++)?.toString() ?: ""}
	}

	fun intensityToColor(context: Context, intensity: Double) =
		ContextCompat.getColor(context, when {
			intensity <= 4 -> R.color.success
			intensity <= 7 -> R.color.warning
			else -> R.color.error
		})

	inline fun <reified T: Enum<T>> stringToEnum(value: String): T? {
		return enumEntries<T>().find { it.name.equals(value, ignoreCase = true) }
	}

	fun configPasswordValidation(
		context: Context,
		passwordInput: EditText,
		confirmPasswordInput: EditText,
		passwordErrorLayout: ViewGroup,
		passwordErrorLenghtTextView: TextView,
		passwordErrorCapsTextView: TextView,
		passwordErrorNumbersTextView: TextView,
		passwordErrorEqualsTextView: TextView,
		onChangePasswordValidStatus: (isValid: Boolean, isCorrect: Boolean) -> Unit
	) {
		val drawables = Array(4) {0}
		val colors = Array(4) {0}

		val successColor = ContextCompat.getColor(context, R.color.success)
		val errorColor = ContextCompat.getColor(context, R.color.error)

		val successDrawable = R.drawable.ic_check_circle
		val errorDrawable = R.drawable.ic_error_circle

		val changeTextViewDrawableColors: (TextView, Int) -> Unit = { view, color ->
			view.compoundDrawableTintList = ColorStateList.valueOf(color)
		}

		passwordInput.doOnTextChanged { text, _, _, _ ->
			text?.let {
				val password = text.toString()
				val confirmPassword = confirmPasswordInput.text.toString()
				val isValid = isPasswordValid(password)

				val isGreaterOrEqualThan8 = isValid["lenght"] ?: false
				val haveLowerAndUppercase = isValid["caps"] ?: false
				val haveNumber = isValid["number"] ?: false
				val isEqualConfirmPassword = password.isNotBlank() && confirmPassword.isNotBlank() && password == confirmPassword

				colors[0] = if (isGreaterOrEqualThan8) successColor else errorColor
				drawables[0] = if (isGreaterOrEqualThan8) successDrawable else errorDrawable

				colors[1] = if (haveLowerAndUppercase) successColor else errorColor
				drawables[1] = if (haveLowerAndUppercase) successDrawable else errorDrawable

				colors[2] = if (haveNumber) successColor else errorColor
				drawables[2] = if (haveNumber) successDrawable else errorDrawable

				colors[3] = if (isEqualConfirmPassword) successColor else errorColor
				drawables[3] = if (isEqualConfirmPassword) successDrawable else errorDrawable

				passwordErrorLenghtTextView.setCompoundDrawablesRelativeWithIntrinsicBounds(drawables[0], 0, 0, 0)
				changeTextViewDrawableColors(passwordErrorLenghtTextView, colors[0])
				passwordErrorLenghtTextView.setTextColor(colors[0])

				passwordErrorCapsTextView.setCompoundDrawablesRelativeWithIntrinsicBounds(drawables[1], 0, 0, 0)
				changeTextViewDrawableColors(passwordErrorCapsTextView, colors[1])
				passwordErrorCapsTextView.setTextColor(colors[1])

				passwordErrorNumbersTextView.setCompoundDrawablesRelativeWithIntrinsicBounds(drawables[2], 0, 0, 0)
				changeTextViewDrawableColors(passwordErrorNumbersTextView, colors[2])
				passwordErrorNumbersTextView.setTextColor(colors[2])

				passwordErrorEqualsTextView.setCompoundDrawablesRelativeWithIntrinsicBounds(drawables[3], 0, 0, 0)
				changeTextViewDrawableColors(passwordErrorEqualsTextView, colors[3])
				passwordErrorEqualsTextView.setTextColor(colors[3])

				val isPasswordCorrect = isValid["all"] ?: false && isEqualConfirmPassword

				onChangePasswordValidStatus(isValid["all"] ?: false, isPasswordCorrect)
			}
		}

		confirmPasswordInput.doOnTextChanged { text, _, _, _ ->
			text?.let {
				val confirmPassword = text.toString()
				val password = passwordInput.text.toString()
				val isValid = isPasswordValid(password)

				val isEqualConfirmPassword = password.isNotBlank() && confirmPassword.isNotBlank() && password == confirmPassword

				colors[3] = if (isEqualConfirmPassword) successColor else errorColor
				drawables[3] = if (isEqualConfirmPassword) successDrawable else errorDrawable

				passwordErrorEqualsTextView.setCompoundDrawablesRelativeWithIntrinsicBounds(drawables[3], 0, 0, 0)
				changeTextViewDrawableColors(passwordErrorEqualsTextView, colors[3])
				passwordErrorEqualsTextView.setTextColor(colors[3])

				val isPasswordCorrect = isValid["all"] ?: false && isEqualConfirmPassword

				onChangePasswordValidStatus(isValid["all"] ?: false, isPasswordCorrect)
			}
		}

		passwordInput.setOnFocusChangeListener { _, hasFocus ->
			if (hasFocus) {
				passwordErrorLayout.visibility = View.VISIBLE
			} else {
				passwordErrorLayout.visibility = View.GONE
			}
		}

		confirmPasswordInput.setOnFocusChangeListener { _, hasFocus ->
			if (hasFocus) {
				passwordErrorLayout.visibility = View.VISIBLE
			} else {
				passwordErrorLayout.visibility = View.GONE
			}
		}
	}

	fun isPasswordValid(password: String): Map<String, Boolean> {
		var haveLowercase = false
		var haveUppercase = false
		var haveNumber = false

		password.forEach { char ->
			haveLowercase = (char.isLowerCase() || haveLowercase)
			haveUppercase = (char.isUpperCase() || haveUppercase)
			haveNumber = (char.isDigit() || haveNumber)
		}

		val isGreaterOrEqualThan8 = password.length >= 8
		val haveLowerAndUppercase = haveLowercase && haveUppercase

		return mapOf(
			"lenght" to isGreaterOrEqualThan8,
			"caps" to haveLowerAndUppercase,
			"number" to haveNumber,
			"all" to (isGreaterOrEqualThan8 && haveLowerAndUppercase && haveNumber)
		)
	}
}