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

package opcenter.OpcenterSubmitAdhocWipData

import de.znt.camstar.semisuite.service.dto.AdhocWIPDataRequest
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
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to submit adhoc WIP data.<br/><br/>
It constructs an <b>AdhocWIPDataRequest</b> and sends the request to Opcenter. 
If the response is not successful, an error message is retrieved from the response exception data, logged, and a <b>DeoExecutionException</b> is thrown.
''')
class OpcenterSubmitAdhocWipData_1
{

    public static final String EQUIPMENT           = "Equipment"
    public static final String WIP_DATA_SETUP_NAME = "WipDataSetupName"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CamstarService")
    private CamstarService camstarService

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        TiEquipmentWrapper tiEquipment = new TiEquipmentWrapper(equipment)

        def request = new AdhocWIPDataRequest()
        request.getInputData().setObjectType(EQUIPMENT)
        request.getInputData().setObjectName(equipment.getSystemId())
        request.getInputData().setEmployee(tiEquipment.getOperatorId())
        request.getInputData().setWIPDataSetup(parameters.get(WIP_DATA_SETUP_NAME) as String)
        //        def detailsItem = request.getInputData().getDetails().addDetailsItem()

        Map<String, Object> params = parameters.get(DeoConstant.PARAM_WIP_DATA_ITEM) as Map<String, Object>
        for (Map.Entry<String, Object> entry : params.entrySet())
        {
            String key = entry.getKey()
            String value = entry.getValue() as String

            def detailsItem = request.getInputData().getDetails().addDetailsItem()
            detailsItem.setWIPDataName(key)
            detailsItem.setWIPDataValue(value)
        }

        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERSUBMITADHOCWIPDATA_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        request.getInputData().setEmployee(operatorId)

        def response = camstarService.sendAdhocWipData(request)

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