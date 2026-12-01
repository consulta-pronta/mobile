package com.unnebulous.consultapronta

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import com.unnebulous.consultapronta.appointment.AppointmentListing
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.FragmentMoreBinding
import com.unnebulous.consultapronta.medication.MedicationListing
import com.unnebulous.consultapronta.report.ReportListing
import com.unnebulous.consultapronta.userdata.EditProfile
import com.unnebulous.consultapronta.userdata.HealthInformation
import com.unnebulous.consultapronta.userdata.MedicalPermissions
import com.unnebulous.consultapronta.userdata.Settings
import com.unnebulous.consultapronta.userdata.ViewProfile
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.clearCache
import com.unnebulous.consultapronta.utils.extensions.setNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import com.unnebulous.consultapronta.utils.extensions.changeActivityWithBackStackCleared

class More : Fragment() {
	private var _binding: FragmentMoreBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentMoreBinding.inflate(
			inflater,
			container,
			false
		)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		updateHeader {
			changeHeaderType(Utils.HeaderType.COMPACT)
		}
		setNavbarEntryActive(Utils.NavbarButton.FIFTH)
		binding.apply {
			applyBoldTextIfEnabled(root)

			viewProfileButton.setOnClickListener {
				changeFragmentWithBackStack(ViewProfile())
			}

			editProfileButton.setOnClickListener {
				changeFragmentWithBackStack(EditProfile())
			}

			settingsButton.setOnClickListener {
				changeFragmentWithBackStack(Settings())
			}

			setUserOptions()

			cleanCacheButton.setOnClickListener {
				requireContext().clearCache()
				showSnackbar(
					getString(R.string.succesfully_cache_deleted),
					Utils.SnackBarType.SUCCESS,
					Snackbar.LENGTH_SHORT
				)
			}

			exitAccountButton.setOnClickListener {
				onExitClicked()
			}

			try {
				val userData = AuthManager.userInFirestore

				userName.text = userData.name
				userEmail.text = userData.email
				userPhoneNumber.text = Utils.applyMask(Utils.PHONE_MASK, userData.phone)
			} catch (e: Exception) {
				Log.wtf(User.COLLECTION_NAME, "getUserData:failure", e)
				showSnackbar(getString(R.string.error_generic), Utils.SnackBarType.DANGER)
			}
		}
	}

	private fun setUserOptions() {
		binding.apply {
			binding.apply {
				healthInformationOption.setOnClickListener {
					changeFragmentWithBackStack(HealthInformation())
				}

				medicalPermissionsOption.setOnClickListener {
					changeFragmentWithBackStack(MedicalPermissions())
				}

				reportsOption.setOnClickListener {
					changeFragmentWithBackStack(ReportListing())
				}

				examsOption.setOnClickListener {
					changeFragmentWithBackStack(Exam())
				}

				medicationsOption.setOnClickListener {
					changeFragmentWithBackStack(MedicationListing())
				}

				appointmentsOption.setOnClickListener {
					changeFragmentWithBackStack(AppointmentListing())
				}
			}
		}
	}

	private fun onExitClicked() {
		configBottomSheet { dialogBinding, _ ->
			dialogBinding.apply {
				icon.setImageResource(R.drawable.ic_logout)
				title.text = getString(R.string.exit_account)
				body.apply {
					val subtitle = TextView(context).apply {
						text = getString(R.string.exit_account_subtitle)
					}
					val description = TextView(context).apply {
						text = getString(R.string.exit_account_description)
						textSize = 14f
					}

					listOf(subtitle, description).forEach {
						it.textAlignment = View.TEXT_ALIGNMENT_CENTER
						it.setTextColor(ContextCompat.getColor(context, R.color.textDark))
					}

					addView(subtitle)
					addView(description)
				}

				positiveButton.text = title.text
				positiveButton.setOnClickListener {
					AuthManager.auth.signOut()

					changeActivityWithBackStackCleared(AuthActivity::class.java)
				}
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}