package com.unnebulous.consultapronta.recyclerview.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.forEach
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.databinding.CardChronologyBinding
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale

class ChronologyAdapter: ListAdapter<
	Symptom,
	ChronologyAdapter.ChronologyViewHolder
>(ChronologyComparator()) {
	class ChronologyComparator: DiffUtil.ItemCallback<Symptom>() {
		override fun areItemsTheSame(old: Symptom, new: Symptom) = old.id == new.id
		override fun areContentsTheSame(old: Symptom, new: Symptom) = old == new
	}

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChronologyViewHolder {
		val binding = CardChronologyBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)

		return ChronologyViewHolder(binding)
	}

	override fun onBindViewHolder(holder: ChronologyViewHolder, position: Int) {
		holder.bind(getItem(position), position == itemCount - 1)
	}

	class ChronologyViewHolder(
		val binding: CardChronologyBinding
	): RecyclerView.ViewHolder(binding.root) {
		fun bind(item: Symptom, isLast: Boolean = false) {
			binding.apply {
				val context = root.context

				if (item.id.isBlank()) {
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

				title.text = item.title
				date.text = item.date_time?.toBrazilianLocale(context) ?: context.getString(R.string.unknown_date)
				description.text = context
					.getString(
						R.string.template_chronology_symptom_description,
						item.intensity,
						item.description
					)
				icon.setImageResource(R.drawable.ic_graphic)

				if (isLast) {
					stick.isVisible = false
				}
			}
		}
	}
}