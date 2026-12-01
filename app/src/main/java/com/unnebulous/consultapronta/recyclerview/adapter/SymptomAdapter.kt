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
import com.unnebulous.consultapronta.database.Symptom
import com.unnebulous.consultapronta.databinding.CardSymptomBinding
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale

class SymptomAdapter: ListAdapter<
	Symptom,
	SymptomAdapter.SymptomViewHolder
>(SymptomComparator()) {
	lateinit var onClick: (Symptom) -> Unit

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SymptomViewHolder {
		val binding = CardSymptomBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)
		return SymptomViewHolder(binding)
	}

	override fun onBindViewHolder(viewHolder: SymptomViewHolder, position: Int) {
		viewHolder.bind(getItem(position))
	}

	class SymptomComparator : DiffUtil.ItemCallback<Symptom>() {
		override fun areItemsTheSame(old: Symptom, new: Symptom) = old.id == new.id
		override fun areContentsTheSame(old: Symptom, new: Symptom) = old == new
	}

	inner class SymptomViewHolder(
		private val binding: CardSymptomBinding
	): RecyclerView.ViewHolder(binding.root) {
		fun bind(symptom: Symptom) {
			binding.apply {
				val context = root.context
				symptom.apply {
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

					titleText.text = title
					descriptionText.text = description
					symptomDateText.text = date_time!!.toBrazilianLocale(context)
					intensityView.setIntensity(intensity)
					placeView.setLocation(place)

					root.setOnClickListener {
						onClick(symptom)
					}
				}
			}
		}
	}
}