package com.unnebulous.consultapronta.recyclerview.adapter

import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import androidx.core.view.forEach
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.utils.extensions.capitalizeFix
import com.unnebulous.consultapronta.database.ExamModel
import com.unnebulous.consultapronta.databinding.CardExamBinding
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale

class ExamListAdapter: ListAdapter<ExamModel, ExamListAdapter.ExamViewHolder>(ExamComparator()) {

	override fun onCreateViewHolder(parent: ViewGroup,viewType: Int): ExamViewHolder {
		val binding = CardExamBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false)
		return ExamViewHolder(binding)
	}

	override fun onBindViewHolder(holder: ExamViewHolder, position: Int) {
		holder.bind(getItem(position))
	}

	class ExamComparator : DiffUtil.ItemCallback<ExamModel>() {
		override fun areItemsTheSame(old: ExamModel, new: ExamModel) = old.id == new.id
		override fun areContentsTheSame(old: ExamModel, new: ExamModel) = old == new
	}

	class ExamViewHolder(
		private val binding: CardExamBinding
	) : RecyclerView.ViewHolder(binding.root) {

		private var isExpanded = false

		fun bind(exam: ExamModel) {
			binding.apply {
				val context = root.context
				exam.apply {
					if (id.isBlank()) {
						root.forEach { view ->
							if (view is ImageButton) return@forEach

							view.clipToOutline = true
							view.foreground = ContextCompat.getDrawable(context, R.drawable.skeleton_gradient)
							view.alpha = Utils.SKELETON_OPACITY
						}
						return
					} else {
						root.forEach { view ->
							if (view is ImageButton) return@forEach

							view.clipToOutline = false
							view.foreground = null
							view.alpha = 1f
						}
					}

					examInfo.text = name
					examIcon.setImageResource(when (type) {
						"hemograma" -> R.drawable.ic_bloodtype
						"radiografia" -> R.drawable.ic_radiology
						"urina" -> R.drawable.ic_water_drop
						else -> R.drawable.ic_broken_image
					})
					examState.text = when (status) {
						Utils.ExamStatus.SOLICITADO -> context.getString(R.string.exam_scheduled)
						Utils.ExamStatus.TRIAGEM -> context.getString(R.string.exam_in_progress)
						Utils.ExamStatus.LIBERADO -> context.getString(R.string.exam_result_released)
						Utils.ExamStatus.PENDENTE -> context.getString(R.string.exam_pending)
						null -> context.getString(R.string.unknown)
					}
					examStateIcon.setImageResource(when (status) {
						Utils.ExamStatus.SOLICITADO -> R.drawable.ic_more_three_dots
						Utils.ExamStatus.TRIAGEM -> R.drawable.ic_clock
						Utils.ExamStatus.LIBERADO -> R.drawable.ic_check_circle
						Utils.ExamStatus.PENDENTE -> R.drawable.ic_pending_actions
						null -> R.drawable.ic_question_mark
					})
					examStateIcon.imageTintList = ColorStateList.valueOf(
						ContextCompat.getColor(root.context, when (status) {
							Utils.ExamStatus.SOLICITADO -> R.color.primary
							Utils.ExamStatus.TRIAGEM -> R.color.primary
							Utils.ExamStatus.LIBERADO -> R.color.success
							Utils.ExamStatus.PENDENTE -> R.color.primary
							null -> R.color.error
						}
						)
					)
					examCategory.text = category.toString().capitalizeFix()
					examDate.text = date!!.toBrazilianLocale(context)
					examHospital.text = place
				}

				viewMore.setOnClickListener {
					isExpanded = !isExpanded

					if (isExpanded) {
						examDetails.isVisible = true

						examDetails.measure(
							View.MeasureSpec.makeMeasureSpec(
								root.width,
								View.MeasureSpec.EXACTLY
							),
							View.MeasureSpec.makeMeasureSpec(
								0,
								View.MeasureSpec.UNSPECIFIED
							)
						)

						val targetHeight = binding.examDetails.measuredHeight
						examDetails.layoutParams.height = 0

						ValueAnimator.ofInt(0, targetHeight).apply {
							duration = 300
							addUpdateListener { animator ->
								val height = animator.animatedValue as Int
								examDetails.layoutParams.height = height
								examDetails.requestLayout()
							}
							start()
						}

						viewMore
							.animate()
							.rotation(180f)
							.setDuration(300)
							.start()
					} else {
						val initialHeight = binding.examDetails.height
						ValueAnimator.ofInt(initialHeight, 0).apply {
							duration = 300
							addUpdateListener { animator ->
								val height = animator.animatedValue as Int
								examDetails.layoutParams.height = height
								examDetails.requestLayout()
							}
							doOnEnd {
								examDetails.isVisible = false
							}
							start()
						}

						viewMore
							.animate()
							.rotation(0f)
							.setDuration(300)
							.start()
					}
				}
			}
		}
	}
}