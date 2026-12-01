package com.unnebulous.consultapronta.userdata

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.EmailAuthProvider
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.FragmentSettingsBinding
import com.unnebulous.consultapronta.databinding.LayoutBottomSheetChangePasswordBinding
import com.unnebulous.consultapronta.utils.DataStore
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class Settings : Fragment() {
	private var _binding: FragmentSettingsBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentSettingsBinding.inflate(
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
			setScreenTitle(getString(R.string.settings))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()

		binding.apply {
			applyBoldTextIfEnabled(root)

			val dataStore = DataStore(requireContext())

			lifecycleScope.launch {
				val isBoldEnabled = dataStore.isBoldTextEnabled().first()
				val isHighContrastEnabled = dataStore.isHighContrastEnabled().first()

				if (switchBold.isChecked != isBoldEnabled) {
					switchBold.isChecked = isBoldEnabled
				}

				if (switchContrast.isChecked != isHighContrastEnabled) {
					switchContrast.isChecked = isHighContrastEnabled
				}

				switchBold.setOnCheckedChangeListener { _, isChecked ->
					lifecycleScope.launch {
						dataStore.setBoldTextEnabled(isChecked)
						requireActivity().recreate()
					}
				}

				switchContrast.setOnCheckedChangeListener { _, isChecked ->
					lifecycleScope.launch {
						dataStore.setHighContrastEnabled(isChecked)
						requireActivity().recreate()
					}
				}
			}

			alterPasswordOption.setOnClickListener {
				changePassword()
			}
		}
	}

	private fun changePassword() {
		configBottomSheet { dialogBinding, dialog ->
			dialogBinding.icon.setImageResource(R.drawable.ic_password_lock)
			dialogBinding.title.text = getString(R.string.alter_password_label)

			val user = AuthManager.user
			val formBinding = LayoutBottomSheetChangePasswordBinding.inflate(
				layoutInflater,
				dialogBinding.body,
				false
			)
			var isPasswordValid = false
			var isPasswordCorrect = false

			formBinding.apply {
				Utils.configPasswordValidation(
					requireContext(),
					passwordInput,
					confirmPasswordInput,
					passwordErrorsLayout,
					passwordErrorLength,
					passwordErrorCaps,
					passwordErrorNumbers,
					passwordErrorEquals,
				) { isValid, isCorrect ->
					isPasswordValid = isValid
					isPasswordCorrect = isCorrect
				}
			}

			dialogBinding.body.addView(formBinding.root)

			dialogBinding.positiveButton.apply {
				text = getString(R.string.save)

				setOnClickListener {
					val oldPassword = formBinding.oldPasswordInput.text.toString()
					val newPassword = formBinding.passwordInput.text.toString()

					if (!isPasswordValid) {
						showSnackbar(getString(R.string.error_password_not_valid))
						return@setOnClickListener
					} else if (!isPasswordCorrect) {
						showSnackbar(getString(R.string.error_password_not_the_same))
						return@setOnClickListener
					}

					val authCredential = EmailAuthProvider.getCredential(
						user?.email!!,
						oldPassword
					)
					dialogBinding.positiveButton.isEnabled = false
					lifecycleScope.launch {
						try {
							user.reauthenticate(authCredential).await()
							user.updatePassword(newPassword).await()
							showSnackbar(getString(R.string.success_updating_password), Utils.SnackBarType.SUCCESS)
							dialog.dismiss()
						} catch (e: Exception) {
							Log.i(User.COLLECTION_NAME, "updateUserPassword:error", e)
							showSnackbar(getString(R.string.error_generic), Utils.SnackBarType.DANGER)
						} finally {
							dialogBinding.positiveButton.isEnabled = true
						}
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