package com.elkanah.horizonpaywiderpay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.adapters.ProductCategoryAdapter
import com.elkanah.horizonpaywiderpay.callbackinterface.BottomSheetListener
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.DialogOkBoxCallBackInterface
import com.elkanah.horizonpaywiderpay.callbackinterface.ProductCategoryItemCallBackInterface
import com.elkanah.horizonpaywiderpay.databinding.ActivityAddProductBinding
import com.elkanah.horizonpaywiderpay.databinding.DialogCreateStoreBinding
import com.elkanah.horizonpaywiderpay.databinding.DialogStockInBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.AddProductFactory
import com.elkanah.horizonpaywiderpay.modalsheet.AddProductCategoryDialog
import com.elkanah.horizonpaywiderpay.modalsheet.BottomSheetProductCategories
import com.elkanah.horizonpaywiderpay.modalsheet.OkDialog
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.models.InventoryProductCategory
import com.elkanah.horizonpaywiderpay.models.InventoryProducts
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.AddProductViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.io.ByteArrayOutputStream
import java.io.IOException


class AddProductActivity : BaseActivity(), BottomSheetListener {
    private lateinit var addProductViewModel: AddProductViewModel
    private lateinit var biding: ActivityAddProductBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var isDialogShowing: Boolean = false
    private var addProductCategoryDialog: AddProductCategoryDialog? = null
    private lateinit var repo: InventoryRepository

    private lateinit var productCategories: List<InventoryProductCategory>

    ///lateinit var db: FirebaseFirestore
    private lateinit var mFirestore: FirebaseFirestore
    private lateinit var mQuery: Query
    private val MY_CAMERA_PERMISSION_CODE = 100
    private val CAMERA_REQUEST = 1888
    private var bitmap: Bitmap? = null
    private var stockDialog: AlertDialog? = null



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(biding.root)
        repo = InventoryRepository(this)
        addProductViewModel =
            ViewModelProvider(this, AddProductFactory(repo)).get(AddProductViewModel::class.java)
        biding.vmAddProduct = addProductViewModel
        biding.lifecycleOwner = this

            /*
        try {
            // Manual initialization
            FirebaseApp.initializeApp(this)
            //Toast.makeText(this, "Firebase init attempt", Toast.LENGTH_SHORT).show()

            // Enable Firestore logging
            FirebaseFirestore.setLoggingEnabled(true);

            // Firestore
            mFirestore = FirebaseFirestore.getInstance();

            // Get ${LIMIT} restaurants
            mQuery = mFirestore.collection("widerpayinv")
                .orderBy("avgRating", Query.Direction.DESCENDING)
                .limit(2);

            val db = Firebase.firestore
            val user = hashMapOf(
                "category_ref" to "23234GHBNJH",
                "category_name" to "Swallow"
            )
            db.collection("/widerpayinv")
                .add(user)
                .addOnSuccessListener { documentReference ->
                    Toast.makeText(this, "Success: ${documentReference.id}", Toast.LENGTH_LONG)
                        .show()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failure: $e", Toast.LENGTH_LONG).show()
                }
        } catch (e: Exception) {
            //Toast.makeText(this, "Error: $e", Toast.LENGTH_LONG).show()
            Log.d("FireDee", "Error: $e")
        }

             */

        // Enable the back button in the toolbar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        biding.profileImage.setImageResource(android.R.drawable.ic_menu_camera)
        val productID = intent.getLongExtra("productID", -1)
        if (productID != -1L) {
            title = "Edit Product"
            biding.stockInOutArea.visibility = View.VISIBLE
            addProductViewModel.getInvProductByID(productID.toString())
        }


