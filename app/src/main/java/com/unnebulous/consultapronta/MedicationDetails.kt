package com.unnebulous.consultapronta

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Timestamp
import com.unnebulous.consultapronta.database.Medication
import com.unnebulous.consultapronta.databinding.FragmentMedicationDetailsBinding
import com.unnebulous.consultapronta.recyclerview.adapter.DoseAdapter
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale
import com.unnebulous.consultapronta.utils.extensions.toISODate
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MedicationDetails : Fragment() {

	private var _binding: FragmentMedicationDetailsBinding? = null
	private val binding get() = _binding!!

	private var medication: Medication? = null
	private var medicationId: String? = null
	private var doseLogRegistration: com.google.firebase.firestore.ListenerRegistration? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		arguments?.let {
			medication = @Suppress("DEPRECATION") (it.getSerializable(ARG_MEDICATION) as? Medication)
			medicationId = it.getString(ARG_MEDICATION_ID)
		}
	}

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentMedicationDetailsBinding.inflate(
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
			setScreenTitle(medication?.name ?: getString(R.string.medication_details_screen_title))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		applyBoldTextIfEnabled(binding.root)

		val med = medication
		if (med != null) {
			bindMedication(med)
		} else {
			val id = medicationId
			if (!id.isNullOrBlank()) {
				lifecycleScope.launch {
					try {
						val doc = Medication.collection.document(id).get().await()
						if (doc.exists()) {
							val loadedMed = Medication.fromDocument(doc)
							medication = loadedMed
							updateHeader {
								setScreenTitle(loadedMed.name)
							}
							bindMedication(loadedMed)
						}
					} catch (e: Exception) {
						Log.e(Medication.COLLECTION_NAME, "Failed to load medication details", e)
					}
				}
			}
		}
	}

	private fun bindMedication(medication: Medication) {
		binding.apply {
			doseValue.text = medication.getDoseString()
			routeValue.text = medication.route?.display ?: "N/A"
			frequencyValue.text = getString(R.string.medication_details_every_format, medication.getFrequencyString())
			durationValue.text = getString(R.string.medication_details_days_format, medication.duration_days)
			periodValue.text = medication.getPeriodString(requireContext())

			val todayStr = Timestamp.now().toISODate(requireContext())
			todayDateText.text = Timestamp.now().toBrazilianLocale(requireContext())
			todayDoseInfoText.text = getString(R.string.medication_details_per_dose_format, medication.getDoseString())

			doseLogRegistration?.remove()
			doseLogRegistration = medication.listenDoseLogs(todayStr, onSuccess = { doseStatuses ->
				val schedule = medication.getSchedule(todayStr, doseStatuses)
				val highlightedKey = medication.getHighlightedDoseKey(schedule)

				emptyDosesText.isVisible = schedule.isEmpty()
				dosesRecyclerview.isVisible = schedule.isNotEmpty()

				if (schedule.isNotEmpty()) {
					val doseAdapter = DoseAdapter(
						highlightedKey = highlightedKey,
						getBadgeLabel = { dose -> medication.getDoseHighlightLabel(dose) },
						onDoseCheckedChange = { dose, isChecked ->
							lifecycleScope.launch {
								try {
									medication.updateDoseLog(dose.key, isChecked)
									Log.i(Medication.COLLECTION_NAME, "updateDoseLogDetails:success")
								} catch (e: Exception) {
									Log.e(Medication.COLLECTION_NAME, "updateDoseLogDetails:failure", e)
								}
							}
						}
					)
					dosesRecyclerview.adapter = doseAdapter
					doseAdapter.submitList(schedule)
				}
			})

			val hasInstructions = medication.custom_instructions.isNotBlank()
			val hasNotes = medication.notes.isNotBlank()

			instructionsCard.isVisible = hasInstructions || hasNotes
			instructionsTitle.isVisible = hasInstructions || hasNotes
			customInstructionsText.isVisible = hasInstructions
			customInstructionsText.text = medication.custom_instructions
			notesText.isVisible = hasNotes
			notesText.text = medication.notes

			prescribedByText.isVisible = medication.prescribed_by.isNotBlank()
			prescribedByText.text = getString(R.string.medication_details_prescribed_by, medication.prescribed_by)
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		doseLogRegistration?.remove()
		_binding = null
	}

	companion object {
		private const val ARG_MEDICATION = "arg_medication"
		private const val ARG_MEDICATION_ID = "arg_medication_id"

		fun newInstance(medication: Medication) = MedicationDetails().apply {
			arguments = Bundle().apply {
				putSerializable(ARG_MEDICATION, medication)
				putString(ARG_MEDICATION_ID, medication.id)
			}
		}

		fun newInstance(medicationId: String) = MedicationDetails().apply {
			arguments = Bundle().apply {
				putString(ARG_MEDICATION_ID, medicationId)
			}
		}
	}
}
