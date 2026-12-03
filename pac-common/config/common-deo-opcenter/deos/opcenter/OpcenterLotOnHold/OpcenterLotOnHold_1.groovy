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

package opcenter.OpcenterLotOnHold

import de.znt.camstar.semisuite.service.dto.LotHoldRequest
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.Message
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to place a lot on hold.<br/><br/>
It constructs a <b>LotHoldRequest</b> and sends the request to Opcenter. 
If the response is unsuccessful, it logs the error and throws a <b>DeoExecutionException</b> with the error description.
''')
class OpcenterLotOnHold_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        def container = parameters.get(DeoConstant.PARAM_CONTAINER) as String
        def reason = parameters.get(DeoConstant.PARAM_REASON) as String
        def comment = parameters.get(DeoConstant.PARAM_COMMENT) as String

        def request = new LotHoldRequest(container, reason)
        request.getInputData().setComments(comment)
        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERLOTONHOLD_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        request.getInputData().setEmployee(operatorId)
        def response = camstarService.lotHold(request)

        def responseData = response.getResponseData()
        if (responseData.getCompletionMsg() != null && responseData.getCompletionMsg().length() > 0)
        {
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), container)
            messageManager.addMessage(message)
        }
        else
        {
            def message = "[" + container + "] Failed to put lot on hold."
            messageManager.addMessage(messageManager.createMessage(Message.Level.Error, message))
        }
    }
}