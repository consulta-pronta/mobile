package com.unnebulous.consultapronta.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.databinding.SelectOptionItemViewBinding
import androidx.core.view.isNotEmpty
import androidx.core.view.isVisible
import com.unnebulous.consultapronta.R

class SelectOptionItemView @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null,
	defStyleAttr: Int = 0,
	private var type: Utils.SelectOptionItemType = Utils.SelectOptionItemType.CHECKBOX
): LinearLayout(context, attrs, defStyleAttr) {
	private val binding: SelectOptionItemViewBinding = SelectOptionItemViewBinding.inflate(
		LayoutInflater.from(context),
		this,
		true
	)
	private var isInflating = true

	var itemId: String = ""
	var checked: Boolean
		get() = when (type) {
			Utils.SelectOptionItemType.RADIO -> binding.itemRadioButton.isChecked
			Utils.SelectOptionItemType.CHECKBOX -> binding.itemCheckboxButton.isChecked
			else -> false
		}
		set(value) {
			when (type) {
				Utils.SelectOptionItemType.RADIO -> binding.itemRadioButton.isChecked = value
				Utils.SelectOptionItemType.CHECKBOX -> binding.itemCheckboxButton.isChecked = value
				else -> {}
			}
		}

	var title: String
		get() = when (type) {
			Utils.SelectOptionItemType.RADIO -> binding.itemRadioButton.text.toString()
			Utils.SelectOptionItemType.CHECKBOX -> binding.itemCheckboxButton.text.toString()
			Utils.SelectOptionItemType.COMPLETE -> binding.title.text.toString()
		}
		set(value) = when (type) {
			Utils.SelectOptionItemType.RADIO -> binding.itemRadioButton.text = value
			Utils.SelectOptionItemType.CHECKBOX -> binding.itemCheckboxButton.text = value
			Utils.SelectOptionItemType.COMPLETE -> binding.title.text = value
		}

	var subtitle: String
		get() = when (type) {
			Utils.SelectOptionItemType.RADIO,
			Utils.SelectOptionItemType.CHECKBOX -> ""
			Utils.SelectOptionItemType.COMPLETE -> binding.subtitle.text.toString()
		}
		set(value) = when (type) {
			Utils.SelectOptionItemType.RADIO,
			Utils.SelectOptionItemType.CHECKBOX -> {}
			Utils.SelectOptionItemType.COMPLETE -> {
				if (!binding.subtitle.isVisible) {
					binding.subtitle.isVisible = true
					val params = binding.title.layoutParams as ConstraintLayout.LayoutParams
					params.verticalBias = 0f
					binding.title.layoutParams = params
				}

				binding.subtitle.text = value
			}
		}

	var onRadioChangeListener: ((String) -> Unit)? = null

	init {
		attrs?.let {
			applyAttributes(it)
		}

		configType()

		isInflating = false
	}

	override fun addView(child: View?, index: Int, params: ViewGroup.LayoutParams?) {
		if (isInflating) {
			super.addView(child, index, params)
		} else {
			addAside(child)
		}
	}

	fun addAside(view: View?) {
		if (type != Utils.SelectOptionItemType.COMPLETE || binding.aside.isNotEmpty()) {
			return
		}

		binding.aside.addView(view)
	}

	fun setIcon(imgResId: Int) {
		if (type != Utils.SelectOptionItemType.COMPLETE) {
			return
		}

		binding.icon.setImageResource(imgResId)
	}

	private fun configType() {
		when (type) {
			Utils.SelectOptionItemType.RADIO -> {
				binding.itemRadioButton.visibility = VISIBLE
				binding.itemRadioButton.setOnCheckedChangeListener { _, isChecked ->
					if (isChecked) {
						onRadioChangeListener?.invoke(itemId)
					}
				}
			}

			Utils.SelectOptionItemType.CHECKBOX -> {
				binding.itemCheckboxButton.visibility = VISIBLE
			}

			Utils.SelectOptionItemType.COMPLETE -> {
				binding.itemCompleteLayout.visibility = VISIBLE
			}
		}
	}

	private fun applyAttributes(attrs: AttributeSet) {
		context.withStyledAttributes(attrs, R.styleable.SelectOptionItemView) {
			val type = getInt(R.styleable.SelectOptionItemView_selectOptionType, 0)
			val color = getColor(R.styleable.SelectOptionItemView_textColor, ContextCompat.getColor(context, R.color.textDark))
			val buttonColor = getColorStateList(R.styleable.SelectOptionItemView_buttonColor)
			val optionIcon = getDrawable(R.styleable.SelectOptionItemView_completeLayoutIcon)
			val text = getString(R.styleable.SelectOptionItemView_selectText)
			val textSubtitle = getString(R.styleable.SelectOptionItemView_selectSubtitleText)
			val showIconAsRaw = getBoolean(R.styleable.SelectOptionItemView_showIconAsRaw, false)
			val isChecked = getBoolean(R.styleable.SelectOptionItemView_isChecked, false)

			this@SelectOptionItemView.type = when (type) {
				0 -> Utils.SelectOptionItemType.RADIO
				1 -> Utils.SelectOptionItemType.CHECKBOX
				2 -> Utils.SelectOptionItemType.COMPLETE
				else -> Utils.SelectOptionItemType.RADIO
			}

			when (this@SelectOptionItemView.type) {
				Utils.SelectOptionItemType.RADIO -> {
					binding.itemRadioButton.text = text
					binding.itemRadioButton.setTextColor(color)
					buttonColor?.let {
						binding.itemRadioButton.buttonTintList = it
					}
				}

				Utils.SelectOptionItemType.CHECKBOX -> {
					binding.itemCheckboxButton.text = text
					binding.itemCheckboxButton.setTextColor(color)
					buttonColor?.let {
						binding.itemCheckboxButton.buttonTintList = it
					}
				}

				Utils.SelectOptionItemType.COMPLETE -> {
					binding.apply {
						title.text = text
						subtitle.text = textSubtitle

						if(textSubtitle.isNullOrEmpty()) {
							subtitle.isVisible = false
							val params = title.layoutParams as ConstraintLayout.LayoutParams
							params.verticalBias = 0.5f
							title.layoutParams = params
						}

						icon.setImageDrawable(optionIcon)
						if (!showIconAsRaw) {
							icon.setColorFilter(color)
						}
						if (showIconAsRaw) {
							icon.imageTintList = null
						}
						title.setTextColor(color)
						subtitle.setTextColor(color)
					}
				}
			}

			checked = isChecked
		}
	}
}