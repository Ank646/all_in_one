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

package opcenter.OpcenterIsEquipmentPastDueMaintenance

import de.znt.camstar.semisuite.service.dto.GetMaintenanceStatusesRequest
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to check for the maintenance records.<br/><br/>
It constructs a <b>GetMaintenanceStatusesRequest</b> and sends the request to Opcenter. 
If the response is successful, it checks and return if there is any past due maintenance record.
If the response is unsuccessful, it logs the error and throws a <b>DeoExecutionException</b> with the error description.
''')
class OpcenterIsEquipmentPastDueMaintenance_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "EquipmentId")
    String equipmentId = ""

    @DeoExecute(result="isPastDue")
    public Boolean execute()
    {
        def request = new GetMaintenanceStatusesRequest(equipmentId.length() > 0 ? equipmentId : null)
        def response = camstarService.getMaintenanceStatuses(request)

        def isPastDue = false
        def responseData = response.getResponseData()
        responseData.getMaintenanceStatus().getSelectionValuesEx().getRecordSet().getRecordSetItems().forEachRemaining {

            if (it.getPastDue().toUpperCase().equals("TRUE"))
            {
                isPastDue = true
            }
        }
        return isPastDue
    }
}