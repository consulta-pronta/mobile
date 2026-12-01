package com.unnebulous.consultapronta.medication

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Medication
import com.unnebulous.consultapronta.databinding.FragmentAddMedicationBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.setupSelect
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AddMedication : Fragment() {
	private var _binding: FragmentAddMedicationBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentAddMedicationBinding.inflate(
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
			setScreenTitle(getString(R.string.screentitle_register_medications_screen_title))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			val routes = Utils.MedicationRoute.entries.map { it.display }.toTypedArray()
			setupSelect(medicationRouteSelect, routes)

			val doseUnits = Utils.MedicationDoseUnit.entries.map { it.display }.toTypedArray()
			setupSelect(medicationDoseUnit, doseUnits, true)

			val frequencyUnits = Utils.MedicationFrequencyUnit.entries
				.map { it.display }
				.toTypedArray()
			setupSelect(medicationFrequencyUnit, frequencyUnits, true)

			registerMedicationButton.setOnClickListener {
				val name = medicationNameInput.text.toString()

				val route = Utils.MedicationRoute.fromDisplay( // tipo de consumo
					medicationRouteSelect.text.toString()
				)

				val dose = binding.medicationDoseValue.text.toString().toDoubleOrNull()
				val doseUnit = Utils.MedicationDoseUnit.fromDisplay(medicationDoseUnit.text.toString())

				val frequency = medicationFrequencyValue.text.toString().toDoubleOrNull()
				val frequencyUnit = Utils.MedicationFrequencyUnit.fromDisplay(medicationFrequencyUnit.text.toString())

				val duration = medicationDuration.text.toString().toIntOrNull()
				val customInstructions = medicationCustomInstructions.text.toString()
				val notes = medicationNotes.text.toString()

				if (
					name.isBlank()          ||
					route == null           ||
					dose == null            ||
					doseUnit == null        ||
					frequency == null       ||
					frequencyUnit == null
					) {
					showSnackbar(getString(R.string.error_blank_input), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				}

				lifecycleScope.launch {
					try {
						Medication.collection.add(Medication.Companion.FormData(
							name = name,
							route = route,
							dose = Pair(dose, doseUnit),
							frequency = Pair(frequency, frequencyUnit),
							duration_days = duration ?: 0,
							start_at = com.google.firebase.Timestamp.now(),
							custom_instructions = customInstructions,
							notes = notes,
						).toMap()).await()

						Log.i(Medication.COLLECTION_NAME, "addMedication:success")
						popBackStack()
					} catch (e: Exception) {
						Log.e(Medication.COLLECTION_NAME, "addMedication:failure", e)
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