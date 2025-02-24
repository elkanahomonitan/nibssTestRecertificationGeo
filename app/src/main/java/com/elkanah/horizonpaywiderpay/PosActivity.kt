package com.elkanah.horizonpaywiderpay

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.elkanah.horizonpaywiderpay.adapters.currencyFormatter
import com.elkanah.horizonpaywiderpay.databinding.ActivityPosBinding
import com.elkanah.horizonpaywiderpay.etlutil.CustomProgressDialog
import com.elkanah.horizonpaywiderpay.factory.PosFactory
import com.elkanah.horizonpaywiderpay.repository.DashboardRepository
import com.elkanah.horizonpaywiderpay.viewmodels.PosViewModel
import com.elkanah.horizonpaywiderpay.viewmodels.viewModelEvent.VMEvent

class PosActivity : AppCompatActivity() {
    private lateinit var posViewModel: PosViewModel
    private lateinit var biding: ActivityPosBinding
    private lateinit var repoMaster: DashboardRepository
    private lateinit var root: View
    private lateinit var textView: TextView
    private lateinit var textViewOne: TextView

    private val progressDialog by lazy { CustomProgressDialog(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biding = ActivityPosBinding.inflate(layoutInflater)
        setContentView(biding.root)

        root = biding.root
        repoMaster = DashboardRepository(this)
        posViewModel = ViewModelProvider(this, PosFactory(repoMaster)).get(PosViewModel::class.java)

        textView = biding.fragmentOne.mainAmount
        textViewOne = biding.fragmentOne.mainAmountOne
        biding.vmPos = posViewModel
        biding.lifecycleOwner = this

        textViewOne
        // Request focus
        textViewOne.requestFocus()

        // Optionally, show the keyboard
        //val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        //imm.showSoftInput(textViewOne, InputMethodManager.SHOW_IMPLICIT)

        initialisedActions()
    }

    private fun initialisedActions() {
        posViewModel.getChargesOftransactionType()
        posViewModel.viewModelEvent.observe(this, Observer {
            when(it)
            {
                is VMEvent.NAVIGATETOACTIVITY -> showNextScreen(it.activityName, it.flag)
                is VMEvent.TOASTDIALOG -> {
                    Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show() }
                is VMEvent.PROGRESSDIALOG -> showProgressBar(it.message, it.flag)
                else -> {}
            }
        })
    }

    private fun showNextScreen(activityName: String?, flag: Int?) {
        try{
            when(flag){
                10 -> {
                    doAppendValue(".")
                }
                11 -> {
                    textView.text.takeIf { it.contains('.') && it.endsWith('0') } ?: doAppendValue("0")
                }
                12 -> {
                    val text: String = textView.text.toString()
                    if (text.isNotEmpty()) {
                        when {
                            textViewOne.text.length == 4 && !textViewOne.text.endsWith('0') && textViewOne.text.contains(".") -> {
                                if (text.startsWith('.')) {
                                    emptyFields()
                                } else {
                                    textView.text = repoMaster.takeFirstThreeCharacters(text)
                                }
                            }
                            text.length == 2 && text.endsWith('.') || text.length == 1 -> {
                                emptyFields()
                            }
                            else -> {
                                textView.text = text.dropLast(1)
                            }
                        }
                    } else {
                        emptyFields()
                    }

                }
                13 -> {
                    emptyFields()
                }
                14 -> {
                    var amt = posViewModel.amountText.value
                    if(amt.isNullOrBlank()){
                        posViewModel.amountText.value = textViewOne.text.toString()
                        amt = textViewOne.text.toString()
                    }
                    if(!amt.isNullOrBlank() && (amt.toDoubleOrNull()?.let { it < 1 } == false) && (!amt!!.all { it == '0' || it == '.' })){
                        if (textView.text.endsWith('.')) {
                            posViewModel.amountText.value = "${textView.text}00"
                        }
                        val intent = Intent(this, PurchaseActivity::class.java)
                        intent.putExtra("amount", posViewModel.amountText.value)
                        startActivity(intent)
                    }else{
                        showMessage("Enter valid amount")
                    }



                }
                15 -> {showMessage("Go to Select Account Type")}
                else -> {
                    doAppendValue(flag.toString())
                }
            }
            var dd = textView.text
            //posViewModel.amountText.value = currencyFormatter(textView.text.toString()!!.toDouble())
            var mamount = currencyFormatter(textView.text.toString()!!.toDouble())
            if(!mamount!!.contains(".")){mamount = "$mamount.00"}
            textViewOne.text = mamount
        }catch(e:Exception) { }
    }

    private fun emptyFields() {
        textView.text = ""
        textViewOne.text = ""
        posViewModel.amountText.value = ""
    }

    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        if (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) {
            showNextScreen("go", 14)
            return true
        }
        return super.dispatchKeyEvent(event)
    }



    private fun goToNextActivity(activityName: String?) {
        try{
            showProgressBar("Stop", 0)
            when(activityName){
                "USSD" -> {

                }
                "POS" -> {
                    val intent = Intent(this, PurchaseActivity::class.java)
                    intent.putExtra("amount", posViewModel.amountText.value)
                    startActivity(intent)
                }
                else -> {}
            }
        }catch (ex:Exception){}
    }

    private fun showProgressBar(message: String, flag: Int?) {
        when(flag){
            1 -> {progressDialog.start(message)}
            0 -> {progressDialog.stop()}
            else -> {}
        }
    }
    fun doAppendValue(btnValue: String?) {
        val amt = if (textViewOne.text.isNullOrBlank()) btnValue!! else textViewOne.text.toString()
        if (amt.length <= 11) {
            textView.append(btnValue)
        }
    }

    private fun showMessage(message: String){
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        emptyFields()
    }

}