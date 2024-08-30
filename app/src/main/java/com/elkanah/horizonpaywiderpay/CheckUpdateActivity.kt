package com.elkanah.horizonpaywiderpay

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.app.DownloadManager
import android.app.DownloadManager.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.databinding.ActivityCheckUpdateBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.SelectAccountFactory
import com.elkanah.horizonpaywiderpay.models.WPConvars
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.SelectAccountViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.android.material.snackbar.Snackbar
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.io.File


class CheckUpdateActivity : AppCompatActivity() {

    private lateinit var posViewModel: SelectAccountViewModel
    private lateinit var biding: ActivityCheckUpdateBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var msg: String = ""
    private lateinit var sharedPrefC: SharedPreferences

    private lateinit var downloadManager: DownloadManager
    private var downloadID: Long = -1
    private var updateInfo: UpdateInfo? = null
    private var notificationManager: NotificationManagerCompat? = null
    private val REQUEST_WRITE_EXTERNAL_STORAGE = 1
    private val REQUEST_READ_EXTERNAL_STORAGE = 1
    private val notificationId = 11
    private var mFlag = 0
    private lateinit var downloadUri: Uri


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityCheckUpdateBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, SelectAccountFactory(repoMaster)).get(SelectAccountViewModel::class.java)

        //textView = biding.fragmentOne.mainAmount
        biding.vmCheckUpdate = posViewModel
        biding.lifecycleOwner = this

        sharedPrefC = this.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)

        downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        notificationManager = NotificationManagerCompat.from(this)


        val serverUrl = "http://widerpay.elkanahtech.com/"
        val versionCode = repoMaster.getAppVersionCode(this)
        biding.shareBtn.text = "Version $versionCode"

        var typeFlag = intent.getStringExtra(WPConvars.update_version_flag)
        if(!typeFlag.isNullOrBlank()){mFlag = typeFlag.toInt()}



        checkForUpdate(serverUrl)
        biding.updateBtn.setOnClickListener {
            checkForUpdate(serverUrl)
        }
        biding.downloadBtn.setOnClickListener{
            this.finish()
        }

    }

    private fun initialisedActions() {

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
            1 -> {}
            else -> {}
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
    fun showSnack(view: View, msg: String) {
        val duration = Snackbar.LENGTH_SHORT
        Snackbar.make(view, msg, duration).show()
    }
    private fun checkForUpdate(apkUrl: String) {
        val retrofit = Retrofit.Builder()
            .baseUrl(apkUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        showProgressBar("Processing, please wait...", 1)
        val apiService = retrofit.create(ApiService::class.java)
        val call = apiService.checkForUpdate()

        call.enqueue(object : Callback<UpdateInfo> {
            override fun onResponse(call: Call<UpdateInfo>, response: Response<UpdateInfo>) {
                showProgressBar("onResponse", 0)
                updateInfo = response.body()
                if (updateInfo != null && updateInfo!!.versionCode > getAppVersionCode()) {
                    /// Display a dialog to ask the user to accept the update
                    showUpdateDialog()
                }else{
                    showAlert("Your app is up to date!", "Widerpay Business App Version ${updateInfo!!.versionCode} is currently the newest version available.")
                }
            }

            override fun onFailure(call: Call<UpdateInfo>, t: Throwable) {
                showProgressBar("onFailure", 0)
                showSnack(biding.llPdfMain, "Something went wrong, please retry.")
            }
        })
    }

    private fun showUpdateDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Update Available")
        builder.setCancelable(false)
        builder.setMessage("A new version is available. Do you want to update now?")
        builder.setPositiveButton("Update") { dialogInterface: DialogInterface, i: Int ->

            // Check for WRITE_EXTERNAL_STORAGE permission
            if (ContextCompat.checkSelfPermission(this, WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                // Permission not granted, request it
                ActivityCompat.requestPermissions(this, arrayOf(WRITE_EXTERNAL_STORAGE), REQUEST_WRITE_EXTERNAL_STORAGE)
            } else {
                // Permission already granted, proceed with the download
                downloadUpdate()
            }

        }
        if(mFlag != 2){
            builder.setNegativeButton("Later") { dialogInterface: DialogInterface, i: Int ->
                // Handle later
            }
        }

        builder.show()
    }

    private fun downloadUpdate() {
        // Create a progress notification
        val notificationBuilder = NotificationCompat.Builder(this, "update_channel")
            .setSmallIcon(R.drawable.downloading)
            .setContentTitle("Widerpay App Update")
            .setContentText("Downloading update...")
            .setProgress(0, 0, true)
            .setOngoing(true)


        notificationManager?.notify(notificationId, notificationBuilder.build())

        // Download the updated APK
        val request = Request(Uri.parse(updateInfo!!.apkUrl))
        request.setTitle("Widerpay App Update")
        request.setDescription("Update downloading...")
        request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "widerpay_horizonpay_app_update.apk")
        request.setNotificationVisibility(Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)

        downloadID = downloadManager.enqueue(request)

        showProgressBar("Downloading update, please wait...", 1)

        // Register a BroadcastReceiver to listen for download completion
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        registerReceiver(downloadReceiver, filter)
    }

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            if (ACTION_DOWNLOAD_COMPLETE == action) {
                val id = intent?.getLongExtra(EXTRA_DOWNLOAD_ID, -1)
                if (id == downloadID) {

                    // Cancel the progress notification
                    notificationManager?.cancel(notificationId)
                    showProgressBar("Download complete", 0)

                    // Check for WRITE_EXTERNAL_STORAGE permission
                    if (ContextCompat.checkSelfPermission(
                            this@CheckUpdateActivity,
                            READ_EXTERNAL_STORAGE
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        // Permission not granted, request it
                        ActivityCompat.requestPermissions(
                            this@CheckUpdateActivity,
                            arrayOf(READ_EXTERNAL_STORAGE),
                            REQUEST_READ_EXTERNAL_STORAGE
                        )
                    } else {
                        downloadUri = downloadManager.getUriForDownloadedFile(downloadID)
                        accessDownloadedFile(downloadID, downloadUri)
                    }



                }
            }
        }
    }


    /*
    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val id = intent?.getLongExtra(EXTRA_DOWNLOAD_ID, -1)
            if (id == downloadID) {

                // Cancel the progress notification
                notificationManager?.cancel(1)

                // Check for WRITE_EXTERNAL_STORAGE permission
                if (ContextCompat.checkSelfPermission(this@CheckUpdateActivity, READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    // Permission not granted, request it
                    ActivityCompat.requestPermissions(this@CheckUpdateActivity, arrayOf(READ_EXTERNAL_STORAGE), REQUEST_READ_EXTERNAL_STORAGE)
                } else {
                    downloadUri = downloadManager.getUriForDownloadedFile(downloadID)
                    accessDownloadedFile(downloadID,downloadUri)
                }

                /*
                // Install the downloaded APK
                val downloadUri = downloadManager.getUriForDownloadedFile(downloadID)
                val installIntent = Intent(Intent.ACTION_VIEW)
                installIntent.setDataAndType(downloadUri, "application/vnd.android.package-archive")
                installIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(installIntent)

                 */

            }
        }
    }

     */

    private fun accessDownloadedFile(download_id:Long,downloadedFile_Uri:Uri ) {
         try {
             val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

             val query = Query()
             query.setFilterById(downloadID)

             val cursor = downloadManager.query(query)
             if (cursor.moveToFirst()) {
                 val columnIndex = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)

                 if (columnIndex != -1) {
                     /*val downloadedFileUri = cursor.getString(columnIndex)

                     // Access and use the downloaded file securely using FileProvider
                     val file = File(Uri.parse(downloadedFileUri).path)
                     val contentUri = FileProvider.getUriForFile(this, "com.elkanah.horizonpaywiderpay.fileprovider", file)

                     // For example, you can install the APK
                     val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE)
                     installIntent.setData(contentUri)
                     installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                     startActivity(installIntent)*/


                     val downloadedFileUri = cursor.getString(columnIndex)
                     val file = File(Uri.parse(downloadedFileUri).path ?: "")

                     if (file.exists()) {
                         val contentUri = FileProvider.getUriForFile(
                             this,
                             "com.elkanah.horizonpaywiderpay.fileprovider",
                             file
                         )

                         /*val installIntent = Intent(Intent.ACTION_VIEW)
                         installIntent.setDataAndType(contentUri, "application/vnd.android.package-archive")
                         installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                         installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)*/


                         val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE)
                         installIntent.data = contentUri // Uri to your APK file
                         installIntent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                         installIntent.putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true) // Optional flag
                         installIntent.putExtra(Intent.EXTRA_RETURN_RESULT, true) // Optional flag for result

                         // Request the user to install the package
                         if (installIntent.resolveActivity(packageManager) != null) {
                             startActivity(installIntent)
                         } else {
                             //Toast.makeText(this, "No application can handle this request. Please install a file manager.", Toast.LENGTH_SHORT).show()
                             showSnack(biding.llPdfMain, "No application can handle this request. Please install a file manager.")
                         }
                     } else {
                         //Toast.makeText(this, "Downloaded file not found", Toast.LENGTH_SHORT).show()
                         showSnack(biding.llPdfMain, "Downloaded file not found")
                     }

                 } else {
                     // Handle the case where the column doesn't exist in the cursor
                     showSnack(biding.llPdfMain, "Something went wrong, please retry..")
                 }
             }
         }catch (ex:Exception){
             ex.message
         }
        }


    private fun getAppVersionCode(): Int {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            return pInfo.versionCode
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
        return 0
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        when (requestCode) {
            REQUEST_WRITE_EXTERNAL_STORAGE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted, proceed with the download
                    downloadUpdate()
                } else {
                    // Permission denied, handle accordingly
                }
            }
            REQUEST_READ_EXTERNAL_STORAGE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted, access the downloaded file
                    //accessDownloadedFile()
                } else {
                    // Permission denied, handle accordingly
                }
            }
            else -> super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        }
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


}

interface ApiService {
    //@GET("dapi")
    @GET("appupdate")
    fun checkForUpdate(): Call<UpdateInfo>
}

data class UpdateInfo(val versionCode: Int,val versionType: Int, val apkUrl: String)
