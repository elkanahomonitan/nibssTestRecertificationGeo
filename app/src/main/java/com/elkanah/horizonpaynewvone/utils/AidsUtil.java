package com.elkanah.horizonpaynewvone.utils;

import com.horizonpay.smartpossdk.aidl.emv.AidEntity;
import com.horizonpay.smartpossdk.aidl.emv.CapkEntity;

import java.util.ArrayList;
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
public class AidsUtil {
    public static List<AidEntity> getAllAids(){
        return generateAids();
    }

    public static List<CapkEntity> getAllCapks(){
        List<CapkEntity> capkEntityList =new ArrayList<>();


        capkEntityList.addAll(generateAmexProductionCapks());


        capkEntityList.addAll(generateMasterProductionCapks());


        capkEntityList.addAll(generateVisaProductionCapks());


        capkEntityList.addAll(generateJcbLiveCapks());




        return capkEntityList;
    }




    private static List<AidEntity> generateAids(){
        List<AidEntity> aidEntityList =new ArrayList<>();

        AidEntity appAmex= AidEntity.builder()
                .AID("A00000002501")
                .selFlag(0)
                .appVersion("0001")
                .DDOL("9F3704")
                .tacDefault("DC50FC9800")
                .tacOnline("DE00FC9800")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(10000)
                .onlinePinCap(true)
                .maxTargetPer(80)
                .targetPer(80)
                .threshold(100)
                .build();
        aidEntityList.add(appAmex);

        AidEntity appMaster2= AidEntity.builder()
                .AID("A0000000041010")
                .selFlag(0)
                .appVersion("0001")
                .DDOL("9F3704")
                .tacDefault("CC00FC8000")
                .tacOnline("CC00FC8000")
                .tacDenial("0000000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(10000)
                .onlinePinCap(true)
                .maxTargetPer(80)
                .targetPer(80)
                .threshold(100)
                .build();
        aidEntityList.add(appMaster2);

        AidEntity appVisa= AidEntity.builder()
                .AID("A0000000031010")
                .selFlag(0)
                .appVersion("0001")
                .DDOL("9F3704")
                .tacDefault("DC4000A800")
                .tacOnline("DC4004F800")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(10000)
                .onlinePinCap(true)
                .maxTargetPer(80)
                .targetPer(80)
                .threshold(100)
                .build();
        aidEntityList.add(appVisa);

        AidEntity appVisa1= AidEntity.builder()
                .AID("A0000000032010")
                .selFlag(0)
                .appVersion("0001")
                .DDOL("9F3704")
                .tacDefault("DC4000A800")
                .tacOnline("DC4004F800")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(10000)
                .onlinePinCap(true)
                .maxTargetPer(80)
                .targetPer(80)
                .threshold(100)
                .build();
        aidEntityList.add(appVisa1);



        AidEntity appJcb= AidEntity.builder()
                .AID("A0000000651010")
                .selFlag(0)
                .appVersion("0001")
                .DDOL("9F3704")
                .tacDefault("FC6024A800")
                .tacOnline("FC60ACF800")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(10000)
                .onlinePinCap(true)
                .maxTargetPer(80)
                .build();
        aidEntityList.add(appJcb);



        AidEntity appCupDebit = new AidEntity.Builder()
                .AID("A000000333010101")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9F3704")
                .tacDefault("D84000A800")
                .tacOnline("D84004F800")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(0)
                .onlinePinCap(true)
                .maxTargetPer(99)
                .build();


        aidEntityList.add(appCupDebit);

        AidEntity appCupCredit = new AidEntity.Builder()
                .AID("A000000333010102")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9F3704")
                .tacDefault("D84000A800")
                .tacOnline("D84004F800")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(0)
                .onlinePinCap(true)
                .maxTargetPer(99)
                .build();
        aidEntityList.add(appCupCredit);

        AidEntity appCupQuasiCredit = new AidEntity.Builder()
                .AID("A000000333010103")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9F3704")
                .tacDefault("D84000A800")
                .tacOnline("D84004F800")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .rdCtlsTransLimit(10000)
                .rdVisaTransLimit(10000)
                .floorLimit(0)
                .onlinePinCap(true)
                .maxTargetPer(99)
                .build();
        aidEntityList.add(appCupQuasiCredit);


        //Addition AID from elkanah
        AidEntity appelkanahCredit1 = new AidEntity.Builder()
                .AID("A000000333010102")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9F3704")
                .tacDefault("FC78FCF8F0")
                .tacOnline("FC78FCF8F0")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(5)
                .build();
        aidEntityList.add(appelkanahCredit1);

        AidEntity appelkanahCredit2 = new AidEntity.Builder()
                .AID("A000000333010101")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9F3704")
                .tacDefault("FC78FCF8F0")
                .tacOnline("FC78FCF8F0")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(5)
                .build();
        aidEntityList.add(appelkanahCredit2);

        AidEntity appelkanahCredit3 = new AidEntity.Builder()
                .AID("A000000333010103")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9F3704")
                .tacDefault("FC78FCF8F0")
                .tacOnline("FC78FCF8F0")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(5)
                .build();
        aidEntityList.add(appelkanahCredit3);

        AidEntity appelkanahCredit4 = new AidEntity.Builder()
                .AID("A000000333010106")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9F3704")
                .tacDefault("FC78FCF8F0")
                .tacOnline("FC78FCF8F0")
                .tacDenial("0010000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(5)
                .build();
        aidEntityList.add(appelkanahCredit4);

        AidEntity appelkanahCredit5 = new AidEntity.Builder()
                .AID("A0000003710001")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9f3704")
                .tacDefault("DC4000A800")
                .tacOnline("DC4004F800")
                .tacDenial("0000000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(0)
                .build();
        aidEntityList.add(appelkanahCredit5);


        AidEntity appelkanahCredit6 = new AidEntity.Builder()
                .AID("A0000000043060")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9f3704")
                .tacDefault("FC50ACA000")
                .tacOnline("FC50ACF800")
                .tacDenial("0000000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(0)
                .build();
        aidEntityList.add(appelkanahCredit6);

        AidEntity appelkanahCredit7 = new AidEntity.Builder()
                .AID("A0000000041010")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9f3704")
                .tacDefault("FC50ACA000")
                .tacOnline("FC50ACF800")
                .tacDenial("0000000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(0)
                .build();
        aidEntityList.add(appelkanahCredit7);

        AidEntity appelkanahCredit8 = new AidEntity.Builder()
                .AID("A0000000046000")
                .selFlag(0)
                .appVersion("0020")
                .DDOL("9f3704")
                .tacDefault("FC50ACA000")
                .tacOnline("FC50ACF800")
                .tacDenial("0000000000")
                .rdCtlsFloorLimit(0)
                .rdCtlsCvmLimit(0)
                .floorLimit(0)
                .build();
        aidEntityList.add(appelkanahCredit8);


        AidEntity appelkanahCredit9 = new AidEntity.Builder()
                .AID("A0000000031010")
                .selFlag(0)
                .appVersion("008C")
                .DDOL("9f3704")
                .tacDefault("DC4000A800")
                .tacOnline("DC4004F800")
                .tacDenial("0010000000")
                .build();
        aidEntityList.add(appelkanahCredit9);

       /* AidEntity appelkanahCredit10 = new AidEntity.Builder()
                .AID("A0000000031010")
                .build();
        aidEntityList.add(appelkanahCredit10);

        AidEntity appelkanahCredit11 = new AidEntity.Builder()
                .AID("A0000000032010")
                .build();
        aidEntityList.add(appelkanahCredit11);

        AidEntity appelkanahCredit12 = new AidEntity.Builder()
                .AID("A0000000032020")
                .build();
        aidEntityList.add(appelkanahCredit12);

        AidEntity appelkanahCredit13 = new AidEntity.Builder()
                .AID("A000000003101001")
                .build();
        aidEntityList.add(appelkanahCredit13);

        AidEntity appelkanahCredit14 = new AidEntity.Builder()
                .AID("A000000003101002")
                .build();
        aidEntityList.add(appelkanahCredit14);

        AidEntity appelkanahCredit15 = new AidEntity.Builder()
                .AID("A000000003101003")
                .build();
        aidEntityList.add(appelkanahCredit15);

        AidEntity appelkanahCredit16 = new AidEntity.Builder()
                .AID("A000000003101004")
                .build();
        aidEntityList.add(appelkanahCredit16);

        AidEntity appelkanahCredit17 = new AidEntity.Builder()
                .AID("A000000003101005")
                .build();
        aidEntityList.add(appelkanahCredit17);

        AidEntity appelkanahCredit18 = new AidEntity.Builder()
                .AID("A0000003330101")
                .build();
        aidEntityList.add(appelkanahCredit18);*/
        return aidEntityList;


    }

    private static List<CapkEntity> generateAmexProductionCapks(){
        List<CapkEntity> capkEntityList =new ArrayList<>();
        // Amex Production Capk
        CapkEntity capkAmex0x0e = CapkEntity.builder()
                .RID("A000000025")
                .capkIndex(0x0e)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("AA94A8C6DAD24F9BA56A27C09B01020819568B81A026BE9FD0A3416CA9A71166ED5084ED91CED47DD457DB7E6CBCD53E560BC5DF48ABC380993B6D549F5196CFA77DFB20A0296188E969A2772E8C4141665F8BB2516BA2C7B5FC91F8DA04E8D512EB0F6411516FB86FC021CE7E969DA94D33937909A53A57F907C40C22009DA7532CB3BE509AE173B39AD6A01BA5BB85")
                .exponent("03")
                .checkSum("A7266ABAE64B42A3668851191D49856E17F8FBCD")
                .build();
        capkEntityList.add(capkAmex0x0e);

        CapkEntity capkAmex0x0f = CapkEntity.builder()
                .RID("A000000025")
                .capkIndex(0x0e)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("C8D5AC27A5E1FB89978C7C6479AF993AB3800EB243996FBB2AE26B67B23AC482C4B746005A51AFA7D2D83E894F591A2357B30F85B85627FF15DA12290F70F05766552BA11AD34B7109FA49DE29DCB0109670875A17EA95549E92347B948AA1F045756DE56B707E3863E59A6CBE99C1272EF65FB66CBB4CFF070F36029DD76218B21242645B51CA752AF37E70BE1A84FF31079DC0048E928883EC4FADD497A719385C2BBBEBC5A66AA5E5655D18034EC5")
                .exponent("03")
                .checkSum("5A0454618287E944E25FB862B1C5D4A10D4CD5E0")
                .build();
        capkEntityList.add(capkAmex0x0f);

        CapkEntity capkAmex0x10 = CapkEntity.builder()
                .RID("A000000025")
                .capkIndex(0x10)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("CF98DFEDB3D3727965EE7797723355E0751C81D2D3DF4D18EBAB9FB9D49F38C8C4A826B99DC9DEA3F01043D4BF22AC3550E2962A59639B1332156422F788B9C16D40135EFD1BA94147750575E636B6EBC618734C91C1D1BF3EDC2A46A43901668E0FFC136774080E888044F6A1E65DC9AAA8928DACBEB0DB55EA3514686C6A732CEF55EE27CF877F110652694A0E3484C855D882AE191674E25C296205BBB599455176FDD7BBC549F27BA5FE35336F7E29E68D783973199436633C67EE5A680F05160ED12D1665EC83D1997F10FD05BBDBF9433E8F797AEE3E9F02A34228ACE927ABE62B8B9281AD08D3DF5C7379685045D7BA5FCDE58637")
                .exponent("03")
                .checkSum("C729CF2FD262394ABC4CC173506502446AA9B9FD")
                .build();
        capkEntityList.add(capkAmex0x10);

        return capkEntityList;


    }


    private static List<CapkEntity> generateMasterProductionCapks() {
        List<CapkEntity> capkEntityList =new ArrayList<>();
        // MasterCard Production Capk
        CapkEntity capkMaster0x00 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x00)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("9E15214212F6308ACA78B80BD986AC287516846C8D548A9ED0A42E7D997C902C3E122D1B9DC30995F4E25C75DD7EE0A0CE293B8CC02B977278EF256D761194924764942FE714FA02E4D57F282BA3B2B62C9E38EF6517823F2CA831BDDF6D363D")
                .exponent("03")
                .checkSum("8BB99ADDF7B560110955014505FB6B5F8308CE27")
                .build();
        capkEntityList.add(capkMaster0x00);

        CapkEntity capkMaster0x01 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x01)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("D2010716C9FB5264D8C91A14F4F32F8981EE954F20087ED77CDC5868431728D3637C632CCF2718A4F5D92EA8AB166AB992D2DE24E9FBDC7CAB9729401E91C502D72B39F6866F5C098B1243B132AFEE65F5036E168323116338F8040834B98725")
                .exponent("03")
                .checkSum("EA950DD4234FEB7C900C0BE817F64DE66EEEF7C4")
                .build();
        capkEntityList.add(capkMaster0x01);

        CapkEntity capkMaster0x02 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x02)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("CF4264E1702D34CA897D1F9B66C5D63691EACC612C8F147116BB22D0C463495BD5BA70FB153848895220B8ADEEC3E7BAB31EA22C1DC9972FA027D54265BEBF0AE3A23A8A09187F21C856607B98BDA6FC908116816C502B3E58A145254EEFEE2A3335110224028B67809DCB8058E24895")
                .exponent("03")
                .checkSum("AF1CC1FD1C1BC9BCA07E78DA6CBA2163F169CBB7")
                .build();
        capkEntityList.add(capkMaster0x02);

        CapkEntity capkMaster0x03 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x03)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("C2490747FE17EB0584C88D47B1602704150ADC88C5B998BD59CE043EDEBF0FFEE3093AC7956AD3B6AD4554C6DE19A178D6DA295BE15D5220645E3C8131666FA4BE5B84FE131EA44B039307638B9E74A8C42564F892A64DF1CB15712B736E3374F1BBB6819371602D8970E97B900793C7C2A89A4A1649A59BE680574DD0B60145")
                .exponent("03")
                .checkSum("5ADDF21D09278661141179CBEFF272EA384B13BB")
                .build();
        capkEntityList.add(capkMaster0x03);

        CapkEntity capkMaster0x04 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x04)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("A6DA428387A502D7DDFB7A74D3F412BE762627197B25435B7A81716A700157DDD06F7CC99D6CA28C2470527E2C03616B9C59217357C2674F583B3BA5C7DCF2838692D023E3562420B4615C439CA97C44DC9A249CFCE7B3BFB22F68228C3AF13329AA4A613CF8DD853502373D62E49AB256D2BC17120E54AEDCED6D96A4287ACC5C04677D4A5A320DB8BEE2F775E5FEC5")
                .exponent("03")
                .checkSum("381A035DA58B482EE2AF75F4C3F2CA469BA4AA6C")
                .build();
        capkEntityList.add(capkMaster0x04);

        CapkEntity capkMaster0x05 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x05)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("B8048ABC30C90D976336543E3FD7091C8FE4800DF820ED55E7E94813ED00555B573FECA3D84AF6131A651D66CFF4284FB13B635EDD0EE40176D8BF04B7FD1C7BACF9AC7327DFAA8AA72D10DB3B8E70B2DDD811CB4196525EA386ACC33C0D9D4575916469C4E4F53E8E1C912CC618CB22DDE7C3568E90022E6BBA770202E4522A2DD623D180E215BD1D1507FE3DC90CA310D27B3EFCCD8F83DE3052CAD1E48938C68D095AAC91B5F37E28BB49EC7ED597")
                .exponent("03")
                .checkSum("EBFA0D5D06D8CE702DA3EAE890701D45E274C845")
                .build();
        capkEntityList.add(capkMaster0x05);


