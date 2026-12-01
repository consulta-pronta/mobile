package com.unnebulous.consultapronta.symptoms

import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.databinding.FragmentSymptomRegisterBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.setNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.setupSelect
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.toFirestoreTimestamp
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class SymptomRegister : Fragment() {
	private var _binding: FragmentSymptomRegisterBinding? = null
	private val binding get() = _binding!!
	private val dateFormatter by lazy { DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT)) }
	private val timeFormatter by lazy { DateTimeFormatter.ofPattern(getString(R.string.time_format)) }

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentSymptomRegisterBinding.inflate(
			inflater,
			container,
			false
		)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		updateHeader {
			changeHeaderType(Utils.HeaderType.TITLED, true)
			setScreenTitle(getString(R.string.screentitle_title_register_page))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		setNavbarEntryActive(Utils.NavbarButton.MAIN)
		binding.apply {
			applyBoldTextIfEnabled(root)
			var localDate: LocalDate? = null
			var localTime: LocalTime? = null
			symptomIntensity.text = getString(R.string.symptom_intensity, 1)

			val bodyParts = resources.getStringArray(R.array.body_parts)
			setupSelect(bodyPartSpinner, bodyParts)
			bodyPartDropdown.setEndIconOnClickListener {
				bodyPartSpinner.showDropDown()
			}

			intensitySlider.addOnChangeListener { slider, intensityValue, _ ->
				val color = Utils.intensityToColor(requireContext(), intensityValue.toDouble())

				slider.trackActiveTintList = ColorStateList.valueOf(color)
				slider.thumbTintList = ColorStateList.valueOf(color)
				symptomIntensity.text = getString(R.string.symptom_intensity, intensityValue.toInt())
			}

			dateSelect.setOnClickListener {
				Utils.showDatePicker(this@SymptomRegister, defaultDate = localDate) { date ->
					localDate = date

					val buttonText = if (LocalDate.now().isEqual(date)) {
						getString(R.string.today)
					} else {
						date.format(dateFormatter)
					}

					dateSelect.text = buttonText
				}
			}

			timeSelect.setOnClickListener {
				Utils.showTimePicker(this@SymptomRegister, localTime) { time ->
					localTime = time

					val buttonText = if (LocalTime.now().equals(time)) {
						getString(R.string.time_format)
					} else {
						time.format(timeFormatter)
					}

					timeSelect.text = buttonText
				}
			}

			symptomRegister.setOnClickListener {
				val title = questionSymptomArea.text.toString()
				val description = detailSymptomArea.text.toString()
				val place = bodyPartSpinner.text.toString()
				val intensity = intensitySlider.value.toInt()

				if (
					title.isBlank()         ||
					description.isBlank()   ||
					place.isBlank()         ||
					localTime == null       ||
					localDate == null
				) {
					showSnackbar(getString(R.string.error_blank_input), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				}

				val symptomDoc = Symptom.Companion.FormData(
					title = title,
					description = description,
					date_time = LocalDateTime
						.of(localDate, localTime)
						.toFirestoreTimestamp(),
					place = place,
					intensity = intensity
				)

				lifecycleScope.launch {
					try {
						Symptom.collection.add(symptomDoc.toMap())

						Log.i(Symptom.COLLECTION_NAME, "addSymptom:success")
						popBackStack()
					} catch (e: Exception) {
						Log.e(Symptom.COLLECTION_NAME, "addSymptom:failure", e)
					}
				}
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}