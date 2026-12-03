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

package opcenter.OpcenterAdjustEquipmentUsage

import de.znt.camstar.custom.service.TIEquipmentThruputIncreaseRequest
import de.znt.camstar.custom.service.TIEquipmentUsageAdjustRequest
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
This DEO makes an API call to the external Opcenter service to adjust / increment the usage for a given equipment.<br/><br/>
It constructs a <b>TIEquipmentUsageAdjustRequest</b> and sends the request to Opcenter. 
If the response is unsuccessful, it logs the error and throws a <b>DeoExecutionException</b> with the error description.
''')
class OpcenterAdjustEquipmentUsage_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CCamstarService")
    private CCamstarService camstarService

    @DeoExecute(input = ["EquipmentId", "MaintenanceReq", "IncrementUsage", "UsageCountAdjust"])
    public void execute(String equipmentId, String maintenanceReq, Boolean incrementUsage, Double usageCountAdjust)
    {
        def request = new TIEquipmentUsageAdjustRequest(equipmentId, maintenanceReq, incrementUsage, usageCountAdjust)
        def response = camstarService.adjustEquipmentUsage(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), equipmentId)
//        messageManager.addMessage(message)
    }
}