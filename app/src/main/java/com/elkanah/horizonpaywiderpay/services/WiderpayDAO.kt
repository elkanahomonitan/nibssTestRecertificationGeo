package com.elkanah.horizonpaywiderpay.services

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.elkanah.horizonpaywiderpay.models.*

@Dao
interface WiderpayDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addRegistration(registration: Registration):Long
    @Update
    suspend fun updateRegistration(registration: Registration):Int
    @Delete
    suspend fun deleteRegistration(registration: Registration):Int
    @Query("DELETE FROM Registration")
    suspend fun deleteAll(): Int
    @Query("SELECT * FROM Registration")
    fun  getAllRegistration(): Flow<List<Registration>>

    @Query("SELECT * FROM Registration WHERE id = :vid LIMIT 1")
    suspend fun getOnlyRegister(vid:Int):Registration



    @Query("DELETE FROM Banks_entity")
    suspend fun deleteAllBanks():Int

    @Query("SELECT * FROM Banks_entity LIMIT 1")
    suspend fun getOneBankOnly():Banks_entity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addAllBanks(banks: Banks_entity):Long

    @Query("SELECT * FROM Banks_entity WHERE ussdcode IS NOT NULL ORDER BY bankname ASC")
    suspend fun getBankUssdCode():List<Banks_entity>?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTransactionHistory(transactionHistory: Transaction_History) : Long

    @Query("UPDATE Transaction_History SET transTime = :vtransTime, transDate = :vtransacDate, customerPhoneNo = :vcustomerPhoneNo, responseMessage = :vresponseMessage, responseCode = :vresponseCode WHERE local_reference = :vlocal_reference")
    suspend fun updateResponseCodeAndDesc(vresponseCode:String?, vresponseMessage:String?, vlocal_reference:String?, vcustomerPhoneNo:String?, vtransacDate:String?, vtransTime:String?) : Int?

    @Query("UPDATE Transaction_History SET responseMessage = :vresponseMessage, responseCode = :vresponseCode WHERE local_reference = :vlocal_reference")
    suspend fun updateHistoryCodeAndResponse(vlocal_reference: String?, vresponseCode:String?, vresponseMessage:String?) : Int?

    @Query("UPDATE Transaction_History SET remote_reference = :vRemote_reference, responseMessage = :vresponseMessage, responseCode = :vresponseCode WHERE local_reference = :vlocal_reference")
    suspend fun updateHistoryCodeAndResponseAndRemoteRef(vlocal_reference: String?, vRemote_reference:String?, vresponseCode:String?, vresponseMessage:String?) : Int?




    @Query("SELECT * FROM Transaction_History WHERE local_reference = :vlocal_reference LIMIT 1")
    suspend fun getUssdTransactionResponseByLocalRef(vlocal_reference: String) : Transaction_History?

    @Query("SELECT local_reference, remote_reference, responseCode, responseMessage, ifnull(amount, 0) AS amount, ifnull(amount, 0.00) AS realAmount, gatewayID, transDate, transTime, narration, additionalinfo, customerName, customerPhoneNo, cardType, cardHolderName, terminalId, pan, authCode, authCode as authcode, stan, aid, responseMessage as responseDescription,transactionType, expireDate, local_reference as transRef, rrn, accountType, (SELECT COUNT(*) FROM Transaction_History WHERE narration!='NIP Transaction' AND responseCode = '00' AND api_id = :vapi_id AND transDate = date('now') ORDER BY id DESC LIMIT 10000 ) as totalApprovedCount, (SELECT COUNT(*) FROM Transaction_History WHERE narration!='NIP Transaction' AND responseCode != '00' AND api_id = :vapi_id AND transDate = date('now') ORDER BY id DESC LIMIT 10000) as totalDeclinedCount, (SELECT SUM(ifnull(amount, 0.00)) FROM Transaction_History WHERE narration!='NIP Transaction' AND responseCode = '00' AND api_id = :vapi_id AND transDate = date('now') ORDER BY id DESC LIMIT 10000 ) as totalApprovedAmount, (SELECT SUM(ifnull(amount, 0.00)) FROM Transaction_History WHERE narration!='NIP Transaction' AND responseCode != '00' AND api_id = :vapi_id AND transDate = date('now') ORDER BY id DESC LIMIT 10000 ) as totalDeclinedAmount FROM Transaction_History WHERE api_id = :vapi_id ORDER BY id DESC LIMIT 10000")
    suspend fun getTransactionHistoryAllLimitTwenty(vapi_id: String):List<POSTransactionResponse>?

    @Query("SELECT local_reference, remote_reference, responseCode, responseMessage, ifnull(amount, 0) AS amount, ifnull(amount, 0.00) AS realAmount, gatewayID, transDate, transTime, narration, additionalinfo, customerName, customerPhoneNo, cardType, cardHolderName, terminalId, pan, authCode,authCode as authcode, stan, aid, responseMessage as responseDescription,transactionType, expireDate, local_reference as transRef, rrn, batchno, accountType FROM Transaction_History WHERE api_id = :vapi_id AND transactionType == 'PURCHASE' ORDER BY id DESC LIMIT 1")
    suspend fun getLastTransactionHistoryAllLimitOne(vapi_id: String): POSTransactionResponse?


    @Query("SELECT local_reference, remote_reference, responseCode, responseMessage, ifnull(amount, 0) AS amount,ifnull(amount, 0.00) AS realAmount, gatewayID, transDate, transTime, narration, additionalinfo, customerName, customerPhoneNo, cardType, cardHolderName, terminalId, pan, authCode,authCode as authcode, stan, aid, responseMessage as responseDescription, transactionType, expireDate, local_reference as transRef, rrn, batchno, accountType FROM Transaction_History WHERE api_id = :vapi_id AND transDate = date('now') ORDER BY id DESC LIMIT 10000")
    suspend fun getTransactionHistoryEOD_Old(vapi_id: String): List<POSTransactionResponse>?

    @Query("SELECT local_reference, remote_reference, responseCode, responseMessage, ifnull(amount, 0) AS amount,ifnull(amount, 0.00) AS realAmount, gatewayID, transDate, transTime, narration, additionalinfo, customerName, customerPhoneNo, cardType, cardHolderName, terminalId, pan, authCode,authCode as authcode, stan, aid, responseMessage as responseDescription, transactionType, expireDate, local_reference as transRef, rrn, batchno, accountType,(SELECT COUNT(*) FROM Transaction_History WHERE responseCode = '00' AND api_id = :vapi_id AND transactionType == 'PURCHASE' AND transDate = :date_val ORDER BY id DESC LIMIT 10000 ) as totalApprovedCount, (SELECT COUNT(*) FROM Transaction_History WHERE responseCode != '00' AND api_id = :vapi_id AND transactionType == 'PURCHASE' AND transDate = :date_val ORDER BY id DESC LIMIT 10000) as totalDeclinedCount, (SELECT SUM(ifnull(amount, 0.00)) FROM Transaction_History WHERE responseCode = '00' AND api_id = :vapi_id AND transactionType == 'PURCHASE' AND transDate = :date_val ORDER BY id DESC LIMIT 10000 ) as totalApprovedAmount, (SELECT SUM(ifnull(amount, 0.00)) FROM Transaction_History WHERE responseCode != '00' AND api_id = :vapi_id AND transactionType == 'PURCHASE' AND transDate = :date_val ORDER BY id DESC LIMIT 10000 ) as totalDeclinedAmount FROM Transaction_History WHERE api_id = :vapi_id AND transactionType == 'PURCHASE' AND transDate = :date_val ORDER BY id DESC LIMIT 10000")
    suspend fun getTransactionHistoryEOD(vapi_id: String, date_val: String): List<POSTransactionResponse>?

    /* For previous day only
    @Query("SELECT local_reference, remote_reference, responseCode, responseMessage, ifnull(amount, 0) AS amount, gatewayID, transDate, transTime, narration, additionalinfo, customerName, customerPhoneNo, cardType, cardHolderName, terminalId, pan, authCode, stan, aid, responseMessage as responseDescription, transactionType, expireDate, local_reference as transRef, rrn, batchno, accountType FROM Transaction_History WHERE api_id = :vapi_id AND (transDate < date('now') OR (transDate = date('now', '-1 day') AND transTime <= '00:00:00')) ORDER BY id DESC")
    suspend fun getTransactionHistoryEOD(vapi_id: String): List<POSTransactionResponse>?
     */
    @Query("SELECT sum(ifnull(amount, 0.00)) as totamount, count(*) as totCount, (SELECT COUNT(*) FROM Transaction_History WHERE responseCode = '00' AND api_id = :vapi_id AND transactionType == 'PURCHASE' AND narration!='NIP Transaction' AND responseCode NOT IN ('P01', '505') AND transDate = date('now') ORDER BY id DESC ) as totCountApproved, (SELECT COUNT(*) FROM Transaction_History WHERE responseCode != '00' AND api_id = :vapi_id AND transactionType == 'PURCHASE' AND transDate = date('now') ORDER BY id DESC) as totCountFailed FROM Transaction_History WHERE api_id = :vapi_id AND responseCode == '00' AND transactionType == 'PURCHASE' AND narration!='NIP Transaction' AND responseCode NOT IN ('P01', '505') AND transDate = date('now') ORDER BY id DESC")
    suspend fun getTransactionHistoryTotal(vapi_id: String): TransactionTotal?

    @Query("SELECT local_reference, remote_reference, responseCode, responseMessage, ifnull(amount, 0.00) AS amount, ifnull(amount, 0.00) AS realAmount, gatewayID, transDate, transTime, narration, additionalinfo, customerName, customerPhoneNo, cardType, cardHolderName, terminalId, pan, authCode,authCode as authcode, stan, aid, responseMessage as responseDescription, transactionType, expireDate, local_reference as transRef, rrn, batchno, accountType FROM Transaction_History WHERE api_id = :vapi_id AND transDate BETWEEN :start_date AND :end_date ORDER BY id DESC LIMIT 10000")
    suspend fun getTransactionHistoryAllByDate(vapi_id: String,start_date: String,end_date: String):List<POSTransactionResponse>?



    @Query("DELETE FROM Transaction_History")
    suspend fun deleteAllTransactionHistory() : Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addCustomerAccountDetail(bankCustomerDetail: CustomerAccountDetail):Long

    @Query("SELECT * FROM CustomerAccountDetail WHERE accountNoAndSortcodeID = :vaccountNoAndSortCode LIMIT 1")
    suspend fun getCustomerAccountDetail(vaccountNoAndSortCode: String) : CustomerAccountDetail?
    /*
    @Query("SELECT * FROM CustomerAccountDetail ORDER BY accountName")
    suspend fun getCustomerAccountDetailAll():List<CustomerAccountDetail>?
     */
    @Query("SELECT * FROM CustomerAccountDetail WHERE CASE WHEN :sortCodeBank = 'ETL' THEN sortCode = 'ETL' WHEN :sortCodeBank = 'BANK' THEN sortCode != 'ETL' END ORDER BY accountName")
    suspend fun getCustomerAccountDetailAll(sortCodeBank: String): List<CustomerAccountDetail>?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addVasBillerGroup(entities:List<VasBillerGroup>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addVasBillerfromGroupID(entities:List<VasBillerFromGroup>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addVasProductFromBiller(entities:List<VasProductFromBiller>)

    @Query("SELECT * FROM VasBillerGroup")
    suspend fun getAllGroupsBiller():List<VasBillerGroup>?

    @Query("SELECT * FROM VasBillerFromGroup")
    suspend fun getAllBillerFromGroups():List<VasBillerFromGroup>?

    @Query("SELECT * FROM VasProductFromBiller")
    suspend fun getAllProductFromBillerGroups():List<VasProductFromBiller>?

    @Query("SELECT * FROM VasBillerGroup LIMIT 1")
    suspend fun getCheckIFBillerGroupExit():VasBillerGroup?

    @Query("SELECT * FROM VasBillerFromGroup WHERE groupID = :groupID LIMIT 1")
    suspend fun getCheckIFBillerFromGroupExit(groupID:Int):VasBillerFromGroup?

    @Query("SELECT * FROM VasBillerFromGroup WHERE groupID = :groupID")
    suspend fun getListOfBillerByGroupID(groupID:Int): List<VasBillerFromGroup>?

    @Query("SELECT * FROM VasProductFromBiller WHERE billerID = :billerID")
    suspend fun getVasProductListByBillerID(billerID: Int): List<VasProductFromBiller>?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVasCustomerBase(vasCustomerBase: VasCustomerBase) :Long

    @Query("SELECT * FROM VasCustomerBase WHERE billerIDAndCusID = :vasCustomerBaseID LIMIT 1")
    suspend fun getVasCustomerBaseByID(vasCustomerBaseID: String): VasCustomerBase?

    @Query("SELECT * FROM transaction_history WHERE id = :id LIMIT 1")
    suspend fun getTransactionHistoryById(id: Int): Transaction_History?

    @Query("SELECT DISTINCT * FROM VasCustomerBase GROUP BY customerID")
    suspend fun getVasCustomerBaseAll(): List<VasCustomerBase>?

    @Query("SELECT COUNT(*) FROM Stores WHERE ownerID = :customerId AND storeName = :storeName")
    suspend fun isStoreExists(customerId: String, storeName: String): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addInventoryStore(productCategory: Stores):Long
    @Query("SELECT * FROM Stores WHERE ownerID = :id ORDER BY storeName")
    suspend fun getStoreList(id: String): List<Stores>?

    @Query("SELECT COUNT(*) FROM InventoryProductCategory WHERE customerId = :customerId AND categoryName = :categoryName")
    suspend fun isCategoryExists(customerId: String, categoryName: String): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addInventoryProductCategory(productCategory: InventoryProductCategory):Long

    @Query("SELECT * FROM InventoryProductCategory WHERE customerId = :id ORDER BY categoryName")
    suspend fun getProdCategoriesList(id: String): List<InventoryProductCategory>?

    @Query("SELECT COUNT(*) FROM InventoryProducts WHERE customerID = :customerId AND productName = :productName")
    suspend fun isProductExists(customerId: String, productName: String): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addInventoryProduct(product: InventoryProducts):Long


    @Query("SELECT * FROM InventoryProducts WHERE customerID = :id ORDER BY productName")
    suspend fun getProductsList(id: String): List<InventoryProducts>?

    @Query("SELECT * FROM InventoryProducts WHERE customerID = :id AND productID = :prodID ORDER BY productName")
    suspend fun getProduct(id: String, prodID: String): InventoryProducts?

    @Query("DELETE FROM InventoryProducts WHERE customerID = :id AND productID = :prodID")
    suspend fun deleteProductByProductID(id: String, prodID: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addInventorySales(product: Sales):Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addInventorySalesItem(product: List<SalesItem>): List<Long>

    // Individual insert with bulk transaction
    @Transaction
    suspend fun insertAllIndividually(items: List<SalesItem>) {
        items.forEach { insert(it) }
    }
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SalesItem): Long


    @Query("SELECT * FROM Sales WHERE customerID = :id ORDER BY saleDate DESC")
    suspend fun getSalesList(id: String): List<Sales>?

    @Query("SELECT * FROM SalesItem WHERE saleID = :id ORDER BY productName")
    suspend fun getSalesItemList(id: String): List<SalesItem>?

    @Query("""
        SELECT SUM(SalesItem.quantity)
        FROM SalesItem
        INNER JOIN Sales ON SalesItem.saleID = Sales.saleID
        WHERE Sales.customerID = :customerId
    """)
    suspend fun getTotalQuantityForCustomer(customerId: String): Int

    @Transaction
    @Query("DELETE FROM Sales")
    suspend fun deleteAllSales(): Int




}