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

package rms.RmsRequestBatchUpdateRecipeBodyList

import de.znt.pac.RMSRecipeConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.rms.jmsparser.common.BatchUpdateRecipeBody
import de.znt.rms.jmsparser.parserclass.inbound.request.BatchUpdateRecipeBodyListRequest
import de.znt.services.rms.TiRmsService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external RMS service to batch update recipe bodies.<br/><br/>
It constructs a <b>BatchUpdateRecipeBodyListRequest</b> with a parameter such as batch update recipe body list. 
The status response is stored in a result map and returned for further use.
''')
class RmsRequestBatchUpdateRecipeBodyList_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiRmsService")
    TiRmsService tiRmsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def batchUpdateRecipeBodyList = parameters.get(RMSRecipeConstant.BATCH_UPDATE_RECIPE_BODY_LIST)

        def request = new BatchUpdateRecipeBodyListRequest()
        request.setBatchUpdateRecipeBodyList(batchUpdateRecipeBodyList as List<BatchUpdateRecipeBody>)

        def reply = tiRmsService.requestBatchUpdateRecipeBodyList(request)
        def updateReciperesponse = reply.getBatchUpdateRecipeBodyStatusList().get(0)
        def statusResponse = updateReciperesponse.getStatus()

        def result = new HashMap<String, Object>()
        result.put(RMSRecipeConstant.STATUS_RESPONSE, statusResponse)
        return result
    }
}