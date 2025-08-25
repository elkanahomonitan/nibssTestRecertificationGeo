package com.elkanah.horizonpaywiderpay.pay;




import static com.elkanah.horizonpaywiderpay.pay.TransactionResultCode.ERROR_TRANSCATION_CANCEL;
import static com.elkanah.horizonpaywiderpay.pay.TransactionResultCode.ERROR_TRANSCATION_TIMEOUT;
import static com.elkanah.horizonpaywiderpay.pay.TransactionResultCode.ERROR_UNKNOWN;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.text.TextUtils;
import android.util.Log;


import com.elkanah.horizonpaywiderpay.BuildConfig;
import com.elkanah.horizonpaywiderpay.DeviceHelper;
import com.elkanah.horizonpaywiderpay.utils.AppLog;
import com.elkanah.horizonpaywiderpay.utils.EmvUtil;
import com.elkanah.horizonpaywiderpay.utils.HexUtil;
import com.elkanah.horizonpaywiderpay.utils.TlvData;
import com.elkanah.horizonpaywiderpay.utils.TlvDataList;
import com.horizonpay.smartpossdk.aidl.cardreader.IAidlCardReader;
import com.horizonpay.smartpossdk.aidl.emv.AidlCheckCardListener;
import com.horizonpay.smartpossdk.aidl.emv.AidlEmvStartListener;
import com.horizonpay.smartpossdk.aidl.emv.CandidateAID;
import com.horizonpay.smartpossdk.aidl.emv.EmvFinalSelectData;
import com.horizonpay.smartpossdk.aidl.emv.EmvTags;
import com.horizonpay.smartpossdk.aidl.emv.EmvTransData;
import com.horizonpay.smartpossdk.aidl.emv.EmvTransOutputData;
import com.horizonpay.smartpossdk.aidl.emv.IAidlEmvL2;
import com.horizonpay.smartpossdk.aidl.magcard.TrackData;
import com.horizonpay.smartpossdk.aidl.pinpad.AidlPinPadInputListener;
import com.horizonpay.smartpossdk.aidl.pinpad.IAidlPinpad;
import com.horizonpay.smartpossdk.data.EmvConstant;
import com.horizonpay.smartpossdk.data.PinpadConst;
import com.horizonpay.utils.ConvertUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/***************************************************************************************************
 *                          Copyright (C),  Shenzhen Horizon Technology Limited                    *
 *                                   http://www.horizonpay.cn                                      *
 ***************************************************************************************************
 * usage           :
 * Version         : 1
 * Author          : Ashur Liu
 * Date            : 2017/12/18
 * Modify          : create file
 **************************************************************************************************/
public class PayProcessor {
    public interface PayProcessorListener {
        void onRetry(int retryFlag);

        void onCardDetected(CardReadMode cardReadMode, CreditCard creditCard);

        CandidateAID confirmApplicationSelection(List<CandidateAID> candidateList);

        OnlineRespEntitiy onPerformOnlineProcessing(CreditCard creditCard);

        void onCompleted(TransactionResultCode result, CreditCard creditCard);

    }

    private IAidlCardReader mCardReader;
    private IAidlEmvL2 mEmvL2;
    private IAidlPinpad mPinPad;
    private PayProcessorListener mListener;
    private long mAount;
    private CardReadMode mCardReadMode = CardReadMode.MANUAL;
    private OnlineRespEntitiy mOnlineRespEntitiy;
    private long startTick;
    private final String LOG_TAG = PayProcessor.class.getSimpleName();
    private Context mContext;
    private CreditCard creditCard;
    private Handler handler;

    public PayProcessor(Context context) {
        mContext = context;
    }

