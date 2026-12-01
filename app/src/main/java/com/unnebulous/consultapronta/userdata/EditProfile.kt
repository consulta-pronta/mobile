package com.unnebulous.consultapronta.userdata

import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.util.Patterns
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.FieldValue
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.FragmentEditProfileBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.setupSelect
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.toEditable
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.text.isBlank

class EditProfile : Fragment() {
	private var _binding: FragmentEditProfileBinding? = null
	private val binding get() = _binding!!

	private var oldAddress: String? = null
	private var oldGenderIdentity: String? = null
	private var oldBirthDate = LocalDate.MIN
	private var birthDate: LocalDate = LocalDate.MIN

	private val updatedContactForms = mutableMapOf<String, String>()
	private val removedContactForms = mutableListOf<String>()

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentEditProfileBinding.inflate(
			inflater,
			container,
			false
		)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		updateHeader {
			changeHeaderType(Utils.HeaderType.TITLED)
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		applyBoldTextIfEnabled(binding.root)

		try {
			val userData = AuthManager.userInFirestore

			binding.apply {
				setupSelect(genderIdentityInput, resources.getStringArray(R.array.genderIdentityArray))

				userData.apply {
					val birthDate = LocalDate.parse(userData.birth_date)
					oldBirthDate = birthDate
					this@EditProfile.birthDate = birthDate

					userName.text = name
					getContactForms(contact_forms)

					birthDateInput.text = birthDate.format(DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT)))
					genderIdentityInput.text = gender.toEditable()
					oldGenderIdentity = gender
					addressInput.text = address.toEditable()
					oldAddress = address
				}
			}
			applyBoldTextIfEnabled(binding.root)
		} catch (e: Exception) {
			Log.wtf(User.COLLECTION_NAME, "getUserData:failure", e)
			showSnackbar(getString(R.string.error_generic), Utils.SnackBarType.DANGER)
		}

		binding.apply {
			birthDateInput.setOnClickListener {
				Utils.showDatePicker(this@EditProfile, defaultDate = birthDate) { date ->
					birthDate = date
					birthDateInput.text = date.format(DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT)))
				}
			}

			saveButton.setOnClickListener {
				lifecycleScope.launch {
					val newAddress = addressInput.text.toString().trim()
					val newGenderIdentity = genderIdentityInput.text.toString().trim()

					birthDateInput.isClickable = false
					switchEmail.isClickable = false
					switchSms.isClickable = false
					switchWhatsapp.isClickable = false
					switchTelegram.isClickable = false

					updatedContactForms.forEach { (key, value) ->
						DatabaseManager
							.userDocument
							.update("${User.Fields.CONTACT_FORMS}.$key", value)
					}
					updatedContactForms.clear()

					removedContactForms.forEach { contactForm ->
						DatabaseManager
							.userDocument
							.update("${User.Fields.CONTACT_FORMS}.$contactForm", FieldValue.delete())
					}
					removedContactForms.clear()

					if (oldAddress != null && oldAddress != newAddress) {
						DatabaseManager
							.userDocument
							.update(User.Fields.ADDRESS, newAddress)
						oldAddress = newAddress
					}

					if (oldGenderIdentity != null && oldGenderIdentity != newGenderIdentity) {
						DatabaseManager
							.userDocument
							.update(User.Fields.GENDER, newGenderIdentity)
						oldGenderIdentity = newGenderIdentity
					}

					if (
						oldBirthDate != LocalDate.MIN &&
						birthDate != LocalDate.MIN &&
						!birthDate.isEqual(oldBirthDate)
					) {
						DatabaseManager
							.userDocument
							.update(User.Fields.BIRTH_DATE, birthDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")))
						oldBirthDate = birthDate
					}

					AuthManager.userInFirestore = AuthManager.getUserData()!!

					birthDateInput.isClickable = true
					switchEmail.isClickable = true
					switchSms.isClickable = true
					switchWhatsapp.isClickable = true
					switchTelegram.isClickable = true

					showSnackbar(getString(R.string.success_edit_profile), Utils.SnackBarType.SUCCESS)
				}
			}
		}
	}

	private fun getContactForms(contactForms: Map<String, String>) {
		val email = contactForms["email"]
		val sms = contactForms["sms"]
		val whatsapp = contactForms["whatsapp"]
		val telegram = contactForms["telegram"]

		binding.apply {
			email?.let {
				emailOption.apply {
					subtitle = email
				}
				switchEmail.isChecked = true
			}

			sms?.let {
				smsOption.apply {
					subtitle = Utils.applyMask(Utils.PHONE_MASK, sms)
				}
				switchSms.isChecked = true
			}

			whatsapp?.let {
				whatsappOption.apply {
					subtitle = Utils.applyMask(Utils.PHONE_MASK, whatsapp)
				}
				switchWhatsapp.isChecked = true
			}

			telegram?.let {
				telegramOption.apply {
					checked = true
					subtitle = Utils.applyMask(Utils.PHONE_MASK, telegram)
				}
				switchTelegram.isChecked = true
			}
		}

		configEmailSwitch(email)
		configSmsSwitch(sms)
		configWhatsappSwitch(whatsapp)
		configTelegramSwitch(telegram)
	}

	private fun configEmailSwitch(email: String?) {
		binding.switchEmail.setOnCheckedChangeListener { button, isChecked ->
			if (isChecked) {
				configBottomSheet { dialogBinding, dialog ->
					dialogBinding.icon.visibility = View.GONE
					dialogBinding.title.text = getString(R.string.register_contact_form)

					val input = EditText(context).apply {
						layoutParams = ViewGroup.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT,
							ViewGroup.LayoutParams.WRAP_CONTENT
						)

						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
							setAutofillHints(View.AUTOFILL_HINT_EMAIL_ADDRESS)
						}

						inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
						background = ContextCompat.getDrawable(context, R.drawable.shape_input)
						setCompoundDrawablesRelativeWithIntrinsicBounds(
							ContextCompat.getDrawable(context, R.drawable.ic_email),
							null,
							null,
							null
						)
						compoundDrawablePadding = 20
						hint = getString(R.string.hint_type_contact_form)
						text = email?.toEditable()

						setTextColor(ContextCompat.getColor(context, R.color.textLight))
						setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))
						compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
					}

					dialogBinding.body.addView(input)

					dialogBinding.positiveButton.apply {
						text = getString(R.string.save)
						setOnClickListener {
							dialogBinding.body.children.forEach { view ->
								val input = view as EditText
								val text = input.text.toString().trim()

								if (text.isEmpty()) return@forEach

								if (!Patterns.EMAIL_ADDRESS.matcher(text).matches()) {
									showSnackbar(getString(R.string.error_invalid_email), Utils.SnackBarType.WARNING)
									return@forEach
								}

								binding.emailOption.subtitle = text
								updatedContactForms["email"] = text
								removedContactForms.remove("email")
							}

							dialog.dismiss()
						}
					}

					dialogBinding.negativeButton.setOnClickListener {
						dialog.dismiss()
					}

					dialog.setOnDismissListener {
						if (updatedContactForms["email"]?.isBlank() ?: true) {
							button.isChecked = false
						}
					}
				}
			} else {
				binding.emailOption.subtitle = ""
				updatedContactForms.remove("email")
				removedContactForms.add("email")
			}
		}
	}

	private fun configSmsSwitch(sms: String?) {
		binding.switchSms.setOnCheckedChangeListener { button, isChecked ->
			if (isChecked) {
				configBottomSheet { dialogBinding, dialog ->
					dialogBinding.icon.visibility = View.GONE
					dialogBinding.title.text = getString(R.string.register_contact_form)

					val input = EditText(context).apply {
						layoutParams = ViewGroup.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT,
							ViewGroup.LayoutParams.WRAP_CONTENT
						)

						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
							setAutofillHints(View.AUTOFILL_HINT_PHONE)
						}

						inputType = InputType.TYPE_CLASS_PHONE
						background = ContextCompat.getDrawable(context, R.drawable.shape_input)
						setCompoundDrawablesRelativeWithIntrinsicBounds(
							ContextCompat.getDrawable(context, R.drawable.ic_sms),
							null,
							null,
							null
						)
						compoundDrawablePadding = 20
						hint = getString(R.string.hint_type_contact_form)
						text = sms?.toEditable()

						setTextColor(ContextCompat.getColor(context, R.color.textLight))
						setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))
						compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
						addTextChangedListener(Utils.buildPhoneMask())
					}

					dialogBinding.body.addView(input)

					dialogBinding.positiveButton.apply {
						text = getString(R.string.save)
						setOnClickListener {
							dialogBinding.body.children.forEach { view ->
								val input = view as EditText
								val text = input.text.toString().trim()
								val unmaskedText = Utils.unmask(text)

								if (text.isEmpty()) return@forEach

								binding.smsOption.subtitle = text
								updatedContactForms["sms"] = unmaskedText
								removedContactForms.remove("sms")
							}

							dialog.dismiss()
						}
					}

					dialogBinding.negativeButton.setOnClickListener {
						dialog.dismiss()
					}

					dialog.setOnDismissListener {
						if (updatedContactForms["sms"]?.isBlank() ?: true) {
							button.isChecked = false
						}
					}
				}
			} else {
				binding.smsOption.subtitle = ""
				updatedContactForms.remove("sms")
				removedContactForms.add("sms")
			}
		}
	}

	private fun configWhatsappSwitch(whatsapp: String?) {
		binding.switchWhatsapp.setOnCheckedChangeListener { button, isChecked ->
			if (isChecked) {
				configBottomSheet { dialogBinding, dialog ->
					dialogBinding.icon.visibility = View.GONE
					dialogBinding.title.text = getString(R.string.register_contact_form)

					val input = EditText(context).apply {
						layoutParams = ViewGroup.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT,
							ViewGroup.LayoutParams.WRAP_CONTENT
						)

						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
							setAutofillHints(View.AUTOFILL_HINT_PHONE)
						}

						inputType = InputType.TYPE_CLASS_PHONE
						background = ContextCompat.getDrawable(context, R.drawable.shape_input)
						setCompoundDrawablesRelativeWithIntrinsicBounds(
							ContextCompat.getDrawable(context, R.drawable.ic_whatsapp_app),
							null,
							null,
							null
						)
						compoundDrawablePadding = 20
						hint = getString(R.string.hint_type_contact_form)
						text = whatsapp?.toEditable()

						setTextColor(ContextCompat.getColor(context, R.color.textLight))
						setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))
						compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
						addTextChangedListener(Utils.buildPhoneMask())
					}

					dialogBinding.body.addView(input)

					dialogBinding.positiveButton.apply {
						text = getString(R.string.save)
						setOnClickListener {
							dialogBinding.body.children.forEach { view ->
								val input = view as EditText
								val text = input.text.toString().trim()
								val unmaskedText = Utils.unmask(text)

								if (text.isEmpty()) return@forEach

								binding.whatsappOption.subtitle = text
								updatedContactForms["whatsapp"] = unmaskedText
								removedContactForms.remove("whatsapp")
							}

							dialog.dismiss()
						}
					}

					dialogBinding.negativeButton.setOnClickListener {
						dialog.dismiss()
					}

					dialog.setOnDismissListener {
						if (updatedContactForms["whatsapp"]?.isBlank() ?: true) {
							button.isChecked = false
						}
					}
				}
			} else {
				binding.whatsappOption.subtitle = ""
				updatedContactForms.remove("whatsapp")
				removedContactForms.add("whatsapp")
			}
		}
	}

	private fun configTelegramSwitch(telegram: String?) {
		binding.switchTelegram.setOnCheckedChangeListener { button, isChecked ->
			if (isChecked) {
				configBottomSheet { dialogBinding, dialog ->
					dialogBinding.icon.visibility = View.GONE
					dialogBinding.title.text = getString(R.string.register_contact_form)

					val input = EditText(context).apply {
						layoutParams = ViewGroup.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT,
							ViewGroup.LayoutParams.WRAP_CONTENT
						)

						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
							setAutofillHints(View.AUTOFILL_HINT_PHONE)
						}

						inputType = InputType.TYPE_CLASS_PHONE
						background = ContextCompat.getDrawable(context, R.drawable.shape_input)
						setCompoundDrawablesRelativeWithIntrinsicBounds(
							ContextCompat.getDrawable(context, R.drawable.ic_telegram_app),
							null,
							null,
							null
						)
						compoundDrawablePadding = 20
						hint = getString(R.string.hint_type_contact_form)
						text = telegram?.toEditable()

						setTextColor(ContextCompat.getColor(context, R.color.textLight))
						setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))
						compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
						addTextChangedListener(Utils.buildPhoneMask())
					}

					dialogBinding.body.addView(input)

					dialogBinding.positiveButton.apply {
						text = getString(R.string.save)
						setOnClickListener {
							dialogBinding.body.children.forEach { view ->
								val input = view as EditText
								val text = input.text.toString().trim()
								val unmaskedText = Utils.unmask(text)

								if (text.isEmpty()) return@forEach

								binding.telegramOption.subtitle = text
								updatedContactForms["telegram"] = unmaskedText
								removedContactForms.remove("telegram")
							}

							dialog.dismiss()
						}
					}

					dialogBinding.negativeButton.setOnClickListener {
						dialog.dismiss()
					}

					dialog.setOnDismissListener {
						if (updatedContactForms["telegram"]?.isBlank() ?: true) {
							button.isChecked = false
						}
					}
				}
			} else {
				binding.telegramOption.subtitle = ""
				updatedContactForms.remove("telegram")
				removedContactForms.add("telegram")
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}