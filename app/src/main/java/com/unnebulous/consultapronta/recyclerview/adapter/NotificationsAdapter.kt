package com.unnebulous.consultapronta.recyclerview.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Notification
import com.unnebulous.consultapronta.databinding.CardNotificationsBinding
import com.unnebulous.consultapronta.utils.extensions.toBrazillianFullDateAndTime
import com.unnebulous.consultapronta.utils.extensions.toLocalDateTime

class NotificationsAdapter: ListAdapter<
	Notification,
	NotificationsAdapter.NotificationsViewHolder
>(NotificationComparator()) {
	lateinit var deleteNotification: (String) -> Unit

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationsViewHolder {
		val binding = CardNotificationsBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)
		return NotificationsViewHolder(binding)
	}

	override fun onBindViewHolder(holder: NotificationsViewHolder, position: Int) {
		holder.bind(getItem(position))
	}

	class NotificationComparator : DiffUtil.ItemCallback<Notification>() {
		override fun areItemsTheSame(old: Notification, new: Notification) = old.id == new.id
		override fun areContentsTheSame(old: Notification, new: Notification) = old == new
	}

	inner class NotificationsViewHolder(
		private val binding: CardNotificationsBinding
	): RecyclerView.ViewHolder(binding.root){
		@SuppressLint("UseCompatTextViewDrawableApis")
		fun bind(notification: Notification){
			binding.apply {
				val context = root.context
				notification.apply {
					deleteNotification.setOnClickListener {
						deleteNotification(id)
					}

					val textColor = if (accessed){
						R.color.primaryLight
					} else {
						R.color.primaryDark
					}
					val cardColor = if (accessed){
						R.color.primary
					} else {
						R.color.surface
					}
					notificationSubject.text = title
					notificationContent.text = description
					notificationDateText.text = created_at?.toLocalDateTime()?.toBrazillianFullDateAndTime(context)

					notificationDateText.apply {
						setTextColor(ContextCompat.getColor(context, textColor))
						compoundDrawableTintList = (ContextCompat.getColorStateList(context, textColor))
					}
					notificationContent.setTextColor(ContextCompat.getColor(context, textColor))
					notificationSubject.setTextColor(ContextCompat.getColor(context, textColor))
					deleteNotification.imageTintList = ContextCompat.getColorStateList(context, textColor)
					root.backgroundTintList = ContextCompat.getColorStateList(context, cardColor)
				}
			}
		}
	}
}