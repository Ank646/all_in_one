package eap.EapHandleTrackOutLotCarrier

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.EAPConstant
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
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
This DEO handle the Kafka message track out lot carrier.
''')
class EapHandleTrackOutLotCarrier_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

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
        def lotCarrier = payloadNode.path(EAPConstant.EAP_PAYLOAD_LOT_CARRIER).asText()

        TiProcessJob tiProcessJob = null
        TiContainer tiContainer = null
        if (lotCarrier.length() > 0)
        {
            def lotId = resolveLotId(lotCarrier)
            tiProcessJob = tiProcessJobManager.getProcessJobByContainerId(lotId).isPresent() ? tiProcessJobManager.getProcessJobByContainerId(lotId).get() : null
            tiContainer = tiProcessJob != null ? tiProcessJob.getContainerById(lotId).get() : null
        }
        else if (TiConfig.eapFirstJobWipOp())
        {
            tiProcessJob = tiProcessJobManager.getProcessJobs().size() > 0 ? tiProcessJobManager.getProcessJobs().get(0) : null
            tiContainer = tiProcessJob != null ? tiProcessJob.getMainContainer().get() : null
        }

        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_LOT_CARRIER, lotCarrier)
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_EQUIPMENT, equipment)
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_PROCESSJOB, tiProcessJob)
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_CONTAINER, tiContainer)
        Boolean status = (Boolean) deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiWipBasePage.DEO_TRIGGER_CATEGORY, TiWipBasePage.DEO_TRIGGER_TRACK_OUT, bindingMap)

        String replyText = ""
        if (status == null)
        {
            status = false
            replyText = "Lot / Carrier Track Out failed"
        }
        else if (status)
        {
            replyText = "Lot / Carrier Track Out successfully"
        }
        sendReply(root, replyText, status, [], [])
    }

    String resolveLotId(def carrierId)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_USER_INPUT, carrierId)
        return (String) deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiOperatorMainPage.DEO_TRIGGER_CATEGORY, TiOperatorMainPage.DEO_TRIGGER_RESOLVE_LOT_ID, bindingMap)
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