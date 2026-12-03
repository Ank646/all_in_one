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

package debug.GetConsumerDataTest

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.json.JSONException
import org.json.JSONObject

@CompileStatic
@Deo(description = '''
This DEO processes a Kafka message and produces a topic message as a response.<br/><br/>
''')
class GetConsumerDataTest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "ConsumerRecord")
    private ConsumerRecord<String, String> consumerRecord

    @DeoBinding(id = "KafkaService")
    private KafkaService kafkaService

    @DeoExecute
    public void execute()
    {
        logger.info("Offset:'${consumerRecord.offset()}', Key:'${consumerRecord.offset()}', Value:'${consumerRecord.value()}'")
        def recordContent = consumerRecord.value()

        try
        {
            def recordJsonObject = new JSONObject(recordContent);
            String responseReqeustId = recordJsonObject.getString("requestId");
            Boolean isRequireResponse = recordJsonObject.getBoolean("isRequireReponse");

            if (isRequireResponse)
            {
                def consumerWithResponseTopic = ""
                //kafkaService.getConsumerWithResponseTopic()
                def request = new ProduceMessageRequest()
                request.addContent("requestId", responseReqeustId)
                request.addContent("requireResponseMsg", "test123")
                kafkaService.produce(consumerWithResponseTopic, request)
            }

        }
        catch (JSONException e)
        {
            logger.error("Error message:", e)
        }
    }
}