package com.unnebulous.consultapronta.userdata

import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.MedicalPermission
import com.unnebulous.consultapronta.database.Professional
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.BottomSheetBinding
import com.unnebulous.consultapronta.databinding.FragmentMedicalPermissionsBinding
import com.unnebulous.consultapronta.databinding.LayoutBottomSheetAddProfessionalBinding
import com.unnebulous.consultapronta.recyclerview.adapter.MedicalPermissionsAdapter
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.getEnum
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import com.unnebulous.consultapronta.utils.extensions.recyclerviewSpacing
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.views.DualToggleSelectorView
import com.unnebulous.consultapronta.views.SelectOptionItemView
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.collections.iterator
import kotlin.sequences.forEach

const val PERMISSION_MEDICATIONS = "prescribe_medications"
const val PERMISSION_EXAMS = "request_exam"
const val PERMISSION_APPOINTMENTS = "request_appointments"
class MedicalPermissions : Fragment() {
	private var _binding: FragmentMedicalPermissionsBinding? = null
	private val binding get() = _binding!!

	private val professionalMedicalPermissions = mutableMapOf<String, Map<String, Boolean>>()
	private val professionalMedicalAccessStatus = mutableMapOf<String, Utils.MedicalAccessStatus?>()
	private val medicalPermissions = mutableMapOf<String, MedicalPermission>()
	private lateinit var medicalPermissionsListener: ListenerRegistration

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentMedicalPermissionsBinding.inflate(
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
			setScreenTitle(getString(R.string.medical_permissions_title))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			val adapter = MedicalPermissionsAdapter().apply {
				onPermissionChangeClick = { professionalId ->
					onCardPermissionChangeClick(professionalId)
				}

				getPermissionCount = { professionalId ->
					professionalMedicalPermissions[professionalId]?.filter {
						it.value
					}?.count() ?: 0
				}

				checkStatus = { professionalId ->
					when (professionalMedicalAccessStatus[professionalId]) {
						Utils.MedicalAccessStatus.ACTIVE -> true
						Utils.MedicalAccessStatus.REVOKED -> false
						else -> null
					}
				}

				onCardClick = { userId ->
					changeFragmentWithBackStack(ViewExternalProfile.newInstance(userId))
				}

				submitList(listOf(
					Professional(),
					Professional(),
					Professional()
				))
			}

			recyclerview.apply {
				this.adapter = adapter
				this.addItemDecoration(recyclerviewSpacing)
			}

			addNewProfessional.setOnClickListener {
				addNewProfessional()
			}

			medicalPermissionsListener = MedicalPermission
				.collection
				.addSnapshotListener { snapshots, e ->
					if (e != null) {
						Log.e(MedicalPermission.COLLECTION_NAME, "getMedicalPermissionsListener:failure", e)
						return@addSnapshotListener
					}
					if (snapshots == null) {
						return@addSnapshotListener
					}

					lifecycleScope.launch {
						adapter.submitList(getProfessionals(snapshots))
					}
				}
		}
	}

	private fun catchOptionsSelected(dialog: BottomSheetBinding): Map<String, Boolean> {
		val values = mutableMapOf<String, Boolean>()

		dialog.body.children.forEach { view ->
			if (view is SelectOptionItemView) {
				values[view.itemId] = view.checked
			}
		}

		return values
	}

	private suspend fun getProfessionals(medicalPermissionCollection: QuerySnapshot): List<Professional> {
		val professionals = mutableListOf<Professional>()

		medicalPermissionCollection.forEach { doc ->
			val professional = DatabaseManager
				.db
				.collection(User.COLLECTION_NAME)
				.document(doc.getString(MedicalPermission.Fields.PROFESSIONAL_ID)!!)
				.get()
				.await()

			professionalMedicalPermissions[professional.id] = mapOf(
				PERMISSION_MEDICATIONS to (doc.getBoolean("${MedicalPermission.Fields.PERMISSIONS}.$PERMISSION_MEDICATIONS") ?: false),
				PERMISSION_EXAMS to (doc.getBoolean("${MedicalPermission.Fields.PERMISSIONS}.$PERMISSION_EXAMS") ?: false),
				PERMISSION_APPOINTMENTS to (doc.getBoolean("${MedicalPermission.Fields.PERMISSIONS}.$PERMISSION_APPOINTMENTS") ?: false)
			)

			professionalMedicalAccessStatus[professional.id] = doc.getEnum<Utils.MedicalAccessStatus>(MedicalPermission.Fields.STATUS)
			medicalPermissions[professional.id] = MedicalPermission.fromDocument(doc)

			professionals.add(
				Professional(
					doc.id,
					name = professional.getString(User.Fields.NAME),
					crm = professional.getString(Professional.Fields.CRM),
					uf = professional.getString(Professional.Fields.UF),
					email = professional.getString(User.Fields.EMAIL),
					phoneNumber = professional.getString(User.Fields.PHONE),
					operationArea = professional.getString(Professional.Fields.OPERATION_AREA)
				)
			)
		}

		return professionals
	}

	private suspend fun getProfessionalByEmail(email: String): Professional? {
		val snapshot = DatabaseManager
			.db
			.collection(User.COLLECTION_NAME)
			.whereEqualTo(User.Fields.EMAIL, email)
			.whereIn(User.Fields.USER_TYPE, listOf("professional", "profissional"))
			.get()
			.await()

		if (snapshot.isEmpty) return null

		val doc = snapshot.documents.first()
		return Professional(
			id = doc.id,
			name = doc.getString(User.Fields.NAME),
			crm = doc.getString(Professional.Fields.CRM),
			uf = doc.getString(Professional.Fields.UF),
			email = doc.getString(User.Fields.EMAIL),
			phoneNumber = doc.getString(User.Fields.PHONE),
			operationArea = doc.getString(Professional.Fields.OPERATION_AREA),
		)
	}

	private fun onCardPermissionChangeClick(professionalId: String) {
		configBottomSheet { dialogBinding, dialog ->
			dialogBinding.icon.setImageResource(R.drawable.ic_shield_switch)
			dialogBinding.title.visibility = View.GONE

			dialogBinding.body.apply {
				var isPending = false

				addView(TextView(requireContext()).apply {
					text = getString(R.string.access_status)
					textSize = 16f
					setTypeface(null, Typeface.BOLD)
					setTextColor(ContextCompat.getColor(requireContext(), R.color.textDark))
					layoutParams = LinearLayout.LayoutParams(
						LinearLayout.LayoutParams.WRAP_CONTENT,
						LinearLayout.LayoutParams.WRAP_CONTENT
					)
				})

				addView(DualToggleSelectorView(requireContext()).apply {
					val medicalStatus = professionalMedicalAccessStatus[professionalId]

					option = if (medicalStatus == Utils.MedicalAccessStatus.PENDING) {
						Utils.MedicalAccessStatus.REVOKED
					} else{
						medicalStatus
					} as Enum<*>


					layoutParams = LinearLayout.LayoutParams(
						LinearLayout.LayoutParams.WRAP_CONTENT,
						LinearLayout.LayoutParams.WRAP_CONTENT
					).apply {
						setHorizontalGravity(Gravity.CENTER_HORIZONTAL)
					}

					setFirstOptionText(getString(R.string.access_status_active))
					setSecondOptionText(getString(R.string.access_status_revoked))
					recalcUi()
					setOnClickListener {
						professionalMedicalAccessStatus[professionalId] = switch<Utils.MedicalAccessStatus>()
					}

					if (professionalMedicalAccessStatus[professionalId] == Utils.MedicalAccessStatus.PENDING) {
						blockClick()
						isPending = true
					}
				})

				if (isPending) {
					addView(TextView(requireContext()).apply {
						text = getString(R.string.pending_status_message)
						textSize = 16f
						setTypeface(null, Typeface.BOLD)
						setTextColor(ContextCompat.getColor(requireContext(), R.color.error))
						layoutParams = LinearLayout.LayoutParams(
							LinearLayout.LayoutParams.WRAP_CONTENT,
							LinearLayout.LayoutParams.WRAP_CONTENT
						)
					})
				}

				addView(TextView(requireContext()).apply {
					text = getString(R.string.permissions_label)
					textSize = 16f
					setTypeface(null, Typeface.BOLD)
					setTextColor(ContextCompat.getColor(requireContext(), R.color.textDark))
					layoutParams = LinearLayout.LayoutParams(
						LinearLayout.LayoutParams.WRAP_CONTENT,
						LinearLayout.LayoutParams.WRAP_CONTENT
					)
				})

				val permissions = mapOf(
					PERMISSION_MEDICATIONS to getString(R.string.permission_prescribe_medications),
					PERMISSION_EXAMS to getString(R.string.permission_request_exams),
					PERMISSION_APPOINTMENTS to getString(R.string.permission_request_consultations)
				)

				for ((key, title) in permissions) {
					val option = SelectOptionItemView(
						requireContext(),
						type = Utils.SelectOptionItemType.CHECKBOX
					).apply {
						this.itemId = key
						this.title = title
						this.checked = professionalMedicalPermissions[professionalId]?.get(key) ?: false
					}
					addView(option)
				}
			}

			dialogBinding.positiveButton.apply {
				val permissionsGranted = mutableMapOf(
					PERMISSION_MEDICATIONS to false,
					PERMISSION_EXAMS to false,
					PERMISSION_APPOINTMENTS to false
				)

				text = getString(R.string.confirm_changes)
				setOnClickListener {
					for ((optionId, isChecked) in catchOptionsSelected(dialogBinding)) {
						permissionsGranted[optionId] = isChecked
					}

					lifecycleScope.launch {
						dialogBinding.positiveButton.isEnabled = false

						try {
							val medicalPermission = medicalPermissions[professionalId]!!
							val updatedMedicalPermission =
								MedicalPermission.Companion.FormData(
									professionalMedicalAccessStatus[professionalId],
									permissionsGranted,
									medicalPermission.professional_id,
									medicalPermission.created_at
								).apply {
									val actualMedicalAccessStatus = this.status
									if (actualMedicalAccessStatus != medicalPermission.status) {
										when (actualMedicalAccessStatus) {
											Utils.MedicalAccessStatus.ACTIVE -> {
												this.granted_at = FieldValue.serverTimestamp()
												this.revoked_at = null
											}

											Utils.MedicalAccessStatus.REVOKED -> {
												this.granted_at = null
												this.revoked_at = FieldValue.serverTimestamp()
											}

											else -> {
												this.granted_at = null
												this.revoked_at = null
											}
										}
									} else {
										this.granted_at = medicalPermission.granted_at
										this.revoked_at = medicalPermission.revoked_at
									}
								}

							MedicalPermission
								.collection
								.document(medicalPermission.id)
								.set(updatedMedicalPermission.toMap())

							dialog.dismiss()
							showSnackbar(getString(R.string.success_updating_medical_permissions), Utils.SnackBarType.SUCCESS)
						} catch (e: Exception) {
							Log.e(MedicalPermission.COLLECTION_NAME, "submitMedicalPermission:failure", e)
							showSnackbar(getString(R.string.error_not_updating_medical_permissions), Utils.SnackBarType.DANGER)
						}

						dialogBinding.positiveButton.isEnabled = true
					}
				}
			}
		}
	}

	private fun addNewProfessional() {
		configBottomSheet { dialogBinding, dialog ->
			dialogBinding.apply {
				icon.isVisible = false
				title.text = getString(R.string.add_professional)
				positiveButton.isVisible = false

				val formBinding = LayoutBottomSheetAddProfessionalBinding.inflate(
					layoutInflater,
					dialogBinding.body,
					false
				)

				formBinding.searchButton.setOnClickListener {
					lifecycleScope.launch {
						val email = formBinding.emailInput.text.toString().trim()
						val professional = getProfessionalByEmail(email)

						if (professional != null) {
							formBinding.apply {
								professionalName.text = professional.name
								professionalCrm.text = getString(R.string.crm_display, professional.crm, professional.uf)
								professionalInfo.isVisible = true

								professionalInfo.setOnClickListener {
									lifecycleScope.launch {
										val existingPermission = MedicalPermission
											.collection
											.document(professional.id)
											.get()
											.await()

										if (existingPermission.exists()) {
											showSnackbar(getString(R.string.error_medical_permission_already_exists))
											return@launch
										}

										val permission = MedicalPermission.Companion.FormData(
											status = Utils.MedicalAccessStatus.PENDING,
											permissions = mapOf(
												PERMISSION_MEDICATIONS to false,
												PERMISSION_EXAMS to false,
												PERMISSION_APPOINTMENTS to false
											),
											professional_id = professional.id
										)

										MedicalPermission
											.collection
											.document(professional.id)
											.set(permission.new())

										dialog.dismiss()
									}
								}
							}
						}
					}
				}

				body.addView(formBinding.root)
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
		medicalPermissionsListener.remove()
	}
}