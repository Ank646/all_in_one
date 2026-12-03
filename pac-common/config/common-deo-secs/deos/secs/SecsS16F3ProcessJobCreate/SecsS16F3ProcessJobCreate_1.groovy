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

package secs.SecsS16F3ProcessJobCreate

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S16F3ProcessJobCreateRequest
import de.znt.services.secs.dto.S16F4ProcessJobCreateAcknowledge
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsBinary
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class SecsS16F3ProcessJobCreate_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Map parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        def tiProcessJob = parameters.get(DeoConstant.PARAM_PROCESS_JOB) as TiProcessJob

        if (tiProcessJob.getPropertyContainer().getString("PJCJSuffix","") == "")
        {
            tiProcessJob.getPropertyContainer().setString("PJCJSuffix", TiConfig.getProcessJobControlJobSuffix())
        }
        def jobSuffix = tiProcessJob.getPropertyContainer().getString("PJCJSuffix","")

        def pjId = "PJ-" + tiProcessJob.getId() + jobSuffix
        def recipeName = ""
        def containers = tiProcessJob.getContainers()
        if (containers.size() > 0)
        {
            recipeName = containers.get(0).getRecipe() // Get the first recipe
        }

        S16F3ProcessJobCreateRequest request = new S16F3ProcessJobCreateRequest()
        def data = request.getData()
        data.setMF(new SecsBinary((byte) 13))
        data.getMaterialIdList().addMID(new SecsAsciiItem(pjId))

        def recipeData = data.getRecipeData()
        recipeData.setPRRECIPEMETHOD((Short) 1)
        recipeData.setRCPSPEC(recipeName)

        data.setPRPROCESSSTART(true)

        def responseMessage = secsGemService.requestMessage(request.buildMessage())
        S16F4ProcessJobCreateAcknowledge response = new S16F4ProcessJobCreateAcknowledge(responseMessage)
        if (response.getData().getAcknowledgeState().getACKA())
        {
            // OK
        }
        else
        {
            throw new DeoExecutionException("Failed to create ProcessJob: request was rejected or an error occurred")
        }
    }
}