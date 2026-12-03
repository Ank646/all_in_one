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

package opcenter.OpcenterGetReqMaterials

import de.znt.camstar.semisuite.service.dto.GetReqMaterialsRequest
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to retrieve the required materials for a specific container.<br/><br/>
It constructs a <b>GetReqMaterialsRequest</b> and sends the request to Opcenter. 
If the response is unsuccessful, it logs an error message and throws a <b>DeoExecutionException</b> with the error description.
''')
class OpcenterGetReqMaterials_1
{

    public static final String NORMAL = "NORMAL"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoExecute
    public void execute()
    {
        def request = new GetReqMaterialsRequest(container.getId(), NORMAL)
        def response = camstarService.getReqMaterials(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), container)
        messageManager.addMessage(message)
    }
}