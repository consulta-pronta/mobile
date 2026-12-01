package com.unnebulous.consultapronta

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.unnebulous.consultapronta.auth.Onboarding
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.databinding.ActivityAuthBinding
import com.unnebulous.consultapronta.utils.UserTemp
import com.unnebulous.consultapronta.utils.extensions.changeFragment

class AuthActivity : AppCompatActivity() {
	private lateinit var binding: ActivityAuthBinding

	lateinit var userTemp: UserTemp

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		binding = ActivityAuthBinding.inflate(layoutInflater)
		setContentView(binding.root)

		if (AuthManager.user != null) {
			startActivity(Intent(this, MainActivity::class.java))
			finish()
		} else {
			changeFragment(Onboarding(), R.id.fragment_container)
		}
	}
}