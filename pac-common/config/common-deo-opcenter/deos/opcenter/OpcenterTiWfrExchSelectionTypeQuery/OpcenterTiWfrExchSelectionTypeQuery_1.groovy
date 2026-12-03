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

package opcenter.OpcenterTiWfrExchSelectionTypeQuery

import de.znt.camstar.custom.service.TiWfrExchQueryRequest
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to query wafer exchange selection types for a given container ID.<br/><br/>
It constructs a <b>TIWfrExchSelectionTypeRequest</b> object with the input data, specifically the container ID. The DEO sends this request to Opcenter to retrieve selection type information.  
The DEO processes the response data to extract the selection values and their corresponding labels, storing them in a map for further use.
''')
class OpcenterTiWfrExchSelectionTypeQuery_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    MessageManager messageManager

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute(result = "SelectionTypes")
    public Map execute()
    {
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String

        def request = new TiWfrExchQueryRequest()
        request.getPerform().setEventName("ResolveSelectionId")
        request.getInputData().setSelectionId(containerId)
        request.getRequestData().initSelectionType();
        def response = cCamstarService.sendTiWfrExchQuery(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def selectionType = responseData.getSelectionType()
        def selectionValuesEx = selectionType.getSelectionValuesEx()
        def recordSet = selectionValuesEx.getRecordSet()
        def items = recordSet.getRecordSetItems()
        def result = new HashMap<String, String>()
        items.forEachRemaining {item ->
            {
                result.put(item.getValue(), item.getLabel())
            }
        }

        return result
    }
}