package com.elkanah.horizonpaynewvone.etlutil

import java.io.IOException

class NoConnectivityException(message: String? = "No Internet Connection") : IOException(message) {
    override val message: String?
        get() = super.message
}