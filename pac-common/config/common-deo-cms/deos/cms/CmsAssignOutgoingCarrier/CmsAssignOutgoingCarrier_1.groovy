/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

package cms.CmsAssignOutgoingCarrier

import com.fasterxml.jackson.databind.ObjectMapper
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.cms.CmsConstant
import de.znt.services.cms.CmsService
import de.znt.services.cms.operation.AssignOutgoingCarrierRequest
import de.znt.services.cms.operation.AssignOutgoingCarrierRequest.CarrierInfo
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external CMS service to assign outgoing carriers.<br/><br/>
It constructs an <b>AssignOutgoingCarrierRequest</b> with parameters such as tool ID, employee ID, facility, lot ID, and carrier list.
The response is processed to determine success or failure based on the reply code.
The result is stored in a result map and returned for further use.
''')
class CmsAssignOutgoingCarrier_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CmsService")
    CmsService cmsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def apiCommand = parameters.get(CmsConstant.API_COMMAND)
        def toolId = parameters.get(CmsConstant.TOOL_ID)
        def logpoint = parameters.get(CmsConstant.LOGPOINT)
        def employeeId = parameters.get(CmsConstant.EMPLOYEE_ID)
        def facility = parameters.get(CmsConstant.FACILITY)
        def retainPrevCarrierLoc = parameters.get(CmsConstant.RETAIN_PREV_CARRIER_LOC)
        def lotId = parameters.get(CmsConstant.LOT_ID) as List<String>
        def carrierList = parameters.get(CmsConstant.CARRIER_LIST) as List<Map<String, String>>

        logger.info("Executing CmsAssignOutgoingCarrier for toolId: ${toolId}, employeeId: ${employeeId}")

        def request = new AssignOutgoingCarrierRequest()
        request.setApiCommand(apiCommand ? apiCommand as String : "assignOutgoingCarrier")
        request.setToolId(toolId as String)
        request.setLogpoint(logpoint as String)
        request.setEmployeeId(employeeId as String)
        request.setFacility(facility as String)
        request.setRetainPrevCarrierLoc(retainPrevCarrierLoc as String)
        request.setLotId(lotId)

        // Convert carrier list to CarrierInfo objects
        List<CarrierInfo> carrierInfoList = carrierList.collect { carrierMap ->
            new CarrierInfo(
                carrierMap.get(CmsConstant.SUPER_CARRIER_ID) as String,
                carrierMap.get(CmsConstant.CARRIER_ID) as String
            )
        }
        request.setCarrierList(carrierInfoList)

        request.generateResourcePath()

        // Create JSON request body
        def objectMapper = new ObjectMapper()
        def requestBody = new HashMap<String, Object>()
        requestBody.put(CmsConstant.API_COMMAND, request.getApiCommand())
        requestBody.put(CmsConstant.TOOL_ID, toolId)
        requestBody.put(CmsConstant.LOGPOINT, logpoint)
        requestBody.put(CmsConstant.EMPLOYEE_ID, employeeId)
        requestBody.put(CmsConstant.FACILITY, facility)
        requestBody.put(CmsConstant.RETAIN_PREV_CARRIER_LOC, retainPrevCarrierLoc)
        requestBody.put(CmsConstant.LOT_ID, lotId)
        requestBody.put(CmsConstant.CARRIER_LIST, carrierList)

        request.setRequestBody(objectMapper.writeValueAsString(requestBody))

        // Call service
        def response = cmsService.assignOutgoingCarrier(request)

        // Build result map
        def result = new HashMap<String, Object>()
        result.put(CmsConstant.IS_SUCCESSFUL, response.isSuccessful())

        if (response.isSuccessful())
        {
            result.put(CmsConstant.MSG_REPLY, response.getMsgReply())
            result.put(CmsConstant.STATUS_MSG_REPLY, response.getStatusMsgReply())
            result.put(CmsConstant.REPLY, response.getReply())
            result.put(CmsConstant.COMMENT, response.getComment())
            result.put(CmsConstant.COMMAND, response.getCommand())
            logger.info("CmsAssignOutgoingCarrier succeeded: ${response.getComment()}")
        }
        else
        {
            result.put(CmsConstant.ERROR_MESSAGE, response.getErrorMessage())
            logger.error("CmsAssignOutgoingCarrier failed: ${response.getErrorMessage()}")
        }

        return result
    }
}
