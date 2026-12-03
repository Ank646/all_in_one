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
package secs.SecsEventAllPublishToKafka

import com.ti.pac.KafkaMappingCache
import com.ti.pac.secs.SecsUtil
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsEvent
import de.znt.pac.machine.EQMachineEvent
import de.znt.pac.machine.EQMachineReport
import de.znt.pac.machine.Machine
import de.znt.pac.util.TiUtils
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import de.znt.zsecs.SecsMessage
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsBinary
import de.znt.zsecs.composite.SecsComponent
import de.znt.zsecs.composite.SecsComposite
import de.znt.zsecs.composite.SecsU1Item
import de.znt.zsecs.composite.SecsU2Item
import groovy.transform.CompileStatic
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode

import java.time.Instant

/**
 * DEO for publishing SECS Collection Events (S6F11) to Kafka.
 *
 * <p>This DEO processes SECS S6F11 (Event Report Data) messages and publishes them to Kafka topics
 * with enriched metadata and mapped event/report/variable names. It handles both mapped events
 * (with defined names) and raw events (without defined names) by routing them to appropriate topics.</p>
 *
 * <h3>Message Structure:</h3>
 * <p>Expects standard S6F11 structure:</p>
 * <pre>
 * S6F11 {
 *   DATAID    (U4)      - Data identifier
 *   CEID      (U4)      - Collection Event ID
 *   RPT {             - Report list
 *     RPTID   (U4)    - Report ID
 *     V {             - Variable list
 *       ...           - Variable values
 *     }
 *   }
 * }
 * </pre>
 *
 * <h3>Kafka Message Format:</h3>
 * <ul>
 *   <li><b>Headers:</b> eq, machineModel, ceid, stream, function, event (if mapped)</li>
 *   <li><b>Content:</b> Stream, Function, CEID, EqpId, DataId, DeviceId, LongTime, DateTime, EVENT, secsStructure</li>
 *   <li><b>Mapped Content:</b> Report names as top-level keys with mapped VID values</li>
 * </ul>
 *
 * <h3>Topic Routing:</h3>
 * <ul>
 *   <li><b>Mapped Events:</b> Published to {@code SFC.Event.Report.Topic} (events with defined EVENT names)</li>
 *   <li><b>Raw Events:</b> Published to {@code SFC.Event.Report.RawTopic} (events without defined names)</li>
 * </ul>
 *
 * <h3>Performance Optimizations:</h3>
 * <ul>
 *   <li>Uses {@link KafkaMappingCache} for fast lookups (events, reports, VIDs, topics, JsonMapper)</li>
 *   <li>Shared {@link JsonMapper} instance from cache for efficient JSON serialization across all DEOs</li>
 *   <li>Cached topic strings eliminate repeated config lookups</li>
 *   <li>Separate Stream/Function fields instead of concatenated "SF" field</li>
 * </ul>
 *
 * @see KafkaMappingCache
 * @see de.znt.pac.deo.triggerprovider.secs.SecsEvent
 * @since 1.0
 */
@CompileStatic
@Deo(description = '''
    This DEO expect standard S6F11 structure to publish to Kafka.
''')
class SecsEventAllPublishToKafka_1 {

    /** Logger instance for this DEO */
    public static Logger LOG = LogManager.getLogger(getClass())

    /** Kafka service for publishing messages */
    @DeoBinding
    KafkaService kafkaService

    /** SECS message containing the S6F11 event data */
    @DeoBinding
    SecsMessage secsMessage

    /** SECS event metadata (CEID, device ID, etc.) */
    @DeoBinding
    SecsEvent secsEvent

    /** Equipment that generated this event */
    @DeoBinding
    Equipment equipment