        initialisedActions()

    }

    private fun initialisedActions() {

        addProductViewModel.viewModelEvent.observe(this) {
            when (it) {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                is VMEvent.PROCESSDONEDIALOG -> processDone(it.messageone, it.flag!!)
                else -> {}
            }
        }

        addProductViewModel.prodCategoryList.observe(this) {
            it?.let {
                productCategories = it
            }
        }

        addProductViewModel.showStockDialog.observe(this) { shouldShow ->
            if (shouldShow) {
                showStockDialog()
            } else {
                dismissStockDialog()
            }
        }

        addProductViewModel.showDeleteConfirmation.observe(this) {
            AlertDialog.Builder(this)
                .setTitle("Delete Product")
                .setMessage("Are you sure you want to delete this product?")
                .setPositiveButton("Delete") { _, _ ->
                    addProductViewModel.deleteInvProductByID()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }


    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when (flag) {
            1 -> {
                addProductCategory(
                    "Add New Category",
                    "Please enter new product category name.",
                    "Enter category name",
                    0,
                    0
                )
            }

            2 -> showBottomSheetProdCategories()
            4 -> uploadUtility()
            else -> {}
        }
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when (flag) {
            1 -> {
                progressDialog.start(message)
            }

            0 -> {
                progressDialog.stop()
            }

            else -> {}
        }
    }

    private fun addProductCategory(
        title: String?,
        message: String?,
        hint_text: String?,
        type: Int?,
        flag: Int?
    ) {
        if (!isDialogShowing) {
            val alert = AddProductCategoryDialog(this)
            alert.showDialog(title, message, hint_text, type, object : DialogBoxCallBackInterface {
                override fun onCancelClcik() {
                    isDialogShowing = false
                }

                override fun onOkClick() {
                    val enteredCategory = alert.getEnteredNCategory()
                    if (enteredCategory.isNotEmpty()) {
                        //addProductViewModel.enteredCategory.value = enteredCategory
                        addProductViewModel.addProductCategory(enteredCategory)
                    }

                    isDialogShowing = false
                }
            })

            addProductCategoryDialog = alert
            isDialogShowing = true
        }
    }

    private fun showBottomSheetProdCategories() {
        var bottomSheet: BottomSheetProductCategories? = null
        try {
            val adapter = ProductCategoryAdapter(productCategories, object :
                ProductCategoryItemCallBackInterface {
                override fun ItemClick(prodCategoryItem: InventoryProductCategory?) {
                    addProductViewModel.getSelectedProdCategory(prodCategoryItem)
                    if (bottomSheet != null && bottomSheet?.isHidden == false) {
                        bottomSheet?.dismiss()
                    }
                }

            })
            bottomSheet = BottomSheetProductCategories(adapter, productCategories)
            bottomSheet.isCancelable = true
            bottomSheet.show(supportFragmentManager, "ModalBottomSheet")
        } catch (ex: Exception) {
        }
    }

    private fun uploadUtility() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    arrayOf(Manifest.permission.CAMERA), MY_CAMERA_PERMISSION_CODE
                )
            } else {
                selectImage(137002)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String?>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == MY_CAMERA_PERMISSION_CODE) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "camera permission granted", Toast.LENGTH_LONG).show()
                val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                startActivityForResult(cameraIntent, CAMERA_REQUEST)
            } else {
                Toast.makeText(this, "camera permission denied", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun selectImage(mflag: Int) {
        try {
            val pm = packageManager
            val hasPerm = pm.checkPermission(Manifest.permission.CAMERA, packageName)
            if (hasPerm == PackageManager.PERMISSION_GRANTED) {
                val options = arrayOf<CharSequence>("Take Photo", "Choose From Gallery", "Cancel")
                val builder = AlertDialog.Builder(this)
                builder.setTitle("Select Option")
                builder.setItems(options) { dialog, item ->
                    if (options[item] == "Take Photo") {
                        dialog.dismiss()
                        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                        startActivityForResult(intent, mflag)
                    } else if (options[item] == "Choose From Gallery") {
                        dialog.dismiss()
                        val pickPhoto =
                            Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                        startActivityForResult(pickPhoto, 137003)
                    } else if (options[item] == "Cancel") {
                        dialog.dismiss()
                    }
                }
                builder.show()
            } else Toast.makeText(this, "Camera Permission error", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Camera Permission error", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        //for selfie upload image
        if (requestCode == 137001 && resultCode == RESULT_OK) {
            val photo = data?.extras!!["data"] as Bitmap?
            val photoNew = data?.extras!!["data"] as Bitmap?
            if (data != null) {
                var reducedPhoto = addProductViewModel.encodeImage(photoNew)
                addProductViewModel.imgProductSetAndconvertBase64(reducedPhoto)
                val bitmapMain = repo.decodeBase64ToBitmap(reducedPhoto!!)
                val circularBitmap = repo.getCircularBitmap(bitmapMain!!)
                biding.profileImage!!.setImageBitmap(circularBitmap)
                //viewModel.selfieFlag.value = true
                addProductViewModel.product?.value?.productImage = reducedPhoto
                /*  viewModel.imgMerchantSetAndconvertBase64(photo)
                  biding.upgradeLevelLayoutOne.profileImage!!.setImageBitmap(photo)
                  viewModel.selfieFlag.value = true*/
                /*
                if(!imageChangeStatus){
                    viewModel.setIncrementValue()
                    imageChangeStatus = true
                }

                 */

            } else {
                Toast.makeText(this, "File is empty", Toast.LENGTH_SHORT).show()
            }
        }
        //for Utility bill image only
        else if (requestCode == 137002 && resultCode == RESULT_OK) {
            try {
                val photo = data?.extras!!["data"] as Bitmap?
                val photoNew = data?.extras!!["data"] as Bitmap?
                if (data != null) {
                    var reducedPhoto = addProductViewModel.encodeImage(photoNew)
                    addProductViewModel.imgProductSetAndconvertBase64(reducedPhoto)
                    val bitmapMain = repo.decodeBase64ToBitmap(reducedPhoto!!)

                    // Make sure CardView corners match ImageView
                    biding.profileImage.apply {
                        outlineProvider = ViewOutlineProvider.BACKGROUND
                        clipToOutline = true
                    }

                    val circularBitmap = repo.getCircularBitmap(bitmapMain!!)
                    biding.profileImage!!.setImageBitmap(circularBitmap)
                    //viewModel.selfieFlag.value = true
                    addProductViewModel.product?.value?.productImage = reducedPhoto
                    /*
                    if (!imageChangeStatus) {
                        viewModel.setIncrementValue()
                        imageChangeStatus = true
                    }

                     */

                } else {
                    Toast.makeText(this, "File is empty", Toast.LENGTH_SHORT)
                        .show()
                }
            } catch (ex: Exception) {
            }
        }
        //for Utility bill pick from gallary
        else if (requestCode == 137003 && resultCode == RESULT_OK) {
            val selectedImage = data?.data
            try {
                bitmap = MediaStore.Images.Media.getBitmap(this.contentResolver, selectedImage)
                val bytes = ByteArrayOutputStream()
                /*  bitmap?.compress(Bitmap.CompressFormat.JPEG, 50, bytes)
                  imgPath = getRealPathFromURI(selectedImage)
                  destination = File(imgPath.toString())*/
                var reducedPhoto = addProductViewModel.encodeImage(bitmap)
                addProductViewModel.imgProductSetAndconvertBase64(reducedPhoto)
                val bitmapMain = repo.decodeBase64ToBitmap(reducedPhoto!!)
                biding.profileImage!!.setImageBitmap(bitmapMain)
                //viewModel.utilityFlag.value = true
                addProductViewModel.product?.value?.productImage = reducedPhoto
                /*
                if (!imageChangeStatus) {
                    viewModel.setIncrementValue()
                    imageChangeStatus = true
                }
                 */
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }


    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Handle the back button click
        return when (item.itemId) {
            android.R.id.home -> {
                // Check if productID is present, if yes navigate to ProductsActivity
                val productID = intent.getLongExtra("productID", -1)
                if (productID != -1L) {
                    val intent = Intent(this, ProductsActivity::class.java)
                    startActivity(intent)
                    finish()  // Optionally call finish() to remove the current activity from the back stack
                } else {
                    // If no productID, the normal back navigation behavior occurs
                    super.onBackPressed()
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showStockDialog() {
        try {
            if (stockDialog?.isShowing == true) return

            val dialogBinding = DialogStockInBinding.inflate(LayoutInflater.from(this))
            dialogBinding.vmAddProduct = addProductViewModel
            dialogBinding.lifecycleOwner = this

            val margin = (resources.displayMetrics.density * 16).toInt() // 16dp
            val container = FrameLayout(this).apply {
                setPadding(margin, 0, margin, 0)
                addView(dialogBinding.root)
            }

            stockDialog = AlertDialog.Builder(this)
                .setView(container)
                .setCancelable(false)
                .create().apply {
                    window?.setBackgroundDrawableResource(android.R.color.transparent)
                    show()
                }
        } catch (e: Exception) {
            Log.e("StockDialog", "Error showing dialog", e)
        }
    }


    private fun dismissStockDialog() {
        stockDialog?.dismiss()
        stockDialog = null
    }

    private fun processDone(message: String, messageFlag: Int) {
        try {
            if (progressDialog != null) {
                progressDialog.stop()
            }
            if (!message.isNullOrBlank()) {
                val alert = OkDialog()
                val boxImage = R.drawable.information_icon
                val titleColor = R.color.purple
                val messageColor = R.color.black
                val title = "Information"
                alert.showDialog(
                    this,
                    boxImage,
                    message,
                    "",
                    title,
                    "OK",
                    titleColor,
                    messageColor,
                    object :
                        DialogOkBoxCallBackInterface {
                        override fun onOkClick() {
                            //showDashboard(activityName)
                            finish()
                        }

                    })
            }
        } catch (ex: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        dismissStockDialog()
    }

    override fun onBackPressed() {
        val productID = intent.getLongExtra("productID", -1)
        if (productID != -1L) {
            val intent = Intent(this, ProductsActivity::class.java)
            startActivity(intent)
            finish()  // Optionally call finish() to remove AddProductActivity from the back stack
        } else {
            super.onBackPressed()  // If no productID, default back navigation happens
        }
    }


    override fun onBankItemClicked(bankItem: Banks_entity?) {

    }
}

