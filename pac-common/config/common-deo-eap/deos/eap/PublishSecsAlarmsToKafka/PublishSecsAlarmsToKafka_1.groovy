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

package eap.PublishSecsAlarmsToKafka

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsAlarm
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.event.EquipmentEventFactory
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageResponse
import de.znt.services.oeu.operation.OeuSendAlarmRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Publishes a SECS alarm (set/reset) received from the equipment to Kafka, keyed by the PAC service name.
''')
class PublishSecsAlarmsToKafka_1 {

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    KafkaService kafkaService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "SecsAlarm")
    SecsAlarm secsAlarm

    @DeoExecute
    public void execute() {

        EquipmentEvent equipmentEvent = EquipmentEventFactory.createEquipmentEvent(secsAlarm, equipment)
        TiEquipmentEventWrapper tiEquipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
        tiEquipmentEventWrapper.setAlarmInfo(secsAlarm)

        String msgType = "Alarm"
        String machine = equipment.getSystemId()
        String machineModel = TiConfig.getMachineModel()
        String type = ""
        if (tiEquipmentEventWrapper.isSet()) {
            type = "set"
        } else {
            type = "reset"
        }
        String alarmId = tiEquipmentEventWrapper.getAlarmId()
        String alarmText = tiEquipmentEventWrapper.getAlarmText()
        long eventTime = equipmentEvent.getExternalEventTime().getTime()

        OeuSendAlarmRequest request = new OeuSendAlarmRequest(msgType, machine, machineModel, type, alarmId, alarmText, eventTime, eventTime)

        def topic = TiConfig.getStringProperty("Kafka.Alarm.Topic","")
        def pacService = TiConfig.getPacService()

        if (!topic) {
            logger.warn("Skipping publish to Kafka - Kafka.Alarm.Topic is not configured, AlarmID: " + alarmId + ", EqpId: " + pacService)
            return
        }

        publish(topic, pacService, request, "AlarmID: " + alarmId + ", EqpId: " + pacService)
    }

    private void publish(String topic, String pacService, OeuSendAlarmRequest request, String context) {
        try {
            ProduceMessageResponse response = kafkaService.produceWithKey(pacService, topic, request)
            if (response != null && response.isSuccess()) {
                logger.info("Published to Kafka successfully - topic: " + topic + ", " + context)
            } else {
                logger.error("Failed to publish to Kafka - topic: " + topic + ", " + context)
            }
        } catch (Exception e) {
            logger.error("Failed to publish to Kafka - topic: " + topic + ", " + context, e)
        }
    }
}