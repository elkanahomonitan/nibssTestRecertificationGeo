package com.elkanah.horizonpaywiderpay

import android.content.*
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivitySettingsBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.etlutil.FlatFile
import com.elkanah.horizonpaywiderpay.factory.SelectAccountFactory
import com.elkanah.horizonpaywiderpay.modalsheet.AdminLoginDialog
import com.elkanah.horizonpaywiderpay.models.MenuOptions
import com.elkanah.horizonpaywiderpay.models.Registration
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class SettingsActivity : AppCompatActivity() {
    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivitySettingsBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""
    private lateinit var sharedPrefC: SharedPreferences
    private var isDialogShowing: Boolean = false
    private var adminLoginDialog: AdminLoginDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        biding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(SelectAccountViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmSettings = posViewModel
        biding.lifecycleOwner = this

        sharedPrefC = this.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)

        initialisedActions()


    }

    private fun initialisedActions() {
        posViewModel.displayDefaultProcessor()
        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.STOP_PROGRESSDIALOG_DISPLAYERROMSG -> stopProgressDilogAndDisplayMessage(it.flagCode, it.textMessage)
                //is VMEvent.SHOW_RECEIPT -> showReceiptDialog(it.history)
                else -> {}
            }
        })
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            5 -> {
                adminLogin(activityName,"Supervisor Login",
                    "Enter supervisor PIN then click login or close to dismiss.",
                    "Enter supervisor PIN", 1,0)
            }
            6 -> {
                adminLogin(activityName,"Supervisor Login",
                    "Enter supervisor PIN then click login or close to dismiss.",
                    "Enter supervisor PIN", 1,1)
            }
            7 -> {
                val intent = Intent(this, DeviceInfoActivity::class.java)
                startActivity(intent)
            }
            8 -> {clearData() }
            9 -> {
                val intent = Intent(this, CheckUpdateActivity::class.java)
                startActivity(intent)
            }
            10 ->{
                try {
                    // Convert MenuOptions enum values to their display names
                    val options = MenuOptions.values().map { it.displayName }.toTypedArray()

                    // Load saved values as Enum list
                    val selectedValues = loadPreferences()

                    // Map selected values correctly using safe checks (compare display names)
                    val checkedItems = BooleanArray(options.size) { i -> selectedValues.any { it.displayName == options[i] } }

                    val builder = AlertDialog.Builder(this)
                    builder.setTitle("Select Options")

                    // Multi-choice dialog
                    builder.setMultiChoiceItems(options, checkedItems) { _, which, isChecked ->
                        checkedItems[which] = isChecked
                    }

                    builder.setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
                    builder.setPositiveButton("Save") { _, _ ->
                        savePreferences(checkedItems)
                    }
                    builder.setCancelable(false)
                    builder.create().show()
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }

            }
            else -> {}
        }
    }

    private fun savePreferences(checkedItems: BooleanArray) {
        val selectedItems = MenuOptions.values()
            .filterIndexed { index, _ -> checkedItems[index] }
            .map { it.name } // Store ENUM name, not display name
        val jsonString = Gson().toJson(selectedItems)
        FlatFile.prefs.push(WPConvars.pin_menu_access_values, jsonString)
        showMessage("Your selections have been saved successfully.")
    }


    private fun loadPreferences(): List<MenuOptions> {
        val existingDataJson = FlatFile.prefs.pull(WPConvars.pin_menu_access_values, "")

        return if (existingDataJson.isNullOrEmpty()) {
            emptyList()
        } else {
            try {
                val savedNames: List<String> = Gson().fromJson(existingDataJson, object : TypeToken<List<String>>() {}.type) ?: emptyList()
                savedNames.mapNotNull { name ->
                    try {
                        MenuOptions.valueOf(name) // Convert back to Enum
                    } catch (e: IllegalArgumentException) {
                        null // Ignore invalid names
                    }
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }



    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }
    private fun stopProgressDilogAndDisplayMessage(flagCode: Int?, textMessage: String?) {
        if (progressDialog != null)  progressDialog.stop()
        if (textMessage != null) {
            when(flagCode){
                //WPConvars.bluetooth_response_code -> displayBluetoothDevicePaired(textMessage)
                else -> { ShowMessage(textMessage) }
            }
        }
    }
    private fun ShowMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun clearData(){

        val alertDialogBuilder = AlertDialog.Builder(this)
        alertDialogBuilder.setMessage("Do you want to Delete Transaction Data?")
        alertDialogBuilder.setPositiveButton("Yes") { dialog, which ->
            dialog.dismiss()
            showProgressBar("Deleting Data, please wait...", 1)
            posViewModel.clearTransaction()
            showAlert("Information!", "Transaction data deleted successfully.");
            showProgressBar("Deleting Data, please wait...", 0)
        }
        alertDialogBuilder.setNegativeButton("No") { dialog, which ->
            dialog.dismiss()
        }

        val alertDialog = alertDialogBuilder.create()
        alertDialog.show()

    }



    fun showMsg(msg:String){
        showSnack(biding.resetPasswordMain, msg)
    }


    fun showSnack(view: View, msg: String) {
        val duration = Snackbar.LENGTH_SHORT
        Snackbar.make(view, msg, duration).show()
    }

    private fun showAlert(title:String,msg: String) {
        val alertDialogBuilder = AlertDialog.Builder(this)

        alertDialogBuilder.setTitle(title)
        alertDialogBuilder.setMessage(msg)
        alertDialogBuilder.setCancelable(false)

        alertDialogBuilder.setPositiveButton("OK") { dialog, which ->
            // Handle the "OK" button click
            // You can perform some action here

        }

        val alertDialog = alertDialogBuilder.create()
        alertDialog.show()
    }


    protected fun showResult(textView: TextView, text: String) {
        runOnUiThread {
            textView.append(
                """
            $text
 
            """.trimIndent()
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
    private fun showMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    private fun adminLogin(activityName:String?,title:String?, message:String?, hint_text:String?, type:Int?, flag:Int?) {
        if (!isDialogShowing) {
            val alert = AdminLoginDialog(this)
            alert.showDialog(title, message, hint_text, type, object : DialogBoxCallBackInterface {
                override fun onCancelClcik() {
                    isDialogShowing = false
                }

                override fun onOkClick() {
                    val enteredPassword = alert.getEnteredPassword()
                    when(flag){
                        0 -> {
                            val adminPwd =
                                repoMaster.sharedPreferencesManager.getStringSocket(WPConvars.host_password, WPConvars.host_default_password)
                            if (!enteredPassword.isNullOrBlank() && enteredPassword == adminPwd ) {
                                var page_title = "" ;
                                if(!activityName.isNullOrBlank() && activityName == "0"){page_title = "Setup Host Details";}
                                else{page_title = "Setup Merchant Details";}
                                val intent = Intent(this@SettingsActivity, SetupProfileActivity::class.java)
                                intent.putExtra("page_title", page_title)
                                intent.putExtra("page_flag", activityName)
                                startActivity(intent)
                            } else {
                                showMessage("Incorrect Supervisor PIN")
                            }
                        }
                        1 -> {
                            val intent = Intent(this@SettingsActivity, DownloadParameterActivity::class.java)
                            startActivity(intent)
                        }
                        else ->{}
                    }

                    isDialogShowing = false
                }
            })

            adminLoginDialog = alert
            isDialogShowing = true
        }
    }

}