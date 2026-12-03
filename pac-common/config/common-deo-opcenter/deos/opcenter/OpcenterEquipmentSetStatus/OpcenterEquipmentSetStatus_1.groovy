/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package opcenter.OpcenterEquipmentSetStatus

import de.znt.camstar.semisuite.service.dto.EquipmentSetStatusRequest
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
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
This DEO makes an API call to the external Opcenter service to change the status of equipment.<br/><br/>
It constructs an <b>EquipmentSetStatusRequest</b> with status code. 
The operator ID is then set in the request input data.
The response from the Opcenter service is processed accordingly.
''')
class OpcenterEquipmentSetStatus_1
{
    public static final String SERVICE_TYPE = "EquipmentSetStatus"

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
        def statusCode = parameters.get(DeoConstant.PARAM_STATE) as String
        def comment = parameters.get(DeoConstant.PARAM_COMMENT) as String
        def equipmentId = parameters.get(DeoConstant.PARAM_EQUIPMENT_ID) as String
        if (equipmentId == null)
        {
            equipmentId = equipment.getSystemId()
        }
        def request = new EquipmentSetStatusRequest(SERVICE_TYPE, equipmentId, statusCode)
        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTEREQUIPMENTSTATECHANGE_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        request.getInputData().setEmployee(operatorId)
        if (comment != null && comment.length() > 0)
        {
            request.getInputData().setComments(comment)
        }
        def response = camstarService.equipmentSetStatus(request)
        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg())
        messageManager.addMessage(message)
    }
}