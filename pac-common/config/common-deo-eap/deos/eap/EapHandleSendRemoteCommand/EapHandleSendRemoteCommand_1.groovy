package eap.EapHandleSendRemoteCommand

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.EAPConstant
import de.znt.pac.MFAConstant
import de.znt.pac.mapping.MappingManager
import de.znt.pac.util.TiUtils
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description = '''
This DEO handle the Kafka message query equipment variables.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Verify that the tool id in the message matches the machine. If it matches, query the requested equipment variables & send Kafka message reply</li>
</ul>
''')
class EapHandleSendRemoteCommand_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "KafkaMessage")
    String kafkaMessage

    @DeoBinding(id="TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound_equipment

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoBinding
    KafkaService kafkaService

    @DeoExecute
    public void execute()
    {
        def mapper = new ObjectMapper()

        JsonNode root = mapper.readTree(kafkaMessage)
        JsonNode requestNameNode = root.path(EAPConstant.EAP_REQ_REQUEST_NAME)
        JsonNode payloadNode = root.path(EAPConstant.EAP_REQ_PAYLOAD)

        JsonNode amhsDeviceType = root.path(MFAConstant.MFA_REQ_AMHS_DEVICE_TYPE)
        JsonNode amhsDeviceId = root.path(MFAConstant.MFA_REQ_AMHS_DEVICE_ID)

        def mfaEqCommandsMap = TiUtils.retrieveSchemaItems(mappingManager, TiMappingConstant.SCHEMA_NAME_EAP, TiMappingConstant.SCHEMA_COMPONENT_NAME_REMOTE_COMMAND)

        def parameters = new HashMap<String, Object>()
        def variableNameList = new ArrayList<>()

        def remoteCommand = payloadNode.path(EAPConstant.EAP_PAYLOAD_REMOTE_COMMAND)
        def queryName = remoteCommand.asText()
        def commandName = mfaEqCommandsMap.containsKey(queryName) ? mfaEqCommandsMap.get(queryName).get("description") : queryName

        parameters.put(DeoConstant.PARAM_CMD, commandName)
        def ack = tiOutbound_equipment.handleS2F41GeneralHostCommandWithReturnAck(equipment.getId(), parameters)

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
            payload.put(EAPConstant.EAP_PAYLOAD_COMMAND_ACK, ack.toString())

            request.addContent(EAPConstant.EAP_REQ_PAYLOAD, payload)
            def response = kafkaService.produce(replyTo.asText(), request)
        }
    }
}