
package com.unnebulous.consultapronta.recyclerview.adapter

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.database.Report
import com.unnebulous.consultapronta.databinding.CardReportBinding
import com.unnebulous.consultapronta.recyclerview.adapter.ReportListAdapter.ReportViewHolder
import com.unnebulous.consultapronta.utils.extensions.diffDays
import com.unnebulous.consultapronta.utils.extensions.toBrazilianLocale

class ReportListAdapter: ListAdapter<
	Report,
	ReportViewHolder
>(ReportComparator()) {
	lateinit var onClick: (Report) -> Unit
	lateinit var renameReport: (Report) -> Unit
	lateinit var deleteReport: (Report) -> Unit
	lateinit var allowedProfessionals: (Report) -> Unit

	override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
		val binding = CardReportBinding.inflate(
			LayoutInflater.from(parent.context),
			parent,
			false
		)

		return ReportViewHolder(binding)
	}

	override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
		holder.bind(getItem(position))
	}

	class ReportComparator : DiffUtil.ItemCallback<Report>() {
		override fun areItemsTheSame(old: Report, new: Report) = old.id == new.id
		override fun areContentsTheSame(old: Report, new: Report) = old == new
	}

	inner class ReportViewHolder(
		private val binding: CardReportBinding
	) : RecyclerView.ViewHolder(binding.root) {
		fun bind(report: Report) {
			binding.apply {
				val context = root.context
				report.apply {
					val period = period_start!!.diffDays(report.period_end!!)

					reportCardTitle.text = title
					reportCardPeriod.text = context.getString(
						R.string.report_card_period_placeholder,
						period
					)
					reportCardDate.text = created_at!!.toBrazilianLocale(context)

					root.setOnClickListener {
						onClick(report)
					}

					optionsButton.setOnClickListener {
						val contextThemeWrapper = ContextThemeWrapper(context,R.style.PopupMenuTheme)

						PopupMenu(contextThemeWrapper, optionsButton).apply {
							menuInflater.inflate(R.menu.menu_reports, menu)
							setOnMenuItemClickListener { menuItem ->
								when (menuItem.itemId) {
									R.id.menu_allowed_professionals -> allowedProfessionals(report)
									R.id.menu_rename_report -> renameReport(report)
									R.id.menu_delete_report -> deleteReport(report)
								}
								true
							}

							show()
						}
					}
				}
			}
		}
	}
}
