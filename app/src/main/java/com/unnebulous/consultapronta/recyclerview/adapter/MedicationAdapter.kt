package com.unnebulous.consultapronta.recyclerview.adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.view.forEach
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.Timestamp
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.database.Medication
import com.unnebulous.consultapronta.databinding.CardMedicationBinding
import com.unnebulous.consultapronta.utils.extensions.toISODate
import kotlinx.coroutines.launch

class   MedicationAdapter: ListAdapter<
	Medication,
	MedicationAdapter.MedicationViewHolder
>(MedicationComparator()) {
	var onMedicationClickListener: ((Medication) -> Unit)? = null

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicationViewHolder {
		val binding = CardMedicationBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)
		return MedicationViewHolder(binding)
	}

	override fun onBindViewHolder(holder: MedicationViewHolder, position: Int) {
		holder.bind(getItem(position))
	}

	class MedicationComparator : DiffUtil.ItemCallback<Medication>() {
		override fun areItemsTheSame(old: Medication, new: Medication) = old.id == new.id
		override fun areContentsTheSame(old: Medication, new: Medication) = old == new
	}

	class MedicationViewHolder(
		private val binding: CardMedicationBinding
	): RecyclerView.ViewHolder(binding.root) {
		fun bind(medication: Medication) {
			binding.apply {
				val context = root.context

				medication.apply {
					if (medication.id.isBlank()) {
						root.forEach { view ->
							if (view is ImageView || view is CheckBox) return@forEach

							view.clipToOutline = true
							view.foreground = ContextCompat.getDrawable(context, R.drawable.skeleton_gradient)
							view.alpha = Utils.SKELETON_OPACITY
						}
						return
					} else {
						root.forEach { view ->
							if (view is ImageView || view is CheckBox) return@forEach

							view.clipToOutline = false
							view.foreground = null
							view.alpha = 1f
						}
					}

					if (route == null || frequency_unit == null || dose_unit == null) {
						return
					}
					val context = itemView.context

					medicationName.text = name

					useTime.text = "${getDoseString()} (${context.getString(R.string.medication_details_every_format, getFrequencyString())})"

					val todayStr = Timestamp.now().toISODate(root.context)

					(itemView.getTag(R.id.checkbox) as? com.google.firebase.firestore.ListenerRegistration)?.remove()

					val today = Timestamp.now().toISODate(context)
					checkbox.isChecked = wasTakenOn(today)
					val listener = medication.listenDoseLogs(todayStr, onSuccess = { doseStatuses ->
						val schedule = medication.getSchedule(todayStr, doseStatuses)
						val highlightedKey = medication.getHighlightedDoseKey(schedule)
						val nextDoseItem = schedule.firstOrNull { it.key == highlightedKey }

						checkbox.setOnCheckedChangeListener(null)
						if (nextDoseItem == null) {
							checkbox.visibility = android.view.View.INVISIBLE
							nextDose.text = context.getString(R.string.medication_card_no_dose)
						} else {
							checkbox.visibility = android.view.View.VISIBLE
							checkbox.isChecked = nextDoseItem.taken
							val label = medication.getDoseHighlightLabel(nextDoseItem)
							nextDose.text = when (label) {
								"Próxima dose" -> context.getString(R.string.medication_card_next_dose, nextDoseItem.time)
								"Dose pendente" -> context.getString(R.string.medication_card_pending_dose, nextDoseItem.time)
								else -> context.getString(R.string.medication_card_last_checked, nextDoseItem.time)
							}

					checkbox.setOnCheckedChangeListener { _, bool ->
						itemView.findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
							try {
								Medication.collection.document(id)
									.update("${Medication.Fields.TAKEN_DATES}.$today", bool)

								Log.i(Medication.COLLECTION_NAME, "setMedicationChecked:success")
							} catch (e: Exception) {
								Log.e(Medication.COLLECTION_NAME, "setMedicationChecked:failure", e)
							checkbox.setOnCheckedChangeListener { _, bool ->
								itemView.findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
									try {
										medication.updateDoseLog(nextDoseItem.key, bool)
										Log.i(Medication.COLLECTION_NAME, "updateDoseLogCard:success")
									} catch (e: Exception) {
										Log.e(Medication.COLLECTION_NAME, "updateDoseLogCard:failure", e)
									}
								}
							}
						}
					})

					itemView.setTag(R.id.checkbox, listener)

					root.setOnClickListener {
						onItemClick?.invoke(medication)
					}
				}
			}
		}
	}
}