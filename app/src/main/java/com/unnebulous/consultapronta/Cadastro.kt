package com.unnebulous.consultapronta

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import br.com.colman.simplecpfvalidator.isCpf
import com.google.android.gms.tasks.Task
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.firebase.Timestamp
import com.google.firebase.auth.AuthResult
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.FragmentCadastroBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import kotlin.properties.Delegates

class Cadastro : Fragment() {
	private var _binding: FragmentCadastroBinding? = null
	private val binding get() = _binding!!

	private val dateFormatter by lazy { DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT)) }

	private var part by Delegates.observable(1) { _, old, new ->
		binding.apply {
			when (old) {
				1 -> firstPart.isVisible = false
				2 -> secondPart.isVisible = false
				3 -> thirdPart.isVisible = false
			}

			when (new) {
				1 -> {
					firstPart.isVisible = true
					previousButton.isVisible = false
				}
				2 -> {
					secondPart.isVisible = true
					previousButton.isVisible = true
				}
				3 -> {
					thirdPart.isVisible = true
				}
			}
		}
	}

	var userType = Utils.UserType.PACIENTE
	var email = ""
	var phoneNumber = ""
	var password = ""
	var confirmPassword = ""
	var isPasswordValid = false
	var isPasswordCorrect = false
	var name = ""
	var cpf = ""
	var address = ""
	var birthDate: LocalDate? = null
	var biologicalSex = ""
	var genderIdentity = ""
	var weight: Float? = null
	var height: Float? = null
	var bloodType = ""
	var crm = ""
	var uf = ""
	var speciality = ""
	var operationArea = ""

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentCadastroBinding.inflate(layoutInflater, container, false)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)

		binding.userTypeSwitch.option = Utils.UserType.PACIENTE

		configSelects()

		binding.header.setGoBackButtonOnClickListener {
			popBackStack()
		}

		binding.userTypeSwitch.setOnClickListener {
			userType = binding.userTypeSwitch.switch()

			if (userType == Utils.UserType.PACIENTE) {
				binding.apply {
					professionalCrmInputs.visibility = View.GONE
					specialityInput.visibility = View.GONE
					operationAreaInput.visibility = View.GONE

					patientDataInputs.visibility = View.VISIBLE
					bloodtypeInputlayout.visibility = View.VISIBLE
				}
			} else {
				binding.apply {
					professionalCrmInputs.visibility = View.VISIBLE
					specialityInput.visibility = View.VISIBLE
					operationAreaInput.visibility = View.VISIBLE

					patientDataInputs.visibility = View.GONE
					bloodtypeInputlayout.visibility = View.GONE
				}
			}
		}

		binding.signInButton.setOnClickListener {
			changeFragmentWithBackStack(Login())
		}

		binding.nextButton.setOnClickListener {
			if (part == 3) {
				if (verifyInputs()) {
					val userData = mutableMapOf<String, Any>().apply {
						if (userType == Utils.UserType.PACIENTE) {
							this["weight"] = weight!!
							this["height"] = height!!
							this["blood_type"] = bloodType
						} else {
							this["crm"] = crm
							this["operation_area"] = operationArea
							this["speciality"] = speciality
							this["uf"] = uf
						}
					}

					(activity as AuthActivity).userTemp = UserTemp(
						name = name,
						email = email,
						phone = phoneNumber,
						password = password,
						cpf = cpf,
						address = address,
						biological_sex = biologicalSex,
						gender = genderIdentity,
						user_type = userType,
						birth_date = birthDate?.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))!!,
						user_data = userData
					)

					changeFragmentWithBackStack(CadastroFormaContato())
					part = 1
				}
			} else if (verifyInputs()) {
				part++
			}
		}

		binding.previousButton.setOnClickListener {
			part--
		}

		binding.birthDateInput.setOnClickListener {
			Utils.showDatePicker(this, defaultDate = birthDate ?: LocalDate.now()) { date ->
				birthDate = date

				binding.birthDateInput.text = date.format(dateFormatter)
				binding.birthDateInput.setTextColor(ContextCompat.getColor(requireContext(), R.color.textLight))
			}
		}

		configPasswordInputs()

		binding.cpfInput.addTextChangedListener(Utils.buildCpfMask())
		binding.phoneNumberInput.addTextChangedListener(Utils.buildPhoneMask())
	}

	private fun verifyInputs(): Boolean {
		var isValid = true
		var validEmail = true
		var validCPF = true
		var oneOrMoreInputBlank = false

		val verifyInputsList: (List<String>) -> Unit = { inputs ->
			oneOrMoreInputBlank = false
			for (item in inputs) {
				if (item.trim().isBlank()) {
					oneOrMoreInputBlank = true
					break
				}
			}

		}

		binding.apply {
			when (part) {
				1 -> {
					email = emailInput.text.toString().trim()
					phoneNumber = phoneNumberInput.text.toString().trim()

					verifyInputsList(listOf(email, phoneNumber))

					validEmail = Patterns.EMAIL_ADDRESS.matcher(email).matches()

					isValid = !oneOrMoreInputBlank && isPasswordCorrect && validEmail
				}

				2 -> {
					name = nameInput.text.toString().trim()
					cpf = cpfInput.text.toString().trim()
					address = addressInput.text.toString().trim()

					verifyInputsList(listOf(name, cpf, address))

					validCPF = cpf.isCpf()

					isValid = !oneOrMoreInputBlank && birthDate != null && validCPF
				}

				3 -> {
					biologicalSex = biologicalSexInput.text.toString()
					genderIdentity = genderIdentityInput.text.toString()

					val isUserSpecificInputValid = if (userType == Utils.UserType.PACIENTE) {
						weight = weightInput.text.toString().trim().toFloatOrNull()
						height = heightInput.text.toString().trim().toFloatOrNull()
						bloodType = bloodtypeInput.text.toString().trim()

						verifyInputsList(listOf(bloodType))

						!oneOrMoreInputBlank && weight != null && height != null
					} else {
						crm = crmInput.text.toString().trim()
						uf = crmUfInput.text.toString().trim()
						speciality = specialityInput.text.toString().trim()
						operationArea = operationAreaInput.text.toString().trim()

						verifyInputsList(listOf(crm, uf, speciality, operationArea))

						!oneOrMoreInputBlank
					}

					verifyInputsList(listOf(biologicalSex, genderIdentity))

					isValid = isUserSpecificInputValid && !oneOrMoreInputBlank
				}
			}
		}

		if (!isValid) {
			val error = if (!validEmail) {
				getString(R.string.error_invalid_email)
			} else if (!validCPF) {
				getString(R.string.error_invalid_cpf)
			}  else if (!isPasswordValid) {
				getString(R.string.error_password_not_valid)
			} else if (!isPasswordCorrect) {
				getString(R.string.error_password_not_the_same)
			} else {
				getString(R.string.error_blank_input)
			}

			showSnackbar(error, Utils.SnackBarType.WARNING)
		}

		return isValid
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}

	private fun configPasswordInputs() {
		binding.apply {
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
	}

	private fun configSelects() {
		val ufs = Utils.UF.entries.map { it.name }.toTypedArray()
		setupSelect(binding.crmUfInput, ufs)

		val bloodTypes = Utils.BLOODTYPE.entries.map { it.display }.toTypedArray()
		setupSelect(binding.bloodtypeInput, bloodTypes)

		val biologicalSexes = resources.getStringArray(R.array.biologicalSexes)

		setupSelect(binding.biologicalSexInput, biologicalSexes)

		val genderIdentityArray = resources.getStringArray(R.array.genderIdentityArray)
		setupSelect(binding.genderIdentityInput, genderIdentityArray)
	}

	override fun onResume() {
		super.onResume()
		birthDate?.let {
			binding.birthDateInput.text = it.format(dateFormatter)
			binding.birthDateInput.setTextColor(ContextCompat.getColor(requireContext(), R.color.textLight))
		}
	}
}