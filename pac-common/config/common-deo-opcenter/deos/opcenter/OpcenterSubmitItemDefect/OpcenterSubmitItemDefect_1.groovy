/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package opcenter.OpcenterSubmitItemDefect

import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessRequest
import de.znt.camstar.dto.base.CsParameter
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.OpcenterConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to handle lot rejects in process.<br/><br/>
It constructs a <b>TiLotRejectsInProcessRequest</b> and sends the request to Opcenter. 
The DEO checks the WIP flag of the container to determine if the service type should be set to `MES_SERVICE_TYPE_LOT_REJECTS_POST_PROCESS`. 
The DEO iterates over the lot rejects list in the container, adding each item's reject details, including wafer scribe number, loss reason, defect quantity, reject category, and wafer reject type. 
If the reject type is LOCATION, it adds additional coordinates (X, Y, Z).
If the response is not successful, an error message is retrieved from the response exception data, and a <b>DeoExecutionException</b> is thrown.
''')
class OpcenterSubmitItemDefect_1
{

    public static final String PROCESS_TYPE = "ProcessType"
    public static final String __NAME       = "__name"
    public static final String NORMAL       = "NORMAL"
    public static final String LOCATION     = "LOCATION"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CCamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute(input = ["TiContainer"])
    public void execute(TiContainer container)
    {
        def lotItemRequest;
        def wipFlag = container.getWIPFlag()

        def useLotReject = container.getPropertyContainer().getBoolean("UseLotReject", false)
        if (wipFlag.equals("MoveOut"))
        {
            if (useLotReject)
            {
                lotItemRequest = new TiLotRejectsInProcessRequest(container.getId(), "", true, true)
                lotItemRequest.setServiceType(OpcenterConstant.MES_SERVICE_TYPE_LOT_REJECTS)
            }
            else
            {
                lotItemRequest = new TiLotRejectsInProcessRequest(container.getId(), "", true)
                lotItemRequest.setServiceType(OpcenterConstant.MES_SERVICE_TYPE_LOT_REJECTS_POST_PROCESS)

                def wIPStatus = container.getWIPStatus()
                if (wIPStatus.equals("RELEASED"))
                {
//                    def parameter = lotItemRequest.getInputData().initChildParameter("IsDispose", true)
//                    parameter.setValue(Boolean.toString(true))

                    lotItemRequest.setServiceType(OpcenterConstant.MES_SERVICE_TYPE_LOT_REJECTS_DISPOSE)
                }
            }
        }
        else
        {
            lotItemRequest = new TiLotRejectsInProcessRequest(container.getId(), equipment.getSystemId(), true)
        }

        def getDetails = lotItemRequest.getInputData().getDetails()

        def itemRejectsList = container.getLotRejects();

        for (def itemReject in itemRejectsList)
        {
            def defectType = itemReject.getWaferRejectsType()
            def item = getDetails.addDetailsItem()
            if (itemReject.getWaferScribeNumber().trim().length() > 0)
            {
                item.setWaferScribeNumber(itemReject.getWaferScribeNumber())
            }
            else
            {
                item.setWaferScribeNumber(itemReject.getId())
            }
            item.setLossReason(itemReject.getLossReason())
            item.setWaferRejectsQty(Integer.toString(itemReject.getDefectQty()))
            item.setRejectCategory(itemReject.getRejectCategory())
            item.setWaferRejectsType(defectType)
            item.setYieldOffWafer(Boolean.toString(itemReject.isYieldOffWafer()))

            if (defectType == LOCATION)
            {
                item.setWaferRejectsXLocation(Integer.toString(itemReject.getWaferRejectsXLocation()))
                item.setWaferRejectsYLocation(Integer.toString(itemReject.getWaferRejectsYLocation()))
                item.setWaferRejectsZLocation(Integer.toString(itemReject.getWaferRejectsZLocation()))
            }

            if (useLotReject)
            {
                item.removeParameter("BonusBackRejectQty")
                item.removeParameter("DefectQty")
                item.removeParameter("InvalidRejectQty")
                item.removeParameter("RejectQty")
                item.removeParameter("ReworkableRejectQty")
                item.removeParameter("UnidentifiableRejectQty")
                item.removeParameter("ValidRejectQty")
                item.removeParameter("WaferRejectsType")
                item.removeParameter("WaferRejectsXLocation")
                item.removeParameter("WaferRejectsYLocation")
                item.removeParameter("WaferRejectsZLocation")
                item.removeParameter("YieldOffWafer")
            }
        }

//        logger.warn("Check Point: " + lotItemRequest.toXmlString())
//        return;
        def response = camstarService.tiLotRejectsInProcessResponse(lotItemRequest as TiLotRejectsInProcessRequest)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), container)
        messageManager.addMessage(message)
    }
}