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

package sfc_bridge.ValidationControl_Validate

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sfcbridge.SfcBridgeService
import de.znt.services.sfcbridge.SfcBridgeConstant
import de.znt.services.sfcbridge.operation.ValidateControlRequest
import de.znt.services.sfcbridge.operation.schema.ValidateDetail
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SFC Bridge service for validation control.<br/><br/>
It constructs a <b>ValidateControlRequest</b> with parameters such as lots, logpoint, operation, opn, tool, operatorId, rtdArea, scope, and currentJob.
The response is processed to extract validation result and details.
These values are then stored in a result map and returned for further use.
''')
class ValidationControl_Validate_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SfcBridgeService")
    SfcBridgeService sfcBridgeService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def lots = parameters.get(SfcBridgeConstant.LOTS)
        def logpoint = parameters.get(SfcBridgeConstant.LOGPOINT)
        def operation = parameters.get(SfcBridgeConstant.OPERATION)
        def opn = parameters.get(SfcBridgeConstant.OPN)
        def tool = parameters.get(SfcBridgeConstant.TOOL)
        def operatorId = parameters.get(SfcBridgeConstant.OPERATOR_ID)
        def rtdArea = parameters.get(SfcBridgeConstant.RTDAREA)
        def scope = parameters.get(SfcBridgeConstant.SCOPE)
        def currentJob = parameters.get(SfcBridgeConstant.CURRENT_JOB)
        def mcmPairLot1 = parameters.get(SfcBridgeConstant.MCM_PAIR_LOT_1)
        def mcmPairLot2 = parameters.get(SfcBridgeConstant.MCM_PAIR_LOT_2)

        def request = new ValidateControlRequest()
        request.setLots(lots as List<String>)
        request.setLogpoint(logpoint as String)
        request.setOperation(operation as String)
        request.setOpn(opn as String)
        request.setTool(tool as String)
        request.setOperatorId(operatorId as String)
        request.setRtdArea(rtdArea as String)
        request.setScope(scope as String)
        request.setMcmPairLot1(mcmPairLot1 as String)
        request.setMcmPairLot2(mcmPairLot2 as String)
        request.setCurrentJob(currentJob as List<ValidateControlRequest.CurrentJob>)
        request.generateResourcePath()

        def response = sfcBridgeService.validateControl(request)
        def result = new HashMap<String, Object>()

        result.put("isSuccessful", response.isSuccessful())

        if (response.getValidationResult() != null)
        {
            def validationResultMap = new HashMap<String, Object>()
            validationResultMap.put(SfcBridgeConstant.RESULT, response.getValidationResult().isResult())

            if (response.getValidationResult().getDetails() != null)
            {
                def detailsList = new ArrayList<Map<String, Object>>()
                response.getValidationResult().getDetails().each { ValidateDetail detail ->
                    def detailMap = new HashMap<String, Object>()
                    detailMap.put(SfcBridgeConstant.DATA, detail.getData())
                    detailMap.put(SfcBridgeConstant.MESSAGE, detail.getMessage())
                    detailMap.put(SfcBridgeConstant.RESULT, detail.isResult())
                    detailMap.put(SfcBridgeConstant.VALIDATION_PLUGIN, detail.getValidationPlugin())
                    detailMap.put(SfcBridgeConstant.VERSION, detail.getVersion())
                    detailsList.add(detailMap)
                }
                validationResultMap.put(SfcBridgeConstant.DETAILS, detailsList)
            }

            result.put(SfcBridgeConstant.VALIDATION_RESULT, validationResultMap)
        }

        if (!response.isSuccessful())
        {
            result.put("errorMessage", response.getErrorMessage())
        }

        return result
    }
}