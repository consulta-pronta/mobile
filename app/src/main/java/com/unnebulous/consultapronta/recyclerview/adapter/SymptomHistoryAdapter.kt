package com.unnebulous.consultapronta.recyclerview.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.databinding.CardSymptomHistoryBinding
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale

class SymptomHistoryAdapter: ListAdapter<
	Symptom,
	SymptomHistoryAdapter.SymptomHistoryViewHolder
>(SymptomHistoryComparator()) {
	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SymptomHistoryViewHolder {
		val binding = CardSymptomHistoryBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)
		return SymptomHistoryViewHolder(binding)
	}

	override fun onBindViewHolder(holder: SymptomHistoryViewHolder, position: Int) {
		holder.bind(getItem(position))
	}

	class SymptomHistoryComparator : DiffUtil.ItemCallback<Symptom>() {
		override fun areItemsTheSame(old: Symptom, new: Symptom) = old.id == new.id
		override fun areContentsTheSame(old: Symptom, new: Symptom) = old == new
	}

	class SymptomHistoryViewHolder(
		private val binding: CardSymptomHistoryBinding,
	): RecyclerView.ViewHolder(binding.root) {
		fun bind(symptom: Symptom) {
			binding.apply {
				val context = root.context
				symptom.apply {
					dateText.text = date_time?.toBrazilianLocale(context) ?: context.getString(R.string.unknown_date)
					titleText.text = title
					descriptionText.text = description
					locationChip.setLocation(place)
				}
				intensity.setIntensity(symptom.intensity)
			}
		}
	}
}