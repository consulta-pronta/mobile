package com.unnebulous.consultapronta.userdata

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputType
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.core.content.ContextCompat
import androidx.core.view.forEach
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.FieldValue
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.Patient
import com.unnebulous.consultapronta.databinding.FragmentHealthInformationBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.configBottomSheet
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.setupSelect
import com.unnebulous.consultapronta.utils.extensions.toEditable
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@SuppressLint("UseCompatTextViewDrawableApis")
class HealthInformation : Fragment() {
	private var _binding: FragmentHealthInformationBinding? = null
	private val binding get() = _binding!!

	private var allergiesKeyValue: Int = 0

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentHealthInformationBinding.inflate(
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
			setScreenTitle(getString(R.string.health_information))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			val bloodTypes = Utils.BLOODTYPE.entries.map { it.display }.toTypedArray()
			setupSelect(bloodtypeInput, bloodTypes)

			allergiesList.apply {
				onAddClick = {
					onAllergiesClick()
				}

				onDeleteClick = { (key, value) ->
					DatabaseManager
						.userDocument
						.update(Patient.Fields.ALLERGIES, FieldValue.arrayRemove(value))
					removeItem(key)
				}
			}

			familyHistoryList.apply {
				onAddClick = {
					onFamilyHistoryClick()
				}

				onDeleteClick = { (key, _) ->
					lifecycleScope.launch {
						DatabaseManager
							.userDocument
							.update("${Patient.Fields.FAMILY_HISTORY}.$key", FieldValue.delete())
						removeItem(key)
					}
				}
			}
		}

		@Suppress("UNCHECKED_CAST")
		lifecycleScope.launch {
			binding.apply {
				val user = DatabaseManager
					.userDocument
					.get()
					.await()

				bloodtypeInput.text = user["patient_data.blood_type"].toString().toEditable()
				weightInput.text = user["patient_data.weight"].toString().toEditable()
				heightInput.text = user["patient_data.height"].toString().toEditable()

				val allergiesData = user.get("patient_data.allergies")
				if (allergiesData != null) {
					val allergies = allergiesData as List<String>

					allergies.forEach { allergy ->
						allergiesList.addItem((allergiesKeyValue++).toString() to allergy)
					}
				}

				val familyHistoryData = user.get("patient_data.family_history")
				if (familyHistoryData != null) {
					familyHistoryList.setFullMap(familyHistoryData as Map<String, String>)
				}
			}
		}
	}

	private fun onAllergiesClick() {
		configBottomSheet { dialogBinding, dialog ->
			dialogBinding.apply {
				icon.isVisible = false
				title.text = getString(R.string.add_new_allegy)

				body.apply {
					val input = EditText(context).apply {
						layoutParams = ViewGroup.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT,
							ViewGroup.LayoutParams.WRAP_CONTENT
						)
						inputType = InputType.TYPE_CLASS_TEXT
						background = ContextCompat.getDrawable(context, R.drawable.shape_input)
						setCompoundDrawablesRelativeWithIntrinsicBounds(
							ContextCompat.getDrawable(context, R.drawable.ic_allergy),
							null,
							null,
							null
						)
						compoundDrawablePadding = 20
						hint = getString(R.string.hint_allergy_input)
						setTextColor(ContextCompat.getColor(context, R.color.textLight))
						setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))
						compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
					}

					addView(input)
				}

				positiveButton.apply {
					text = getString(R.string.save)
					setOnClickListener {
						var name: String? = null

						body.forEach { view ->
							if (view is EditText) {
								name = view.text.toString()
							}
						}

						if (name == null) return@setOnClickListener

						DatabaseManager
							.userDocument
							.update(Patient.Fields.ALLERGIES, FieldValue.arrayUnion(name))

						binding.allergiesList.addItem("${-allergiesKeyValue++}" to name)
						dialog.dismiss()
					}
				}
			}
		}
	}

	private fun onFamilyHistoryClick() {
		configBottomSheet { dialogBinding, dialog ->
			dialogBinding.apply {
				icon.isVisible = false
				title.text = getString(R.string.add_new_family_history)

				body.apply {
					val relativeInput = EditText(context).apply {
						layoutParams = ViewGroup.MarginLayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT,
							ViewGroup.LayoutParams.WRAP_CONTENT
						).apply {
							setMargins(
								0,
								0,
								0,
								resources.getDimensionPixelSize(
									R.dimen.list_items_spacing
								)
							)
						}
						inputType = InputType.TYPE_TEXT_VARIATION_PERSON_NAME
						background = ContextCompat.getDrawable(context, R.drawable.shape_input)
						setCompoundDrawablesRelativeWithIntrinsicBounds(
							ContextCompat.getDrawable(context, R.drawable.ic_person),
							null,
							null,
							null
						)
						compoundDrawablePadding = 20
						hint = getString(R.string.hint_relative_input)
						setTextColor(ContextCompat.getColor(context, R.color.textLight))
						setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))
						compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
					}

					val relativeProblemInput = EditText(context).apply {
						layoutParams = ViewGroup.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT,
							ViewGroup.LayoutParams.WRAP_CONTENT
						)
						inputType = InputType.TYPE_TEXT_VARIATION_PERSON_NAME
						background = ContextCompat.getDrawable(context, R.drawable.shape_input)
						setCompoundDrawablesRelativeWithIntrinsicBounds(
							ContextCompat.getDrawable(context, R.drawable.ic_reports),
							null,
							null,
							null
						)
						compoundDrawablePadding = 20
						hint = getString(R.string.hint_relative_problem_input)
						setTextColor(ContextCompat.getColor(context, R.color.textLight))
						setHintTextColor(ContextCompat.getColor(context, R.color.textLight60))
						compoundDrawableTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.textLight))
					}

					addView(relativeInput)
					addView(relativeProblemInput)
				}

				positiveButton.apply {
					text = getString(R.string.save)
					setOnClickListener {
						var relative: String? = null
						var relativeProblem: String? = null

						body.forEach { view ->
							if (view is EditText) {
								if (relative == null) {
									relative = view.text.toString()
								} else {
									relativeProblem = view.text.toString()
								}
							}
						}

						if (relative == null || relativeProblem == null) return@setOnClickListener

						DatabaseManager
							.userDocument
							.update("${Patient.Fields.FAMILY_HISTORY}.$relative", relativeProblem)

						binding.familyHistoryList.addItem(relative to relativeProblem)
						dialog.dismiss()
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