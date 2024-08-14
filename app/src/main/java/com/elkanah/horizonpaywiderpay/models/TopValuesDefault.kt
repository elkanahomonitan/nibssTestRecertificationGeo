package com.elkanah.horizonpaywiderpay.models

class TopValuesDefault {
    companion object {
       const val mtn_vtu_productCode:Int = 2366
       const val airtel_vtu_productCode:Int = 2367
       const val glo_vtu_productCode:Int = 2368
       const val  nine_mobile_vtu:Int = 2369
       const val smile_recharge:Int = 2337
       const val ipnx_voice: Int = 2538

    }
}

class GateWayValuesDefault {
    companion object {
        const val  UssdGatewayID:Int = 1
        const val CardGatewayID:Int = 2
        const val TransferGatewayID:Int = 3
        const val PosGateWayID:Int = 4
        const val VasGatewayID:Int = 5
        const val WiderpayTransferAccount = 6
        const val QrCodeTransfer = 7

    }
}
