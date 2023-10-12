package com.elkanah.horizonpaynewvone.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.elkanah.horizonpaynewvone.MainActivity
import com.elkanah.horizonpaynewvone.PurchaseActivity


class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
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
    }
}