package mfa.MfaSendControlState

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.machine.state.ControlState
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class MfaSendControlState_1 {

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
        request.addContent(MFAConstant.MFA_REQ_REPORT_ID, "deviceStateChanged")

        Map<String, Object> payload = new LinkedHashMap<>();

        if (!parameters.containsKey(MFAConstant.MFA_PAYLOAD_NEW_CONTROL_STATE))
        {
            def tiEquipmentWrapper = new TiEquipmentWrapper(equipment);
            String cStateName
            def ControlState persistedControlState
            if (tiEquipmentWrapper.getConnectionState().isConnected())
            {
                persistedControlState  = tiEquipmentWrapper.getControlState()
                cStateName = persistedControlState.getStateName()
            }
            else
            {
                persistedControlState  = tiEquipmentWrapper.getControlState();
                persistedControlState.setOffline()
                cStateName = persistedControlState.getStateName()
            }
            payload.put(MFAConstant.MFA_PAYLOAD_NEW_CONTROL_STATE, cStateName)
        }
        else
        {
            payload.put(MFAConstant.MFA_PAYLOAD_NEW_CONTROL_STATE, parameters.get(MFAConstant.MFA_PAYLOAD_NEW_CONTROL_STATE).toString())
        }

        payload.put(MFAConstant.MFA_PAYLOAD_DEVICE_ID, equipment.getSystemId())
        request.addContent(MFAConstant.MFA_REQ_PAYLOAD, payload)

        kafkaService.produce(topic, request)
    }
}