    /**
     * Executes the DEO to process and publish a SECS event to Kafka.
     *
     * <p><b>Processing Flow:</b></p>
     * <ol>
     *   <li>Retrieve cached configuration and JsonMapper from {@link KafkaMappingCache}</li>
     *   <li>Build Kafka message headers (eq, machineModel, ceid, stream, function)</li>
     *   <li>Build Kafka message content (timestamps, identifiers, SECS structure)</li>
     *   <li>Map event name if defined in machine configuration</li>
     *   <li>Process report list and map report/variable names if defined</li>
     *   <li>Route to appropriate Kafka topic (mapped event topic or raw event topic)</li>
     *   <li>Publish message and log result</li>
     * </ol>
     *
     * <p><b>Error Handling:</b></p>
     * <ul>
     *   <li>Returns early if no Kafka topic is configured</li>
     *   <li>Handles null/missing event and report definitions gracefully</li>
     *   <li>Logs success/failure of Kafka publication</li>
     * </ul>
     */
    @DeoExecute
    void execute() {

        // Get singleton cache instance for fast lookups and shared JsonMapper
        KafkaMappingCache kafkaMappingCache = KafkaMappingCache.getInstance()

        // Retrieve shared JsonMapper from cache (optimization: single instance across all DEOs)
        JsonMapper jsonMapper = kafkaMappingCache.getJsonMapper()

        // Early exit if no Kafka topic is configured
        String sfcTopic = kafkaMappingCache.getEventKafkaTopic()
        if (sfcTopic == null) {
            LOG.debug("{} not defined. Skipping", KafkaMappingCache.EVENT_KAFKA_TOPIC_PROPERTY_KEY)
            return
        }

        // Extract equipment and machine identifiers
        String eq = equipment.getSystemId()
        Machine machine = kafkaMappingCache.getMachine(equipment)
        String machineId = machine.getId()

        // Initialize Kafka message request with headers
        ProduceMessageRequest kafkaProduceRequest = new ProduceMessageRequest()
        kafkaProduceRequest.addHeader("eq", eq)
        kafkaProduceRequest.addHeader("machineModel", TiConfig.getMachineModel())

        // Add event metadata to headers and content
        Instant instant = Instant.now()
        long epochInstant = instant.toEpochMilli()
        long ceid = secsEvent.getCeid()
        kafkaProduceRequest.addHeader("ceid", Long.toString(ceid))

        // Separate Stream and Function fields (optimization: eliminates string interpolation)
        String stream = Byte.toString(secsMessage.getStream())
        String function = Short.toString(secsMessage.getFunction())
        kafkaProduceRequest.addHeader("stream", stream)
        kafkaProduceRequest.addHeader("function", function)
        kafkaProduceRequest.addContent("Stream", stream)
        kafkaProduceRequest.addContent("Function", function)

        // Add standard SECS event fields
        kafkaProduceRequest.addContent("CEID", ceid)
        kafkaProduceRequest.addContent("EqpId", eq)
        kafkaProduceRequest.addContent("DataId", secsMessage.getTransactionId())
        kafkaProduceRequest.addContent("DeviceId", secsEvent.getDeviceId())
        kafkaProduceRequest.addContent("LongTime", epochInstant)
        kafkaProduceRequest.addContent("DateTime", TiUtils.getFormattedDateOEU(epochInstant))

        // Build nested SECS structure with event and report mappings
        ObjectNode secsStructure = jsonMapper.createObjectNode()
        secsStructure.put("ceid", ceid)
        kafkaProduceRequest.addContent("secsStructure", secsStructure)

        // Look up event definition and add mapped name if available
        EQMachineEvent definedEvent = kafkaMappingCache.getDefinedEvent(machineId, ceid)
        if (definedEvent) {
            String eventName = definedEvent.getName()
            kafkaProduceRequest.addContent("EVENT", eventName)
            secsStructure.put("mappedName", eventName)
            kafkaProduceRequest.addHeader("event", eventName)
        }

        // Process S6F11 report list (Level 2 in SECS structure)
        SecsComposite reportList = SecsUtil.extract(secsMessage.getData(), SecsComposite.class, 2)
        if (reportList) {
            List<SecsComponent<?>> reports = reportList.getValueList()
            ArrayNode reportsNode = jsonMapper.createArrayNode()
            secsStructure.set("reports", reportsNode)

            // Iterate through each report in the event
            for (SecsComponent report : reports) {

                // Extract report ID (Level 0 in report structure)
                int reportId = SecsUtil.extract(report, Integer.class, 0)
                ObjectNode reportNode = jsonMapper.createObjectNode()
                reportNode.put("reportId", reportId)
                ArrayNode dataListNode = jsonMapper.createArrayNode()
                reportNode.set("data", dataListNode)
                reportsNode.add(reportNode)

                // Look up report definition and create mapped report node if available
                EQMachineReport definedReport = kafkaMappingCache.getDefinedReport(machineId, reportId)
                ObjectNode mappedReportNode = null
                if (definedReport) {
                    mappedReportNode = jsonMapper.createObjectNode()
                    mappedReportNode.put("Id", reportId)
                    String reportName = definedReport.getName()
                    kafkaProduceRequest.addContent(reportName, mappedReportNode)
                    reportNode.put("mappedName", reportName)
                }

                // Get iterator for defined VID names (used to map variable values)
                def definedValueEnum = definedReport?.getValueSet()?.elements()

                // Extract data list (Level 1 in report structure)
                SecsComposite dataList = SecsUtil.extract(report, SecsComposite.class, 1)
                List<SecsComponent<?>> valueList = dataList.getValueList()
                if (valueList) {
                    // Iterate through each data value in the report
                    for (SecsComponent data : valueList) {
                        ObjectNode dataNode = jsonMapper.createObjectNode()
                        JsonNode value = SecsUtil.getSecsItemValueAsJsonNode(data)
                        String type = SecsUtil.getSecsType(data)
                        dataNode.set("value", value)
                        dataNode.put("secsType", type)
                        dataListNode.add(dataNode)

                        // Map VID name if definition is available
                        if (definedValueEnum && definedValueEnum.hasMoreElements()) {
                            def definedValue = definedValueEnum.nextElement().toString()
                            def vidDef = kafkaMappingCache.getDefinedVid(machineId, definedValue)
                            if (vidDef) {
                                // Add VID metadata to data node
                                dataNode.put("mappedVid", vidDef.getSecsVID())
                                dataNode.put("mappedName", vidDef.getName())
                                dataNode.put("mappedType", vidDef.getSecsType())

                                // Add mapped VID value to report-level content
                                mappedReportNode.set(definedValue, value)
                            }
                        }
                    }
                }

            }

        }

        // Determine target Kafka topic based on event mapping status
        String rawTopic = kafkaMappingCache.getRawEventKafkaTopic()
        // Route to raw topic if event has no defined name
        if (definedEvent == null && rawTopic) {
            sfcTopic = rawTopic
        }

        // Publish to Kafka and log result
        def response = kafkaService.produceWithKey(eq, sfcTopic, kafkaProduceRequest)
        if (response != null && response.isSuccess()) {
            LOG.info("Published to Kafka successfully - topic: {}, CEID: {}, EqpId: {}", sfcTopic, ceid, eq)
        } else {
            LOG.error("Failed to publish to Kafka - topic: {}, CEID: {}, EqpId: {}", sfcTopic, ceid, eq)
        }

    }

}
