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

package opcenter.OpcenterQueryCarrierSlotMap

import de.znt.camstar.semisuite.service.dto.QueryCarrierSlotMapRequest
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to query the slot map for a specific carrier ID.<br/><br/>
It constructs a <b>QueryCarrierSlotMapRequest</b> and sends the request to Opcenter. 
If the response is not successful, an error description is retrieved from the exception data, logged, and a <b>DeoExecutionException</b> is thrown.
''')
class OpcenterQueryCarrierSlotMap_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoExecute(input = ["CarrierId"])
    public void execute(String carrierId)
    {
        def request = new QueryCarrierSlotMapRequest(carrierId)
        def response = camstarService.queryCarrierSlotMap(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
    }
}