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

package cms.CmsCarrierCheckIn

import com.fasterxml.jackson.databind.ObjectMapper
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.cms.CmsConstant
import de.znt.services.cms.CmsService
import de.znt.services.cms.operation.CarrierCheckInRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external CMS service to check in a carrier at a location.<br/><br/>
It constructs a <b>CarrierCheckInRequest</b> with parameters such as employee ID, location, and carrier ID.
The response is processed to determine success or failure.
The result is stored in a result map and returned for further use.
''')
class CmsCarrierCheckIn_1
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
        def empId = parameters.get(CmsConstant.EMP_ID)
        def location = parameters.get(CmsConstant.LOCATION)
        def carrierId = parameters.get(CmsConstant.CARRIER_ID)

        def request = new CarrierCheckInRequest()
        request.setEmpId(empId as String)
        request.setLocation(location as String)
        request.setCarrierId(carrierId as String)
        request.generateResourcePath()

        def objectMapper = new ObjectMapper()
        def requestBody = new HashMap<String, Object>()
        requestBody.put(CmsConstant.EMP_ID, empId)
        requestBody.put(CmsConstant.LOCATION, location)
        requestBody.put(CmsConstant.CARRIER_ID, carrierId)
        request.setRequestBody(objectMapper.writeValueAsString(requestBody))

        def response = cmsService.carrierCheckIn(request)
        def result = new HashMap<String, Object>()

        result.put(CmsConstant.IS_SUCCESSFUL, response.isSuccessful())

        if (!response.isSuccessful())
        {
            result.put(CmsConstant.ERROR_MESSAGE, response.getErrorMessage())
        }

        return result
    }
}
