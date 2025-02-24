package com.elkanah.horizonpaywiderpay.etlutil

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.TextView
import androidx.core.content.ContextCompat

class SmoothTextTransitionHelper(
    private val textView: TextView,
    private val words: Array<String>,
    private val prefix: String = "",
    private val transitionDuration: Long = 500, // Duration of fade in/out in milliseconds
    private val holdDuration: Long = 1500 // Time to hold each word before transitioning
) {

    private val handler = Handler(Looper.getMainLooper())
    private var currentWordIndex = 0

    fun startAnimation() {
        textView.text = "$prefix${words[currentWordIndex]}"
        applyColorSpan()
        scheduleNextTransition()
    }

    private fun scheduleNextTransition() {
        handler.postDelayed({
            fadeOutAndTransition()
        }, holdDuration)
    }

    private fun fadeOutAndTransition() {
        textView.animate()
            .alpha(0f)
            .setDuration(transitionDuration)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    currentWordIndex = (currentWordIndex + 1) % words.size
                    val newText = "$prefix${words[currentWordIndex]}"
                    textView.text = newText
                    applyColorSpan()
                    fadeIn()
                }
            })
    }

    private fun fadeIn() {
        textView.alpha = 0f
        textView.animate()
            .alpha(1f)
            .setDuration(transitionDuration)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    scheduleNextTransition()
                }
            })
    }

    private fun applyColorSpan() {
        val currentText = textView.text.toString()
        val spannable = SpannableString(currentText)
        spannable.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(textView.context, android.R.color.black)),
            prefix.length,
            currentText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        textView.text = spannable
    }

    fun stopAnimation() {
        handler.removeCallbacksAndMessages(null)
        textView.animate().cancel() // Cancel any ongoing animations
        textView.alpha = 1f // Ensure text is visible when stopped
    }
}