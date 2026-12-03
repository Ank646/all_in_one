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

package opcenter.OpcenterGetLotWafers

import de.znt.camstar.semisuite.service.dto.GetLotWafersRequest
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.Item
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
This DEO makes an API call to the external Opcenter service to retrieve the wafers associated with a lot.<br/><br/>
It constructs a <b>GetLotWafersRequest</b> with the container ID and sends the request to Opcenter. 
If the response is unsuccessful, it logs an error message and throws a <b>DeoExecutionException</b> with the error description. 
The items are added to the process job container accordingly.
''')
class OpcenterGetLotWafers_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoExecute
    public void execute()
    {
        def request = new GetLotWafersRequest(this.container.getId())
        def response = camstarService.getLotWafers(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), container)
        messageManager.addMessage(message)

        def processJob = processJobManager.getProcessJobByContainerId(this.container.getId())
        def processJobContainer = processJob.get().getContainerById(this.container.getId())

        def wafers = responseData.getLotWafers().getLotWafersItems()
        wafers.forEachRemaining {it ->
            def waferScribeNumber = it.getWaferScribeNumber()
            def waferNumber = it.getWaferNumber()

            def item = this.container.getItemById(waferScribeNumber)
            if (item.isEmpty())
            {
                item = new Item(waferScribeNumber)
                item.setScribeId(waferScribeNumber)
                item.setItemNumber(waferNumber)

                processJobContainer.get().addItem(item)
            }
        }
    }
}