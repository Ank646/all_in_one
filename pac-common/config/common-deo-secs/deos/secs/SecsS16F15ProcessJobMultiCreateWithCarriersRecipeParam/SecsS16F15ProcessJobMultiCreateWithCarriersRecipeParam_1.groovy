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

package secs.SecsS16F15ProcessJobMultiCreateWithCarriersRecipeParam

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S16F15ProcessJobMultiCreateWithCarriersRequest
import de.znt.services.secs.dto.S16F16ProcessJobMultiCreateWithCarriersAcknowledge
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsBinary
import de.znt.zsecs.composite.SecsBoolean
import de.znt.zsecs.composite.SecsU4Item
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to create multiple process jobs with carriers.<br/><br/>
It constructs an <b>S16F15ProcessJobMultiCreateWithCarriersRequest</b> with the following details:
<ul>
    <li><b>Process Job</b>: Sets the process job ID and manufacturing flag.</li>
    <li><b>Carrier</b>: Adds the carrier ID from the container.</li>
    <li><b>Recipe</b>: 
        <ul>
            <li>Sets the recipe method to 2 (Recipe with param).</li>
            <li>Sets the recipe specification with the recipe name from the process job.</li>
        </ul>
    </li>
    <li><b>Process Start</b>: Enabled.</li>
</ul>
The constructed request is sent using the <b>sendS16F15ProcessJobMultiCreateWithCarriersRequest</b> method. 
The response is returned for further use.

''')
class SecsS16F15ProcessJobMultiCreateWithCarriersRecipeParam_1
{

    public final static byte MF_QTY_IN_CARRIERS = 0x0d

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoBinding
    String serviceName

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    SecsGemService secsGemService

    @DeoExecute(result = "Result")
    public S16F16ProcessJobMultiCreateWithCarriersAcknowledge execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        S16F15ProcessJobMultiCreateWithCarriersRequest request = new S16F15ProcessJobMultiCreateWithCarriersRequest()
        def data = request.getData()
        data.setDATAID(TiUtils.createSecsVariableItem(secsGemService.getSecsDataTypeConfig().getTypeForDATAID(), "1"))

        if (tiProcessJob.getPjCjSuffix() == "")
        {
            tiProcessJob.setPjCjSuffix(TiConfig.getProcessJobControlJobSuffix())
        }
        def jobSuffix = tiProcessJob.getPjCjSuffix()

        def jobList = data.getProcessJobList()

        def containers = tiProcessJob.getContainers()

        containers.forEach {container ->
            def job = jobList.addProcessJob()
            def pjId = "PJ-" + container.getId() + jobSuffix
            container.setProcessJobId(pjId)
            job.setPRJOBID(pjId)
            job.setMF(new SecsBinary((byte) 13))

            def recipeName = ""
            def carrierList = job.getCarrierList()

            recipeName = container.getRecipe()
            def carrierId = container.getCarrierId()
            def processJobCarrier = tiProcessJob.getCarrierById(carrierId).get()
            def carrier = carrierList.addCarrier()
            carrier.setCARRIERID(carrierId)

            def slotList = carrier.getSlotList()
            TiUtils.getSlotsByWaferSelectionRule(container, processJobCarrier).each {slotId ->
                slotList.addSLOTID(slotId)
            }
            def recipeData = job.getRecipeData()
            /*
                <PRRECIPEMETHOD>
                1=Recipe only
                2=Recipe with Variable Tuning
            */
            recipeData.setPRRECIPEMETHOD((Short) 2)
            def toolRecipe = TiConfig.getRecipePrefix(serviceName) + recipeName + TiConfig.getRecipeSuffix(serviceName)
            def recipeDir = TiConfig.getRecipeDirectory(serviceName)
            def recipeDirSeparator = TiConfig.getRecipeDirectorySeparator(serviceName)
            if (recipeDir != "")
            {
                toolRecipe = recipeDir + recipeDirSeparator + toolRecipe
            }
            recipeData.setRCPSPEC(toolRecipe)

            def recipeParam = recipeData.getRecipeParameterList()

            for (entry in parameters)
            {
                def childParam = recipeParam.addRecipeParameter()
                childParam.setRCPPARNM(entry.getKey())
                if (entry.getValue() instanceof SecsAsciiItem)
                {
                    childParam.setRCPPARVAL((SecsAsciiItem) entry.getValue())
                }
                else if (entry.getValue() instanceof SecsBoolean)
                {
                    childParam.setRCPPARVAL((SecsBoolean) entry.getValue())
                }
                else if (entry.getValue() instanceof SecsU4Item)
                {
                    childParam.setRCPPARVAL((SecsU4Item) entry.getValue())
                }
            }
            //recipeParam.addRecipeParameter().setRCPPARNM()
            job.setPRPROCESSSTART(true)
            job.getPRPAUSEEVENT()
        }

        def response = secsGemService.sendS16F15ProcessJobMultiCreateWithCarriersRequest(request)
        if (response.getData().getAcknowledgeState().getACKA() == false)
        {
            def error = response.getData().getAcknowledgeState().getErrorList().getError(0)
            def errorCode = error.getERRCODE().getNumber(0)
            def errorText = error.getERRTEXT()
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.EAPREQUESTPROCESSJOBCREATION_ERROR_PJOBCREATE, errorCode, errorText))
        }
    }
}