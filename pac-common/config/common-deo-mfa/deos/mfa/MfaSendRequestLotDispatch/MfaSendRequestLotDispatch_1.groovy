package mfa.MfaSendRequestLotDispatch

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Send request lot dispatch to MFA.<br/>
<b></b>
''')
class MfaSendRequestLotDispatch_1 {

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
        def topic = TiConfig.getStringProperty("MFA.RequestTopic","")
        def responseTopic = TiConfig.getStringProperty("MFA.ResponseTopic", "")
        def request = new ProduceMessageRequest()

        request.addContent(MFAConstant.MFA_REQ_REQUEST_ID, UUID.randomUUID())
        request.addContent(MFAConstant.MFA_REQ_REQUEST_TYPE, "request-lot-dispatch")
        request.addContent(MFAConstant.MFA_REQ_REPLY_TO, responseTopic)

        Map<String, Object> payload = new LinkedHashMap<>();
        def step = parameters.get(MFAConstant.MFA_WIP_SPEC) as String
        def lotId = parameters.get(MFAConstant.MFA_WIP_LOT) as String
        def runnigUlPort = parameters.get(MFAConstant.MFA_UNLOAD_PORT) as String
        def nextLPort = parameters.get(MFAConstant.MFA_NEXT_LOAD_PORT) as String

        payload.put(MFAConstant.MFA_PAYLOAD_OPERATION, step)
        payload.put(MFAConstant.MFA_PAYLOAD_TOOL_ID, equipment.systemId)
        payload.put(MFAConstant.MFA_PAYLOAD_RUNNING_LOT, lotId)
        payload.put(MFAConstant.MFA_PAYLOAD_RUNNING_ULOAD_PORT,runnigUlPort)
        payload.put(MFAConstant.MFA_PAYLOAD_NEXT_LOAD_PORT,nextLPort)
        request.addContent(MFAConstant.MFA_REQ_PAYLOAD, payload)

        if (responseTopic.isEmpty())
        {
            kafkaService.produce(topic, request)
        }
        else
        {
            def response = kafkaService.produceWithResponse(topic, responseTopic, 1000, request, 10000)
        }
    }
}