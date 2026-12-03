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

package opcenter.OpcenterLotCountVariance

import de.znt.camstar.custom.service.LotCountVarianceRequest
import de.znt.camstar.custom.service.dto.QueryLotCountVarianceResponseDto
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
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterLotCountVariance_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoBinding
    MessageManager messageManager

    @DeoExecute
    public void execute()
    {
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)
        List<QueryLotCountVarianceResponseDto.ResponseData.LotWafers.LotWafersItem> lotWafersItemsList = parameters.get("LotWafers") as List<QueryLotCountVarianceResponseDto.ResponseData.LotWafers.LotWafersItem>

        if (lotWafersItemsList.size() > 0)
        {
            def request = new LotCountVarianceRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().setProcessType("NORMAL")
            request.getInputData().setSelectionId(containerId as String)
            request.getInputData().setVarianceReason("Others")
            request.getInputData().setVarianceApprovedBy("-")
            request.getInputData().setComments("Lot count variance executed by PAC")
            request.getInputData().setTaskContainer(containerId as String)
            def wafersDetails = request.getInputData().initWafersDetails()
            lotWafersItemsList.forEach {item ->
                {
                    def wafersDetailsItem = wafersDetails.addWafersDetailsItem()
                    wafersDetailsItem.setWaferScribeNumber(item.getWaferScribeNumber())
                    wafersDetailsItem.setVarianceQty(item.getNDPW())
                }
            }
            request.getPerform().setEventName("GetWIPMsgs")
            def response = cCamstarService.sendLotCountVariance(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else
        {
            logger.info("Lot count variance is not needed.")
        }
    }
}