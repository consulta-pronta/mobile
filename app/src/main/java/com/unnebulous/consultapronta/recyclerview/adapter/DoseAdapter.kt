package com.unnebulous.consultapronta.recyclerview.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.MedicationScheduledDose
import com.unnebulous.consultapronta.databinding.ItemDoseBinding

class DoseAdapter(
	private val highlightedKey: String?,
	private val getBadgeLabel: (MedicationScheduledDose) -> String,
	private val onDoseCheckedChange: (MedicationScheduledDose, Boolean) -> Unit
) : ListAdapter<MedicationScheduledDose, DoseAdapter.DoseViewHolder>(DoseComparator()) {

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DoseViewHolder {
		val binding = ItemDoseBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)
		return DoseViewHolder(binding)
	}

	override fun onBindViewHolder(holder: DoseViewHolder, position: Int) {
		holder.bind(getItem(position))
	}

	inner class DoseViewHolder(
		private val binding: ItemDoseBinding
	) : RecyclerView.ViewHolder(binding.root) {

		fun bind(dose: MedicationScheduledDose) {
			binding.apply {
				doseCheckbox.setOnCheckedChangeListener(null)
				doseCheckbox.isChecked = dose.taken

				doseTime.text = dose.time

				val isHighlighted = dose.key == highlightedKey
				doseBadge.isVisible = isHighlighted
				if (isHighlighted) {
					doseBadge.text = getBadgeLabel(dose)
					root.background = ContextCompat.getDrawable(itemView.context, R.drawable.shape_rounded_selected)
				}

				doseCheckbox.setOnCheckedChangeListener { _, isChecked ->
					dose.taken = isChecked
					onDoseCheckedChange(dose, isChecked)
				}
			}
		}
	}

	class DoseComparator : DiffUtil.ItemCallback<MedicationScheduledDose>() {
		override fun areItemsTheSame(old: MedicationScheduledDose, new: MedicationScheduledDose) = old.key == new.key
		override fun areContentsTheSame(old: MedicationScheduledDose, new: MedicationScheduledDose) = old == new
	}
}
