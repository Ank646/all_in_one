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

package tims.TimsSendStatus

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.PacAllConfig
import de.znt.pac.TiConfig
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.kafka.operation.ProduceMessageRequest
import de.znt.services.tims.TimsSendEventRequest
import de.znt.services.tims.TimsService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external TIMS service to send an event details.<br/><br/>
It constructs a <b>TimsSendEventRequest</b> and fills the request content with prepared parameters. 
The constructed request is sent to the TIMS service topic via Kafka.
''')
class TimsSendStatus_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TimsService")
    TimsService timsService

    @DeoBinding(id = "Parameters")
    private LinkedHashMap<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        def eqName = equipment.getSystemId()
        def currentBaseTime = System.currentTimeSeconds()
        def request = new TimsSendEventRequest(TimsConstant.SEND_STATUS, eqName, currentBaseTime)

        request.getContent().put(TimsConstant.TYPE, "runResultsWB")

        fillRequestContent(request, parameters)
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

        def response = timsService.sendEvent(timsTopic, request)

        if (response.isSuccess())
        {
            //do nothing
        }
    }

    private void fillRequestContent(ProduceMessageRequest request, LinkedHashMap<String, Object> parameters)
    {
        for (Map.Entry<String, Object> entry : parameters.entrySet())
        {
            String key = entry.getKey()
            String value = entry.getValue() as String
            request.addContent(key, value)
        }
    }
}