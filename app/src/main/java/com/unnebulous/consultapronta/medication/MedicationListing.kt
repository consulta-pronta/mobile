package com.unnebulous.consultapronta.medication

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.unnebulous.consultapronta.MedicationDetails
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Medication
import com.unnebulous.consultapronta.databinding.FragmentMedicationListingBinding
import com.unnebulous.consultapronta.recyclerview.adapter.MedicationAdapter
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.recyclerviewSpacing
import com.unnebulous.consultapronta.utils.extensions.setNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MedicationListing : Fragment() {

	private var _binding: FragmentMedicationListingBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentMedicationListingBinding.inflate(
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
			setScreenTitle(getString(R.string.screentitle_medications_screen_title))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		setNavbarEntryActive(Utils.NavbarButton.FOURTH)
		binding.apply {
			applyBoldTextIfEnabled(root)

			val adapter = MedicationAdapter().apply {
				onMedicationClickListener = { medication ->
					if (medication.id.isNotBlank()) {
						changeFragmentWithBackStack(MedicationDetails.newInstance(medication))
					}
				}

				submitList(
					listOf(
						Medication(),
						Medication(),
						Medication()
					)
				)
			}

			recyclerview.apply {
				this.adapter = adapter
				this.addItemDecoration(recyclerviewSpacing)
			}

			lifecycleScope.launch {
				try {
					val docs = Medication.collection.get().await()

					adapter.submitList(docs.map { Medication.fromDocument(it) })
					Log.i(Medication.COLLECTION_NAME, "getMedications:success")
				} catch (e: Exception) {
					Log.e(Medication.COLLECTION_NAME, "getMedications:failure", e)
				}
			}

			addNewMedication.setOnClickListener {
				changeFragmentWithBackStack(AddMedication())
			}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}