package com.elkanah.horizonpaywiderpay

import android.app.Dialog
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.os.RemoteException
import androidx.appcompat.app.AppCompatActivity
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.etlutil.ETLPerform
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog
import com.elkanah.horizonpaywiderpay.modalsheet.UpdateDialog
import com.elkanah.horizonpaywiderpay.models.AppUpdateType
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.services.InactivityService
import com.horizonpay.smartpossdk.aidl.printer.IAidlPrinter
import java.util.*

abstract class BaseActivity : AppCompatActivity() {

    private var lastInteractionTime: Long = 0
    private val timeout: Long = 30000 // 30 seconds
    private var oFlag:Boolean = false
    private var dialog: Dialog? = null
    private var userInteracted = false
    private lateinit var repo: DashboardRepository
    private var localAppVersion:Int = 0
    lateinit var oFlagF:String
    var oFlagV:Int = 0
    private var Loggedin_Flag:Boolean = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
           // if (intent.action == "logout") {doLogout() }
           // if (intent.action == "logout_one") { showTimeout()}
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
     try{
         val repo = DashboardRepository(this)
         localAppVersion = repo.getAppVersionCode()
         oFlagF = FlatFile.prefs.pull(WPConvars.update_force_flag, "")
         oFlagV = FlatFile.prefs.pull(WPConvars.update_version_flag, 0)
         if (localAppVersion < oFlagV){
             DisplayBlockUIForTypeOfUpdate(oFlagF)
         }

     }catch (ex:Exception){}

    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        try{
            userInteracted = true
            if(oFlag){
                //stopService(Intent(this, InactivityService::class.java))
                //startService(Intent(this, InactivityService::class.java))
            }
        }catch (ex:Exception){}
    }

    override fun onDestroy() {
        try{
            if(oFlag) {
                LocalBroadcastManager.getInstance(this).unregisterReceiver(receiver)
            }
        }catch(ex:Exception){}
        super.onDestroy()
    }

    override fun onStart(){
        userInteracted = true
        super.onStart()
        try{
            val oFlag:Long = FlatFile.prefs.pull(WPConvars.get_current_time, 0)
            if(oFlag != null && oFlag > 0){
                //showTips() ; FlatFile.prefs.push(WPConvars.tooltip_flag, true)
                checkTime(oFlag)
            }
        }catch (ex:Exception){}
    }

    override fun onPause(){
        userInteracted = false
        super.onPause()
    }

    override fun onResume() {
        var ugh = userInteracted
        try{
            dialog?.let {
                if (it.isShowing) {
                    it.dismiss()
                }
            }
        }catch (ex:Exception){}
        super.onResume()
    }

    private fun checkTime(pTime:Long?){
        try {
            if(pTime != null){
                val currentDate = Calendar.getInstance().time
                val difference = currentDate.time - pTime
                val isGreaterThanOneMinute = difference > (1 * 360 * 1000) //360

                if (isGreaterThanOneMinute) {
                    // Do something if the difference is greater than 6 minute
                    Loggedin_Flag = FlatFile.prefs.pull(WPConvars.user_timeout_flag, false)
                    if(Loggedin_Flag){
                        doLogout()
                    }
                }
            }
        }catch (ex:Exception){}
    }

    private fun doLogout(){
        Loggedin_Flag = FlatFile.prefs.pull(WPConvars.user_timeout_flag, false)
        if(Loggedin_Flag){
            stopService(Intent(this@BaseActivity, InactivityService::class.java))
            val goLogin = Intent(this@BaseActivity, LoginActivity::class.java)
            goLogin.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            goLogin.putExtra(WPConvars.timeout_flag,1)
            startActivity(goLogin)
            //finishAffinity()
        }

    }

    var isDialogOpen = false
    private fun showTimeout(){
        try{
            if(!isDialogOpen){
                isDialogOpen = true
                val alert = OkDialog()
                val boxImage = R.drawable.information_icon
                val titleColor = R.color.green
                val messageColor = R.color.black
                val message = "We really prioritize the security of your account. Please click OK to confirm you\'re still with us?" ; val title = "Still with us?"
                alert.showDialog(this,boxImage,  message,"","Ok", title,titleColor, messageColor, object :
                    DialogOkBoxCallBackInterface {
                    override fun onOkClick() {
                        isDialogOpen = false
                        //showDashboard(activityName)
                        if(oFlag){
                            //stopService(Intent(this@BaseActivity, InactivityService::class.java))
                            //startService(Intent(this@BaseActivity, InactivityService::class.java))
                        }
                    }

                })
                dialog = alert.dialog
            }
        }catch (ex:Exception){}

    }

    private fun DisplayBlockUIForTypeOfUpdate(vupdateType: String?) {
        if (vupdateType != null){
            val updateType: AppUpdateType? = ETLPerform.ConvertToAppUpdate(vupdateType.toInt())
            showBottonSheetUpdate(updateType)
        }
    }

    var isDialogUpdate = false
    private fun showBottonSheetUpdate(updateType: AppUpdateType?) {
        try{
            if(!isDialogUpdate){
                isDialogUpdate = true
                val alert = UpdateDialog()
                val message = "Please upgrade your app" ; val title = "We enhanced performance and introduced exciting new features, among other things."
                alert.showDialog(this, updateType, message, title, object:
                    DialogBoxCallBackInterface {
                    override fun onOkClick() {
                        try {
                            //startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${WPConvars.get_widerpay_packageName}")))
                            val intent = Intent(this@BaseActivity, CheckUpdateActivity::class.java)
                            intent.putExtra(WPConvars.update_version_flag, updateType!!.ID.toString())
                            startActivity(intent)


                        } catch (e: ActivityNotFoundException) {
                            // startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appPackageName")))
                        }
                    }

                    override fun onCancelClcik() {}
                }
                )
            }
        }catch (ex:Exception){}

    }


}