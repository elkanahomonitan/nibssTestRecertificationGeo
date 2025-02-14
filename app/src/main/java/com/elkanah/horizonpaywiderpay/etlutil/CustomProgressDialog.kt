package com.elkanah.horizonpaywiderpay.etlutil

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.cardview.widget.CardView
import androidx.core.content.res.ResourcesCompat
import com.airbnb.lottie.LottieAnimationView
import com.elkanah.horizonpaywiderpay.LoginActivity
import com.elkanah.horizonpaywiderpay.R

class CustomProgressDialog(context: Context) {

    private var dialog: CustomDialog
    private var cpTitle: TextView
    private var cpCardView: CardView
    private var progressBar: ProgressBar
    private var closeBtn: AppCompatButton
    private var aniView: LottieAnimationView


    fun start(title: String = "") {
        cpTitle.text = title
        dialog.show()
    }

    fun stop() {
        dialog.dismiss()
    }

    init {
        val inflater = (context as Activity).layoutInflater
        val view = inflater.inflate(R.layout.progress_dialog_view, null)

        cpTitle = view.findViewById(R.id.cp_title)
        cpCardView = view.findViewById(R.id.cp_cardview)
        progressBar = view.findViewById(R.id.cp_pbar)
        closeBtn = view.findViewById(R.id.close_btn)
        aniView = view.findViewById(R.id.animationView)

        // Show closeBtn only if the calling context is LoginActivity

        // Adjust properties dynamically
        if (context is LoginActivity) {
            closeBtn.visibility = View.VISIBLE
            val params = aniView.layoutParams as ViewGroup.MarginLayoutParams
            params.topMargin = -40
            aniView.layoutParams = params
        } else {
            closeBtn.visibility = View.GONE
            val params = aniView.layoutParams as ViewGroup.MarginLayoutParams
            params.topMargin = -10
            aniView.layoutParams = params


            val titleParams = cpTitle.layoutParams as ViewGroup.MarginLayoutParams
            titleParams.topMargin = -30
            cpTitle.layoutParams = titleParams
        }

        // Card Color
        cpCardView.setCardBackgroundColor(Color.parseColor("#70000000"))


        // Progress Bar Color
        setColorFilter(
            progressBar.indeterminateDrawable,
            ResourcesCompat.getColor(context.resources, R.color.colorPrimary, null)
        )

        // Text Color
        cpTitle.setTextColor(Color.WHITE)

        // Custom Dialog initialization
        dialog = CustomDialog(context)
        dialog.setCancelable(false)
        dialog.setContentView(view)


        closeBtn.setOnClickListener {
            stop()
            (context as? Activity)?.finish()
        }
    }

    private fun setColorFilter(drawable: Drawable, color: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            drawable.colorFilter = BlendModeColorFilter(color, BlendMode.SRC_ATOP)
        } else {
            @Suppress("DEPRECATION")
            drawable.setColorFilter(color, PorterDuff.Mode.SRC_ATOP)
        }
    }

    class CustomDialog(context: Context) : Dialog(context, R.style.CustomDialogTheme) {
        init {
            // Set Semi-Transparent Color for Dialog Background
            window?.decorView?.rootView?.setBackgroundResource(R.color.dialogBackground)
            window?.decorView?.setOnApplyWindowInsetsListener { _, insets ->
                insets.consumeSystemWindowInsets()
            }
        }
    }
}