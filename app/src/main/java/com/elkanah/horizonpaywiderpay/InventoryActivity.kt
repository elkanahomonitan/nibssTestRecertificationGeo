package com.elkanah.horizonpaywiderpay

import android.content.Intent
import android.graphics.Color
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.callbackinterface.BottomSheetListener
import com.elkanah.horizonpaywiderpay.databinding.ActivityAddProductBinding
import com.elkanah.horizonpaywiderpay.databinding.ActivityInventoryBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.AddProductFactory
import com.elkanah.horizonpaywiderpay.factory.InventoryFactory
import com.elkanah.horizonpaywiderpay.modalsheet.AddProductCategoryDialog
import com.elkanah.horizonpaywiderpay.models.Banks_entity
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.repository.InventoryRepository
import com.elkanah.horizonpaywiderpay.viewmodels.AddProductViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter

class InventoryActivity : BaseActivity(), BottomSheetListener {
    private lateinit var addProductViewModel: AddProductViewModel
    private lateinit var biding: ActivityInventoryBinding
    private val progressDialog by lazy { CustomProgressDialog(this) }
    private var isDialogShowing: Boolean = false
    private var addProductCategoryDialog: AddProductCategoryDialog? = null
    private lateinit var salesChart:LineChart


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityInventoryBinding.inflate(layoutInflater)
        setContentView(biding.root)
        val repo = InventoryRepository(this)
        addProductViewModel = ViewModelProvider(this, InventoryFactory(repo)).get(AddProductViewModel::class.java)
        biding.vmInventory = addProductViewModel
        biding.lifecycleOwner = this


        salesChart =  biding.salesChart
        setupSalesChart(salesChart)

        initialisedActions()


    }

    private fun initialisedActions() {


        addProductViewModel.viewModelEvent.observe(this){
            when(it)
            {
                is VMEvent.TOASTDIALOG -> toastMessage(it.message)
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                else -> {}
            }
        }
    }

    private fun toastMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        when(flag){
            3 -> {  val intent = Intent(this, AddProductActivity::class.java)
                startActivity(intent)}
            5 -> {  val intent = Intent(this, ProductsActivity::class.java)
                startActivity(intent)}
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

    override fun onBankItemClicked(bankItem: Banks_entity?) {

    }



    private fun setupSalesChart(salesChart:LineChart) {


        // Sample data
        val entries = listOf(
            Entry(0f, 120f),
            Entry(1f, 150f),
            Entry(2f, 130f),
            Entry(3f, 180f),
            Entry(4f, 200f),
            Entry(5f, 170f),
            Entry(6f, 220f)
        )

        val dataSet = LineDataSet(entries, "Sales (N)")
        dataSet.apply {
            color = Color.parseColor("#FF1493") // Orange line
            valueTextColor = Color.parseColor("#212121")
            lineWidth = 2f
            setCircleColor(Color.parseColor("#FF1493"))
            circleRadius = 4f
            setDrawCircleHole(false)
            setDrawFilled(true)
            fillColor = Color.parseColor("#33FF5722") // Semi-transparent fill
            mode = LineDataSet.Mode.CUBIC_BEZIER // Smooth curve
            valueTextSize = 12f
        }

        val lineData = LineData(dataSet)
        salesChart.data = lineData

        // Customize chart appearance
        salesChart.apply {
            // X-axis
            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"))
                textColor = Color.parseColor("#FF1493")
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
            }

            // Left Y-axis
            axisLeft.apply {
                textColor = Color.parseColor("#FF1493")
                setDrawGridLines(true)
                gridColor = Color.parseColor("#E0E0E0")
            }

            // Right Y-axis
            axisRight.isEnabled = false

            // General
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            setPinchZoom(true)
            setBackgroundColor(Color.WHITE)
            setDrawBorders(false)
            legend.isEnabled = true
            legend.textColor = Color.parseColor("#FF1493")

            // Animation
            animateY(100)
        }

        salesChart.invalidate() // Refresh chart
    }
}