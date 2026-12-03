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

package debug.KafkaProducerTest

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.oeu.OeuService
import de.znt.services.oeu.operation.OeuSendEventRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends an event to a specified Kafka topic.<br/><br/>
''')
class KafkaProducerTest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "OeuService")
    OeuService kafkaDataStreamService

    @DeoBinding(id = "RequestId")
    String requestId

    @DeoExecute
    public void execute()
    {
        def request = new OeuSendEventRequest("aa", "bb", "cc", "dd", "ee", System.currentTimeMillis())
        //        request.addContent("requestId", requestId)
        //        request.addContent("Test", 123)

        kafkaDataStreamService.sendEvent("OEU.eqEvent.MNT004", request)
    }
}