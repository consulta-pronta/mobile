package com.unnebulous.consultapronta.userdata

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Notification
import com.unnebulous.consultapronta.databinding.FragmentNotificationsBinding
import com.unnebulous.consultapronta.recyclerview.adapter.NotificationsAdapter
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.applyBoldTextIfEnabled
import com.unnebulous.consultapronta.utils.extensions.popBackStack
import com.unnebulous.consultapronta.utils.extensions.recyclerviewSpacing
import com.unnebulous.consultapronta.utils.extensions.resetNavbarEntryActive
import com.unnebulous.consultapronta.utils.extensions.showSnackbar
import com.unnebulous.consultapronta.utils.extensions.updateHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class Notifications : Fragment() {

	private var _binding: FragmentNotificationsBinding? = null
	private val binding get() = _binding!!

	private lateinit var firestoreListener: ListenerRegistration

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View {
		_binding = FragmentNotificationsBinding.inflate(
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
			setScreenTitle(getString(R.string.screentitle_title_notifications_page))
			setGoBackButtonOnClickListener {
				popBackStack()
			}
		}
		resetNavbarEntryActive()
		binding.apply {
			applyBoldTextIfEnabled(root)

			allAsRead.setOnClickListener {
				onReadAllClicked()
			}

			deleteAll.setOnClickListener {
				onDeleteAllClicked()
			}

			val adapter = NotificationsAdapter().apply {
				deleteNotification = { notificationid ->
					showConfirmationDialog(
						getString(R.string.wish_to_delete_notification),
						getString(R.string.on_confirm_delete_notification)
					){
						lifecycleScope.launch {
							Notification
								.collection
								.document(notificationid)
								.delete()
						}
					}
				}
			}

			cardList.apply {
				this.adapter = adapter
				this.addItemDecoration(recyclerviewSpacing)
			}

			firestoreListener = Notification.collection
				.addSnapshotListener { snapshots, e ->
					if (e != null) {
						Log.e(Notification.COLLECTION_NAME,"getNotifications:failure", e)
						return@addSnapshotListener
					}

					if (snapshots != null) {
						val notificationList = snapshots.documents.mapNotNull { Notification.fromDocument(it) }
						val isListEmpty = notificationList.isEmpty()

						emptyStateContainer.isVisible = isListEmpty
						cardList.isVisible = !isListEmpty
						adapter.submitList(notificationList)
					} else {
						emptyStateContainer.isVisible = true
						cardList.isVisible = false
					}
				}
		}
	}

	private fun onReadAllClicked() {
		lifecycleScope.launch {
			Notification.collection.get().await().documents.forEach { documentSnapshot ->
				if (!(documentSnapshot.getBoolean(Notification.Fields.ACCESSED) ?: true)) {
					documentSnapshot.reference.update(Notification.Fields.ACCESSED, true)
				}
			}

			showSnackbar(getString(R.string.concluded), Utils.SnackBarType.SUCCESS)
		}
	}

	private fun onDeleteAllClicked() {
		showConfirmationDialog(
			getString(R.string.wish_to_delete_all_notifications),
			getString(R.string.on_confirm_delete_all_notifications)
		) {
			lifecycleScope.launch {
				Notification.collection.get().await().documents.forEach { documentSnapshot ->
					documentSnapshot.reference.delete()
				}
			}
		}
	}

	private fun showConfirmationDialog(title: String, message: String, onConfirm: () -> Unit) {
		MaterialAlertDialogBuilder(requireContext())
			.setTitle(title)
			.setMessage(message)
			.setNegativeButton(getString(R.string.cancel), null)
			.setPositiveButton(getString(R.string.delete)) { _, _ ->
				onConfirm()
				showSnackbar(getString(R.string.deletion_completed), Utils.SnackBarType.SUCCESS)
			}.show()
	}

	override fun onDestroyView() {
		super.onDestroyView()
		_binding = null
		firestoreListener.remove()
	}
}