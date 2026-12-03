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

package tims.TimsSendTraceData

import de.znt.pac.PacAllConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.tims.TimsService
import de.znt.services.tims.eventrequest.TimsTraceDataEventRequest
import de.znt.services.tims.schema.Point
import de.znt.services.tims.schema.TraceDataEntries
import de.znt.services.tims.schema.Traces
import de.znt.services.tims.schema.TracesData
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external TIMS service to send trace data.<br/><br/>
It constructs a <b>TimsTraceDataEventRequest</b> with parameters such as machine ID, start epoch, trace data count, and trace data details (name, value, type). 
The constructed request is sent to the TIMS service topic via Kafka. 
If the response indicates a failure, an exception is thrown. 
If successful, an information message is logged indicating the successful sending of the trace data event.
''')
class TimsSendTraceData_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    private Map<String, Object> parameters

    @DeoBinding(id = "TimsService")
    private TimsService timsService

    @DeoExecute
    public void execute()
    {
        String machineId = parameters.get(TimsConstant.MACHINE_ID)
        Long startEpoch = parameters.get(TimsConstant.START_EPOCH) as Long
        Long endEpoch = parameters.get(TimsConstant.START_EPOCH) as Long

        def traces = new Traces()
        traces.setStartEpoch(startEpoch)
        traces.setEndEpoch(endEpoch)

        Integer traceDataCount = parameters.get(TimsConstant.TRACE_DATA_COUNT) as Integer
        def traceDataEntries = new TraceDataEntries()
        for (int i = 0; i < traceDataCount; i++)
        {
            String traceDataName = parameters.get(TimsConstant.TRACE_DATA_ + i)
            String traceDataValue = parameters.get(TimsConstant.TRACE_DATA_VALUE_ + i)
            String traceDataType = "list"
            //parameters.get(TimsConstant.TRACE_DATA_TYPE_ + i)

            def point = new Point();

            point.setT(0)
            point.setV(parseNumericValue(traceDataValue))

            def traceData = new TracesData(traceDataType, [point])

            traceDataEntries.setAdditionalField(traceDataName, traceData)
        }
        traces.setEntries(traceDataEntries)

        def timsTraceDataEventRequest = new TimsTraceDataEventRequest(machineId, traces);
        String topic = parameters.get(TimsConstant.TOPIC)

        def timsTopic = TiConfig.getTimsServiceTopic()
        if (topic == null)
        {
            timsTopic = timsTopic + PacAllConfig.getStringProperty("PacService","")
        }
        else
        {
            timsTopic = timsTopic + topic
        }

        def response = timsService.sendTraceDataEvent(timsTopic, timsTraceDataEventRequest)

        if (!response.isSuccess())
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.TIMSSENDTRACEDATA_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        else
        {
            logger.info("TIMS service successfully sent trace data event message.")
        }
    }

    public Object parseNumericValue(String value)
    {
        try
        {
            int intValue = Integer.parseInt(value)
            return intValue
        }
        catch (NumberFormatException e1)
        {
            try
            {
                double doubleValue = Double.parseDouble(value);
                return doubleValue;
            }
            catch (NumberFormatException e2)
            {
                return value
            }
        }
    }
}