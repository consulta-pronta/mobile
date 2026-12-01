package com.unnebulous.consultapronta

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.unnebulous.consultapronta.appointment.AppointmentListing
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.database.Symptom.Companion.fromDocument
import com.unnebulous.consultapronta.databinding.FragmentHomeBinding
import com.unnebulous.consultapronta.medication.MedicationListing
import com.unnebulous.consultapronta.recyclerview.adapter.SymptomAdapter
import com.unnebulous.consultapronta.report.ReportListing
import com.unnebulous.consultapronta.symptoms.SymptomHistory
import com.unnebulous.consultapronta.symptoms.ViewSymptomHistory
import com.unnebulous.consultapronta.userdata.Notifications
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.recyclerviewSpacing
import com.unnebulous.consultapronta.utils.extensions.setNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

const val NUMBER_OF_SYMPTOMS = 5
class Home : Fragment() {
	private var _binding: FragmentHomeBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentHomeBinding.inflate(
			inflater,
			container,
			false
		)
		return binding.root
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		updateHeader {
			changeHeaderType(Utils.HeaderType.COMPACT)
			setNotificationButtonOnClickListener {
				changeFragmentWithBackStack(Notifications())
			}
		}
		setNavbarEntryActive(Utils.NavbarButton.FIRST)
		binding.apply {
			applyBoldTextIfEnabled(root)

			val adapter = SymptomAdapter().apply {
				onClick = { symptom ->
					changeFragmentWithBackStack(ViewSymptomHistory.newInstance(symptom.id))
				}

				submitList(
					listOf(
						Symptom(),
						Symptom(),
						Symptom()
					)
				)
			}

			firstButton.setOnClickListener {
				changeFragmentWithBackStack(ReportListing())
			}
			secondButton.setOnClickListener {
				changeFragmentWithBackStack(Exam())
			}
			thirdButton.setOnClickListener {
				changeFragmentWithBackStack(MedicationListing())
			}
			fourthButton.setOnClickListener {
				changeFragmentWithBackStack(AppointmentListing())
			}
			seeAllButton.setOnClickListener {
				changeFragmentWithBackStack(SymptomHistory())
			}

			recentsRecycler.apply {
				this.adapter = adapter
				this.addItemDecoration(recyclerviewSpacing)
			}

			lifecycleScope.launch {
				val queryResult = Symptom.collection.get().await()
				val symptoms = queryResult.documents.mapNotNull { fromDocument(it) }
					.take(NUMBER_OF_SYMPTOMS)

				adapter.submitList(symptoms)
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}