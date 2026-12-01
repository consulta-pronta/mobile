package com.unnebulous.consultapronta.utils.extensions

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.unnebulous.consultapronta.MainActivity
import com.unnebulous.consultapronta.R
import com.unnebulous.consultapronta.databinding.BottomSheetBinding
import com.unnebulous.consultapronta.databinding.SnackbarBinding
import com.unnebulous.consultapronta.recyclerview.SpacingItemDecoration
import com.unnebulous.consultapronta.utils.DataStore
import com.unnebulous.consultapronta.utils.Utils
import com.unnebulous.consultapronta.views.HeaderView
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

fun Fragment.changeFragment(fragment: Fragment) {
	(requireActivity() as AppCompatActivity).changeFragment(fragment, id)
}

fun Fragment.changeFragmentWithBackStack(fragment: Fragment) {
	(requireActivity() as AppCompatActivity).changeFragmentWithBackStack(fragment, id)
}

fun Fragment.updateHeader(updateBlock: HeaderView.() -> Unit) {
	(activity as? MainActivity)?.findViewById<HeaderView>(R.id.header)?.apply(updateBlock)
}

fun Fragment.popBackStack() {
	parentFragmentManager.popBackStack()
}

fun Fragment.configBottomSheet(configBlock: (BottomSheetBinding, BottomSheetDialog) -> Unit) {
	val dialog = BottomSheetDialog(requireContext(), R.style.BottomSheetDialog)
	val dialogBinding = BottomSheetBinding.inflate(layoutInflater, null, false)

	dialogBinding.negativeButton.setOnClickListener {
		dialog.dismiss()
	}

	configBlock(dialogBinding, dialog)

	dialog.setContentView(dialogBinding.root)
	dialog.show()
}

fun Fragment.showSnackbar(
	message: String,
	type: Utils.SnackBarType = Utils.SnackBarType.INFO,
	duration: Int = Snackbar.LENGTH_LONG
) {
	if (!isAdded || view == null) return

	val context = requireContext()

	val values = when (type) {
		Utils.SnackBarType.INFO ->
			R.drawable.ic_info to R.color.neutral

		Utils.SnackBarType.SUCCESS ->
			R.drawable.ic_check to R.color.success

		Utils.SnackBarType.WARNING ->
			R.drawable.ic_warning to R.color.warning

		Utils.SnackBarType.DANGER ->
			R.drawable.ic_danger to R.color.error
	}

	val drawable = ContextCompat.getDrawable(
		context,
		values.first
	)

	val color = ContextCompat.getColorStateList(
		context,
		values.second
	)

	val rootContainer = requireActivity()
		.findViewById<View>(android.R.id.content)

	val snackbar = Snackbar.make(
		rootContainer,
		"",
		duration
	)

	val snackbarView = snackbar.view as ViewGroup

	val textView = snackbarView.findViewById<TextView>(
		com.google.android.material.R.id.snackbar_text
	)

	val snackbarBinding = SnackbarBinding.inflate(
		layoutInflater
	)

	textView.visibility = View.INVISIBLE

	snackbarBinding.snackbarText.text = message

	snackbarBinding.snackbarIcon.setImageDrawable(drawable)

	snackbarBinding.snackbarIcon.backgroundTintList = color

	snackbarView.setPadding(0, 0, 0, 250)

	snackbarView.setBackgroundColor(
		ContextCompat.getColor(
			context,
			android.R.color.transparent
		)
	)

	snackbarView.removeAllViews()

	snackbarView.addView(
		snackbarBinding.root,
		ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			ViewGroup.LayoutParams.WRAP_CONTENT
		)
	)

	snackbar.show()
}

fun Fragment.setNavbarEntryActive(entry: Utils.NavbarButton) {
	(activity as? MainActivity)?.setNavbarEntryActive(entry)
}

fun Fragment.resetNavbarEntryActive() {
	(activity as? MainActivity)?.resetNavbarEntryActive()
}

val Fragment.recyclerviewSpacing get() = SpacingItemDecoration(resources.getDimensionPixelSize(
	R.dimen.default_inner_elements_spacing
))

fun Fragment.changeActivityWithBackStackCleared(activityClass: Class<*>) {
	val activity = requireActivity()
	val intent = Intent(activity, activityClass)
	intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
	startActivity(intent)
	activity.finish()
}

fun Fragment.setupSelect(
	select: MaterialAutoCompleteTextView,
	array: Array<String>,
	resetOnClick: Boolean = false
) {
	select.apply {
		setAdapter(createAdapter(array))
		setOnClickListener {
			if (resetOnClick) { setText("", false) }
			showDropDown()
		}
	}
}

fun Fragment.createAdapter(array: Array<String>) =
	ArrayAdapter(requireContext(), R.layout.item_spinner, array).apply {
		setDropDownViewResource(R.layout.item_spinner)
	}

fun Fragment.applyBoldTextIfEnabled(root: View) {
	val dataStore = DataStore(requireContext())

	lifecycleScope.launch {
		val isEnabled = dataStore.isBoldTextEnabled().first()
		dataStore.applyBoldTextToScreen(root, isEnabled)
	}
}