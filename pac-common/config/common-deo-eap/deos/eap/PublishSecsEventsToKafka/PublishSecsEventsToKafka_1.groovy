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

package eap.PublishSecsEventsToKafka

import de.znt.ZTypes.ZList
import de.znt.ZTypes.ZType
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsEvent
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.event.EquipmentEventFactory
import de.znt.pac.domainobject.event.EquipmentReport
import de.znt.pac.domainobject.filter.FilterAllDomainObjects
import de.znt.pac.domainobject.filter.FilterDomainObject
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import de.znt.services.kafka.operation.ProduceMessageResponse
import de.znt.zutil.container.PropertyContainerImpl
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Publishes a SECS equipment event (S6F11) and its associated reports to Kafka, keyed by the PAC service name.
''')
class PublishSecsEventsToKafka_1 {

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    KafkaService kafkaService

    @DeoBinding(id = "SecsEvent")
    SecsEvent secsEvent

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute() {

        def event = EquipmentEventFactory.createEquipmentEvent(secsEvent, equipment)
        def ceid = secsEvent.getCeid()
        def ceidToExclude = TiConfig.getStringArrayProperty("Kafka.Event.Exclude.CEID","",",")

        if (ceid.toString() in ceidToExclude) {
            logger.debug("Skipping publish for excluded CEID: " + ceid)
            return
        }

        def request = new ProduceMessageRequest();
        fillRequestContent(request, event)
        def pacService = TiConfig.getPacService()
        request.addContent("EqpId", pacService)
        request.addContent("CEID", ceid.toString())
        request.addContent("EVENT", event.getName())
        request.addContent("SF", "S6F11")
        def topic = TiConfig.getStringProperty("Kafka.Event.Topic","")

        if (!topic) {
            logger.warn("Skipping publish to Kafka - Kafka.Event.Topic is not configured, CEID: " + ceid + ", EqpId: " + pacService)
            return
        }

        publish(topic, pacService, request, "CEID: " + ceid + ", EqpId: " + pacService)
    }

    private void publish(String topic, String pacService, ProduceMessageRequest request, String context) {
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

    private void fillRequestContent(ProduceMessageRequest request, EquipmentEvent equipmentEvent) {
        def reports = equipmentEvent.getEquipmentReports(new FilterAllDomainObjects() as FilterDomainObject<EquipmentReport>)
        for (final def rpt in reports) {
            HashMap<String, Object> jsonContent = new HashMap<>()
            def zListModel = ((PropertyContainerImpl) rpt.getPropertyContainer()).getListModel()
            for (int i = 0; i < zListModel.getElementCount(); i++) {
                def zModel = zListModel.getElementAt(i)
                def key = zModel.getZIdentifier().getZID()
                if (zModel instanceof ZList) {
                    fillRequestContent(key, (ZList) zModel, jsonContent)
                } else {
                    def value = rpt.getPropertyContainer().getValueAsString(key, "")
                    jsonContent.put(key, value)
                }
            }

            request.addContent(rpt.getName(), jsonContent)
        }
    }

    private void fillRequestContent(String key, ZList zModel, HashMap<String, Object> jsonContent) {
        for (int i = 0; i < zModel.getElementCount(); i++) {
            def model = zModel.getElementAt(i)
            def k = ""
            if (model.getZIdentifier() != null) {
                k = model.getZIdentifier().getZID()
            } else {
                k = (i + 1) + ""
            }
            if (model instanceof ZList) {
                fillRequestContent(key + "." + k, model, jsonContent)
            } else {
                def value = ZType.getValueAsString(model)
                jsonContent.put(key + "." + k, value)
            }
        }
    }
}