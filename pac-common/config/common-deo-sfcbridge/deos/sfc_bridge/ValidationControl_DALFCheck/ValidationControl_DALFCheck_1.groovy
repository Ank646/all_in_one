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

package sfc_bridge.ValidationControl_DALFCheck

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sfcbridge.SfcBridgeConstant
import de.znt.services.sfcbridge.SfcBridgeService
import de.znt.services.sfcbridge.operation.GetDALFCheckRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes a POST call to the SFC Bridge service to validate a DALF 2D strip ID.<br/><br/>
It constructs a <b>GetDALFCheckRequest</b> with lot, eq, and stripId parameters.
The response is processed to extract the validation result, message, validationPlugin, and version.
These values are then stored in a result map and returned for further use.
''')
class ValidationControl_DALFCheck_1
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
        def lot     = parameters.get("lot")
        def eq      = parameters.get("eq")
        def stripId = parameters.get("stripId")

        def request = new GetDALFCheckRequest()
        request.setLot(lot as String)
        request.setEq(eq as String)
        request.setStripId(stripId as String)
        request.generateResourcePath()

        def response = sfcBridgeService.handleDALFCheck(request)
        def result = new HashMap<String, Object>()

        result.put("isSuccessful", response.isSuccessful())

        if (response.isSuccessful() && response.getValidateDetail() != null)
        {
            def detail = response.getValidateDetail()
            result.put(SfcBridgeConstant.RESULT, detail.isResult())
            result.put(SfcBridgeConstant.MESSAGE, detail.getMessage())
            result.put(SfcBridgeConstant.DATA, detail.getData())
            result.put(SfcBridgeConstant.VALIDATION_PLUGIN, detail.getValidationPlugin())
            result.put(SfcBridgeConstant.VERSION, detail.getVersion())
        }
        else
        {
            result.put("errorMessage", response.getErrorMessage())
        }

        return result
    }
}
