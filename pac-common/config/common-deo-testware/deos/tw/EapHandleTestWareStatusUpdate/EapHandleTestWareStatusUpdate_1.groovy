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

package tw.EapHandleTestWareStatusUpdate

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles a request from a REST client, sets the response body with the equipment system ID followed by ":OK".<br/><br/>
''')
class EapHandleTestWareStatusUpdate_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "RestRequest")
    private RestRequest request

    @DeoBinding(id = "RestResponse")
    private RestResponse response

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute
    public void handleRequest()
    {
        logger.info "Received Message from REST client: ${request.getBody()}"
        response.setBody("${equipment.getSystemId()}:OK")
    }
}