package com.unnebulous.consultapronta.report

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.MedicalPermission
import com.unnebulous.consultapronta.database.Report
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.FragmentReportListingBinding
import com.unnebulous.consultapronta.recyclerview.adapter.ReportListAdapter
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.recyclerviewSpacing
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ReportListing : Fragment() {

	private var _binding: FragmentReportListingBinding? = null
	private val binding get() = _binding!!

	private lateinit var reportListener: ListenerRegistration

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentReportListingBinding.inflate(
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
			setScreenTitle(getString(R.string.screentitle_reports_screen_title))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			lifecycleScope.launch {
				try {
					recyclerview.apply {
						adapter = ReportListAdapter().apply {
							onClick = { report ->
								changeFragmentWithBackStack(
									ViewReport.newInstance(
										report.id,
										report.owner_id
									)
								)
							}

							renameReport = { report ->
								showRenameDialog(report)
							}

							deleteReport = { report ->
								showConfirmationDialog(
									getString(R.string.wish_to_delete_report),
									getString(R.string.on_confirm_delete_report)
								) {
									DatabaseManager.userDocument(
										Report.COLLECTION_NAME,
										report.id,
										report.owner_id
									).delete().await()
								}
							}

							allowedProfessionals = { report ->
								showAllowedProfessionals(report)
							}
						}

						addItemDecoration(recyclerviewSpacing)
					}

					addNewReport.setOnClickListener {
						changeFragmentWithBackStack(GenerateReport())
					}

					loadReports()
				} catch (e: Exception) {
					Log.e(Report.COLLECTION_NAME, "getReports:failure", e)
					showSnackbar(getString(R.string.error_to_load_reports), Utils.SnackBarType.DANGER)
				}
			}
		}
	}


	private fun loadReports() {
		lifecycleScope.launch {
			try {
				val uid = AuthManager.uid
					?: throw Exception(getString(R.string.user_not_authenticated))

				reportListener = DatabaseManager.userCollection(
					Report.COLLECTION_NAME,
					uid
				).addSnapshotListener { snapshots, e ->
					if (e != null) {
						Log.e(Report.COLLECTION_NAME, "getReportsListener:failure",e)
						return@addSnapshotListener
					}

					if (snapshots == null) return@addSnapshotListener

					val reports = snapshots.documents.mapNotNull {
						Report.fromDocument(it)
					}

					(binding.recyclerview.adapter as? ReportListAdapter)
						?.submitList(
							reports.sortedByDescending {
								it.created_at?.toDate()?.time ?: 0L
							}
						)
				}

			} catch (e: Exception) {
				Log.e(Report.COLLECTION_NAME, "loadReports:failure", e)

				if (_binding != null) {
					showSnackbar(getString(R.string.error_to_load_reports), Utils.SnackBarType.DANGER)
				}
			}
		}
	}

	@SuppressLint("UseCompatTextViewDrawableApis")
	private fun showRenameDialog(report: Report) {
		configBottomSheet { dialogBinding, dialog ->
			dialogBinding.icon.isVisible = false
			dialogBinding.title.text = getString(R.string.rename_report)

			val input = EditText(requireContext()).apply {
				layoutParams = ViewGroup.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT,
					ViewGroup.LayoutParams.WRAP_CONTENT
				)

				inputType = InputType.TYPE_CLASS_TEXT
				background = ContextCompat.getDrawable(
					context,
					R.drawable.shape_input
				)

				setCompoundDrawablesRelativeWithIntrinsicBounds(
					ContextCompat.getDrawable(
						context,
						R.drawable.ic_document
					),
					null,
					null,
					null
				)

				compoundDrawablePadding = 20
				hint = getString(R.string.hint_type_new_name)
				setText(report.title)

				setTextColor(ContextCompat.getColor(context, R.color.textLight))

				setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))

				compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
			}

			dialogBinding.body.addView(input)

			dialogBinding.positiveButton.apply {
				text = getString(R.string.save)

				setOnClickListener {
					val newTitle = input.text.toString().trim()
					if (newTitle.isBlank()) {
						showSnackbar(getString(R.string.type_valid_name), Utils.SnackBarType.WARNING)
						return@setOnClickListener
					}

					lifecycleScope.launch {
						try {
							DatabaseManager.userDocument(
								Report.COLLECTION_NAME,
								report.id,
								report.owner_id
							).update(Report.Fields.TITLE, newTitle).await()

							dialog.dismiss()

						} catch (e: Exception) {
							Log.e(Report.COLLECTION_NAME,"renameReport:failure",e)
							showSnackbar(getString(R.string.failed_to_rename_report), Utils.SnackBarType.DANGER)
						}
					}
				}
			}
		}
	}

	private fun showConfirmationDialog(title: String, message: String, onConfirm: suspend () -> Unit) {
		MaterialAlertDialogBuilder(requireContext())
			.setTitle(title)
			.setMessage(message)
			.setNegativeButton(getString(R.string.cancel), null)
			.setPositiveButton(getString(R.string.delete)) { _, _ ->
				lifecycleScope.launch {
					try {
						onConfirm()
						showSnackbar(getString(R.string.report_deleted), Utils.SnackBarType.SUCCESS)
					} catch (e: Exception) {
						Log.e(Report.COLLECTION_NAME,"deleteReport:failure",e)
						showSnackbar(getString(R.string.failed_to_delete_report), Utils.SnackBarType.DANGER)
					}
				}
			}
			.show()
	}

	private fun showAllowedProfessionals(report: Report) {
		lifecycleScope.launch {
			try {
				if (report.professionals.isEmpty()) {
					showSnackbar(getString(R.string.no_professional_allowed))
					return@launch
				}

				val professionals = report.professionals.mapNotNull { professionalId ->
					val document = DatabaseManager
						.db
						.collection("users")
						.document(professionalId)
						.get()
						.await()

					if (!document.exists()) {
						null
					} else {
						document
							.getString(User.Fields.NAME)
							?.ifBlank { getString(R.string.nameless_professional) }
							?: getString(R.string.nameless_professional)
					}
				}

				if (professionals.isEmpty()) {
					showSnackbar(getString(R.string.failed_to_find_professionals), Utils.SnackBarType.WARNING)
					return@launch
				}

				MaterialAlertDialogBuilder(requireContext())
					.setTitle(getString(R.string.allowed_professionals))
					.setItems(professionals.toTypedArray(), null)
					.setPositiveButton(getString(R.string.close), null)
					.show()

			} catch (e: Exception) {
				Log.e(MedicalPermission.COLLECTION_NAME,"getAllowedProfessionals:failure",e)
				showSnackbar(getString(R.string.failed_to_load_allowed_professionals), Utils.SnackBarType.DANGER)
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
		reportListener.remove()
	}
}