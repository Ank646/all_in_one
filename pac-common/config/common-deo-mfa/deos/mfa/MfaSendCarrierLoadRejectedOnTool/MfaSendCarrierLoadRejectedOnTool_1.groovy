package mfa.MfaSendCarrierLoadRejectedOnTool

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.services.kafka.operation.ProduceMessageRequest
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.kafka.KafkaService

@CompileStatic
@Deo(description='''
Notify the MFA on the load carrier rejected by equipment or PAC.<br/>
<b></b>
''')
class MfaSendCarrierLoadRejectedOnTool_1 {

    private static  requestType = "CarrierLoadRejectedOnToolPort"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    KafkaService kafkaService

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute
    public void execute()
    {
        def carrierId = parameters.get( MFAConstant.CARRIER_ID) as String
        def portId = parameters.get( MFAConstant.PORT_ID) as String

        def topics = TiConfig.getStringProperty("MFA.RequestTopic", "")
        def request = new ProduceMessageRequest();
        request.addContent(MFAConstant.MFA_REQ_CLIENT_ID, "EAP")
        //TODO:: need check with TI AMHSDeviceType 1) would different MC have different value ? if yes need set at Ticonfig (machine properties)
        request.addContent(MFAConstant.MFA_REQ_AMHS_DEVICE_TYPE, "ProcessTool")
        request.addContent(MFAConstant.MFA_REQ_REPORT_MESSAGE_ID, UUID.randomUUID())
        request.addContent(MFAConstant.MFA_REQ_REPORT_ID, requestType)

        Map<String, Object> payload = new HashMap<>();
        payload.put(MFAConstant.MFA_PAYLOAD_TOOL_ID, equipment.systemId)
        payload.put(MFAConstant.MFA_PAYLOAD_PORT_ID, portId)
        payload.put(MFAConstant.MFA_PAYLOAD_CARRIER_ID, carrierId)
        payload.put(MFAConstant.MFA_PAYLOAD_REJECT_REASON, "Carrier verification fails")

        request.addContent(MFAConstant.MFA_REQ_PAYLOAD, payload)
        def response = kafkaService.produce(topics, request)

        logger.info("Send MFA topic - $requestType :" + response);
        uiLogger.info("Send MFA topic - $requestType : "+response.success)
    }
}