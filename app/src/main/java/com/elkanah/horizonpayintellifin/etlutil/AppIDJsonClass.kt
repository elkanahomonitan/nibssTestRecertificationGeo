package com.elkanah.horizonpayintellifin.etlutil

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.annotations.SerializedName

class AppIDJsonClass : Parcelable {
    @SerializedName("username")
    var username: String?

    @SerializedName("mobile_mac")
    var mobile_mac: String?

    @SerializedName("OTP")
    var oTP: String?

    constructor(username: String?, mobile_mac: String?, OTP: String?) {
        this.username = username
        this.mobile_mac = mobile_mac
        oTP = OTP
    }

    protected constructor(`in`: Parcel) {
        username = `in`.readString()
        mobile_mac = `in`.readString()
        oTP = `in`.readString()
    }

    override fun describeContents(): Int {
        return 0
    }

    override fun writeToParcel(parcel: Parcel, i: Int) {
        parcel.writeString(username)
        parcel.writeString(mobile_mac)
        parcel.writeString(oTP)
    }

    companion object CREATOR : Parcelable.Creator<AppIDJsonClass> {
        override fun createFromParcel(parcel: Parcel): AppIDJsonClass {
            return AppIDJsonClass(parcel)
        }

        override fun newArray(size: Int): Array<AppIDJsonClass?> {
            return arrayOfNulls(size)
        }
    }
}