    public PayProcessor() {
        try {
            mCardReader = DeviceHelper.getCardReader();
            mEmvL2 = DeviceHelper.getEmvHandler();
            mPinPad = DeviceHelper.getPinpad();
            handler = new Handler(Looper.getMainLooper());
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }
    public PayProcessor(IAidlCardReader _mcardReader, IAidlEmvL2 _mEmvL2, IAidlPinpad _mPinPad) {
        mCardReader = _mcardReader;
        mEmvL2 = _mEmvL2;
        mPinPad = _mPinPad;
    }


    private void init() {
        mOnlineRespEntitiy = null;
        mCardReadMode = CardReadMode.MANUAL;

    }

    public void pay(long amount, PayProcessorListener listener) {
        init();
        mListener = listener;
        mAount = amount;
        try {
            mListener.onRetry(0);
            startTick = System.currentTimeMillis();
            creditCard = new CreditCard();
            mCardReader.searchCard(true, true, true, 15, checkCardListener); //only change this
        } catch (RemoteException e) {
            mListener.onCompleted(ERROR_UNKNOWN, new CreditCard());
            e.printStackTrace();
        }
    }

    private AidlCheckCardListener.Stub checkCardListener = new AidlCheckCardListener.Stub() {
        @Override
        public void onFindMagCard(TrackData data) throws RemoteException {
            AppLog.d(LOG_TAG, "card NO:" + data.getCardNo());
            mCardReadMode = CardReadMode.SWIPE;
            creditCard.setCardReadMode(CardReadMode.SWIPE);
            creditCard.setCardNumber(data.getCardNo());

            creditCard.setExpireDate(data.getExpiryDate());
            creditCard.setHolderName(data.getCardholderName());
            creditCard.setServiceCode(data.getServiceCode());
            CreditCard.MagData magData = new CreditCard.MagData(data.getTrack1Data(), data.getTrack2Data());
            creditCard.setMagData(magData);
            mListener.onCardDetected(CardReadMode.SWIPE, creditCard);
        }

        @Override
        public void onSwipeCardFail() throws RemoteException {
            TransactionResultCode transactionResultCode = ERROR_UNKNOWN;
            mListener.onCompleted(transactionResultCode, new CreditCard());

        }

        @Override
        public void onFindICCard() throws RemoteException {
            mCardReadMode = CardReadMode.CONTACT;
            AppLog.i(LOG_TAG, "onFindICCard: ");
            AppLog.i(LOG_TAG, "time = " + (System.currentTimeMillis() - startTick) + "ms");
            creditCard.setCardReadMode(CardReadMode.CONTACT);
            mListener.onCardDetected(CardReadMode.CONTACT, creditCard);
            stopSearch();
            AppLog.i(LOG_TAG, "startEMVProcess>>>>>: ");
            startEMVProcess();
        }

        @Override
        public void onFindRFCard(int ctlsCardType) throws RemoteException {
            mCardReadMode = CardReadMode.CONTACTLESS;
            AppLog.d(LOG_TAG, "onFindRFCard : ");
            AppLog.i(LOG_TAG, "time = " + (System.currentTimeMillis() - startTick) + "ms");
            creditCard.setCardReadMode(CardReadMode.CONTACTLESS);
            mListener.onCardDetected(CardReadMode.CONTACTLESS, creditCard);
            stopSearch();
            startEMVProcess();
        }

        @Override
        public void onTimeout() throws RemoteException {
            AppLog.d(LOG_TAG, "SearchCard = onTimeout ");
            mListener.onCompleted(ERROR_TRANSCATION_TIMEOUT, new CreditCard());
        }

        @Override
        public void onCancelled() throws RemoteException {
            AppLog.d(LOG_TAG, "SearchCard = onCancelled ");
            mListener.onCompleted(ERROR_UNKNOWN, new CreditCard());

        }

        @Override
        public void onError(int errCode) throws RemoteException {
            AppLog.e(LOG_TAG, "SearchCard = onError " + errCode);
            mListener.onCompleted(ERROR_UNKNOWN, new CreditCard());

        }
    };

    private AidlEmvStartListener.Stub emvStartListener = new AidlEmvStartListener.Stub() {
        @Override
        public void onRequestAmount() throws RemoteException {
            AppLog.d(LOG_TAG, "emvStartListener onRequestAmount: ");
            mEmvL2.requestAmountResp(String.valueOf(mAount));
        }

        @Override
        public void onRequestAidSelect(int times, List<CandidateAID> aids) throws RemoteException {
            CandidateAID confirmApplicationSelection = mListener.confirmApplicationSelection(aids);
            int index = aids.indexOf(confirmApplicationSelection);
            mEmvL2.requestAidSelectResp(index);
            AppLog.d(LOG_TAG, "onRequestAidSelect: ");
            selApp(aids);
        /*    AppLog.d(LOG_TAG, "onRequestAidSelect: ");
            handler.post(new Runnable() {
                @Override
                public void run() {
                    selApp(aids);
                }
            });*/
        }

        @Override
        public void onFinalSelectAid(EmvFinalSelectData emvFinalSelectData) throws RemoteException {
            AppLog.d(LOG_TAG, "onFinalSelectAid: " + emvFinalSelectData.getAid());
            mEmvL2.requestFinalSelectAidResp("");
        }

        @Override
        public void onConfirmCardNo(final String cardNo) throws RemoteException {
            AppLog.d(LOG_TAG, "onConfirmCardNo: " + cardNo);
            AppLog.i(LOG_TAG, "time = " + (System.currentTimeMillis() - startTick) + "ms");

            mEmvL2.confirmCardNoResp(true);
        }


        @Override
        public void onRequestPin(boolean isOnlinePIN, int leftTimes) throws RemoteException {
            AppLog.d(LOG_TAG, "onCardHolderInputPin isOnlinePin: " + isOnlinePIN + "offlinePIN leftTimes: " + leftTimes);

            String PAN = mEmvL2.getTagValue("5A");
            if (PAN != null) {
                PAN = PAN.replace("F", "");
            }
            AppLog.d(LOG_TAG, "onRequestPin: PAN " + PAN);
            if (isOnlinePIN) {
                inputOnlinePIN(PAN);
            } else {
                AppLog.d(LOG_TAG, "onRequestPin: offline PIN");
                inputOfflinePIN(PAN, leftTimes);
            }
        }

        @Override
        public void onResquestOfflinePinDisp(int i) throws RemoteException {
            if (i == 0) {
                AppLog.d(LOG_TAG, "onResquestOfflinePinDisp: PIN OK !");
            } else {
                AppLog.d(LOG_TAG, "WRONG PIN --> " + i + "Chance Left");
            }

        }


        @Override
        public void onRequestOnline(EmvTransOutputData emvTransOutputData) throws RemoteException {
            Log.d("PURCHASE_POS", "onRequestOnline before getEmvCardInfo " +  getCurrentDateTime());
            getEmvCardInfo();
            Log.d("PURCHASE_POS", "onRequestOnline after getEmvCardInfo " +  getCurrentDateTime());
            /*String respCode = "05";
            String iccData = "910AF98D4B51B47634743030";
            AppLog.d(LOG_TAG, "onRequestOnline PIN : " + creditCard.getPIN());
            AppLog.d(LOG_TAG, "onRequestOnline: true");
            AppLog.d(LOG_TAG, "time = " + (System.currentTimeMillis() - startTick) + "ms");
            //Log.d("PURCHASE_POS", "onRequestOnline after (System.currentTimeMillis() - startTick) " +  getCurrentDateTime());
            if (BuildConfig.DEBUG == true) {
                AppLog.d(LOG_TAG, "onRequestOnline: Simulate Online process>>>>");
                iccData = onlineProc();
            } else {
                mOnlineRespEntitiy = mListener.onPerformOnlineProcessing(creditCard);
            }
            Log.d("PURCHASE_POS", "onRequestOnline after First If condition " +  getCurrentDateTime());
            if (mOnlineRespEntitiy != null) {
                respCode = mOnlineRespEntitiy.getRespCode();
                iccData = mOnlineRespEntitiy.getIccData();
            }
            AppLog.d(LOG_TAG, "resp Code: " + respCode);
            AppLog.d(LOG_TAG, "iccData: " + iccData);*/
           // mOnlineRespEntitiy = mListener.onPerformOnlineProcessing(creditCard);
            Log.d("PURCHASE_POS", "onRequestOnline before requestOnlineResp " +  getCurrentDateTime() + "  Icc Data ");
            mEmvL2.requestOnlineResp("00", "910AF98D4B51B47634743030");
            Log.d("PURCHASE_POS", "onRequestOnline after  requestOnlineResp " +  getCurrentDateTime() + "  Icc Data ");
        }

        @Override
        public void onFinish(final int emvResult, EmvTransOutputData emvTransOutputData) throws RemoteException {
            Log.d("PURCHASE_POS", "onFinish " + getCurrentDateTime());

            emvFinish(emvResult, emvTransOutputData);
        }

        @Override
        public void onError(int errCode) throws RemoteException {
            AppLog.e(LOG_TAG, "onError: errcode: " + errCode);
            emvFinish(EmvConstant.EmvTransResultCode.ERROR_UNKNOWN, new EmvTransOutputData());
        }


    };

    public String getEmvRecordTLV() {
        final String[] standard_Tags = {
                "9f26",
                "9f27",
                "9f10",
                "9f37",
                "9f36",
                "95",
                "9a",
                "9c",
                "9f02",
                "5f2a",
                "9f1a",
                "82",
                "9f33",
                "9f34",
                "9f03",
                "84",
                "9F08",
                "9f09",
                "9f35",
                "9f1e",
                "9F53",
                "9f41",
                "9f63",
                "9F6E",
                "9F4C",
                "9F5D",
                "9B",
                "5F34",
                "50",
                "9F12",
                "91",
                "DF31",
                "8F"
        };
        try {
            return mEmvL2.getTlvByTags(standard_Tags);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void getEmvCardInfo() {
        creditCard.setCardReadMode(mCardReadMode);
        try {
            String cardsn = mEmvL2.getTagValue(EmvTags.EMV_TAG_IC_PANSN);
            if (cardsn != null && !cardsn.isEmpty()) {
                creditCard.setCardSequenceNumber(cardsn);
            }

            String track2 = mEmvL2.getTagValue(EmvTags.EMV_TAG_IC_TRACK2DATA);
            if (track2 == null || track2.isEmpty()) {
                track2 = mEmvL2.getTagValue(EmvTags.M_TAG_IC_9F6B);
            }
            if (track2 != null && track2.length() > 20) {
                if (track2.endsWith("F") || track2.endsWith("f")) {
                    track2 = track2.substring(0, track2.length() - 1);
                }
                String formatTrack2 = track2.toUpperCase().replace('=', 'D');

                int idx = formatTrack2.indexOf('D');
                String expDate = track2.substring(idx + 1, idx + 5);

                creditCard.setExpireDate(expDate);

                String pan = track2.substring(0, idx);
                creditCard.setCardNumber(pan);
                CreditCard.EmvData emvData = new CreditCard.EmvData("", formatTrack2, getEmvRecordTLV());


                String aid = mEmvL2.getTagValue(EmvTags.EMV_TAG_IC_AID);
                creditCard.setAid(aid);

                String cardName = mEmvL2.getTagValue(EmvTags.EMV_TAG_IC_APNAME);
                creditCard.setCardName(cardName);
                //String ac = mEmvL2.getTagValue(EmvTags.EMV_TAG_IC_AC);
                creditCard.setAc("ac");
               // String tvr = mEmvL2.getTagValue(EmvTags.EMV_TAG_TM_TVR);
                creditCard.setTvr("tvr");
                //String tsi = mEmvL2.getTagValue(EmvTags.EMV_TAG_TM_TSI);
                creditCard.setTsi("tsi");
                creditCard.setEmvData(emvData);
            }
            String name = EmvUtil.readCardHolder();
            creditCard.setHolderName(ConvertUtils.formatHexString(name));
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    private String onlineProc() throws RemoteException {
        StringBuilder builder = new StringBuilder();
        String arqcTlv = mEmvL2.getTlvByTags(EmvUtil.arqcTLVTags);
        builder.append(arqcTlv);
        AppLog.d(LOG_TAG, "onlineProc: arqcTlv: " + arqcTlv);
        if (!TlvDataList.fromBinary(arqcTlv).contains(EmvTags.EMV_TAG_IC_CID)) {
            builder.append(TlvData.fromData(EmvTags.EMV_TAG_IC_CID, new byte[]{(byte) 0x80}));
        }

        TlvDataList tlvDataList = TlvDataList.fromBinary(builder.toString());
        arqcTlv = tlvDataList.toString();


        String apn = mEmvL2.getTagValue(EmvTags.EMV_TAG_IC_APNAME);
        String appLabel = mEmvL2.getTagValue(EmvTags.EMV_TAG_IC_APPLABEL);
        String resultTlv = arqcTlv + TlvData.fromData("AC", TlvDataList.fromBinary(arqcTlv).getTLV(EmvTags.EMV_TAG_IC_AC).getBytesValue())
                + TlvData.fromData(EmvTags.EMV_TAG_TM_TSI, new byte[2])
                + TlvData.fromData(EmvTags.EMV_TAG_TM_CVMRESULT, new byte[3])
                + (TextUtils.isEmpty(appLabel) ? "" : TlvData.fromData(EmvTags.EMV_TAG_IC_APPLABEL, HexUtil.hexStringToByte(appLabel)))
                + (TextUtils.isEmpty(apn) ? "" : TlvData.fromData(EmvTags.EMV_TAG_IC_APNAME, HexUtil.hexStringToByte(apn)));

        AppLog.d(LOG_TAG, "onlineProc: applable:" + appLabel);
        Bundle online = new Bundle();

        String onlineRespCode = "00";

        byte[] arpcData = EmvUtil.getExampleARPCData();

        if (arpcData == null) {
            return "";
        }

//        online.putString(EmvOnlineResult.REJCODE, onlineRespCode);
//        online.putByteArray(EmvOnlineResult.RECVARPC_DATA, arpcData);
//
        AppLog.d(LOG_TAG, "result:" + resultTlv);
        return HexUtil.bytesToHexString(arpcData);
    }

    private void emvFinish(int emvResult, EmvTransOutputData emvTransOutputData) throws RemoteException {
        TransactionResultCode transactionResultCode = TransactionResultCode.DECLINED_BY_ONLINE;
        AppLog.d(LOG_TAG, "emvFinish Result: " + emvResult);
        AppLog.d(LOG_TAG, "emvFinish AC: " + emvTransOutputData.getAcType());
        AppLog.d(LOG_TAG, "emvFinish PIN : " + creditCard.getPIN());
        if (emvResult == EmvConstant.EmvTransResultCode.SUCCESS) { // SUCCESS
            switch (emvTransOutputData.getAcType()) {
                case EmvConstant.EmvACType.AAC: //Trans End
                    if (mOnlineRespEntitiy == null) {
                        transactionResultCode = TransactionResultCode.DECLINED_BY_OFFLINE;
                    } else if ("00".equals(mOnlineRespEntitiy.getRespCode())) {
                        transactionResultCode = TransactionResultCode.DECLINED_BY_TERMINAL_NEED_REVERSE;
                    } else {
                        transactionResultCode = TransactionResultCode.DECLINED_BY_ONLINE;
                    }
                    break;

                case EmvConstant.EmvACType.TC:  //Trans accept
                    if (mOnlineRespEntitiy == null) {
                        transactionResultCode = TransactionResultCode.APPROVED_BY_OFFLINE;
                    } else {
                        transactionResultCode = TransactionResultCode.APPROVED_BY_ONLINE;
                    }
                    break;

                case EmvConstant.EmvACType.ARQC: //ARQC
                    AppLog.d(LOG_TAG, "onFinish: ARQC");
                    mOnlineRespEntitiy = mListener.onPerformOnlineProcessing(creditCard);
                    if (mOnlineRespEntitiy != null && "00".equals(mOnlineRespEntitiy.respCode)) {
                        transactionResultCode = TransactionResultCode.APPROVED_BY_ONLINE;
                    } else {
                        transactionResultCode = TransactionResultCode.DECLINED_BY_OFFLINE;

                    }
                    break;
            }
            AppLog.d(LOG_TAG, "emvFinish: " + transactionResultCode.toString());
        } else if (emvResult == EmvConstant.EmvTransResultCode.EMV_RESULT_NOAPP) {  // fallback
            mCardReader.searchCard(true, false, false, 10, new AidlCheckCardListener.Stub() {
                @Override
                public void onFindMagCard(TrackData trackData) throws RemoteException {
                    AppLog.d(LOG_TAG, "card NO:" + trackData.getCardNo());
                    mCardReadMode = CardReadMode.SWIPE;
                    CreditCard creditCard = new CreditCard();
                    creditCard.setCardReadMode(CardReadMode.SWIPE);
                    creditCard.setCardNumber(trackData.getCardNo());
                    creditCard.setExpireDate(trackData.getExpiryDate());
                    creditCard.setServiceCode(trackData.getServiceCode());
                    CreditCard.MagData magData = new CreditCard.MagData(trackData.getTrack1Data(), trackData.getTrack2Data());
                    creditCard.setMagData(magData);
                    mListener.onCardDetected(CardReadMode.SWIPE, creditCard);

                    StringBuilder builder = new StringBuilder();
                    builder.append("Card: " + trackData.getCardNo());
                    builder.append("\nTk1: " + trackData.getTrack1Data());
                    builder.append("\nTk2: " + trackData.getTrack2Data());
                    builder.append("\nTk3: " + trackData.getTrack3Data());
                    builder.append("\ntrackKSN: " + trackData.getKsn());
                    builder.append("\nExpiryDate: " + trackData.getExpiryDate());
                    builder.append("\nCardholderName: " + trackData.getCardholderName());
                    AppLog.d(LOG_TAG, "FallBack onFindMagCard: " + builder.toString());
                    stopSearch();
                    magCardInputPIN(creditCard.getCardNumber());
                    mOnlineRespEntitiy = mListener.onPerformOnlineProcessing(creditCard);
//            TransactionResultCode transactionResultCode = TransactionResultCode.DECLINED_BY_OFFLINE;
                    TransactionResultCode transactionResultCode = TransactionResultCode.APPROVED_BY_ONLINE;
                    if (mOnlineRespEntitiy != null && "00".equals(mOnlineRespEntitiy.respCode)) {
                        transactionResultCode = TransactionResultCode.APPROVED_BY_ONLINE;
                    } else {
                        transactionResultCode = TransactionResultCode.DECLINED_BY_OFFLINE;

                    }
                    mListener.onCompleted(transactionResultCode, creditCard);
                }

                @Override
                public void onSwipeCardFail() throws RemoteException {

                }

                @Override
                public void onFindICCard() throws RemoteException {

                }

                @Override
                public void onFindRFCard(int i) throws RemoteException {

                }

                @Override
                public void onTimeout() throws RemoteException {
                    AppLog.d(LOG_TAG, "fallback onTimeout: ");
                }

                @Override
                public void onCancelled() throws RemoteException {
                    AppLog.d(LOG_TAG, "fallback onCancelled: ");
                }

                @Override
                public void onError(int i) throws RemoteException {
                    AppLog.d(LOG_TAG, "fallback onError: " + i);
                }
            });
        } else if (emvResult == EmvConstant.EmvTransResultCode.EMV_RESULT_STOP) { //Cancel
            AppLog.d(LOG_TAG, "emvFinish: EMV_RESULT_STOP");
            transactionResultCode = ERROR_TRANSCATION_CANCEL;
        } else {

            AppLog.d(LOG_TAG, "emvFinish: Other result");
            if (mOnlineRespEntitiy != null && "00".equals(mOnlineRespEntitiy.getRespCode())) {
                transactionResultCode = TransactionResultCode.DECLINED_BY_TERMINAL_NEED_REVERSE;
            } else {
                transactionResultCode = ERROR_UNKNOWN;
            }

        }
        mListener.onCompleted(transactionResultCode, creditCard);
    }

    private Bundle setPinpadUI(boolean isOnline) {
        Bundle bundle = new Bundle();
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_NEW_LAYOUT, true);
        bundle.putString(PinpadConst.PinpadShow.COMMON_OK_TEXT, "Enter");
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_SUPPORT_BYPASS, false);
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_SUPPORT_KEYVOICE, true);
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_IS_RANDOM, true);
        bundle.putBoolean(PinpadConst.PinpadShow.IS_SHOW_PASSWORD_BOX, true); //addwd
        if (isOnline) {
            bundle.putString(PinpadConst.PinpadShow.TITLE_HEAD_CONTENT, "Please Enter PIN");
        } else {
            bundle.putString(PinpadConst.PinpadShow.TITLE_HEAD_CONTENT, "Please Enter Offline PIN");
        }
        if (Build.MODEL.equals("S60")){
            bundle.putBoolean("COMMON_IS_PHYSICAL_KEYBOARD", true);

        }
        return bundle;
    }

    public void magCardInputPIN(String sPAN) {
        Bundle bundle = setPinpadUI(true);
        try {
            mPinPad.inputOnlinePin(bundle, new int[]{4, 4}, 10, sPAN, 0, PinpadConst.PinAlgorithmMode.ISO9564FMT1, new AidlPinPadInputListener.Stub() {
                @Override
                public void onConfirm(byte[] data, boolean noPin, String ksn) throws RemoteException {
                    StringBuilder builder = new StringBuilder();
                    builder.append("\ntime = " + (System.currentTimeMillis() - startTick) + "ms");
                    builder.append("\nPIN input:" + (noPin == true ? "NO" : "Yes"));
                    builder.append("\nPIN Block:" + HexUtil.bytesToHexString(data));
                    builder.append("\nksn: " + ksn);
                    AppLog.d(LOG_TAG, builder.toString());
                    mEmvL2.requestPinResp(data, noPin);
                    creditCard.setPIN(HexUtil.bytesToHexString(data));
                }

                @Override
                public void onSendKey(int keyCode) throws RemoteException {

                }

                @Override
                public void onCancel() throws RemoteException {
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void onError(int errorCode) throws RemoteException {
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void getPinPadKey(byte[] keys) throws RemoteException {

                }

                @Override
                public void getPinNum(String num) throws RemoteException {

                }
            });
           /* mPinPad.inputOnlinePin(bundle, new int[]{4, 4}, 10, sPAN, 0, PinpadConst.PinAlgorithmMode.ISO9564FMT1, new AidlPinPadInputListener.Stub() {
                @Override
                public void onConfirm(byte[] data, boolean noPin, String s) throws RemoteException {

                    AppLog.d(LOG_TAG, "PIN input:" + (noPin == true ? "NO" : "Yes"));
                    AppLog.d(LOG_TAG, "PIN Block:" + HexUtil.bytesToHexString(data));
                    // go for online processing.
                    mOnlineRespEntitiy = mListener.onPerformOnlineProcessing(creditCard);
                }

                @Override
                public void onSendKey(int keyCode) throws RemoteException {
                    AppLog.d(LOG_TAG, "onSendKey:" + keyCode);
                }

                @Override
                public void onCancel() throws RemoteException {
                    AppLog.d(LOG_TAG, "onCancel: ");
                    mListener.onCompleted(ERROR_TRANSCATION_CANCEL, creditCard);
                }

                @Override
                public void onError(int errorCode) throws RemoteException {
                    AppLog.e(LOG_TAG, "onError: code:" + errorCode);
                    mListener.onCompleted(ERROR_UNKNOWN, creditCard);
                }
            });*/
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    private void inputOnlinePIN(String sPAN) {
        Bundle bundle = setPinpadUI(true);

        try {
            mPinPad.inputOnlinePin(bundle, new int[]{4, 4}, 10, sPAN, 0, PinpadConst.PinAlgorithmMode.ISO9564FMT1, new AidlPinPadInputListener.Stub() {
                @Override
                public void onConfirm(byte[] data, boolean noPin, String ksn) throws RemoteException {
                    StringBuilder builder = new StringBuilder();
                    builder.append("\ntime = " + (System.currentTimeMillis() - startTick) + "ms");
                    builder.append("\nPIN input:" + (noPin == true ? "NO" : "Yes"));
                    builder.append("\nPIN Block:" + HexUtil.bytesToHexString(data));
                    builder.append("\nksn: " + ksn);
                    AppLog.d(LOG_TAG, builder.toString());
                    mEmvL2.requestPinResp(data, noPin);
                    creditCard.setPIN(HexUtil.bytesToHexString(data));
                }

                @Override
                public void onSendKey(int keyCode) throws RemoteException {

                }

                @Override
                public void onCancel() throws RemoteException {
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void onError(int errorCode) throws RemoteException {
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void getPinPadKey(byte[] keys) throws RemoteException {

                }

                @Override
                public void getPinNum(String num) throws RemoteException {

                }
            });
            /*mPinPad.inputOnlinePin(bundle, new int[]{4, 4}, 10, sPAN, 0, PinpadConst.PinAlgorithmMode.ISO9564FMT1, new AidlPinPadInputListener.Stub() {
                @Override
                public void onConfirm(byte[] data, boolean noPin, String s) throws RemoteException {
                    StringBuilder builder = new StringBuilder();
                    builder.append("\ntime = " + (System.currentTimeMillis() - startTick) + "ms");
                    builder.append("\nPIN input:" + (noPin == true ? "NO" : "Yes"));
                    builder.append("\nPIN Block:" + HexUtil.bytesToHexString(data));
                    builder.append("\nksn: " + s);
                    AppLog.d(LOG_TAG, builder.toString());
                    mEmvL2.requestPinResp(data, noPin);
                    creditCard.setPIN(HexUtil.bytesToHexString(data));
                }

                @Override
                public void onSendKey(int keyCode) throws RemoteException {
                    AppLog.d(LOG_TAG, "onSendKey:" + keyCode);
                }

                @Override
                public void onCancel() throws RemoteException {
                    AppLog.d(LOG_TAG, "inputOnlinePin onCancel: ");
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void onError(int errorCode) throws RemoteException {
                    AppLog.d(LOG_TAG, "onError: code:" + errorCode);
                    mEmvL2.requestPinResp(null, false);
                }
            });*/
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    private void inputOfflinePIN(String pan, int lefttimes) {
        AppLog.d(LOG_TAG, "inputOfflinePIN: " + pan);
        Bundle bundle = new Bundle();
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_NEW_LAYOUT, false);
        bundle.putString(PinpadConst.PinpadShow.COMMON_OK_TEXT, "OK");
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_SUPPORT_BYPASS, false);
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_SUPPORT_KEYVOICE, true);
        bundle.putBoolean(PinpadConst.PinpadShow.COMMON_IS_RANDOM, true);
        bundle.putBoolean(PinpadConst.PinpadShow.IS_SHOW_PASSWORD_BOX, true);
        if (lefttimes == 3) {
            bundle.putString(PinpadConst.PinpadShow.TITLE_HEAD_CONTENT, "Please Enter PIN:");
        } else if (lefttimes == 2) {
            bundle.putString(PinpadConst.PinpadShow.TITLE_HEAD_CONTENT, "Please Enter PIN:(2 Chances Left)");
        } else if (lefttimes == 1) {
            bundle.putString(PinpadConst.PinpadShow.TITLE_HEAD_CONTENT, "Please Enter PIN(Last Chance):");
        }
        if (Build.MODEL.equals("S60")){
            bundle.putBoolean("COMMON_IS_PHYSICAL_KEYBOARD", true);
        }
        try {
            mPinPad.inputOfflinePin(bundle, new int[]{4, 4}, 10, new AidlPinPadInputListener.Stub() {
                @Override
                public void onConfirm(byte[] data, boolean noPin, String ksn) throws RemoteException {
                    StringBuilder builder = new StringBuilder();
                    builder.append("\ntime = " + (System.currentTimeMillis() - startTick) + "ms");
                    builder.append("\nPIN input:" + (noPin == true ? "NO" : "Yes"));
                    builder.append("\nPIN Block:" + HexUtil.bytesToHexString(data));
                    builder.append("\nksn: " + ksn);
                    mEmvL2.requestPinResp(data, noPin);
                    creditCard.setOffLinePIN(ConvertUtils.bytes2HexString(data));
                }

                @Override
                public void onSendKey(int keyCode) throws RemoteException {

                }

                @Override
                public void onCancel() throws RemoteException {
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void onError(int errorCode) throws RemoteException {
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void getPinPadKey(byte[] keys) throws RemoteException {

                }

                @Override
                public void getPinNum(String num) throws RemoteException {

                }
            });
           /* mPinPad.inputOfflinePin(bundle, new int[]{4}, 10, new AidlPinPadInputListener.Stub()] {
                @Override
                public void onConfirm(byte[] data, boolean noPin, String s) throws RemoteException {
                    StringBuilder builder = new StringBuilder();
                    builder.append("\ntime = " + (System.currentTimeMillis() - startTick) + "ms");
                    builder.append("\nPIN input:" + (noPin == true ? "NO" : "Yes"));
                    builder.append("\nPIN Block:" + HexUtil.bytesToHexString(data));
                    builder.append("\nksn: " + s);
                    mEmvL2.requestPinResp(data, noPin);
                    creditCard.setOffLinePIN(ConvertUtils.bytes2HexString(data));
                    //creditCard.setPIN(ConvertUtils.bytes2HexString(data));
                }

                @Override
                public void onSendKey(int keyCode) throws RemoteException {
                    AppLog.d(LOG_TAG, "onSendKey: " + keyCode);
                }

                @Override
                public void onCancel() throws RemoteException {
                    AppLog.d(LOG_TAG, "inputOfflinePIN onCancel: ");
                    mEmvL2.requestPinResp(null, false);
                }

                @Override
                public void onError(int errorCode) throws RemoteException {
                    AppLog.e(LOG_TAG, "onError: code:" + errorCode);
                    mEmvL2.requestPinResp(null, false);
                }
            });*/
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }


    private void stopSearch() {
        try {
            mCardReader.cancelSearchCard();
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    private void initEmvParam() {
        try {
            mEmvL2.setTermConfig(EmvUtil.getInitTermConfig());
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    private <T> ArrayList<T> createArrayList(T... elements) {
        ArrayList<T> list = new ArrayList<T>();
        for (T element : elements) {
            list.add(element);
        }
        return list;
    }

    private void setEmvTransDataExt() {
        Bundle config = new Bundle();
        config.putInt(EmvConstant.EmvTransDataConstants.KERNEL_MODE, 0x01);
        config.putByte(EmvConstant.EmvTransDataConstants.TRANS_TYPE, (byte) 0x50);

        config.putStringArrayList(EmvConstant.EmvTerminalConstraints.CONFIG, createArrayList("DF81180170", "DF81190118", "DF811B0130"));
        try {
            mEmvL2.setTransDataConfigExt(config);
        } catch (RemoteException e) {
            e.printStackTrace();
        }

    }

    private void startEMVProcess() throws RemoteException {
        initEmvParam();
        EmvTransData emvTransData = new EmvTransData();
        emvTransData.setAmount(mAount);
        emvTransData.setOtherAmount(0);
        emvTransData.setForceOnline(true);
        emvTransData.setEmvFlowType(EmvConstant.EmvTransFlow.FULL);
        setEmvTransDataExt();   // Set ext trans data.
        boolean mm =  mEmvL2.isSupport();
        try {
            mEmvL2.startEmvProcess(emvTransData, emvStartListener);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    public String dukptDecryptPin(String encPIN) {
        String plainText = "";
        try {
            String data = encPIN;

            int type = PinpadConst.DukptType.DUKPT_DES_KEY_PIN;
            int alg = PinpadConst.AlgoMode.ALG_CBC;
            int oper = PinpadConst.EncryptMode.MODE_DECRYPT;

            DukptEncryptObj dukptEncryptObj = new DukptEncryptObj(type, oper, alg, data);
            Bundle bundle = mPinPad.dukptCalcDes(dukptEncryptObj);
            plainText =  bundle.getString(DukptEncryptObj.DUKPT_DATA);

        } catch (Exception e) {
            e.printStackTrace();
        }
        return plainText;
    }
    public String dukptDecryptTrack2(String track2) {
        String plainText = "";
        try {
            String data = track2;

            int type = PinpadConst.DukptType.DUKPT_DES_KEY_DATA1;
            int alg = PinpadConst.AlgoMode.ALG_CBC;
            int oper = PinpadConst.EncryptMode.MODE_DECRYPT;
            DukptEncryptObj dukptEncryptObj = new DukptEncryptObj(type, oper, alg, data);
            Bundle bundle = mPinPad.dukptCalcDes(dukptEncryptObj);
            plainText =  bundle.getString(DukptEncryptObj.DUKPT_DATA);

        } catch (Exception e) {
            e.printStackTrace();
        }
        return plainText;
    }
    public String dukptDecryptData(String encPIN) {
        String plainText = "";
        try {
            String data = encPIN;

            int type =  PinpadConst.DukptType.DUKPT_DES_KEY_DATA2;
            int alg = PinpadConst.AlgoMode.ALG_ECB;
            int oper = PinpadConst.EncryptMode.MODE_DECRYPT;

            com.horizonpay.smartpossdk.aidl.pinpad.DukptEncryptObj dukptEncryptObj = new com.horizonpay.smartpossdk.aidl.pinpad.DukptEncryptObj(type, oper, alg, data);
            Bundle bundle = mPinPad.dukptCalcDes(dukptEncryptObj);
            plainText =  bundle.getString(com.horizonpay.smartpossdk.aidl.pinpad.DukptEncryptObj.DUKPT_DATA);

        } catch (Exception e) {
            e.printStackTrace();
        }
        return plainText;
    }
    public static String getCurrentDateTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return sdf.format(new Date());
    }
    private void selApp(List<CandidateAID> appList) {
        String[] options = new String[appList.size()];
        for (int i = 0; i < appList.size(); i++) {
            options[i] = appList.get(i).getAppLabel();
        }
        AlertDialog.Builder alertBuilder = new AlertDialog.Builder(mContext);
        alertBuilder.setTitle("Please select app");
        alertBuilder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int index) {
                try {
                    mEmvL2.requestAidSelectResp(index);
                } catch (RemoteException e) {

                }
            }
        });
        AlertDialog alertDialog1 = alertBuilder.create();
        alertDialog1.show();
    }

}
