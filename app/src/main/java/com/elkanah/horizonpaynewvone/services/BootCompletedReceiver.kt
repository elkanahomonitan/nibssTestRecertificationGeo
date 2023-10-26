package com.elkanah.horizonpaynewvone.services

import android.content.BroadcastReceiver
import android.content.ContentValues.TAG
import android.content.Context
import android.content.Intent
import android.util.Log
import com.elkanah.horizonpaynewvone.MainActivity
import com.elkanah.horizonpaynewvone.PurchaseActivity


class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        try{
            println("BootCompletedReceiver is D137 ")
            /*
            if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
                // Start your app here
                /*
                val appIntent = context?.packageManager?.getLaunchIntentForPackage(context.packageName)
                if (appIntent != null) {
                    appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(appIntent)
                }
                 */

                val i = Intent(context, PurchaseActivity::class.java)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context!!.startActivity(i)
            }

             */
            //
            if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
                val serviceIntent = Intent(context, MyForegroundService::class.java)
                serviceIntent.putExtra("message", "")
                context?.startService(serviceIntent)

                //val launchIntent = Intent(context, PurchaseActivity::class.java)
                //launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                //context?.startActivity(launchIntent)
            }
        }catch (e:Exception) {
            Log.d(TAG, "An alarm was received but there was an error");
            e.printStackTrace();
        }

    }
}