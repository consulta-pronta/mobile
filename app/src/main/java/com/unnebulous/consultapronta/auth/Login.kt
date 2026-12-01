package com.unnebulous.consultapronta.auth

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.unnebulous.consultapronta.MainActivity
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.databinding.FragmentLoginBinding
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.changeActivityWithBackStackCleared
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.showSnackbar

class Login : Fragment() {
	private var _binding: FragmentLoginBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentLoginBinding.inflate(
			inflater,
			container,
			false
		)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		binding.apply {
			header.setGoBackButtonOnClickListener {
				popBackStack()
			}

			signUpButton.setOnClickListener {
				changeFragmentWithBackStack(SignUp())
			}

			forgotPasswordButton.setOnClickListener {
				changeFragmentWithBackStack(PasswordRecovery())
			}

			enterButton.setOnClickListener {
				val email = emailInput.text.toString()
				val password = passwordInput.text.toString()

				if (email.isBlank() || password.isBlank()) {
					showSnackbar(getString(R.string.error_blank_input), Utils.SnackBarType.WARNING)
					return@setOnClickListener
				}

				AuthManager.auth.signInWithEmailAndPassword(email, password)
					.addOnCompleteListener { task ->
						handlePostSignIn(task)
					}
			}
		}
	}

	private fun handlePostSignIn(task: Task<AuthResult>) {
		if (!task.isSuccessful) {
			Log.w("auth", "signInWithEmail:failure", task.exception)
			if (task.exception is FirebaseAuthInvalidCredentialsException) {
				showSnackbar(getString(R.string.error_invalid_input_data), Utils.SnackBarType.WARNING)
			}
		}

		changeActivityWithBackStackCleared(MainActivity::class.java)
		Log.i("auth", "signInWithEmail:success")
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}