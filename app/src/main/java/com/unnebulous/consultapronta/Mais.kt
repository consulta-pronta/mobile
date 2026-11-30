package com.unnebulous.consultapronta

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.forEach
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.databinding.FragmentMaisBinding
import com.unnebulous.consultapronta.views.OptionItemView
import kotlinx.coroutines.launch

class Mais : Fragment() {
	
	private var _binding: FragmentMaisBinding? = null
	private val binding get() = _binding!!

	private data class MenuOption(
		val drawableResId: Int,
		val textResId: Int,
		val createFragment: () -> Fragment
	)

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentMaisBinding.inflate(layoutInflater, container, false)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		updateHeader {
			changeHeaderType(Utils.HeaderType.COMPACT)
		}
		setNavbarEntryActive(Utils.NavbarButton.FIFTH)
		applyBoldTextIfEnabled(binding.root)

		binding.viewProfileButton.setOnClickListener {
			changeFragmentWithBackStack(ViewProfile())
		}

		binding.editProfileButton.setOnClickListener {
			changeFragmentWithBackStack(EditProfile())
		}

		try {
			val userData = AuthManager.userInFirestore

			when (userData.user_type) {
				Utils.UserType.PACIENTE -> setPatientOptions()
				Utils.UserType.PROFISSIONAL -> setProfessionalOptions()
				null -> {
					throw Exception(getString(R.string.user_has_no_type_associated))
				}
			}

			binding.apply {
				userName.text = userData.name
				userEmail.text = userData.email
				userPhoneNumber.text = Utils.applyMask(Utils.PHONE_MASK, userData.phone)
			}
		}
		catch (e: Exception) {
			Log.wtf(User.COLLECTION_NAME, getString(R.string.getuserdata_failure), e)
			showSnackbar(getString(R.string.error_generic), Utils.SnackBarType.DANGER)
		}

		binding.apply {
			settingsButton.setOnClickListener {
				changeFragmentWithBackStack(Configurations())
			}

			cleanCacheButton.setOnClickListener {
				requireContext().clearCache()
				showSnackbar(getString(R.string.succesfully_cache_deleted), Utils.SnackBarType.SUCCESS,
					Snackbar.LENGTH_SHORT)
			}

			exitAccountButton.setOnClickListener {
				onExitClicked()
			}
		}
	}

	private fun setPatientOptions() {
		val options = listOf(
			MenuOption(R.drawable.ic_reports, R.string.health_information) {
				HealthInformation()
			},
			MenuOption(R.drawable.ic_shield_switch, R.string.medical_permissions_title) {
				PermissoesMedicas()
			},
			MenuOption(R.drawable.ic_reports, R.string.reports_text) {
				RelatoriosListagem()
			},
			MenuOption(R.drawable.ic_exams, R.string.my_exams_text) {
				Exam()
			},
			MenuOption(R.drawable.ic_pill, R.string.my_medicines_text) {
				MedicamentosListagem()
			},
			MenuOption(R.drawable.ic_appointment, R.string.appointments_text) {
				ListagemConsulta()
			},
		)

		for (option in options) {
			val option = OptionItemView(requireContext()).apply {
				setIcon(option.drawableResId)
				setText(option.textResId)

				setOnClickListener {
					changeFragmentWithBackStack(option.createFragment())
				}
			}

			binding.userConfigList.addView(option)
		}

		applyBoldTextIfEnabled(binding.root)
	}

	// TODO: incompleto
	private fun setProfessionalOptions() {
		// AVISO: DEVE ESTAR NA ORDEM QUE APARECE NO FIGMA
		val options = listOf(
			// opção de recursos
			// opção de exames
			MenuOption(R.drawable.ic_appointment, R.string.appointments_text) {
				// TODO: INSTANCIAR TELA DE CONSULTAS
				Home()
			},
			MenuOption(R.drawable.ic_reports, R.string.reports_text) {
				// TODO: INSTANCIAR TELA DE RELATÓRIOS
				Home()
			}
		)

		for (option in options) {
			val option = OptionItemView(requireContext()).apply {
				setIcon(option.drawableResId)
				setText(option.textResId)

				setOnClickListener {
					changeFragmentWithBackStack(option.createFragment())
				}
			}

			binding.userConfigList.addView(option)
		}
	}

	private fun onExitClicked() {
		configBottomSheet { dialogBinding, _ ->
			dialogBinding.apply {
				icon.setImageResource(R.drawable.ic_logout)
				icon.visibility = View.GONE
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