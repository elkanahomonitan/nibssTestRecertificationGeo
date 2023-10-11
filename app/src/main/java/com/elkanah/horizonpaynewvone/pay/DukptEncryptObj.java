package com.elkanah.horizonpaynewvone.pay;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

public class DukptEncryptObj extends com.horizonpay.smartpossdk.aidl.pinpad.DukptEncryptObj implements Parcelable {
    public static final String DUKPT_KSN = "dukptKsn";
    public static final String DUKPT_DATA = "dukptData";
    private String data;
    private int dukptType;
    private int dukptAlg;
    private int dukptOper;
    private int dukptKeyIdx;
    public static final Parcelable.Creator<DukptEncryptObj> CREATOR = new Creator<DukptEncryptObj>() {
        public DukptEncryptObj createFromParcel(Parcel var1) {
            return new DukptEncryptObj(var1);
        }

        public DukptEncryptObj[] newArray(int var1) {
            return new DukptEncryptObj[var1];
        }
    };

    public DukptEncryptObj() {
    }

    public DukptEncryptObj(int var1, int var2, int var3) {
        this.dukptType = var1;
        this.dukptOper = var2;
        this.dukptAlg = var3;
    }

    public DukptEncryptObj(int var1, int var2, int var3, int var4, String var5) {
        this.dukptKeyIdx = var1;
        this.dukptType = var2;
        this.dukptOper = var3;
        this.dukptAlg = var4;
        this.data = var5;
    }

    public DukptEncryptObj(int var1, int var2, int var3, String var4) {
        this.dukptType = var1;
        this.dukptOper = var2;
        this.dukptAlg = var3;
        this.data = var4;
    }

    protected DukptEncryptObj(Parcel var1) {
        this.data = var1.readString();
        this.dukptType = var1.readInt();
        this.dukptKeyIdx = var1.readInt();
        this.dukptAlg = var1.readInt();
        this.dukptOper = var1.readInt();
    }
    @Override
    public void writeToParcel(Parcel var1, int var2) {
        var1.writeString(this.data);
        var1.writeInt(this.dukptType);
        var1.writeInt(this.dukptKeyIdx);
        var1.writeInt(this.dukptAlg);
        var1.writeInt(this.dukptOper);
    }

    public int describeContents() {
        return 0;
    }



    public String getData() {
        return this.data;
    }

    public void setData(String var1) {
        this.data = var1;
    }

    public int getdukptType() {
        return this.dukptType;
    }

    public void setdukptType(int var1) {
        this.dukptType = var1;
    }

    public int getdukptAlg() {
        return this.dukptAlg;
    }

    public void setdukptAlg(int var1) {
        this.dukptAlg = var1;
    }

    public int getdukptOper() {
        return this.dukptOper;
    }

    public void setdukptOper(int var1) {
        this.dukptOper = var1;
    }

    public int getdukptKeyIdx() {
        return this.dukptKeyIdx;
    }

    public void setdukptKeyIdx(int var1) {
        this.dukptKeyIdx = var1;
    }

    public String toString() {
        return "DukptCalcObj{data='" + this.data + '\'' + ", dukptType=" + this.dukptType + ", dukptAlg=" + this.dukptAlg + ", dukptOper=" + this.dukptOper + ", dukptKeyIdx=" + this.dukptKeyIdx + '}';
    }
}