package com.unnebulous.consultapronta.userdata

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.unnebulous.consultapronta.databinding.FragmentViewProfileBinding
import android.graphics.Typeface
import android.widget.ImageButton
import androidx.lifecycle.lifecycleScope
import androidx.transition.TransitionManager
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.Patient
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.views.MapListView
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter

class ViewProfile : Fragment() {
	private var _binding: FragmentViewProfileBinding? = null
	private val binding get() = _binding!!

	private var isPersonalDataMinimized = false
	private var isAditionalDataMinimized = false
	private var allergiesKeyValue: Int = 0

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentViewProfileBinding.inflate(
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

			val button = ImageButton(requireContext()).apply {
				layoutParams = ViewGroup.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT,
					ViewGroup.LayoutParams.MATCH_PARENT
				)

				setImageResource(R.drawable.ic_edit_square)
				imageTintList = ContextCompat.getColorStateList(context, R.color.textLight)
				setBackgroundColor(ContextCompat.getColor(context, R.color.transparent))
				setPadding(10, 10, 10, 10)

				setOnClickListener {
					changeFragmentWithBackStack(EditProfile())
				}
			}

			addAside(button)
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			minimizePersonalDataLayoutButton.setOnClickListener {
				isPersonalDataMinimized = !isPersonalDataMinimized
				minimizeSection(binding.personalDataCard, it, isPersonalDataMinimized)
			}

			minimizeAditionalDataLayoutButton.setOnClickListener {
				isAditionalDataMinimized = !isAditionalDataMinimized
				minimizeSection(binding.aditionalDataCard, it, isAditionalDataMinimized)
			}

			val userData = AuthManager.userInFirestore
			val birthDate = LocalDate.parse(userData.birth_date)

			userName.text = userData.name
			userEmail.text = userData.email
			userCpf.text = Utils.applyMask(Utils.CPF_MASK, userData.cpf)
			userPhoneNumber.text = Utils.applyMask(Utils.PHONE_MASK, userData.phone)
			userGender.text = userData.gender
			userBirthDate.text = birthDate.format(DateTimeFormatter.ofPattern(getString(R.string.DATE_FORMAT)))
			userAge.text = getString(R.string.user_age_label, Period.between(birthDate, LocalDate.now()).years)
			userLocation.text = userData.address

			@Suppress("UNCHECKED_CAST")
			lifecycleScope.launch {
				val user = DatabaseManager.userDocument.get().await()

				addAditionalData(getString(R.string.bloodtype), user.get(Patient.Fields.BLOOD_TYPE).toString())
				addAditionalData(getString(R.string.height), "${user.get(Patient.Fields.HEIGHT).toString()} cm")
				addAditionalData(getString(R.string.weight), "${user.get(Patient.Fields.WEIGHT).toString()} kg")

				addAditionalData {
					val allergiesView = MapListView(requireContext(), type = MapListView.ViewType.ONLY_VALUE).apply {
						val view = this
						title = getString(R.string.label_allergies)
						hasOptionToUpdate = false
						darkMode = true
						lifecycleScope.launch {
							val user = DatabaseManager
								.userDocument
								.get()
								.await()

							val allergiesData = user.get(Patient.Fields.ALLERGIES)
							if (allergiesData != null) {
								val allergies = allergiesData as List<String>

								allergies.forEach { allergy ->
									view.addItem((allergiesKeyValue++).toString() to allergy)
								}
							}
						}
					}

					val familyHistoryView = MapListView(requireContext(), type = MapListView.ViewType.KEY_VALUE).apply {
						val view = this
						title = getString(R.string.label_family_history)
						hasOptionToUpdate = false
						darkMode = true
						lifecycleScope.launch {
							val user = DatabaseManager
								.userDocument
								.get()
								.await()

							val familyHistoryData = user.get(Patient.Fields.FAMILY_HISTORY)
							if (familyHistoryData != null) {
								view.setFullMap(familyHistoryData as Map<String, String>)
							}
						}
					}

					listOf<View>(allergiesView, familyHistoryView)
				}
			}
		}
	}

	private fun addAditionalData(key: String, value: String) {
		val row = LinearLayout(context).apply {
			layoutParams = LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT,
				LinearLayout.LayoutParams.WRAP_CONTENT
			)
			orientation = LinearLayout.HORIZONTAL
		}

		val keyTextView = TextView(context).apply {
			layoutParams = LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT
			)
			text = key
			setTextColor(ContextCompat.getColor(context, R.color.textDark))
			setTypeface(null, Typeface.BOLD)
		}

		val valueTextView = TextView(context).apply {
			val params = LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT
			)
			params.marginStart = resources.getDimensionPixelSize(R.dimen.list_items_spacing)
			layoutParams = params
			
			text = value
			setTextColor(ContextCompat.getColor(context, R.color.textDark))
		}

		row.addView(keyTextView)
		row.addView(valueTextView)
		binding.aditionalDataCard.addView(row)
	}

	private fun addAditionalData(custom: () -> List<View>) {
		val views = custom()

		for (view: View in views) {
			binding.aditionalDataCard.addView(view)
		}
	}

	private fun minimizeSection(section: ViewGroup, button: View, isMinimized: Boolean) {
		TransitionManager.beginDelayedTransition(binding.root as ViewGroup)

		section.visibility = if (isMinimized) View.GONE else View.VISIBLE

		button.animate()
			.rotation(if (isMinimized) 270f else 90f)
			.setDuration(250)
			.start()
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}