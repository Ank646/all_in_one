package mfa.MfaSendAccessMode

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
class MfaSendAccessMode_1 {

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
        def request = new ProduceMessageRequest()

        request.addContent(MFAConstant.MFA_REQ_REPORT_MESSAGE_ID, UUID.randomUUID())
        request.addContent(MFAConstant.MFA_REQ_AMHS_DEVICE_TYPE, "ProcessTool")
        request.addContent(MFAConstant.MFA_REQ_AMHS_DEVICE_ID, equipment.getSystemId())
        request.addContent(MFAConstant.MFA_REQ_REPORT_ID, "portAccessModeChanged")

        def portId = parameters.get(MFAConstant.PORT_ID) as String
        def accessMode = parameters.get(MFAConstant.MFA_ACCESS_MODE) as String
        def amhsToolPortId = TiUtils.getMFAPortId(equipment.getSystemId(), portId)

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(MFAConstant.MFA_PAYLOAD_DEVICE_ID, equipment.getSystemId())
        payload.put(MFAConstant.MFA_PAYLOAD_PORT_ID, portId)
        payload.put(MFAConstant.MFA_PAYLOAD_ACCESS_MODE, accessMode)
        payload.put(MFAConstant.MFA_PAYLOAD_AMHS_TOOL_PORT_ID,amhsToolPortId)
        request.addContent(MFAConstant.MFA_REQ_PAYLOAD, payload)

        //${BUILDING}_{TOOLID}_{PORTTYPE}-P0{$serialPortID}
        //{PORTTYPE} can be UL, U, L
        //UL= Unload and Unload, U is Unload only, L is Load only.
        kafkaService.produce(topic, request)
    }
}