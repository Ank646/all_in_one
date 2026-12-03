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

package kafka.EapHandleKafkaIncomingMessage

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.EAPConstant
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.ti.scenario.TiInbound_EAP
import de.znt.ti.scenario.TiInbound_MFA
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.apache.kafka.clients.consumer.ConsumerRecord
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper


@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the handling of received Kafka message to specific Kafka Message Scenarios
''')
class EapHandleKafkaIncomingMessage_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    ConsumerRecord consumerRecord

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiInbound_MFA tiInboundMfa

    @DeoBinding
    TiInbound_EAP tiInboundEap

    @DeoExecute
    public void execute()
    {
        def key = consumerRecord.key()
        def value = consumerRecord.value().toString()
        def topic = consumerRecord.topic()

        def mapper = new ObjectMapper()
        JsonNode root = mapper.readTree(value)

        logger.info("Consumed record with key: " + key + ", value: " + value + ", topic:" + topic);
        if (topic == TiConfig.getStringProperty("MFA.Event.Report",""))
        {
            JsonNode reportId = root.path(MFAConstant.MFA_REQ_REPORT_ID)
            if(!reportId.isMissingNode())
            {
                def reportName = reportId.asText()

                switch (reportName)
                {
                    case "CarrierPlacedOnToolLoadPort":
                        def toolid = root.path(MFAConstant.MFA_REQ_PAYLOAD).path(MFAConstant.MFA_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundMfa.handleCarrierPlaceOnToolLoadPort(equipment, value)
                        }
                        break
                }
            }
        }
        else if (topic == TiConfig.getStringProperty("Eap.Request",""))
        {
            JsonNode requestName = root.path(EAPConstant.EAP_REQ_REQUEST_NAME)
            if (!requestName.isMissingNode())
            {
                switch (requestName.asText())
                {
                    case TiInbound_EAP.TRIGGER_VALIDATE_LOT_CARRIER:
                        def toolid = root.path(EAPConstant.EAP_REQ_PAYLOAD).path(EAPConstant.EAP_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundEap.handleValidateLot(equipment, value)
                        }
                        break
                    case TiInbound_EAP.TRIGGER_TRACK_IN:
                        def toolid = root.path(EAPConstant.EAP_REQ_PAYLOAD).path(EAPConstant.EAP_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundEap.handleTrackIn(equipment, value)
                        }
                        break
                    case TiInbound_EAP.TRIGGER_TRACK_OUT:
                        def toolid = root.path(EAPConstant.EAP_REQ_PAYLOAD).path(EAPConstant.EAP_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundEap.handleTrackOut(equipment, value)
                        }
                        break
                    case TiInbound_EAP.TRIGGER_QUERY_EQUIPMENT_VARIABLES:
                        def toolid = root.path(EAPConstant.EAP_REQ_PAYLOAD).path(EAPConstant.EAP_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundEap.handleQueryEquipmentVariables(equipment, value)
                        }
                        break
                    case TiInbound_EAP.TRIGGER_HOST_COMMAND:
                        def toolid = root.path(EAPConstant.EAP_REQ_PAYLOAD).path(EAPConstant.EAP_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundEap.handleSendRemoteCommand(equipment, value)
                        }
                        break
                    case TiInbound_EAP.TRIGGER_TOOL_COMMAND:
                        def toolid = root.path(EAPConstant.EAP_REQ_PAYLOAD).path(EAPConstant.EAP_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundEap.handleToolCommand(equipment, value)
                        }
                        break
                    case TiInbound_EAP.TRIGGER_CUSTOM_ACTION:
                        def toolid = root.path(EAPConstant.EAP_REQ_PAYLOAD).path(EAPConstant.EAP_PAYLOAD_TOOL_ID).asText()
                        if (toolid == equipment.getSystemId())
                        {
                            tiInboundEap.handleCustomAction(equipment, value)
                        }
                        break
                }
            }
        }
    }
}