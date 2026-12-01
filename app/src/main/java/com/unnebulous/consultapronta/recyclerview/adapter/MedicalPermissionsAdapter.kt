package com.unnebulous.consultapronta.recyclerview.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.forEach
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.database.Professional
import com.unnebulous.consultapronta.databinding.CardProfessionalMedicalPermissionsBinding

class MedicalPermissionsAdapter : ListAdapter<
	Professional,
	MedicalPermissionsAdapter.MedicalPermissionsViewHolder
>(MedicalPermissionComparator()) {
	lateinit var onPermissionChangeClick: (String) -> Unit
	lateinit var checkStatus: (String) -> Boolean?
	lateinit var getPermissionCount: (String) -> Int
	lateinit var onCardClick: (String) -> Unit

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicalPermissionsViewHolder {
		val binding = CardProfessionalMedicalPermissionsBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)
		return MedicalPermissionsViewHolder(binding)
	}

	override fun onBindViewHolder(holder: MedicalPermissionsViewHolder, position: Int) {
		holder.bind(getItem(position))
	}

	class MedicalPermissionComparator : DiffUtil.ItemCallback<Professional>() {
		override fun areItemsTheSame(old: Professional, new: Professional): Boolean = old.id == new.id
		override fun areContentsTheSame(old: Professional, new: Professional): Boolean = old == new
	}

	inner class MedicalPermissionsViewHolder(
		private val binding: CardProfessionalMedicalPermissionsBinding
	): RecyclerView.ViewHolder(binding.root) {
		fun bind(professional: Professional) {
			binding.apply {
				val context = root.context
				professional.apply {
					if (id.isBlank()) {
						root.forEach { view ->
							view.clipToOutline = true
							view.foreground = ContextCompat.getDrawable(context, R.drawable.skeleton_gradient)
							view.alpha = Utils.SKELETON_OPACITY
						}
						return
					} else {
						root.forEach { view ->
							view.clipToOutline = false
							view.foreground = null
							view.alpha = 1f
						}
					}
					professionalName.text = name
					professionalCrm.text = context.getString(
						R.string.crm_display,
						crm,
						uf
					)
					professionalEmail.text = email
					professionalPhoneNumber.text = Utils.applyMask(Utils.PHONE_MASK, phoneNumber.toString())
					professionalOperationArea.text = operationArea

					root.setOnClickListener {
						onCardClick(id)
					}

					changePermissionsButton.setOnClickListener {
						onPermissionChangeClick(id)
					}

					activePermissionsCount.text = context.getString(
						R.string.number_active_permissions,
						getPermissionCount(id)
					)

					val status = checkStatus(id)
					/* true -> ACTIVE
					* false -> REVOKED
					* null -> PENDING
					* */

					// 0 -> BACKGROUND, 1 -> TEXT
					val colors = Array(2) {0}
					colors.apply {
						set(0, when (status) {
							true -> R.color.success
							false -> R.color.error
							null -> R.color.primaryLight
						})

						set(1, when (status) {
							true, null -> R.color.textDark
							false -> R.color.textLight
						})
					}

					statusPermissionHeader.backgroundTintList = ContextCompat.getColorStateList(context, colors[0])
					statusPermission.setTextColor(ContextCompat.getColor(context, colors[1]))
					statusPermission.text = context.getString(
						when(status) {
							true -> R.string.enabled_permissions
							false -> R.string.disabled_permissions
							null -> R.string.pending_solicitation
						}
					)
				}
			}
		}
	}
}