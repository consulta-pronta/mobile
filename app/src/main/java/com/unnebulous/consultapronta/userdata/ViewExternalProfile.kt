package com.unnebulous.consultapronta.userdata

import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.transition.TransitionManager
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.Professional
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.FragmentViewExternalProfileBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.getEnum
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import com.unnebulous.consultapronta.views.OptionItemView
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ViewExternalProfile : Fragment() {

	private var _binding: FragmentViewExternalProfileBinding? = null
	private val binding get() = _binding!!

	private var isExternalDataMinimized = false
	private lateinit var userId: String

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		arguments?.let {
			userId = it.getString(ARG_USER_ID, Utils.ERROR)
		}
	}

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentViewExternalProfileBinding.inflate(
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
		binding.apply {
			applyBoldTextIfEnabled(root)
			lifecycleScope.launch {
				try {
					val user = DatabaseManager
						.db
						.collection(User.COLLECTION_NAME)
						.document(userId)
						.get()
						.await()

					val userType = user.getEnum<Utils.UserType>(User.Fields.USER_TYPE)
						?: throw FirebaseAuthInvalidCredentialsException("Invalid user", "User not have an valid user_type value")


					// TODO: formas de contato: opção de ligar, SMS e mandar email e listagem das formas
					if (userType == Utils.UserType.PROFISSIONAL) {
						userName.text = user[User.Fields.NAME].toString()
						userEmail.text = user[User.Fields.EMAIL].toString()
						userPhoneNumber.text = Utils.applyMask(Utils.PHONE_MASK, user[User.Fields.PHONE].toString())

						addExternalData(
							getString(R.string.crm_profile),
							getString(
								R.string.crm_display,
								user["professional_data.crm"].toString(),
								user["professional_data.uf"].toString()
							)
						)
						addExternalData(getString(R.string.operation_area_profile), user[Professional.Fields.OPERATION_AREA].toString())
						addExternalData(getString(R.string.speciality_profile), user[Professional.Fields.SPECIALITY].toString())
					} else {
						showSnackbar(getString(R.string.easter_fetching_patient), Utils.SnackBarType.DANGER)
						popBackStack()
					}
				} catch (e: Exception) {
					Log.wtf(User.COLLECTION_NAME, "getExternalUser:failure", e)
					showSnackbar(getString(R.string.error_not_fetching_external_user), Utils.SnackBarType.DANGER)
				}
			}

			binding.minimizeExternalUserDataLayoutButton.setOnClickListener {
				minimizeExternalUserDataLayout()
			}
		}
	}

	private fun addContactForm(drawableResId: Int, name: String, onClickListener: View.OnClickListener) {
		val option = OptionItemView(requireContext()).apply {
			text = name
			icon = drawableResId

			setOnClickListener(onClickListener)
		}

		binding.contactInfoLayout.addView(option)
	}

	private fun addExternalData(key: String, value: String) {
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
		binding.externalUserDataCard.addView(row)
	}

	private fun minimizeExternalUserDataLayout() {
		isExternalDataMinimized = !isExternalDataMinimized

		TransitionManager.beginDelayedTransition(binding.root as ViewGroup)

		binding.externalUserDataCard.visibility = if (isExternalDataMinimized) View.GONE else View.VISIBLE

		binding.minimizeExternalUserDataLayoutButton.animate()
			.rotation(if (isExternalDataMinimized) 270f else 90f)
			.setDuration(250)
			.start()
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}

	companion object {
		private const val ARG_USER_ID = "user_id"

		@JvmStatic
		fun newInstance(userId: String) =
			ViewExternalProfile().apply {
				arguments = Bundle().apply {
					putString(ARG_USER_ID, userId)
				}
			}
	}
}