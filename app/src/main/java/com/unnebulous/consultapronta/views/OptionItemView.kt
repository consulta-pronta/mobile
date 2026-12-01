package com.unnebulous.consultapronta.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.databinding.ViewOptionItemBinding

class OptionItemView @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null,
	defStyleAttr: Int = 0
): LinearLayout(context, attrs, defStyleAttr) {
	private val binding: ViewOptionItemBinding = ViewOptionItemBinding.inflate(
		LayoutInflater.from(context),
		this,
		true
	)

	var text: String?
		get() = binding.nameText.text.toString()
		set(value) {
			binding.nameText.text = value
		}

	var icon: Int = -1
		set(value) {
			if (value != 0) {
				binding.icon.setImageResource(value)
				field = value
			} else {
				field = -1
			}
		}

	init {
		attrs?.let {
			applyAttributes(it)
		}
	}

	fun setColor(color: Int) {
		binding.apply {
			icon.setColorFilter(color)
			nameText.setTextColor(color)
		}
	}

	fun setArrowVisibilityTo(isVisible: Boolean) {
		binding.arrow.visibility = if (isVisible) VISIBLE else GONE
	}

	private fun applyAttributes(attrs: AttributeSet) {
		context.withStyledAttributes(attrs, R.styleable.OptionItemView) {
			val text = getString(R.styleable.OptionItemView_text)
			val defaultColor = ContextCompat.getColor(context, R.color.primaryDark)
			val color = getColor(R.styleable.OptionItemView_color, defaultColor)

			this@OptionItemView.text = text ?: ""
			this@OptionItemView.icon = getResourceId(R.styleable.OptionItemView_iconSrc, 0)
			setArrowVisibilityTo(getBoolean(R.styleable.OptionItemView_hasArrow, true))
			setColor(color)
		}
	}
}