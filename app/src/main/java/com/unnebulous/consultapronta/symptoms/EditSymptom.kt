package com.unnebulous.consultapronta.symptoms

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.DocumentReference
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.databinding.FragmentEditSymptomBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.setupSelect
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.toFirestoreTimestamp
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.utils.extensions.toLocalDateTime
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class EditSymptom : Fragment() {

	private var _binding: FragmentEditSymptomBinding? = null
	private val binding get() = _binding!!
	private val dateFormatter by lazy { DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT)) }
	private val timeFormatter by lazy { DateTimeFormatter.ofPattern(getString(R.string.time_format)) }

	private lateinit var symptomId: String
	private lateinit var localDate: LocalDate
	private lateinit var localTime: LocalTime

	private lateinit var topLevelRef: DocumentReference
	private lateinit var symptom: Symptom

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		arguments?.let {
			symptomId = it.getString(ARG_SYMPTOM_ID, Utils.ERROR)
		}

		topLevelRef = Symptom.collection.document(symptomId)
	}

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentEditSymptomBinding.inflate(layoutInflater, container, false)
		return binding.root
	}

	override fun onViewCreated(
		view: View,
		savedInstanceState: Bundle?
	) {
		super.onViewCreated(view, savedInstanceState)
		updateHeader {
			changeHeaderType(Utils.HeaderType.TITLED, true)
			setScreenTitle(getString(R.string.screentitle_title_edit_page))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			symptomIntensity.text = getString(R.string.symptom_intensity, 1)

			val bodyParts = resources.getStringArray(R.array.body_parts)
			setupSelect(bodyPartSpinner, bodyParts)

			bodyPartDropdown.setEndIconOnClickListener {
				bodyPartSpinner.showDropDown()
			}

			intensitySlider.addOnChangeListener { _, intensityValue, _ ->
				updateSlider(intensityValue)
			}

			dateSelect.setOnClickListener {
				Utils.showDatePicker(this@EditSymptom, defaultDate = localDate) { date ->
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
				Utils.showTimePicker(this@EditSymptom, localTime) { time ->
					localTime = time

					val buttonText = if (LocalTime.now().equals(time)) {
						getString(R.string.time_format)
					} else {
						time.format(timeFormatter)
					}

					timeSelect.text = buttonText
				}
			}

			buttonSubmit.setOnClickListener {
				if (detailSymptomArea.text.toString().isBlank()) {
					showSnackbar(getString(R.string.error_without_title), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				}

				lifecycleScope.launch {
					try {
						createHistoric()
						updateCurrent(topLevelRef)

						Log.i(Symptom.COLLECTION_NAME, "editSymptom:success")
						popBackStack()
					} catch (e: Exception) {
						Log.e(Symptom.COLLECTION_NAME, "editSymptom:failure", e)
					}
				}
			}
		}

		lifecycleScope.launch {
			val data = topLevelRef.get().await()
			symptom = Symptom.fromDocument(data)

			val localDateTime = symptom.date_time?.toLocalDateTime()
			localDate = LocalDate.from(localDateTime)
			localTime = LocalTime.from(localDateTime)

			binding.apply {
				detailSymptomArea.text = SpannableStringBuilder(symptom.title)
				explainArea.text = SpannableStringBuilder(symptom.description)
				dateSelect.text = localDate.format(dateFormatter)
				timeSelect.text = localTime.format(timeFormatter)
				bodyPartSpinner.text = SpannableStringBuilder(symptom.place)
				updateSlider(symptom.intensity.toFloat())
			}
		}
	}

	private fun createHistoric() {
		lifecycleScope.launch {
			try {
				symptom.historicCollection.add(symptom.toFormData()).await()
			} catch (e: Exception) {
				throw e
			}
		}
	}

	private fun updateCurrent(ref: DocumentReference) {
		lifecycleScope.launch {
			try {
				val symptomData = binding.run {
					Symptom.Companion.FormData(
						title = detailSymptomArea.text.toString(),
						description = detailSymptomArea.text.toString(),
						date_time = LocalDateTime.of(localDate, localTime)
							.toFirestoreTimestamp(),
						place = bodyPartSpinner.text.toString(),
						intensity = intensitySlider.value.toInt(),
					)
				}

				ref.set(symptomData.toMap())
			} catch (e: Exception) {
				throw e
			}
		}
	}

	private fun updateSlider(intensityValue: Float) {
		val color = Utils.intensityToColor(requireContext(), intensityValue.toDouble())

		binding.apply {
			intensitySlider.trackActiveTintList = ColorStateList.valueOf(color)
			intensitySlider.thumbTintList = ColorStateList.valueOf(color)
			intensitySlider.value = intensityValue
			symptomIntensity.text = getString(R.string.symptom_intensity, intensityValue.toInt())
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}

	companion object {
		private const val ARG_SYMPTOM_ID = "symptom_id"

		@JvmStatic
		fun newInstance(id: String) =
			EditSymptom().apply {
				arguments = Bundle().apply {
					putString(ARG_SYMPTOM_ID, id)
				}
			}
	}
}