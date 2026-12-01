package com.unnebulous.consultapronta

import android.os.Bundle
import android.view.MotionEvent
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.databinding.ActivityMainBinding
import com.unnebulous.consultapronta.medication.MedicationListing
import com.unnebulous.consultapronta.symptoms.SymptomHistory
import com.unnebulous.consultapronta.symptoms.SymptomRegister
import com.unnebulous.consultapronta.utils.DataStore
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.changeFragment
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : AppCompatActivity() {

	private lateinit var binding: ActivityMainBinding

	override fun onCreate(savedInstanceState: Bundle?) {
		applyThemeFromDataStore()
		super.onCreate(savedInstanceState)
		binding = ActivityMainBinding.inflate(layoutInflater)
		setContentView(binding.root)

		val dataStore = DataStore(this)

		binding.navbar.apply {
			val fragmentId = R.id.main_fragment_container

			setOnClickListener(Utils.NavbarButton.FIRST) {
				changeFragment(Home(), fragmentId)
			}

			setOnClickListener(Utils.NavbarButton.SECOND) {
				changeFragment(SymptomHistory(), fragmentId)
			}

			setOnClickListener(Utils.NavbarButton.MAIN) {
				changeFragmentWithBackStack(SymptomRegister(), fragmentId)
			}

			setOnClickListener(Utils.NavbarButton.FOURTH) {
				changeFragment(MedicationListing(), fragmentId)
			}

			setOnClickListener(Utils.NavbarButton.FIFTH) {
				changeFragment(More(), fragmentId)
			}
		}

		lifecycleScope.launch {
			AuthManager.userInFirestore = AuthManager.getUserData()!!
		}

		lifecycleScope.launch {
			dataStore.applyBoldTextToScreen(binding.navbar, dataStore.isBoldTextEnabled().first())
		}
	}

	fun setNavbarEntryActive(entry: Utils.NavbarButton){
		resetNavbarEntryActive()
		binding.navbar.setActive(entry)
	}

	fun resetNavbarEntryActive() {
		binding.navbar.resetStyle()
	}

	override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
		val mainButton = binding.navbar.getButtonByEnum(Utils.NavbarButton.MAIN)

		if (mainButton.isShown) {
			val location = IntArray(2)
			mainButton.getLocationOnScreen(location)

			val x = ev.rawX
			val y = ev.rawY

			val left = location[0].toFloat()
			val top = location[1].toFloat()
			val right = left + mainButton.width
			val bottom = top + mainButton.height

			// check if the touch was in the main button area
			if (x in left..right && y in top..bottom) {
				val clonedEvent = MotionEvent.obtain(ev)
				clonedEvent.setLocation(x - left, y - top)

				val handled = mainButton.dispatchTouchEvent(clonedEvent)
				clonedEvent.recycle()

				return handled
			}
		}

		return super.dispatchTouchEvent(ev)
	}

	fun applyThemeFromDataStore() {
		val dataStore = DataStore(this)
		val isHighContrast = runBlocking { dataStore.isHighContrastEnabled().first() }
		val theme = if (isHighContrast)
			R.style.Theme_ConsultaPronta_HighContrast
		else
			R.style.Theme_ConsultaPronta

		setTheme(theme)
	}
}