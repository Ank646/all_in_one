/*
 * Copyright (c) 2026 Texas Instruments Incorporated
 * All Rights Reserved.
 *
 * This software is the confidential and proprietary information of
 * Texas Instruments Incorporated ("Confidential Information").
 * You shall not disclose such Confidential Information and shall use
 * it only in accordance with the terms of the license agreement you
 * entered into with Texas Instruments.
 *
 * TEXAS INSTRUMENTS MAKES NO REPRESENTATIONS OR WARRANTIES ABOUT THE
 * SUITABILITY OF THE SOFTWARE, EITHER EXPRESS OR IMPLIED, INCLUDING
 * BUT NOT LIMITED TO THE IMPLIED WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE, OR NON-INFRINGEMENT.
 */

package secs.SecsAlarmAllPublishToKafka

import com.ti.pac.KafkaMappingCache
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsAlarm
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.event.EquipmentEventFactory
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.util.TiUtils
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import groovy.transform.CompileStatic
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

/**
 * DEO for publishing SECS Alarms (S5F1) to Kafka.
 *
 * <p>This DEO processes SECS S5F1 (Alarm Report Send) messages and publishes them to Kafka
 * with alarm metadata including alarm ID, text, set/reset status, and timestamps.</p>
 *
 * <h3>SECS Message:</h3>
 * <p>Triggered by S5F1 (Alarm Report Send) messages which contain:</p>
 * <ul>
 *   <li>ALCD (Alarm Code) - Alarm ID</li>
 *   <li>ALID (Alarm ID) - Unique alarm identifier</li>
 *   <li>ALTX (Alarm Text) - Alarm description</li>
 * </ul>
 *
 * <h3>Kafka Message Format:</h3>
 * <ul>
 *   <li><b>Headers:</b> eq, machineModel, messageType (always "toolAlarm")</li>
 *   <li><b>Content:</b> SF (always "S5F1"), MsgType ("Alarm"), Machine, MachineModel, Type (set/reset),
 *       AlarmId, AlarmText, ProdStateDate, Date</li>
 * </ul>
 *
 * <h3>Alarm Types:</h3>
 * <ul>
 *   <li><b>set:</b> Alarm is active/triggered</li>
 *   <li><b>reset:</b> Alarm has been cleared/acknowledged</li>
 * </ul>
 *
 * <h3>Topic Configuration:</h3>
 * <p>Alarms are published to the topic configured in {@code SFC.Alarm.Report.Topic}.
 * If no topic is configured, a warning is logged and the alarm is not published.</p>
 *
 * <h3>Performance Optimizations:</h3>
 * <ul>
 *   <li>Uses {@link KafkaMappingCache} for cached topic configuration</li>
 *   <li>Early exit if topic is not configured</li>
 * </ul>
 *
 * @see KafkaMappingCache
 * @see de.znt.pac.deo.triggerprovider.secs.SecsAlarm
 * @see de.znt.pac.domainobject.event.EquipmentEvent
 * @since 1.0
 */
@CompileStatic
@Deo(description = '''
This DEO is to be used with Secs.Alarm.All trigger and will produce Kafka record from Tool Alarms.
''')
class SecsAlarmAllPublishToKafka_1 {

    /** Logger instance for this DEO */
    @DeoBinding(id = "Logger")
    private Logger logger = LogManager.getLogger(getClass())

    /** Kafka service for publishing alarm messages */
    @DeoBinding
    KafkaService kafkaService

    /** Equipment that generated the alarm */
    @DeoBinding(id = "Equipment")
    Equipment equipment

    /** SECS alarm data from S5F1 message */
    @DeoBinding(id = "SecsAlarm")
    SecsAlarm secsAlarm

    /**
     * Executes the DEO to process and publish a SECS alarm to Kafka.
     *
     * <p><b>Processing Flow:</b></p>
     * <ol>
     *   <li>Retrieve cached Kafka topic from {@link KafkaMappingCache}</li>
     *   <li>Create {@link EquipmentEvent} from {@link SecsAlarm}</li>
     *   <li>Wrap event with {@link TiEquipmentEventWrapper} for TI-specific alarm handling</li>
     *   <li>Extract alarm metadata (ID, text, set/reset status, timestamps)</li>
     *   <li>Build Kafka message with headers and content</li>
     *   <li>Publish to configured alarm topic</li>
     *   <li>Log success or failure</li>
     * </ol>
     *
     * <p><b>Error Handling:</b></p>
     * <ul>
     *   <li>Logs warning and skips publication if alarm topic is not configured</li>
     *   <li>Logs error if Kafka publication fails</li>
     * </ul>
     */
    @DeoExecute
    void execute() {

        // Get singleton cache instance for cached topic configuration
        KafkaMappingCache kafkaMappingCache = KafkaMappingCache.getInstance()

        // Create EquipmentEvent from SECS alarm data
        EquipmentEvent equipmentEvent = EquipmentEventFactory.createEquipmentEvent(secsAlarm, equipment)

        // Wrap with TI-specific alarm handling for enhanced metadata extraction
        TiEquipmentEventWrapper tiEquipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
        tiEquipmentEventWrapper.setAlarmInfo(secsAlarm)

        // Extract alarm metadata
        String machine = equipment.getSystemId()
        String machineModel = TiConfig.getMachineModel()
        String type = tiEquipmentEventWrapper.isSet()? "set" : "reset"  // Alarm status: set (active) or reset (cleared)
        String alarmId = tiEquipmentEventWrapper.getAlarmId()
        String alarmText = tiEquipmentEventWrapper.getAlarmText()
        long prodStateDate = equipmentEvent.getExternalEventTime().getTime()
        long datetime = equipmentEvent.getExternalEventTime().getTime()

        // Build Kafka message request
        ProduceMessageRequest request = new ProduceMessageRequest()

        // Kafka Message Header - for filtering and routing
        request.addHeader("eq", machine)
        request.addHeader("machineModel", machineModel)
        request.addHeader("messageType", "toolAlarm")
        request.addHeader("alarmId", alarmId)

        // Kafka Message Content - payload data
        request.addContent("SF", "S5F1")  // SECS stream/function (Alarm Report Send)
        request.addContent("MsgType", "Alarm")
        request.addContent("Machine", machine)
        request.addContent("MachineModel", machineModel)
        request.addContent("Type", type)  // set or reset
        request.addContent("AlarmId", alarmId)
        request.addContent("AlarmText", alarmText)
        request.addContent("ProdStateDate", TiUtils.getFormattedDateOEU(prodStateDate))
        request.addContent("Date", TiUtils.getFormattedDateOEU(datetime))

        // Get cached alarm topic and publish if configured
        def sfcTopic = kafkaMappingCache.getAlarmKafkaTopic()
        if (sfcTopic) {
            def response = kafkaService.produceWithKey(machine, sfcTopic, request)
            if (response != null && response.isSuccess()) {
                logger.info("Published to Kafka successfully - topic: {}, AlarmID: {}, EqpId: {}", sfcTopic, alarmId, machine)
            } else {
                logger.error("Failed to publish to Kafka - topic: {}, AlarmID: {}, EqpId: {}", sfcTopic, alarmId, machine)
            }
        } else {
            logger.warn("No Kafka topic defined for alarm event (SFC.Alarm.Report.Topic is empty).")
        }
    }
}