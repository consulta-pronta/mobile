package com.unnebulous.consultapronta.report

import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Timestamp
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.MedicalPermission
import com.unnebulous.consultapronta.database.Report
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.BottomSheetBinding
import com.unnebulous.consultapronta.databinding.FragmentGenerateReportBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import com.unnebulous.consultapronta.utils.extensions.getIntensityAverage
import com.unnebulous.consultapronta.utils.extensions.getMostAffectArea
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.toFirestoreTimestamp
import com.unnebulous.consultapronta.utils.extensions.toLocalDateTime
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale
import com.unnebulous.consultapronta.views.SelectOptionItemView
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class GenerateReport : Fragment() {
	private var _binding: FragmentGenerateReportBinding? = null
	private val binding get() = _binding!!

	private val dateFormatter: DateTimeFormatter by lazy {
		DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT))
	}

	private var periodStartDate = Timestamp.now()
	private var periodEndDate = Timestamp.now()
	private var professionalList = ArrayList<String>()
	private var symptomList = emptyList<Symptom>()
	private var originalSymptomList = emptyList<Symptom>()
	private var removedSymptomsList = mutableListOf<String>()

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentGenerateReportBinding.inflate(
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
			setScreenTitle(getString(R.string.screentitle_gen_reports_screen_title))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()

		binding.apply {
			applyBoldTextIfEnabled(root)

			selectDateStart.setOnClickListener {
				Utils.showDatePicker(
					this@GenerateReport,
					defaultDate = periodStartDate
						.toLocalDateTime()
						.toLocalDate()
				) { date ->
					val buttonText = if (LocalDate.now().isEqual(date)) {
						getString(R.string.today)
					} else {
						date.format(dateFormatter)
					}
					selectDateStart.text = buttonText
					periodStartDate = date
						.toLocalDateTime()
						.toFirestoreTimestamp()
					updateSummary()
				}
			}

			selectDateEnd.setOnClickListener {
				Utils.showDatePicker(
					this@GenerateReport,
					defaultDate = periodEndDate
						.toLocalDateTime()
						.toLocalDate()
				) { date ->
					val buttonText = if (LocalDate.now().isEqual(date)) {
						getString(R.string.today)
					} else {
						date.format(dateFormatter)
					}
					selectDateEnd.text = buttonText
					periodEndDate = date
						.toLocalDateTime()
						.toFirestoreTimestamp()
					updateSummary()
				}
			}

			professionalsSelect.setOnClickListener {
				configBottomSheet { dialogBinding, dialog ->
					dialogBinding.apply {
						icon.setImageResource(R.drawable.ic_shield_switch)
						title.text = getString(R.string.bottom_sheet_view_permission_title)
						positiveButton.text = getString(R.string.save)
						loadProfessionals(this)
						positiveButton.setOnClickListener {
							professionalList = catchOptionsSelected(dialogBinding)
							dialog.dismiss()
							showSnackbar(
								if (professionalList.isEmpty()) {
									getString(R.string.no_selected_professional)
								} else {
									getString(R.string.selected_professionals, professionalList.size)
								},
								Utils.SnackBarType.SUCCESS
							)
						}
					}
				}
			}

			viewSymptomsIncluded.setOnClickListener {
				configBottomSheet { dialogBinding, _ ->
					dialogBinding.apply {
						icon.setImageResource(R.drawable.ic_history)
						title.text = getString(R.string.symptoms_included)
						positiveButton.isVisible = false
						negativeButton.text = getString(
							R.string.close
						)
						body.removeAllViews()
					}

					for (symptom in originalSymptomList) {
						val item = SelectOptionItemView(
							requireContext(),
							type = Utils.SelectOptionItemType.COMPLETE
						).apply {
							title = symptom.title
							subtitle = symptom.created_at?.toBrazilianLocale(requireContext()) ?: ""
							setIcon(R.drawable.ic_document)
							val checkbox = CheckBox(requireContext()).apply {
								buttonTintList = ContextCompat.getColorStateList(context, R.color.light_checkbox_color)
								isChecked = !removedSymptomsList.contains(symptom.id)
								setOnCheckedChangeListener { _, isChecked ->
									if (isChecked) {
										removedSymptomsList.remove(symptom.id)
									} else {
										if (!removedSymptomsList.contains(symptom.id)) {
											removedSymptomsList.add(symptom.id)
										}
									}
									updateSummary()
								}
							}

							addAside(checkbox)
						}

						dialogBinding.body.addView(item)
					}
				}
			}

			generateReportButton.setOnClickListener {
				if (reportTitleInput.text.isBlank()) {
					showSnackbar(getString(R.string.error_without_title), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				} else if (selectDateStart.text == getString(R.string.select___)) {
					showSnackbar(getString(R.string.error_report_without_date), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				}

				val reportData = Report.FormData(
					reportTitleInput.text.toString(),
					professionalList,
					removedSymptomsList,
					periodStartDate,
					periodEndDate
				).toMap()

				lifecycleScope.launch {
					try {
						Report.collection.add(reportData).await()

						Log.i(Report.COLLECTION_NAME,"createReport:success")
						popBackStack()
					} catch (e: Exception) {
						Log.e(Report.COLLECTION_NAME,"createReport:failure",e)

						if (_binding != null) {
							showSnackbar(getString(R.string.not_possible_to_generate_report), Utils.SnackBarType.WARNING)
						}
					}
				}
			}
		}

		updateSummary()
	}

	private fun catchOptionsSelected(dialog: BottomSheetBinding): ArrayList<String> {
		val values = ArrayList<String>()
		dialog.body.children.forEach { view ->
			val option = view as? SelectOptionItemView

			if (option?.checked == true) {
				values.add(option.itemId)
			}
		}

		return values
	}

	private fun loadProfessionals(dialogBinding: BottomSheetBinding) {
		lifecycleScope.launch {
			try {
				val patientId = AuthManager.uid ?: throw IllegalStateException(getString(R.string.non_authenticated_patient))

				val permissionCollection = DatabaseManager
					.userCollection(MedicalPermission.COLLECTION_NAME,patientId)

				val permissions = permissionCollection
					.get()
					.await()
					.documents
					.filter {
						it.getString(MedicalPermission.Fields.STATUS)?.equals("active", ignoreCase = true) == true
					}
					.mapNotNull {
						it.getString(MedicalPermission.Fields.PROFESSIONAL_ID)
					}

				if (permissions.isEmpty()) {
					showSnackbar(getString(R.string.dont_have_authorized_professionals), Utils.SnackBarType.INFO)
					return@launch
				}

				val professionals = DatabaseManager.db
					.collection(User.COLLECTION_NAME)
					.whereEqualTo(User.Fields.USER_TYPE, "profissional")
					.get()
					.await()
					.documents
					.mapNotNull { doc ->
						if (doc.id !in permissions) {
							return@mapNotNull null
						}
						User(
							id = doc.id,
							name = doc.getString(User.Fields.NAME).orEmpty(),
							email = doc.getString(User.Fields.EMAIL).orEmpty(),
							user_type = Utils.UserType.PROFISSIONAL
						)
					}
					.sortedBy {
						it.name.lowercase()
					}

				if (professionals.isEmpty()) {
					showSnackbar(getString(R.string.no_professional_found), Utils.SnackBarType.INFO)
					return@launch
				}

				dialogBinding.body.removeAllViews()

				professionals.forEach { professional ->
					val option = SelectOptionItemView(requireContext(), type = Utils.SelectOptionItemType.CHECKBOX).apply {
						title = if (professional.email.isBlank()) {
							professional.name.ifBlank {
								getString(R.string.nameless_professional)
							}
						} else {
							"${professional.name} (${professional.email})"
						}

						itemId = professional.id
						checked = professional.id in professionalList
					}

					dialogBinding.body.addView(option)
				}

			} catch (e: Exception) {
				Log.e(MedicalPermission.COLLECTION_NAME,"loadProfessionals:failure",e)

				if (_binding != null) {
					showSnackbar(getString(R.string.load_professionals_wasnt_possible), Utils.SnackBarType.WARNING)
				}
			}
		}
	}

	private fun updateSummary() {
		lifecycleScope.launch {
			try {
				originalSymptomList = Symptom.getBetweenDates(periodStartDate,periodEndDate)

				symptomList = originalSymptomList.filter {
					!removedSymptomsList.contains(it.id)
				}

				val average = symptomList
					.getIntensityAverage()

				binding.apply {
					intensityIcon.imageTintList = ColorStateList.valueOf(
						Utils.intensityToColor(requireContext(),average)
					)

					numberSymptomsRegisters.text = symptomList.size.toString()

					intensityAverage.text =
						getString(R.string.intensity_report,average)
							.replace('.', ',')

					mostAffectedArea.text =
						symptomList.getMostAffectArea()
							?: getString(R.string.none_registered)
				}

			} catch (e: Exception) {
				Log.e(Report.COLLECTION_NAME,"getSymptomsByDate:failure",e)
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}
