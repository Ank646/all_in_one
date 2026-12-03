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

package opcenter.OpcenterTiStartSchedulePlan

import de.znt.camstar.custom.service.TiStartSchedulePlanRequest
import de.znt.camstar.custom.service.dto.TiStartSchedulePlanRequestDto
import de.znt.pac.DeoConstant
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
This DEO makes an API call to the external Opcenter service to start a scheduled plan for wafer exchanger operation.<br/><br/>
It constructs a <b>TiStartSchedulePlanRequest</b> with the provided schedule plan instance ID, selected lot wafers, and summary lot wafers.  
The DEO iterates over the selected lot wafers and summary lot wafers, setting their respective attributes in the request.
''')
class OpcenterTiStartSchedulePlan_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    MessageManager messageManager

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute
    public void execute()
    {
        def schedulePlanInstanceId = parameters.get(DeoConstant.PARAM_SCHEDULE_PLAN_INSTANCE_ID) as String
        def selectedLotWafers = parameters.get(DeoConstant.PARAM_SELECTED_LOT_WAFERS) as List<TiStartSchedulePlanRequestDto.InputData.SelectedLotWafers.SelectedLotWafersItem>
        def summaryLotWafers = parameters.get(DeoConstant.PARAM_SUMMARY_LOT_WAFERS) as List<TiStartSchedulePlanRequestDto.InputData.SummaryLotWafers.SummaryLotWafersItem>

        def request = new TiStartSchedulePlanRequest()
        request.getInputData().setSchedulePlanInstanceId(schedulePlanInstanceId)

        selectedLotWafers.each {it ->
            def selectedLotWafersItem = request.getInputData().getSelectedLotWafers().addSelectedLotWafersItem()
            if (it.getInventoryId().length() > 0)
            {
                selectedLotWafersItem.setInventoryId(it.getInventoryId())
            }
            if (it.getNDPW().length() > 0)
            {
                selectedLotWafersItem.setNDPW(it.getNDPW())
            }
            if (it.getTIWaferIdentified().length() > 0)
            {
                selectedLotWafersItem.setTIWaferIdentified(it.getTIWaferIdentified())
            }
            if (it.getWaferNumber().length() > 0)
            {
                selectedLotWafersItem.setWaferNumber(it.getWaferNumber())
            }
            if (it.getWaferScribeNumber().length() > 0)
            {
                selectedLotWafersItem.setWaferScribeNumber(it.getWaferScribeNumber())
            }
        }

        summaryLotWafers.each {it ->
            def summaryLotWafersItem = request.getInputData().getSummaryLotWafers().addSummaryLotWafersItem()
            if (it.getNDPW().length() > 0)
            {
                summaryLotWafersItem.setNDPW(it.getNDPW())
            }
            if (it.getWaferNumber().length() > 0)
            {
                summaryLotWafersItem.setWaferNumber(it.getWaferNumber())
            }
        }

        def response = cCamstarService.sendTiStartSchedulePlan(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg())
        messageManager.addMessage(message)
    }
}