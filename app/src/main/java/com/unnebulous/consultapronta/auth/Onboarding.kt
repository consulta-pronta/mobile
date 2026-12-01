package com.unnebulous.consultapronta.auth

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.unnebulous.consultapronta.databinding.FragmentOnboardingBinding
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack

class Onboarding : Fragment() {
	private var _binding: FragmentOnboardingBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentOnboardingBinding.inflate(
			inflater,
			container,
			false
		)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		binding.apply {
			signInButton.setOnClickListener {
				changeFragmentWithBackStack(Login())
			}

			start.setOnClickListener {
				changeFragmentWithBackStack(SignUp())
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}