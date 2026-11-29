package com.unnebulous.consultapronta

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.unnebulous.consultapronta.databinding.FragmentConfigurationsBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class Configurations : Fragment() {
	private var _binding: FragmentConfigurationsBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentConfigurationsBinding.inflate(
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
		applyBoldTextIfEnabled(binding.root)

		val dataStore = DataStore(requireContext())

		binding.apply {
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
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}