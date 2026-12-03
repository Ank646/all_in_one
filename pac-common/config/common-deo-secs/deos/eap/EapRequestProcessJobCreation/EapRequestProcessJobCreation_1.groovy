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

package eap.EapRequestProcessJobCreation

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>Equipment</b> outbound trigger for creating a process job.<br/><br/>
It performs the following steps:
<ul>
    <li>Calls the <b>handleS16F21ProcessJobGetSpace</b> method of the <b>tiOutboundEQUIPMENT</b> class to get the available process job space.</li>
    <li>Checks if there is available process job space:
        <ul>
            <li>If out of space, throws a <b>DeoExecutionException</b> with error message indicating insufficient process job space.</li>
        </ul>
    </li>
    <li>Calls the <b>handleS16F15ProcessJobMultiCreateWithCarriers</b> method of the <b>tiOutboundEQUIPMENT</b> class, passing the container to create the process job.</li>
    <li>Checks if the response indicates that the process job creation was acknowledged:
        <ul>
            <li>If it is not, throws a <b>DeoExecutionException</b> with error message.</li>
        </ul>
    </li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S16F21_PROCESS_JOB_GET_SPACE, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S16F15_PROCESS_JOB_MULTI_CREATE_WITH_CARRIER, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class EapRequestProcessJobCreation_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding
    Equipment equipment

    @DeoBinding
    Boolean usePRJobCreateEnh = false

    @DeoExecute
    public void execute()
    {
        def serviceName = equipment.getId()
        if (!usePRJobCreateEnh)
        {
            /* Integer processJobGetSpace = tiOutboundEQUIPMENT.handleS16F21ProcessJobGetSpace(serviceName)

             if (processJobGetSpace <= 0)
             {
                 throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.EAPREQUESTPROCESSJOBCREATION_ERROR_PJOBSPACE, processJobGetSpace))
             }

             def vid = TiUtils.translateVid(serviceName, CONTROL_JOB_SPACE)
             if (vid != -1)
             {
                 def variableNameList = new ArrayList<>()
                 variableNameList.add(CONTROL_JOB_SPACE)

                 def parameters = new HashMap<String, Object>()
                 parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, variableNameList)
                 def result = tiOutboundEQUIPMENT.handleS1F3QueryVariableValue(serviceName, parameters)
                 def valueList = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList
                 if (valueList.size() > 0)
                 {
                     def containers = tiProcessJob.getContainers()
                     def controlJobSpaceValue = valueList.get(0) as int
                     if (controlJobSpaceValue < containers.size())
                     {
                         throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.EAPREQUESTPROCESSJOBCREATION_ERROR_PJOBSPACE, processJobGetSpace))
                     }
                 }
             }*/

            tiOutboundEQUIPMENT.handleS16F15ProcessJobMultiCreateWithCarriers(serviceName, tiProcessJob)
            addProcessJobActions(tiProcessJob)

            def parameters = new HashMap<String, Object>()
            parameters.put(DeoConstant.PARAM_PROCESS_JOB, tiProcessJob)
            tiOutboundEQUIPMENT.handleS14F9createControlJob(serviceName, parameters)
        }
        else
        {
            tiOutboundEQUIPMENT.handleS16F11ProcessJobCreateEnhanced(serviceName, tiProcessJob)
            addProcessJobActions(tiProcessJob)

            def parameters = new HashMap<String, Object>()
            parameters.put(DeoConstant.PARAM_PROCESS_JOB, tiProcessJob)
            tiOutboundEQUIPMENT.handleS14F9createControlJob(serviceName, parameters)
        }
    }

    private void addProcessJobActions(TiProcessJob processJob)
    {
        if (TiConfig.getProcessJobExceptionAction().length() > 0)
        {
            processJob.getContainers().each {container ->
                container.addErrorHandler(TiErrorHandler.EXCEPTION_ACTION_EQ_PROCESS_JOB_ACTION)
                container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_EQ_PROCESS_JOB_ACTION).get().getPropertyContainer().setString(DeoConstant.PARAM_CMD, TiConfig.getProcessJobExceptionAction())
            }
        }
    }
}