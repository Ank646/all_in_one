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

package secs.SecsS16F11ProcessJobCreateEnhance

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S16F11ProcessJobCreateEnhancedWithCarriersRequest
import de.znt.zsecs.composite.SecsBinary
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class SecsS16F11ProcessJobCreateEnhance_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        def request = new S16F11ProcessJobCreateEnhancedWithCarriersRequest()
        def data = request.getData()
        data.setDATAID(TiUtils.createSecsVariableItem(secsGemService.getSecsDataTypeConfig().getTypeForDATAID(), "1"))
        if (tiProcessJob.getPjCjSuffix() == "")
        {
            tiProcessJob.setPjCjSuffix(TiConfig.getProcessJobControlJobSuffix())
        }
        def jobSuffix = tiProcessJob.getPjCjSuffix()

        tiProcessJob.getContainers().forEach {container ->
            {
                def pjId = "PJ-" + container.getId() + jobSuffix
                container.setProcessJobId(pjId)
                data.setPRJOBID(pjId)
                data.setMF(new SecsBinary((byte) 13))

                def carrierId = container.getCarrierId()
                def optional = tiProcessJob.getCarrierById(carrierId)
                if (optional.isPresent())
                {
                    def carrier = optional.get()

                    def secsCarrier = data.getCarrierList().addCarrier()
                    secsCarrier.setCARRIERID(carrier.getId())
                    def slotList = secsCarrier.getSlotList()
                    TiUtils.getSlotsByWaferSelectionRule(container, carrier).each {slotId ->
                        slotList.addSLOTID(slotId)
                    }
                }

                def recipeData = data.getRecipeData()
                def recipeMethod = TiConfig.getProcessJobRecipeMode()
                recipeData.setPRRECIPEMETHOD(recipeMethod as Short)
                def toolRecipe = TiConfig.getRecipePrefix(serviceName) + container.getRecipe() + TiConfig.getRecipeSuffix(serviceName)
                def recipeDir = TiConfig.getRecipeDirectory(serviceName)
                def recipeDirSeparator = TiConfig.getRecipeDirectorySeparator(serviceName)
                if (recipeDir != "")
                {
                    toolRecipe = recipeDir + recipeDirSeparator + toolRecipe
                }
                recipeData.setRCPSPEC(toolRecipe)
                def parameterList = recipeData.getRecipeParameterList()

                data.setPRPROCESSSTART(true)
                data.getPRPAUSEEVENT()
            }
        }

        def response = secsGemService.sendS16F11ProcessJobCreateEnhancedWithCarriersRequest(request)
        if (response.getData().getAcknowledgeState().getACKA() == false)
        {
            def error = response.getData().getAcknowledgeState().getErrorList().getError(0)
            def errorCode = error.getERRCODE().getNumber(0)
            def errorText = error.getERRTEXT()
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.EAPREQUESTPROCESSJOBCREATION_ERROR_PJOBCREATE, errorCode, errorText))
        }
    }
}