        CapkEntity capkMaster0x06 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x06)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("CB26FC830B43785B2BCE37C81ED334622F9622F4C89AAE641046B2353433883F307FB7C974162DA72F7A4EC75D9D657336865B8D3023D3D645667625C9A07A6B7A137CF0C64198AE38FC238006FB2603F41F4F3BB9DA1347270F2F5D8C606E420958C5F7D50A71DE30142F70DE468889B5E3A08695B938A50FC980393A9CBCE44AD2D64F630BB33AD3F5F5FD495D31F37818C1D94071342E07F1BEC2194F6035BA5DED3936500EB82DFDA6E8AFB655B1EF3D0D7EBF86B66DD9F29F6B1D324FE8B26CE38AB2013DD13F611E7A594D675C4432350EA244CC34F3873CBA06592987A1D7E852ADC22EF5A2EE28132031E48F74037E3B34AB747F")
                .exponent("03")
                .checkSum("F910A1504D5FFB793D94F3B500765E1ABCAD72D9")
                .build();
        capkEntityList.add(capkMaster0x06);

        return capkEntityList;
    }

    private static List<CapkEntity> generateVisaProductionCapks() {
        List<CapkEntity> capkEntityList =new ArrayList<>();
        // Visa Production Capk
        CapkEntity capkVisa0x01 = CapkEntity.builder()
                .RID("A000000003")
                .capkIndex(0x01)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("C696034213D7D8546984579D1D0F0EA519CFF8DEFFC429354CF3A871A6F7183F1228DA5C7470C055387100CB935A712C4E2864DF5D64BA93FE7E63E71F25B1E5F5298575EBE1C63AA617706917911DC2A75AC28B251C7EF40F2365912490B939BCA2124A30A28F54402C34AECA331AB67E1E79B285DD5771B5D9FF79EA630B75")
                .exponent("03")
                .checkSum("D34A6A776011C7E7CE3AEC5F03AD2F8CFC5503CC")
                .build();
        capkEntityList.add(capkVisa0x01);

        CapkEntity capkVisa0x07 = CapkEntity.builder()
                .RID("A000000003")
                .capkIndex(0x07)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("A89F25A56FA6DA258C8CA8B40427D927B4A1EB4D7EA326BBB12F97DED70AE5E4480FC9C5E8A972177110A1CC318D06D2F8F5C4844AC5FA79A4DC470BB11ED635699C17081B90F1B984F12E92C1C529276D8AF8EC7F28492097D8CD5BECEA16FE4088F6CFAB4A1B42328A1B996F9278B0B7E3311CA5EF856C2F888474B83612A82E4E00D0CD4069A6783140433D50725F")
                .exponent("03")
                .checkSum("B4BC56CC4E88324932CBC643D6898F6FE593B172")
                .build();
        capkEntityList.add(capkVisa0x07);

        CapkEntity capkVisa0x08 = CapkEntity.builder()
                .RID("A000000003")
                .capkIndex(0x08)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("D9FD6ED75D51D0E30664BD157023EAA1FFA871E4DA65672B863D255E81E137A51DE4F72BCC9E44ACE12127F87E263D3AF9DD9CF35CA4A7B01E907000BA85D24954C2FCA3074825DDD4C0C8F186CB020F683E02F2DEAD3969133F06F7845166ACEB57CA0FC2603445469811D293BFEFBAFAB57631B3DD91E796BF850A25012F1AE38F05AA5C4D6D03B1DC2E568612785938BBC9B3CD3A910C1DA55A5A9218ACE0F7A21287752682F15832A678D6E1ED0B")
                .exponent("03")
                .checkSum("20D213126955DE205ADC2FD2822BD22DE21CF9A8")
                .build();
        capkEntityList.add(capkVisa0x08);

        CapkEntity capkVisa0x09 = CapkEntity.builder()
                .RID("A000000003")
                .capkIndex(0x09)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("9D912248DE0A4E39C1A7DDE3F6D2588992C1A4095AFBD1824D1BA74847F2BC4926D2EFD904B4B54954CD189A54C5D1179654F8F9B0D2AB5F0357EB642FEDA95D3912C6576945FAB897E7062CAA44A4AA06B8FE6E3DBA18AF6AE3738E30429EE9BE03427C9D64F695FA8CAB4BFE376853EA34AD1D76BFCAD15908C077FFE6DC5521ECEF5D278A96E26F57359FFAEDA19434B937F1AD999DC5C41EB11935B44C18100E857F431A4A5A6BB65114F174C2D7B59FDF237D6BB1DD0916E644D709DED56481477C75D95CDD68254615F7740EC07F330AC5D67BCD75BF23D28A140826C026DBDE971A37CD3EF9B8DF644AC385010501EFC6509D7A41")
                .exponent("03")
                .checkSum("1FF80A40173F52D7D27E0F26A146A1C8CCB29046")
                .build();
        capkEntityList.add(capkVisa0x09);

        //Additional caps from elkanah

        CapkEntity capkVisa0x10 = CapkEntity.builder()
                .RID("A000000003")
                .capkIndex(0x08)
                .modul("D9FD6ED75D51D0E30664BD157023EAA1FFA871E4DA65672B863D255E81E137A51DE4F72BCC9E44ACE12127F87E263D3AF9DD9CF35CA4A7B01E907000BA85D24954C2FCA3074825DDD4C0C8F186CB020F683E02F2DEAD3969133F06F7845166ACEB57CA0FC2603445469811D293BFEFBAFAB57631B3DD91E796BF850A25012F1AE38F05AA5C4D6D03B1DC2E568612785938BBC9B3CD3A910C1DA55A5A9218ACE0F7A21287752682F15832A678D6E1ED0B")
                .exponent("03")
                .checkSum("20D213126955DE205ADC2FD2822BD22DE21CF9A8")
                .build();
        capkEntityList.add(capkVisa0x10);

        CapkEntity capkVisa0x11 = CapkEntity.builder()
                .RID("A000000003")
                .capkIndex(0x09)
                .modul("9D912248DE0A4E39C1A7DDE3F6D2588992C1A4095AFBD1824D1BA74847F2BC4926D2EFD904B4B54954CD189A54C5D1179654F8F9B0D2AB5F0357EB642FEDA95D3912C6576945FAB897E7062CAA44A4AA06B8FE6E3DBA18AF6AE3738E30429EE9BE03427C9D64F695FA8CAB4BFE376853EA34AD1D76BFCAD15908C077FFE6DC5521ECEF5D278A96E26F57359FFAEDA19434B937F1AD999DC5C41EB11935B44C18100E857F431A4A5A6BB65114F174C2D7B59FDF237D6BB1DD0916E644D709DED56481477C75D95CDD68254615F7740EC07F330AC5D67BCD75BF23D28A140826C026DBDE971A37CD3EF9B8DF644AC385010501EFC6509D7A41")
                .exponent("03")
                .checkSum("1FF80A40173F52D7D27E0F26A146A1C8CCB29046")
                .build();
        capkEntityList.add(capkVisa0x11);

        CapkEntity capkVisa0x12 = CapkEntity.builder()
                .RID("A000000003")
                .capkIndex(0x99)
                .modul("AB79FCC9520896967E776E64444E5DCDD6E13611874F3985722520425295EEA4BD0C2781DE7F31CD3D041F565F747306EED62954B17EDABA3A6C5B85A1DE1BEB9A34141AF38FCF8279C9DEA0D5A6710D08DB4124F041945587E20359BAB47B7575AD94262D4B25F264AF33DEDCF28E09615E937DE32EDC03C54445FE7E382777")
                .exponent("03")
                .checkSum("4ABFFD6B1C51212D05552E431C5B17007D2F5E6D")
                .build();
        capkEntityList.add(capkVisa0x12);

        CapkEntity capkVisa0x13 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x05)
                .modul("B8048ABC30C90D976336543E3FD7091C8FE4800DF820ED55E7E94813ED00555B573FECA3D84AF6131A651D66CFF4284FB13B635EDD0EE40176D8BF04B7FD1C7BACF9AC7327DFAA8AA72D10DB3B8E70B2DDD811CB4196525EA386ACC33C0D9D4575916469C4E4F53E8E1C912CC618CB22DDE7C3568E90022E6BBA770202E4522A2DD623D180E215BD1D1507FE3DC90CA310D27B3EFCCD8F83DE3052CAD1E48938C68D095AAC91B5F37E28BB49EC7ED597")
                .exponent("03")
                .checkSum("EBFA0D5D06D8CE702DA3EAE890701D45E274C845")
                .build();
        capkEntityList.add(capkVisa0x13);

        CapkEntity capkVisa0x14 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x06)
                .modul("CB26FC830B43785B2BCE37C81ED334622F9622F4C89AAE641046B2353433883F307FB7C974162DA72F7A4EC75D9D657336865B8D3023D3D645667625C9A07A6B7A137CF0C64198AE38FC238006FB2603F41F4F3BB9DA1347270F2F5D8C606E420958C5F7D50A71DE30142F70DE468889B5E3A08695B938A50FC980393A9CBCE44AD2D64F630BB33AD3F5F5FD495D31F37818C1D94071342E07F1BEC2194F6035BA5DED3936500EB82DFDA6E8AFB655B1EF3D0D7EBF86B66DD9F29F6B1D324FE8B26CE38AB2013DD13F611E7A594D675C4432350EA244CC34F3873CBA06592987A1D7E852ADC22EF5A2EE28132031E48F74037E3B34AB747F")
                .exponent("03")
                .checkSum("F910A1504D5FFB793D94F3B500765E1ABCAD72D9")
                .build();
        capkEntityList.add(capkVisa0x14);

        CapkEntity capkVisa0x15 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x00)
                .modul("9C6BE5ADB10B4BE3DCE2099B4B210672B89656EBA091204F613ECC623BEDC9C6D77B660E8BAEEA7F7CE30F1B153879A4E36459343D1FE47ACDBD41FCD710030C2BA1D9461597982C6E1BDD08554B726F5EFF7913CE59E79E357295C321E26D0B8BE270A9442345C753E2AA2ACFC9D30850602FE6CAC00C6DDF6B8D9D9B4879B2826B042A07F0E5AE526A3D3C4D22C72B9EAA52EED8893866F866387AC05A1399")
                .exponent("03")
                .checkSum("EC0A59D35D19F031E9E8CBEC56DB80E22B1DE130")
                .build();
        capkEntityList.add(capkVisa0x15);

        CapkEntity capkVisa0x16 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x02)
                .modul("A99A6D3E071889ED9E3A0C391C69B0B804FC160B2B4BDD570C92DD5A0F45F53E8621F7C96C40224266735E1EE1B3C06238AE35046320FD8E81F8CEB3F8B4C97B940930A3AC5E790086DAD41A6A4F5117BA1CE2438A51AC053EB002AED866D2C458FD73359021A12029A0C043045C11664FE0219EC63C10BF2155BB2784609A106421D45163799738C1C30909BB6C6FE52BBB76397B9740CE064A613FF8411185F08842A423EAD20EDFFBFF1CD6C3FE0C9821479199C26D8572CC8AFFF087A9C3")
                .exponent("03")
                .checkSum("33408B96C814742AD73536C72F0926E4471E8E47")
                .build();
        capkEntityList.add(capkVisa0x16);

        CapkEntity capkVisa0x17 = CapkEntity.builder()
                .RID("A000000004")
                .capkIndex(0x04)
                .modul("A6DA428387A502D7DDFB7A74D3F412BE762627197B25435B7A81716A700157DDD06F7CC99D6CA28C2470527E2C03616B9C59217357C2674F583B3BA5C7DCF2838692D023E3562420B4615C439CA97C44DC9A249CFCE7B3BFB22F68228C3AF13329AA4A613CF8DD853502373D62E49AB256D2BC17120E54AEDCED6D96A4287ACC5C04677D4A5A320DB8BEE2F775E5FEC5")
                .exponent("03")
                .checkSum("381A035DA58B482EE2AF75F4C3F2CA469BA4AA6C")
                .build();
        capkEntityList.add(capkVisa0x17);

        return capkEntityList;
    }



    private static List<CapkEntity> generateJcbLiveCapks(){
        List<CapkEntity> capkEntityList =new ArrayList<>();

        CapkEntity capkJcb0x10 = CapkEntity.builder()
                .RID("A000000065")
                .capkIndex(0x10)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("99B63464EE0B4957E4FD23BF923D12B61469B8FFF8814346B2ED6A780F8988EA9CF0433BC1E655F05EFA66D0C98098F25B659D7A25B8478A36E489760D071F54CDF7416948ED733D816349DA2AADDA227EE45936203CBF628CD033AABA5E5A6E4AE37FBACB4611B4113ED427529C636F6C3304F8ABDD6D9AD660516AE87F7F2DDF1D2FA44C164727E56BBC9BA23C0285")
                .exponent("03")
                .checkSum("C75E5210CBE6E8F0594A0F1911B07418CADB5BAB")
                .build();
        capkEntityList.add(capkJcb0x10);

        CapkEntity capkJcb0x12 = CapkEntity.builder()
                .RID("A000000065")
                .capkIndex(0x12)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("ADF05CD4C5B490B087C3467B0F3043750438848461288BFEFD6198DD576DC3AD7A7CFA07DBA128C247A8EAB30DC3A30B02FCD7F1C8167965463626FEFF8AB1AA61A4B9AEF09EE12B009842A1ABA01ADB4A2B170668781EC92B60F605FD12B2B2A6F1FE734BE510F60DC5D189E401451B62B4E06851EC20EBFF4522AACC2E9CDC89BC5D8CDE5D633CFD77220FF6BBD4A9B441473CC3C6FEFC8D13E57C3DE97E1269FA19F655215B23563ED1D1860D8681")
                .exponent("03")
                .checkSum("874B379B7F607DC1CAF87A19E400B6A9E25163E8")
                .build();
        capkEntityList.add(capkJcb0x12);

        CapkEntity capkJcb0x14 = CapkEntity.builder()
                .RID("A000000065")
                .capkIndex(0x14)
                .arithInd(0x01)
                .hashInd(0x01)
                .expDate("211231")
                .modul("AEED55B9EE00E1ECEB045F61D2DA9A66AB637B43FB5CDBDB22A2FBB25BE061E937E38244EE5132F530144A3F268907D8FD648863F5A96FED7E42089E93457ADC0E1BC89C58A0DB72675FBC47FEE9FF33C16ADE6D341936B06B6A6F5EF6F66A4EDD981DF75DA8399C3053F430ECA342437C23AF423A211AC9F58EAF09B0F837DE9D86C7109DB1646561AA5AF0289AF5514AC64BC2D9D36A179BB8A7971E2BFA03A9E4B847FD3D63524D43A0E8003547B94A8A75E519DF3177D0A60BC0B4BAB1EA59A2CBB4D2D62354E926E9C7D3BE4181E81BA60F8285A896D17DA8C3242481B6C405769A39D547C74ED9FF95A70A796046B5EFF36682DC29")
                .exponent("03")
                .checkSum("C0D15F6CD957E491DB56DCDD1CA87A03EBE06B7B")
                .build();
        capkEntityList.add(capkJcb0x14);

        return capkEntityList;

    }




}

