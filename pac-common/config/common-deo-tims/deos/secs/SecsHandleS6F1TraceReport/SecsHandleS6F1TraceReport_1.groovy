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

package secs.SecsHandleS6F1TraceReport

import de.znt.ZModels.ZModel
import de.znt.ZTypes.ZList
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.PacConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.deo.triggerprovider.secs.SecsTraceReport
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper
import de.znt.pac.parameter.*
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.secs.events.EQTraceReportEvent
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.text.SimpleDateFormat

@CompileStatic
@Deo(description = '''
This DEO processes an SECS trace report and sends trace data to TIMS.<br/><br/>
It extracts the machine ID, sample time, and trace data from the provided <b>SecsTraceReport</b> object. 
The trace data is parsed and converted into a format suitable for TIMS. 
A parameters map is created containing the trace data information. 
If any required data is missing or invalid, an exception is thrown with a localized error message. 
Finally, it delegates the sending of trace data to the <b>TIMS</b> outbound trigger 
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_TRACE_DATA, category = TiOutbound.CATEGORY_TIMS, provider = TiOutbound.PROVIDER)
    ])
class SecsHandleS6F1TraceReport_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "DateFormat")
    String dateFormat = "yyyyMMddHHmmssSSS";

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    public static void main(String[] args)
    {
        def sampleTime = "241001124826"
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyMMddHHmmss");
        Date traceDate = dateFormat.parse(sampleTime)

        System.out.println(traceDate)
    }

    @DeoExecute(input = ["SecsTraceReport"])
    public void execute(SecsTraceReport secsTraceReport)
    {
        try
        {
            def mainframe = PacConfig.getStringProperty("PacService", "")

            def traceReport = (EQTraceReportEvent) secsTraceReport
            def traceReportInfo = traceReport.getTraceInfo()
            def sampleTime = traceReportInfo.getSampleTime();

            SimpleDateFormat dateFormat = new SimpleDateFormat(dateFormat);
            Date traceDate = dateFormat.parse(sampleTime);
            def startEpoch = traceDate.toInstant().getEpochSecond()
            def traceValueSet = traceReportInfo.getValueSets()
            def iterator = traceValueSet.iterator()
            // Should loop once if trace data contain single report, maintain the capability for multiple report in single trace data event
            iterator.forEachRemaining {valueSet ->
                def traceReportName = valueSet.getName()
                ZList valueList = valueSet.getElementAt(0) as ZList

                sendTIMSTraceData(mainframe, "", startEpoch, valueList)

                def chamberResource = equipment.getSubResources()
                if (chamberResource.size() > 0)
                {
                    chamberResource.each {chamber ->
                        TiEquipmentResourceWrapper wrapper = new TiEquipmentResourceWrapper(chamber)
                        def logicalId = chamber.getPropertyContainer().getString("LogicalId","")
                        def machineId = mainframe + "-" + logicalId

                        sendTIMSTraceData(machineId, logicalId, startEpoch, valueList)
                    }
                }

                if (traceReportInfo.getSamplesDone() >= traceReportInfo.getTotalSampleNr())
                {
                    Map<String, Object> parameters = new HashMap<>()
                    parameters.put(DeoConstant.PARAM_REPORT_NAME, traceReportInfo.getTraceName())
                    tiOutbound.handleS2F23StartTraceData(equipment.getId(), parameters)
                }
            }

        }
        catch (Exception e)
        {
            //            def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSHANDLES6F1TRACEREPORT_S6F1TRACEREPORTERROR_MESSAGE)
            def rootCause = TiUtils.getExceptionRootCause(e)
            throw new DeoExecutionException(rootCause.getMessage())
        }
    }

    private void sendTIMSTraceData(String machineId, String logicalId, long startEpoch, ZList valueList)
    {
        Map<String, Object> deoBindingParameters = new LinkedHashMap<>()
        deoBindingParameters.put(TimsConstant.MACHINE_ID, machineId)
        deoBindingParameters.put(TimsConstant.START_EPOCH, startEpoch)

        def vidCount = 0
        for (int count = 0; count < valueList.getElementCount(); count++)
        {
            def param = valueList.getElementAt(count)
            def paramName = param.getZIdentifier().getZID()
            if ((logicalId == "" && paramName.startsWith("Ch-")) ||
                    (logicalId != "" && !paramName.startsWith("Ch-" + logicalId + ":"))) {
                continue
            }
            else if (logicalId != "")
            {
                paramName = paramName.substring(("Ch-" + logicalId + ":").length())
            }

            def paramValue = getValue(param)

            def variableType = generateSecsVariableType(param)
            if (variableType == null)
            {
                def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSHANDLES6F1TRACEREPORT_FAILFINDTHESECSZMODELTYPES_MESSAGE, param.getModelType())
                throw new DeoExecutionException(errorMessage)
            }

            deoBindingParameters.put(TimsConstant.TRACE_DATA_ + vidCount, paramName)
            deoBindingParameters.put(TimsConstant.TRACE_DATA_VALUE_ + vidCount, paramValue)
            deoBindingParameters.put(TimsConstant.TRACE_DATA_TYPE_ + vidCount, variableType)
            vidCount++
        }

        if (vidCount > 0)
        {
            deoBindingParameters.put(TimsConstant.TRACE_DATA_COUNT, vidCount)
            tiOutboundTims.handleSendTraceData(deoBindingParameters)
        }
    }

    private String generateSecsVariableType(ZModel param)
    {
        if (param instanceof ValueLong)
        {
            return "long"
        }
        else if (param instanceof ValueShort)
        {
            return "short"
        }
        else if (param instanceof ValueInteger)
        {
            return "integer"
        }
        else if (param instanceof ValueSequence)
        {
            return "list"
        }
        /*else if (paramType == ZModelTypes.zChar)
        {
            return "char"
        }*/
        else if (param instanceof ValueFloat)
        {
            return "float"
        }
        else if (param instanceof ValueDouble)
        {
            return "double"
        }
        else if (param instanceof ValueByte)
        {
            return "byte"
        }
        else if (param instanceof ValueString)
        {
            return "string"
        }
        else if (param instanceof ValueBoolean)
        {
            return "boolean"
        }

        return null;
    }

    def Object getValue(ZModel param)
    {
        if (param instanceof ValueLong)
        {
            return ((ValueLong) param).getNumber()
        }
        else if (param instanceof ValueShort)
        {
            return ((ValueShort) param).getNumber()
        }
        else if (param instanceof ValueInteger)
        {
            return ((ValueInteger) param).getNumber()
        }
        /*else if (paramType == ZModelTypes.zChar)
        {
            return "char"
        }*/
        else if (param instanceof ValueFloat)
        {
            return ((ValueFloat) param).getNumber()
        }
        else if (param instanceof ValueDouble)
        {
            return ((ValueDouble) param).getNumber()
        }
        else if (param instanceof ValueByte)
        {
            return ((ValueByte) param).getNumber()
        }
        else if (param instanceof ValueString)
        {
            return ((ValueString) param).getString()
        }
        else if (param instanceof ValueBoolean)
        {
            return ((ValueBoolean) param).getBoolean()
        }

        return null;
    }
}