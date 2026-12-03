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

package kafka.AutoCreateKafkaTopic

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.kafka.KafkaService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Auto create OEU and TIMS topics<br/>
<b>You can use HTML tags.</b>
''')
class AutoCreateKafkaTopic_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    KafkaService kafkaService

    @DeoExecute
    public void execute()
    {
        if (kafkaService != null && kafkaService.isConnected())
        {
            String tiArea = TiConfig.getTIArea().toUpperCase()
            if (tiArea == "BACKEND" || tiArea == "FRONTEND")
            {
                if (!kafkaService.topicExists(TiConfig.getOeuServiceTopic()))
                {
                    kafkaService.createTopic(TiConfig.getOeuServiceTopic())
                }
            }

            if (!kafkaService.topicExists(TiConfig.getTimsServiceTopic() + TiConfig.getPacService()))
            {
                kafkaService.createTopic(TiConfig.getTimsServiceTopic() + TiConfig.getPacService())
            }
        }
    }
}