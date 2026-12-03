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

package debug.KafkaResponseToRequestTest

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends a message to a specified Kafka topic and waits for a response.<br/><br/>
''')
class KafkaResponseToRequestTest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "KafkaService")
    KafkaService kafkaDataStreamService

    @DeoExecute
    public void execute()
    {
        def request = new ProduceMessageRequest()
        request.addContent("test", 123)
        //def responseTopic = PacConfig.getStringProperty("KafkaConsumer.ResponseTopic",null)
        def test = kafkaDataStreamService.produceWithResponse("TIMS.eqEvent.MNT001", "TIMS.response.MNT001", 1000, request, 20000)
        def test1 = test
    }
}