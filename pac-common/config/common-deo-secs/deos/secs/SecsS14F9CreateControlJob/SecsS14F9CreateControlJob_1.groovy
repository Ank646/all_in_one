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

package secs.SecsS14F9CreateControlJob

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S14F9ControlJobCreateRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to create a control job for a specified container.<br/><br/>
It constructs an <b>S14F9ControlJobCreateRequest</b> with the following details:
<ul>
    <li><b>Container ID</b>: The container ID is set as the object ID and process job ID.</li>
    <li><b>Carrier ID</b>: The carrier ID is added to the input carrier list.</li>
    <li><b>Process Order Management</b>: Set to 1.</li>
    <li><b>Start Method</b>: Enabled.</li>
</ul>
The constructed request is sent using the <b>sendS14F9ControlJobCreateRequest</b> method. If the response indicates an error, an exception is thrown with the error code and error text from the response.
''')
class SecsS14F9CreateControlJob_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def processJob = parameters.get(DeoConstant.PARAM_PROCESS_JOB) as TiProcessJob
        def jobSuffix = processJob.getPropertyContainer().getString("PJCJSuffix","")
        def cjId = "CJ-" + processJob.getId() + jobSuffix
        processJob.setControlJobId(cjId)

        def processJobList = new LinkedHashMap()
        processJob.getContainers().forEach {container ->
            {
                def pjId = container.getProcessJobId()

                processJobList.put(container, pjId)
            }
        }

        sendControlJobCreateRequest(cjId, processJobList)
    }

    void sendControlJobCreateRequest(String cjId, LinkedHashMap processJobList)
    {
        def request = new S14F9ControlJobCreateRequest()
        request.setObjSpec("")
        request.getData().setOBJTYPE("ControlJob")
        request.setObjID(cjId)

        def processJobIdList = new LinkedHashMap()
        def inputCarrierList = new ArrayList()
        processJobList.entrySet().forEach {entry ->
            {
                def container = entry.getKey() as TiContainer
                def pjId = entry.getValue()
                processJobIdList.put(container.getId(), pjId)

                request.getData().getAttributeList().getProcessingCtrlSpec().getATTRDATA().addPrJobSpec().setPrJobID(pjId.toString())
                if (!inputCarrierList.contains(container.getCarrierId()))
                {
                    request.addInputCarrierId(container.getCarrierId())
                    inputCarrierList.add(container.getCarrierId())
                }
            }
        }

        //request.getData().getAttributeList().getMtrlOutSpec().setATTRIDComponent()
        request.setProcessOrderMgmt((short) 1)
        request.setStartMethod(true)

        def response = secsGemService.sendS14F9ControlJobCreateRequest(request)
        if (response.getDATA().getACKState().getObjACK() == (short) 1)
        {
            def errorCode = response.getDATA().getACKState().getErrorList().getError(0).getErrCode().getNumber(0)
            def errorText = response.getDATA().getACKState().getErrorList().getError(0).getErrText()
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.SECSS14F9CREATECONTROLJOB_MESSAGE_ERROR, errorCode, errorText))
        }
    }
}