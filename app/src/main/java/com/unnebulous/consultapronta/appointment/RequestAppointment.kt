package com.unnebulous.consultapronta.appointment

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.Consultation
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.MedicalPermission
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.BottomSheetBinding
import com.unnebulous.consultapronta.databinding.FragmentRequestAppointmentBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.getEnum
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.setupSelect
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.toFirestoreTimestamp
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.views.SelectOptionItemView
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.collections.iterator

class RequestAppointment : Fragment() {
	private var _binding: FragmentRequestAppointmentBinding? = null
	private val binding get() = _binding!!

	private val dateFormatter by lazy {
		DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT))
	}

	private val timeFormatter by lazy {
		DateTimeFormatter.ofPattern(getString(R.string.time_format))
	}

	private var professionalSelected: String? = null

	private var consultationDate: LocalDate? = null
	private var consultationTime: LocalTime? = null

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentRequestAppointmentBinding.inflate(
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
			setScreenTitle(getString(R.string.request_consultation))

			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			val motivations = resources.getStringArray(R.array.motivations)
			setupSelect(motivationSelect, motivations)
			motivationDropdown.setEndIconOnClickListener {
				motivationSelect.showDropDown()
			}

			consultationTimeInput.setOnClickListener {
				Utils.showTimePicker(this@RequestAppointment,consultationTime) { time ->
					consultationTime = time
					consultationTimeInput.text = time.format(timeFormatter)
				}
			}

			consultationDateInput.setOnClickListener {
				Utils.showDatePicker(this@RequestAppointment,false,consultationDate) { date ->
					consultationDate = date

					val buttonText = if (LocalDate.now().isEqual(date)) {
						getString(R.string.today)
					} else {
						date.format(dateFormatter)
					}

					consultationDateInput.text = buttonText
				}
			}

			binding.professionalSelect.setOnClickListener {
				professionalSelect.isEnabled = false

				lifecycleScope.launch {
					try {
						val professionals = getProfessionals()

						configBottomSheet { dialogBinding, dialog ->
							dialogBinding.icon.isVisible = false
							dialogBinding.title.text = getString(R.string.hint_search_professionals)

							dialogBinding.body.apply {
								for (professional in professionals) {
									val option = SelectOptionItemView(
										requireContext(),
										type = Utils.SelectOptionItemType.RADIO
									).apply {
										title = professional.value
										itemId = professional.key

										if (itemId == professionalSelected) {
											checked = true
										}

										onRadioChangeListener = { itemId ->
											handleRadioChange(dialogBinding, itemId)
										}
									}

									addView(option)
								}
							}

							dialogBinding.positiveButton.text = getString(R.string.save)

							dialogBinding.positiveButton.setOnClickListener {
								val optionSelected = catchProfessionalSelected(dialogBinding)

								if (optionSelected.first != null) {
									professionalSelected = optionSelected.first

									professionalSelect.setTextColor(
										ContextCompat.getColor(requireContext(), R.color.textDark)
									)

									professionalSelect.text = optionSelected.second

									dialog.dismiss()
								}
							}
						}

					} catch (e: Exception) {
						Log.e(Consultation.COLLECTION_NAME,"getProfessionals:failure",e)
						showSnackbar(getString(R.string.load_professionals_wasnt_possible), Utils.SnackBarType.DANGER)
					} finally {
						if (_binding != null) {
							professionalSelect.isEnabled = true
						}
					}
				}
			}

			requestConsultationButton.setOnClickListener {
				val motivation = motivationSelect.text.toString().trim()
				val details = symptomDetailsInput.text.toString().trim()
				val hospital = hospital.text.toString().trim()

				if (
					professionalSelected == null    ||
					motivation.isBlank()            ||
					consultationDate == null        ||
					consultationTime == null        ||
					hospital.isBlank()
				) {
					showSnackbar(getString(R.string.error_blank_input), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				}
				val patientId = AuthManager.uid

				if (patientId == null) {
					showSnackbar(getString(R.string.not_authenticated_reload), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				}

				val consultationDoc = Consultation.Companion.FormData(
					professional_id = professionalSelected!!,
					patient_id = patientId,
					motivation = motivation,
					details = details,
					date_time = LocalDateTime
						.of(consultationDate, consultationTime)
						.toFirestoreTimestamp(),
					hospital = hospital,
					status = Consultation.Companion.ConsultationStatus.SOLICITADO_PACIENTE
				)

				lifecycleScope.launch {
					try {
						DatabaseManager
							.userCollection(Consultation.COLLECTION_NAME,patientId)
							.add(consultationDoc.toMap())
							.await()

						Log.i(Consultation.COLLECTION_NAME,"requestConsultation:success")
						popBackStack()

					} catch (e: Exception) {
						Log.e(Consultation.COLLECTION_NAME,"requestConsultation:failure",e)
						showSnackbar(getString(R.string.failed_to_make_appointment), Utils.SnackBarType.DANGER)
					}
				}
			}
		}
	}

	private fun catchProfessionalSelected(dialog: BottomSheetBinding): Pair<String?, String?> {
		var professionalSelected: Pair<String?, String?> = null to null

		dialog.body.children.forEach { view ->
			val option = view as SelectOptionItemView

			if (option.checked) {
				professionalSelected = option.itemId to option.title
				return@forEach
			}
		}

		return professionalSelected
	}

	private suspend fun getProfessionals(): Map<String, String> {
		val professionals = mutableMapOf<String, String>()

		val medicalPermissions = MedicalPermission
			.collection
			.get()
			.await()

		medicalPermissions.forEach { doc ->
			val medicalAccessStatus = doc.getEnum<Utils.MedicalAccessStatus>(MedicalPermission.Fields.STATUS)

			if (medicalAccessStatus == Utils.MedicalAccessStatus.ACTIVE) {
				val professionalId = doc.getString(MedicalPermission.Fields.PROFESSIONAL_ID) ?: return@forEach

				val professional = DatabaseManager
					.db
					.collection(User.COLLECTION_NAME)
					.document(professionalId)
					.get()
					.await()

				val professionalName = professional.getString(User.Fields.NAME)
				if (professional.exists() && professionalName != null) {
					professionals[professional.id] = professionalName
				}
			}
		}

		return professionals
	}

	private fun handleRadioChange(dialog: BottomSheetBinding, itemId: String) {
		dialog.body.children.forEach { view ->
			val option = view as SelectOptionItemView
			option.checked = option.itemId == itemId
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}
