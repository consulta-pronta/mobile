package com.unnebulous.consultapronta

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.firebase.firestore.ListenerRegistration
import com.unnebulous.consultapronta.database.ExamModel
import com.unnebulous.consultapronta.databinding.FragmentExamBinding
import com.unnebulous.consultapronta.recyclerview.adapter.ExamListAdapter
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.recyclerviewSpacing
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.updateHeader

class Exam : Fragment() {
	private var _binding: FragmentExamBinding? = null
	private val binding get() = _binding!!

	private lateinit var firestoreListener: ListenerRegistration

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentExamBinding.inflate(
			inflater,
			container,
			false
		)
		return binding.root
	}

	override fun onViewCreated(view: View,savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		updateHeader {
			changeHeaderType(Utils.HeaderType.TITLED, true)
			setScreenTitle(getString(R.string.screentitle_title_exam_page))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			val adapter = ExamListAdapter().apply {
				submitList(
					listOf(
						ExamModel(),
						ExamModel(),
						ExamModel()
					)
				)
			}
			examCards.apply {
				this.adapter = adapter
				this.addItemDecoration(recyclerviewSpacing)
			}

			firestoreListener = ExamModel.collection
				.addSnapshotListener { snapshots, e ->
					if (e != null) {
						Log.e(ExamModel.COLLECTION_NAME, "getExams:failure", e)
						return@addSnapshotListener
					}

					if (snapshots == null) {
						return@addSnapshotListener
					}

					val exams = snapshots.documents.mapNotNull { ExamModel.fromDocument(it) }

					adapter.submitList(exams)
				}
		}
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
		firestoreListener.remove()
	}
}