package opcenter.Opcenter3WayBuyOffLabel

import de.znt.camstar.custom.service.TI3WaybuyOffLabelTxnRequest
import de.znt.camstar.custom.service.dto.TI3WaybuyOffLabelTxnRequestDto
import de.znt.pac.DeoConstant
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.services.camstar.CCamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This DEO is used to submit the 3 way buyoff label txn.<br/>
<b></b>
''')
class Opcenter3WayBuyOffLabel_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService camstarService

    @DeoBinding
    MessageManager messageManager

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute(result="Map")
    public LinkedHashMap execute()
    {
        def request = new TI3WaybuyOffLabelTxnRequest()
        def box2DLabel = parameters.get( DeoConstant.PARAM_BOX_2DLABEL)
        if (box2DLabel != null) {
            request.getInputData().setBox2DLabel((String) box2DLabel)
        }
        def boxChildLotSummary2DLabel = parameters.get(DeoConstant.PARAM_BOX_CHILD_LOT_SUMMARY_2D_LABEL)
        if (boxChildLotSummary2DLabel != null) {
            request.getInputData().setBoxChildLotSummary2DLabel((String) boxChildLotSummary2DLabel)
        }
        def boxQty = parameters.get(DeoConstant.PARAM_BOX_QTY)
        if (boxQty != null) {
            request.getInputData().setBoxQty((String) boxQty)
        }
        def boxSAPLPN = parameters.get(DeoConstant.PARAM_BOX_SAP_LPN)
        if (boxSAPLPN != null) {
            request.getInputData().setBoxSAPLPN((String) boxSAPLPN)
        }
        def boxSMSLotId = parameters.get(DeoConstant.PARAM_BOX_SMS_LOT_ID)
        if (boxSMSLotId != null) {
            request.getInputData().setBoxSMSLotId((String) boxSMSLotId)
        }
        def boxSTCWithID = parameters.get(DeoConstant.PARAM_BOX_STC_WITH_ID)
        if (boxSTCWithID != null) {
            request.getInputData().setBoxSTCWithID((String) boxSTCWithID)
        }
        def childSummaryBoxSTCWithID = parameters.get(DeoConstant.PARAM_CHILD_SUMMARY_BOX_STC_WITH_ID)
        if (childSummaryBoxSTCWithID != null) {
            request.getInputData().setChildSummaryBoxSTCWithID((String) childSummaryBoxSTCWithID)
        }
        def container = parameters.get(DeoConstant.PARAM_CONTAINER)
        if (container != null) {
            request.getInputData().getContainer().setName((String) container)
        }
        def customerBoxSTCWithID = parameters.get(DeoConstant.PARAM_CUSTOMER_BOX_STC_WITH_ID)
        if (customerBoxSTCWithID != null) {
            request.getInputData().setCustomerBoxSTCWithID((String) customerBoxSTCWithID)
        }
        def employee = parameters.get(DeoConstant.PARAM_EMPLOYEE)
        if (employee != null) {
            request.getInputData().getEmployee().setName((String) employee)
        }
        def factory = parameters.get(DeoConstant.PARAM_FACTORY)
        if (factory != null) {
            request.getInputData().getFactory().setName((String) factory)
        }
        def lotInFormOf = parameters.get(DeoConstant.PARAM_LOT_IN_FORM_OF)
        if (lotInFormOf != null) {
            request.getInputData().setLotInFormOf((String) lotInFormOf)
        }
        def noofSet = parameters.get(DeoConstant.PARAM_NO_OF_SET)
        if (noofSet != null) {
            request.getInputData().setNoofSet((String) noofSet)
        }
        def packingOwner = parameters.get(DeoConstant.PARAM_PACKING_OWNER)
        if (packingOwner != null) {
            request.getInputData().setPackingOwner((String) packingOwner)
        }
        def reelPerBox = parameters.get(DeoConstant.PARAM_REEL_PER_BOX)
        if (reelPerBox != null) {
            request.getInputData().setReelPerBox((String) reelPerBox)
        }
        def smsLot = parameters.get(DeoConstant.PARAM_SMS_LOT)
        if (smsLot != null) {
            request.getInputData().setSMSLot((String) smsLot)
        }
        Map<String, Object> packLabelDetailsParam = (Map<String, Object>) parameters.get(DeoConstant.PARAM_PACK_LABEL_DETAILS)
        if (packLabelDetailsParam != null) {
            int i = 1
            while (packLabelDetailsParam.get(DeoConstant.PARAM_PACK_LABEL_DETAILS + i) != null) {
                Map<String, Object> detailMap = (Map<String, Object>) packLabelDetailsParam.get(DeoConstant.PARAM_PACK_LABEL_DETAILS + i)
                def packLabelDetails = request.getInputData().initTI3WayPackLabelDetails().addTI3WayPackLabelDetailsItem()
                def childSummary2DLabel = detailMap.get(DeoConstant.PARAM_CHILD_SUMMARY_2D_LABEL)
                if (childSummary2DLabel != null) {
                    packLabelDetails.setCHILDSUMMARY2DLABEL((String) childSummary2DLabel)
                }
                def childSummarySTCWithID = detailMap.get(DeoConstant.PARAM_CHILD_SUMMARY_STC_WITH_ID)
                if (childSummarySTCWithID != null) {
                    packLabelDetails.setChildSummarySTCWithID((String) childSummarySTCWithID)
                }
                def customer2DLabel = detailMap.get(DeoConstant.PARAM_CUSTOMER_2D_LABEL)
                if (customer2DLabel != null) {
                    packLabelDetails.setCUSTOMER2DLABEL((String) customer2DLabel)
                }
                def customerSTCWithID = detailMap.get(DeoConstant.PARAM_CUSTOMER_STC_WITH_ID)
                if (customerSTCWithID != null) {
                    packLabelDetails.setCustomerSTCWithID((String) customerSTCWithID)
                }
                def mbb2DLabel = detailMap.get(DeoConstant.PARAM_MBB_2D_LABEL)
                if (mbb2DLabel != null) {
                    packLabelDetails.setMBB2DLabel((String) mbb2DLabel)
                }
                def mbbChildLotSummary2DLabel = detailMap.get(DeoConstant.PARAM_MBB_CHILD_LOT_SUMMARY_2D_LABEL)
                if (mbbChildLotSummary2DLabel != null) {
                    packLabelDetails.setMBBChildLotSummary2DLabel((String) mbbChildLotSummary2DLabel)
                }
                def mbbChildSummarySTCWithID = detailMap.get(DeoConstant.PARAM_MBB_CHILD_SUMMARY_STC_WITH_ID)
                if (mbbChildSummarySTCWithID != null) {
                    packLabelDetails.setMBBChildSummarySTCWithID((String) mbbChildSummarySTCWithID)
                }
                def mbbCustomer2DLabel = detailMap.get(DeoConstant.PARAM_MBB_CUSTOMER_2D_LABEL)
                if (mbbCustomer2DLabel != null) {
                    packLabelDetails.setMBBCustomer2DLabel((String) mbbCustomer2DLabel)
                }
                def mbbCustomerSTCWithID = detailMap.get(DeoConstant.PARAM_MBB_CUSTOMER_STC_WITH_ID)
                if (mbbCustomerSTCWithID != null) {
                    packLabelDetails.setMBBCustomerSTCWithID((String) mbbCustomerSTCWithID)
                }
                def mbbQty = detailMap.get(DeoConstant.PARAM_MBB_QTY)
                if (mbbQty != null) {
                    packLabelDetails.setMBBQty((String) mbbQty)
                }
                def mbbSAPLPN = detailMap.get(DeoConstant.PARAM_MBB_SAP_LPN)
                if (mbbSAPLPN != null) {
                    packLabelDetails.setMBBSAPLPN((String) mbbSAPLPN)
                }
                def mbbSMSLotID = detailMap.get(DeoConstant.PARAM_MBB_SMS_LOT_ID)
                if (mbbSMSLotID != null) {
                    packLabelDetails.setMBBSMSLotID((String) mbbSMSLotID)
                }
                def mbbSTCWithID = detailMap.get(DeoConstant.PARAM_MBB_STC_WITH_ID)
                if (mbbSTCWithID != null) {
                    packLabelDetails.setMBBSTCWithID((String) mbbSTCWithID)
                }
                def esdLot = detailMap.get(DeoConstant.PARAM_ESD_LOT)
                if (esdLot != null) {
                    packLabelDetails.setESDLOT((String) esdLot)
                }
                def railQty = detailMap.get(DeoConstant.PARAM_RAIL_QTY)
                if (railQty != null) {
                    packLabelDetails.setRailQty((String) railQty)
                }
                def sapLPN = detailMap.get(DeoConstant.PARAM_SAP_LPN)
                if (sapLPN != null) {
                    packLabelDetails.setSAPLPN((String) sapLPN)
                }
                def smsLotID = detailMap.get(DeoConstant.PARAM_SMS_LOT_ID)
                if (smsLotID != null) {
                    packLabelDetails.setSMSLotID((String) smsLotID)
                }
                def stcWithID = detailMap.get(DeoConstant.PARAM_STC_WITH_ID)
                if (stcWithID != null) {
                    packLabelDetails.setSTCWithID((String) stcWithID)
                }
                def ti2DLabel = detailMap.get(DeoConstant.PARAM_TI_2D_LABEL)
                if (ti2DLabel != null) {
                    packLabelDetails.setTI2DLabel((String) ti2DLabel)
                }
                def tiPackLabelBuyOffState = detailMap.get(DeoConstant.PARAM_TI_PACK_LABEL_BUY_OFF_STATE)
                if (tiPackLabelBuyOffState != null) {
                    packLabelDetails.setTIPackLabelBuyOffState((String) tiPackLabelBuyOffState)
                }
                i++
            }
        }
        def packLabelBuyOffState = parameters.get(DeoConstant.PARAM_TI_PACK_LABEL_BUY_OFF_STATE)
        if (packLabelBuyOffState != null) {
            request.getInputData().setTIPackLabelBuyOffState((String) packLabelBuyOffState)
        }
        def response = camstarService.send3WaybuyOffLabel(request)
        def results = new LinkedHashMap()
        if (!response.isSuccessful()) {
            String errorDescription = response.getExceptionData().getErrorDescription()
            results.put(DeoConstant.PARAM_RESPONSE, "FAIL")
            logger.error(errorDescription)
            messageManager.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
        else {
            results.put(DeoConstant.PARAM_RESPONSE, "PASS")
        }
        return results
    }
}