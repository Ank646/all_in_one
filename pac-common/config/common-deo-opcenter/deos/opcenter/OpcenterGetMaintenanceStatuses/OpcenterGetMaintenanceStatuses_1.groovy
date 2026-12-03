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

package opcenter.OpcenterGetMaintenanceStatuses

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
If the response is successful, it returns the list of maintenance records found in Opcenter.
If the response is unsuccessful, it logs the error and throws a <b>DeoExecutionException</b> with the error description.
''')
class OpcenterGetMaintenanceStatuses_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "EquipmentId")
    String equipmentId = ""

    @DeoExecute(result="MaintenanceRecords")
    public List<Map<String, Object>> execute()
    {
        def request = new GetMaintenanceStatusesRequest(equipmentId.length() > 0 ? equipmentId : null)
        def response = camstarService.getMaintenanceStatuses(request)

        List<Map<String, Object>> maintenanceRecords = new ArrayList<>()
        def responseData = response.getResponseData()
        responseData.getMaintenanceStatus().getSelectionValuesEx().getRecordSet().getRecordSetItems().forEachRemaining {
            Map<String, Object> maintenanceRecord = new HashMap<String, Object>()
            maintenanceRecord.put("Due", it.getDue())
            maintenanceRecord.put("PastDue", it.getPastDue())
            maintenanceRecord.put("Warning", it.getWarning())
            maintenanceRecord.put("Completed", it.getCompleted())
            maintenanceRecord.put("Availability", it.getAvailability())
            maintenanceRecord.put("MaintenanceState", it.getMaintenanceState())
            maintenanceRecord.put("MaintenanceType", it.getMaintenanceType())
            maintenanceRecord.put("NextDateLimit", it.getNextDateLimit())
            maintenanceRecord.put("NextDateWarning", it.getNextDateWarning())
            maintenanceRecord.put("NextDateDue", it.getNextDateDue())
            maintenanceRecord.put("NextDateDueGMT", it.getNextDateDueGMT())
            maintenanceRecord.put("NextDateLimitGMT", it.getNextDateLimitGMT())
            maintenanceRecord.put("NextDateWarningGMT", it.getNextDateWarningGMT())
            maintenanceRecord.put("MaintenanceClass", it.getMaintenanceClass())
            maintenanceRecord.put("MaintenanceReq", it.getMaintenanceReq())
            maintenanceRecord.put("NextThruputQtyDue", it.getNextThruputQtyDue())
            maintenanceRecord.put("NextThruputQtyLimit", it.getNextThruputQtyLimit())
            maintenanceRecord.put("NextThruputQtyWarning", it.getNextThruputQtyWarning())
            maintenanceRecord.put("ThruputQty", it.getThruputQty())
            maintenanceRecord.put("NextThruputQty2Due", it.getNextThruputQty2Due())
            maintenanceRecord.put("NextThruputQty2Limit", it.getNextThruputQty2Limit())
            maintenanceRecord.put("NextThruputQty2Warning", it.getNextThruputQty2Warning())
            maintenanceRecord.put("ThruputQty2", it.getThruputQty2())
            maintenanceRecord.put("ResourceName", it.getResourceName())
            maintenanceRecord.put("ResourceStatusCode", it.getResourceStatusCode())
            maintenanceRecord.put("MaintenanceReqName", it.getMaintenanceReqName())
            maintenanceRecord.put("MaintenanceReqRev", it.getMaintenanceReqRev())
            maintenanceRecord.put("ss_NextUsageCountDue", it.getSsNextUsageCountDue())
            maintenanceRecord.put("ss_NextUsageCountLimit", it.getSsNextUsageCountLimit())
            maintenanceRecord.put("ss_NextUsageCountWarning", it.getSsNextUsageCountWarning())
            maintenanceRecord.put("ss_UsageCount", it.getSsUsageCount())
            maintenanceRecord.put("ss_NextDateDelay", it.getSsNextDateDelay())
            maintenanceRecord.put("ss_NextDateDelayGMT", it.getSsNextDateDelayGMT())
            maintenanceRecord.put("ss_NextQty2Delay", it.getSsNextQty2Delay())
            maintenanceRecord.put("ss_NextQtyDelay", it.getSsNextQtyDelay())
            maintenanceRecord.put("ss_NextUsageCountDelay", it.getSsNextUsageCountDelay())
            maintenanceRecord.put("ss_IsWaived", it.getSsIsWaived())

            maintenanceRecords.add(maintenanceRecord)
        }
        return maintenanceRecords
    }
}