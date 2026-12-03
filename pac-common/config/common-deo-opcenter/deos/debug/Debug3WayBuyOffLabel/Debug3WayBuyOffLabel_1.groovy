package debug.Debug3WayBuyOffLabel

import de.znt.pac.DeoConstant
import de.znt.ti.scenario.TiOutbound_OPCENTER
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This DEO is used to test the 3 way buyoff label txn.<br/>
<b></b>
''')
class Debug3WayBuyOffLabel_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoExecute
    public void execute()
    {
        def label2D4 = "[)>|06|P|1PLM2990T-15/NOPB|6P|2PA|Q452|V0033317|1T9926892ZBB|4WTKY|D1649|31T206|20LCUA|21LUSA|22LCU6|23LMYS|EG3|3Z3/260C/168HR;//;022717|L1520|7K|N04||"

        def parameters = new LinkedHashMap<String, Object>()
        parameters.put(DeoConstant.PARAM_BOX_2DLABEL,                    label2D4)
        parameters.put(DeoConstant.PARAM_BOX_CHILD_LOT_SUMMARY_2D_LABEL, label2D4)
        parameters.put(DeoConstant.PARAM_BOX_QTY,                        "452")
        parameters.put(DeoConstant.PARAM_BOX_SAP_LPN,                    "LM2990T-15/NOPB")
        parameters.put(DeoConstant.PARAM_BOX_SMS_LOT_ID,                 "206")
        parameters.put(DeoConstant.PARAM_BOX_STC_WITH_ID,                "9926892ZBB04")
        parameters.put(DeoConstant.PARAM_CHILD_SUMMARY_BOX_STC_WITH_ID,  "9926892ZBB04")
        parameters.put(DeoConstant.PARAM_CONTAINER,                      "PM5818L019")
        parameters.put(DeoConstant.PARAM_CUSTOMER_BOX_STC_WITH_ID,       "9926892ZBB04")
        parameters.put(DeoConstant.PARAM_EMPLOYEE,                       "A0509516")
        parameters.put(DeoConstant.PARAM_FACTORY,                        "TIEM-BP")
        parameters.put(DeoConstant.PARAM_LOT_IN_FORM_OF,                 "Tube/Tray")
        parameters.put(DeoConstant.PARAM_NO_OF_SET,                      "2")
        parameters.put(DeoConstant.PARAM_PACKING_OWNER,                  "Standard Pack")
        parameters.put(DeoConstant.PARAM_REEL_PER_BOX,                   "2")
        parameters.put(DeoConstant.PARAM_SMS_LOT,                        "206")

        def label2D1 = "[)>|06|P|1PLM2990T-15/NOPB|6P|2PA|Q452|V0033317|1T9926892ZBB|4WTKY|D1649|31T206|20LCUA|21LUSA|22LCU6|23LMYS|EG3|3Z3/260C/168HR;//;022717|L1520|7K|N01||"
        def detail1 = new LinkedHashMap<String, Object>()
        detail1.put(DeoConstant.PARAM_CHILD_SUMMARY_2D_LABEL,        label2D1)
        detail1.put(DeoConstant.PARAM_CHILD_SUMMARY_STC_WITH_ID,     "9926892ZBB01")
        detail1.put(DeoConstant.PARAM_CUSTOMER_2D_LABEL,             label2D1)
        detail1.put(DeoConstant.PARAM_CUSTOMER_STC_WITH_ID,          "9926892ZBB01")
        detail1.put(DeoConstant.PARAM_ESD_LOT,                       "LE4197K019R008")
        detail1.put(DeoConstant.PARAM_RAIL_QTY,                      "452")
        detail1.put(DeoConstant.PARAM_SAP_LPN,                       "LM2990T-15/NOPB")
        detail1.put(DeoConstant.PARAM_SMS_LOT_ID,                    "206")
        detail1.put(DeoConstant.PARAM_STC_WITH_ID,                   "9926892ZBB01")
        detail1.put(DeoConstant.PARAM_TI_2D_LABEL,                   label2D1)
        detail1.put(DeoConstant.PARAM_TI_PACK_LABEL_BUY_OFF_STATE,   "7")

        def label2D2 = "[)>|06|P|1PLM2990T-15/NOPB|6P|2PA|Q452|V0033317|1T9926892ZBB|4WTKY|D1649|31T206|20LCUA|21LUSA|22LCU6|23LMYS|EG3|3Z3/260C/168HR;//;022717|L1520|7K|N02||"
        def detail2 = new LinkedHashMap<String, Object>()
        detail2.put(DeoConstant.PARAM_CHILD_SUMMARY_2D_LABEL,        label2D2)
        detail2.put(DeoConstant.PARAM_CHILD_SUMMARY_STC_WITH_ID,     "9926892ZBB02")
        detail2.put(DeoConstant.PARAM_CUSTOMER_2D_LABEL,             label2D2)
        detail2.put(DeoConstant.PARAM_CUSTOMER_STC_WITH_ID,          "9926892ZBB02")
        detail2.put(DeoConstant.PARAM_ESD_LOT,                       "LE4197K019R009")
        detail2.put(DeoConstant.PARAM_RAIL_QTY,                      "452")
        detail2.put(DeoConstant.PARAM_SAP_LPN,                       "LM2990T-15/NOPB")
        detail2.put(DeoConstant.PARAM_SMS_LOT_ID,                    "206")
        detail2.put(DeoConstant.PARAM_STC_WITH_ID,                   "9926892ZBB02")
        detail2.put(DeoConstant.PARAM_TI_2D_LABEL,                   label2D2)
        detail2.put(DeoConstant.PARAM_TI_PACK_LABEL_BUY_OFF_STATE,   "7")

        def packLabelDetailsParam = new LinkedHashMap<String, Object>()
        packLabelDetailsParam.put(DeoConstant.PARAM_PACK_LABEL_DETAILS + 1, (Object) detail1)
        packLabelDetailsParam.put(DeoConstant.PARAM_PACK_LABEL_DETAILS + 2, (Object) detail2)
        parameters.put(DeoConstant.PARAM_PACK_LABEL_DETAILS, (Object) packLabelDetailsParam)

        tiOutbound.handle3WayBuyoffLabel(parameters)
    }
}
