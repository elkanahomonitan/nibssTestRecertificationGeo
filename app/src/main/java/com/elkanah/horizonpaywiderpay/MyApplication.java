package com.elkanah.horizonpaywiderpay;

import android.app.Application;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;


import com.elkanah.horizonpaywiderpay.etlutil.FlatFile;
import com.horizonpay.smartpossdk.PosAidlDeviceServiceUtil;
import com.horizonpay.smartpossdk.aidl.IAidlDevice;
import com.horizonpay.utils.BaseUtils;


/***************************************************************************************************
 *                          Copyright (C),  Shenzhen Horizon Technology Limited                    *
 *                                   http://www.horizonpay.cn                                      *
 ***************************************************************************************************
 * usage           :
 * Version         : 1
 * Author          : Ashur Liu
 * Date            : 2017/12/18
 * Modify          : create file
 **************************************************************************************************/

public class MyApplication extends Application {
    private static final String TAG = "MyApplication";
    private static MyApplication INSTANCE;
    private IAidlDevice device;

    @Override
    public void onCreate() {
        super.onCreate();


        // Initialize FlatFile
        FlatFile.initialize(this);

        INSTANCE = this;

        // Bind driver service
        bindDriverService();
        // Your existing initialization code
        BaseUtils.init(this);
    }

    public void bindDriverService() {
        PosAidlDeviceServiceUtil.connectDeviceService(this, new PosAidlDeviceServiceUtil.DeviceServiceListen() {
            @Override
            public void onConnected(IAidlDevice device) {
                MyApplication.this.device = device;
                try {
                    DeviceHelper.reset();
                    DeviceHelper.initDevices(MyApplication.this);
                    MyApplication.this.device.asBinder().linkToDeath(deathRecipient, 0);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            }

            @Override
            public void error(int errorcode) {
            }

            @Override
            public void onDisconnected() {
            }

            @Override
            public void onUnCompatibleDevice() {
            }
        });
    }

    private IBinder.DeathRecipient deathRecipient = new IBinder.DeathRecipient() {
        @Override
        public void binderDied() {
            if (MyApplication.this.device == null) {
                return;
            }

            MyApplication.this.device.asBinder().unlinkToDeath(deathRecipient, 0);
            MyApplication.this.device = null;

            // Rebind driver Service
            bindDriverService();
        }
    };

    public static MyApplication getINSTANCE() {
        return INSTANCE;
    }

    public IAidlDevice getDevice() {
        return device;
    }
}
