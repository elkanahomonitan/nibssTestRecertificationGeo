package com.elkanah.horizonpayintellifin.etlutil

class Counter {
    companion object {
        private var count = 1

        fun generateCount(): String {
            val formattedCount = String.format("%03d", count)
            count = if (count < 999) count + 1 else 1
            return formattedCount
        }
    }
}

