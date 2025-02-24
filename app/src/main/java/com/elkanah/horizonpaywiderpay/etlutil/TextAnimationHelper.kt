package com.elkanah.horizonpaywiderpay.etlutil

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.TextView

class TextAnimationHelper(
    private val textView: TextView,
    private val words: Array<String>,
    private val prefix: String = ""
) {

    private val handler = Handler(Looper.getMainLooper())
    private var currentWordIndex = 0
    private var cursorState = true // true for cursor visible, false for not visible

    fun startAnimation() {
        textView.text = "$prefix${words[currentWordIndex]}${toggleCursor("")}"
        handler.postDelayed({
            animateTextRemoval {
                animateTextAddition()
            }
        }, 1500) // Initial delay before starting removal
    }

    private fun animateTextRemoval(onComplete: () -> Unit) {
        val currentText = textView.text.toString()
        if (currentText.length > prefix.length + 1) { // +1 for cursor
            handler.postDelayed({
                textView.text = currentText.dropLast(2) + toggleCursor("") // Remove last char + cursor and re-add cursor
                animateTextRemoval(onComplete)
            }, 50) // 50ms delay per character removal
        } else {
            onComplete()
        }
    }

    private fun animateTextAddition() {
        val newWord = words[currentWordIndex]
        animateText(newWord, 0) {
            handler.postDelayed({
                animateTextRemoval {
                    currentWordIndex = (currentWordIndex + 1) % words.size
                    animateTextAddition()
                }
            }, 1500) // Wait 1.5 seconds before starting removal of current word
        }
    }

    private fun animateText(word: String, index: Int, onComplete: () -> Unit) {
        if (index < word.length) {
            handler.postDelayed({
                val currentText = textView.text.toString().dropLast(1) + word[index] + toggleCursor("") // Replace cursor with new char + cursor
                val spannable = SpannableString(currentText)
                spannable.setSpan(ForegroundColorSpan(Color.BLACK), prefix.length, currentText.length - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                textView.text = spannable
                animateText(word, index + 1, onComplete)
            }, 50) // 50ms delay per character addition
        } else {
            onComplete()
        }
    }

    private fun toggleCursor(text: String): String {
        cursorState = !cursorState
        return if (cursorState) text + "|" else text + " " // Using "|" as cursor
    }

    fun stopAnimation() {
        handler.removeCallbacksAndMessages(null)
    }
}