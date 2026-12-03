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

package opcenter.OpcenterGetLotForCarrier

import de.znt.camstar.semisuite.service.dto.GetLotForCarrierRequest
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to retrieve the lot associated with a carrier ID.<br/><br/>
It constructs a <b>GetLotForCarrierRequest</b> and sends the request to Opcenter. 
If the response is successful, it extracts the selection container from the response data. 
The container name is returned for further use.
''')
class OpcenterGetLotForCarrier_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "CarrierId")
    String carrierId

    @DeoExecute(result = "LotId")
    public String execute()
    {
        def request = new GetLotForCarrierRequest(carrierId)
        def response = camstarService.getLotForCarrier(request)
        if (response.isSuccessful())
        {
            def container = response.getResponseData().getSelectionContainer()
            def name = container.getName()

            return name
        }
    }
}