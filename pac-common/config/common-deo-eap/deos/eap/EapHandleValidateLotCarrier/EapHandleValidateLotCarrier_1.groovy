package eap.EapHandleValidateLotCarrier

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.EAPConstant
import de.znt.pac.MFAConstant
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.pac.uiflow.pages.TiWipBasePage
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description = '''
This DEO handle the Kafka message validate lot carrier.
''')
class EapHandleValidateLotCarrier_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "KafkaMessage")
    String kafkaMessage

    @DeoBinding
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding
    KafkaService kafkaService

    @DeoExecute
    public void execute()
    {
        def mapper = new ObjectMapper()

        JsonNode root = mapper.readTree(kafkaMessage)
        JsonNode payloadNode = root.path(EAPConstant.EAP_REQ_PAYLOAD)
        JsonNode lotCarrierNode = payloadNode.path(EAPConstant.EAP_PAYLOAD_LOT_CARRIER)
        String lotCarrier
        if (lotCarrierNode.isArray()) {
            List<String> values = []
            lotCarrierNode.each { values.add(it.asText()) }
            lotCarrier = values.join(",")
        } else {
            lotCarrier = lotCarrierNode.asText()
        }

        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_LOT_CARRIER, lotCarrier)
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_EQUIPMENT, equipment)
        def result = (Map) deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiWipBasePage.DEO_TRIGGER_CATEGORY, TiWipBasePage.DEO_TRIGGER_TRACK_IN_VALIDATION, bindingMap)

        String replyText = ""
        Boolean status = false
        List availablePorts = []
        List availablePortStates = []
        if (result != null)
        {
            replyText = result.getOrDefault(EAPConstant.EAP_PAYLOAD_COMMAND_RESULT, "Failed to validate, unknown result") as String
            status = result.getOrDefault(EAPConstant.EAP_PAYLOAD_COMMAND_STATUS, false) as Boolean
            availablePorts = result.getOrDefault(EAPConstant.EAP_PAYLOAD_AVAILABLE_PORTS, []) as List
            availablePortStates = result.getOrDefault(EAPConstant.EAP_PAYLOAD_AVAILABLE_PORTSTATES, []) as List
        }
        sendReply(root, replyText, status, availablePorts, availablePortStates)
    }

    private sendReply(JsonNode root, String replyText, Boolean status, List availablePorts, List availablePortStates)
    {
        JsonNode requestNameNode = root.path(EAPConstant.EAP_REQ_REQUEST_NAME)
        JsonNode amhsDeviceType = root.path(MFAConstant.MFA_REQ_AMHS_DEVICE_TYPE)
        JsonNode amhsDeviceId = root.path(MFAConstant.MFA_REQ_AMHS_DEVICE_ID)

        JsonNode requestMessageId = root.path(EAPConstant.EAP_REQ_REQUEST_MESSAGE_ID)
        JsonNode replyTo = root.path(EAPConstant.EAP_REQ_REPLY_TO)
        if (replyTo.asText().length() > 0 && requestMessageId.asText().length() > 0)
        {
            def request = new ProduceMessageRequest()
            request.addContent(EAPConstant.EAP_REQ_REQUEST_MESSAGE_ID, requestMessageId.asText())
            request.addContent(EAPConstant.EAP_REQ_REQUEST_NAME, requestNameNode.asText())
            request.addContent(EAPConstant.EAP_REQ_REPLY_TO, replyTo.asText())
            if (!amhsDeviceType.isMissingNode())
            {
                request.addContent(MFAConstant.MFA_REQ_AMHS_DEVICE_TYPE, amhsDeviceType.asText())
            }
            if (!amhsDeviceId.isMissingNode())
            {
                request.addContent(MFAConstant.MFA_REQ_AMHS_DEVICE_ID, amhsDeviceId.asText())
            }

            Map<String, Object> payload = new HashMap<>()
            payload.put(EAPConstant.EAP_PAYLOAD_TOOL_ID, equipment.systemId)
            payload.put(EAPConstant.EAP_PAYLOAD_COMMAND_RESULT, replyText)
            payload.put(EAPConstant.EAP_PAYLOAD_COMMAND_STATUS, status ? "SUCCESS" : "FAILED")
            if (!availablePorts.isEmpty())
            {
                payload.put(EAPConstant.EAP_PAYLOAD_AVAILABLE_PORTS, availablePorts)
                payload.put(EAPConstant.EAP_PAYLOAD_AVAILABLE_PORTSTATES, availablePortStates)
            }

            request.addContent(EAPConstant.EAP_REQ_PAYLOAD, payload)
            def response = kafkaService.produce(replyTo.asText(), request)
        }
    }
}