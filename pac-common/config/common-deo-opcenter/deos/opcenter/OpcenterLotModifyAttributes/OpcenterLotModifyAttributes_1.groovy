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

package opcenter.OpcenterLotModifyAttributes

import de.znt.camstar.semisuite.service.dto.LotModifyAttrsRequest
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
class OpcenterLotModifyAttributes_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    MessageManager messageManager

    @DeoBinding
    Map parameters

    @DeoExecute
    public void execute()
    {
        def params = parameters.get(DeoConstant.PARAM_PARAMETERS) as Map
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)
        def comment = parameters.get(DeoConstant.PARAM_COMMENT)

        def request = new LotModifyAttrsRequest()
        request.getInputData().setApplyToChildLots("False")
        request.getInputData().setSelectionId(containerId as String)
        request.getInputData().setContainer(containerId as String)
        request.getInputData().setComments(comment as String)

        params.entrySet().each {param ->
            {
                def key = param.getKey()
                def value = param.getValue()

                def attribute = request.getInputData().getServiceAttrsDetails().addServiceAttrsDetailsItem()
                attribute.setAttributeName(key as String)
                attribute.setAttributeValue(value as String)
            }
        }

        def response = cCamstarService.lotModifyAttributes(request)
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
}