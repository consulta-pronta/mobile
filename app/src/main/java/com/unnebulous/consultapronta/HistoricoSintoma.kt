package com.unnebulous.consultapronta

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.firebase.firestore.ListenerRegistration
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.databinding.FragmentHistoricoSintomaBinding
import com.unnebulous.consultapronta.recyclerview.adapter.SymptomAdapter
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.setNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.updateHeader

class HistoricoSintoma : Fragment() {
	private var _binding: FragmentHistoricoSintomaBinding? = null
	private val binding get() = _binding!!

	private lateinit var symptomListener: ListenerRegistration

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentHistoricoSintomaBinding.inflate(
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
		}
		setNavbarEntryActive(Utils.NavbarButton.SECOND)
		binding.apply {
			applyBoldTextIfEnabled(root)

			val adapter = SymptomAdapter().apply {
				onClick = { symptom ->
					changeFragmentWithBackStack(HistoricoDoSintoma.newInstance(symptom.id))
				}

				submitList(
					listOf(
						Symptom(),
						Symptom(),
						Symptom()
					)
				)
			}

			historicoSintomaRecyclerview.adapter = adapter

			symptomListener = Symptom
				.collection
				.addSnapshotListener { snapshots, e ->
					if (e != null) {
						Log.e("firestore:getSymptoms","Error getting documents", e)
						return@addSnapshotListener
					}

					if (snapshots != null) {
						try {
							val symptoms = snapshots.documents.mapNotNull {
								Symptom.fromDocument(it)
							}

							adapter.submitList(symptoms)
						} catch (e: Exception) {
							Log.wtf(Symptom.COLLECTION_NAME, "getSymptoms:failure", e)
						}
					}
				}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
		symptomListener.remove()
	}
}