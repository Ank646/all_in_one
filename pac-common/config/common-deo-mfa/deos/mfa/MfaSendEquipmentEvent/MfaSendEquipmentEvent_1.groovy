package mfa.MfaSendEquipmentEvent

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.pac.util.TiUtils
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Send access mode state to MFA.<br/>
<b></b>
''')
class MfaSendEquipmentEvent_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoBinding
    KafkaService kafkaService

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def topic = TiConfig.getStringProperty("AMHS.Event.Report","")
        def reportId = parameters.getOrDefault(MFAConstant.MFA_REQ_REPORT_ID, "").toString()
        if (topic != "" && reportId)
        {
            def request = new ProduceMessageRequest()

            request.addContent(MFAConstant.MFA_REQ_REPORT_MESSAGE_ID, UUID.randomUUID())
            request.addContent(MFAConstant.MFA_REQ_AMHS_DEVICE_TYPE, "ProcessTool")
            request.addContent(MFAConstant.MFA_REQ_AMHS_DEVICE_ID, equipment.getSystemId())
            request.addContent(MFAConstant.MFA_REQ_REPORT_ID, reportId)

            Map<String, Object> payload = new LinkedHashMap<>()
            payload.put(MFAConstant.MFA_PAYLOAD_TOOL_ID, equipment.getSystemId())
            if (parameters.containsKey(MFAConstant.MFA_PAYLOAD_PORT_ID))
            {
                payload.put(MFAConstant.MFA_PAYLOAD_PORT_ID, parameters.get(MFAConstant.MFA_PAYLOAD_PORT_ID).toString())
            }
            if (parameters.containsKey(MFAConstant.MFA_PAYLOAD_PROCESS_PROGRAM))
            {
                payload.put(MFAConstant.MFA_PAYLOAD_PROCESS_PROGRAM, parameters.get(MFAConstant.MFA_PAYLOAD_PROCESS_PROGRAM).toString())
            }
            if (parameters.containsKey(MFAConstant.MFA_PAYLOAD_LOT))
            {
                payload.put(MFAConstant.MFA_PAYLOAD_LOT, parameters.get(MFAConstant.MFA_PAYLOAD_LOT).toString())
            }
            if (parameters.containsKey(MFAConstant.MFA_PAYLOAD_AMHS_TOOL_PORT_ID))
            {
                payload.put(MFAConstant.MFA_PAYLOAD_AMHS_TOOL_PORT_ID, parameters.get(MFAConstant.MFA_PAYLOAD_AMHS_TOOL_PORT_ID).toString())
            }
            request.addContent(MFAConstant.MFA_REQ_PAYLOAD, payload)

            kafkaService.produce(topic, request)
        }
    }
}