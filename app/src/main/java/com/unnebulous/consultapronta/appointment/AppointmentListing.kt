package com.unnebulous.consultapronta.appointment

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ListAdapter
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Consultation
import com.unnebulous.consultapronta.database.Consultation.Companion.ConsultationStatus
import com.unnebulous.consultapronta.database.DatabaseManager
import com.unnebulous.consultapronta.database.User
import com.unnebulous.consultapronta.recyclerview.adapter.ConsultationAdapter
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.unnebulous.consultapronta.database.AuthManager
import com.unnebulous.consultapronta.database.Professional
import com.unnebulous.consultapronta.databinding.FragmentAppointmentListingBinding
import com.unnebulous.consultapronta.userdata.ViewExternalProfile
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.changeFragmentWithBackStack
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.recyclerviewSpacing
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.updateHeader

class AppointmentListing : Fragment() {
	private var _binding: FragmentAppointmentListingBinding? = null
	private val binding get() = _binding!!

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentAppointmentListingBinding.inflate(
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
			setScreenTitle(getString(R.string.screentitle_my_consultations))

			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()

		binding.apply {
			applyBoldTextIfEnabled(root)

			requestConsultation.setOnClickListener {
				changeFragmentWithBackStack(RequestAppointment())
			}

			val uid = AuthManager.uid

			if (uid == null) {
				Log.e("ListagemConsulta:auth", "Unauthenticated user")
				return
			}

			recyclerviewProposed.apply {
				adapter = setAdapter(uid)
				addItemDecoration(recyclerviewSpacing)
			}

			recyclerviewRequested.apply {
				adapter = setAdapter(uid)
				addItemDecoration(recyclerviewSpacing)
			}

			recyclerviewScheduled.apply {
				adapter = setAdapter(uid)
				addItemDecoration(recyclerviewSpacing)
			}

			@Suppress("UNCHECKED_CAST")
			lifecycleScope.launch {
				try {
					val list = mutableListOf<Pair<Consultation, Map<String, String>>>()

					val consultationRef = DatabaseManager
						.userCollection(Consultation.COLLECTION_NAME, uid)
						.get()
						.await()

					consultationRef.forEach { doc ->

						val professionalId = doc.getString(Consultation.Fields.PROFESSIONAL_ID)
							?: return@forEach

						val professional = DatabaseManager.db
							.collection(User.COLLECTION_NAME)
							.document(professionalId)
							.get()
							.await()

						list.add(
							Consultation.fromDocument(doc) to mapOf(
								"name" to professional.getString(User.Fields.NAME).orEmpty(),
								"crm" to getString(
									R.string.crm_display,
									professional[Professional.Fields.CRM].toString(),
									professional[Professional.Fields.UF].toString()
								),
								"id" to professional.id
							)
						)
					}

					binding.apply {
						(recyclerviewProposed.adapter as ListAdapter<
							Pair<Consultation, Map<String, String>>,
							ConsultationAdapter.ConsultationViewHolder
							>).submitList(
							list.filter {
								it.first.status == ConsultationStatus.SOLICITADO_PROFISSIONAL
							}
						)

						(recyclerviewScheduled.adapter as ListAdapter<
							Pair<Consultation, Map<String, String>>,
							ConsultationAdapter.ConsultationViewHolder
							>).submitList(
							list.filter {
								it.first.status == ConsultationStatus.MARCADA
							}
						)

						(recyclerviewRequested.adapter as ListAdapter<
							Pair<Consultation, Map<String, String>>,
							ConsultationAdapter.ConsultationViewHolder
							>).submitList(
							list.filter {
								it.first.status == ConsultationStatus.SOLICITADO_PACIENTE
							}
						)
					}
				} catch (e: Exception) {
					Log.e(Consultation.COLLECTION_NAME, "getConsultations:failure", e)
				}
			}
		}
	}

	private fun setAdapter(uid: String) = ConsultationAdapter().apply {
		val consultationCollection = DatabaseManager
			.userCollection(Consultation.COLLECTION_NAME, uid)

		acceptRequest = { consultationId ->
			lifecycleScope.launch {
				try {
					val consultationRef = consultationCollection
						.document(consultationId)

					val data = consultationRef.get().await()

					val consultationUpdated = Consultation.Companion.FormData(
						professional_id = data[Consultation.Fields.PROFESSIONAL_ID].toString(),
						patient_id = data[Consultation.Fields.PATIENT_ID].toString(),
						motivation = data[Consultation.Fields.MOTIVATION].toString(),
						details = data[Consultation.Fields.DETAILS].toString(),
						date_time = data.getTimestamp(Consultation.Fields.DATE_TIME),
						hospital = data[Consultation.Fields.HOSPITAL].toString(),
						status = ConsultationStatus.MARCADA
					)

					consultationRef.set(consultationUpdated.toMap()).await()
				} catch (e: Exception) {
					Log.e(Consultation.COLLECTION_NAME, "acceptConsultation:failure", e)
				}
			}
		}

		denyRequest = { consultationId ->
			lifecycleScope.launch {
				try {
					val consultationRef = consultationCollection
						.document(consultationId)

					val data = consultationRef.get().await()

					val consultationUpdated = Consultation.Companion.FormData(
						professional_id = data[Consultation.Fields.PROFESSIONAL_ID].toString(),
						patient_id = data[Consultation.Fields.PATIENT_ID].toString(),
						motivation = data[Consultation.Fields.MOTIVATION].toString(),
						details = data[Consultation.Fields.DETAILS].toString(),
						date_time = data.getTimestamp(Consultation.Fields.DATE_TIME),
						hospital = data[Consultation.Fields.HOSPITAL].toString(),
						status = ConsultationStatus.NEGADA
					)

					consultationRef.set(consultationUpdated.toMap()).await()

				} catch (e: Exception) {
					Log.e(Consultation.COLLECTION_NAME, "denyConsultation:failure", e)
				}
			}
		}

		onCardClick = { userId ->
			changeFragmentWithBackStack(
				ViewExternalProfile.newInstance(userId)
			)
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
	}
}