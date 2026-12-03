package mfa.MfaSendReqLotDispatch

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.ItemNotFoundException
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.services.kafka.operation.ProduceMessageRequest
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.kafka.KafkaService

@CompileStatic
@Deo(description='''
Send request lot dispatch to MFA<br/>
<b></b>
''')
class MfaSendReqLotDispatch_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    KafkaService kafkaService

    @DeoBinding
    EquipmentEvent equipmentEvent = new EquipmentEvent("NULL")

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        if (equipmentEvent.getId() != "NULL")
        {
            def portId = ""
            try
            {
                portId = equipmentEvent.getMatchingStringValueFromAssignedReports(".*PortID.*")
            }
            catch (ItemNotFoundException e)
            {
                portId = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*PortID.*") + ""
            }

            def portTransferState = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*PortTransferState.*")
            if (TiConfig.getConfigSecsPortTransferStateReadyToUnload() == portTransferState.toString())
            {
                def mfaOperation = ""
                def mfaWipLot = ""
                equipment.getPortResources().each {
                    def logicalId = it.getPropertyContainer().getString("LogicalId", "")
                    if (logicalId.isInteger() && portId.toString().isInteger() && logicalId.toInteger() == portId.toInteger())
                    {
                        mfaOperation = it.getPropertyContainer().getString(MFAConstant.MFA_WIP_SPEC,"")
                        mfaWipLot = it.getPropertyContainer().getString(MFAConstant.MFA_WIP_LOT,"")
                    }
                }
                sendKafkaMessage(mfaOperation,mfaWipLot)
            }
        }
        else
        {
            def mfaOperation = equipment.getPropertyContainer().getString (MFAConstant.MFA_WIP_SPEC,"")
            def mfaWipLot = equipment.getPropertyContainer().getString (MFAConstant.MFA_WIP_LOT,"")
            sendKafkaMessage(mfaOperation,mfaWipLot)
        }
    }

    void sendKafkaMessage(String mfaOperation, String mfaWipLot)
    {
        def topic = TiConfig.getStringProperty("MFA.RequestTopic","")
        def responseTopic = TiConfig.getStringProperty("MFA.ResponseTopic", "")
        def request = new ProduceMessageRequest()

        request.addContent(MFAConstant.MFA_REQ_REQUEST_ID, UUID.randomUUID())
        request.addContent(MFAConstant.MFA_REQ_REQUEST_TYPE, "request-lot-dispatch")
        request.addContent(MFAConstant.MFA_REQ_REPLY_TO, responseTopic)

        Map<String, Object> payload = new LinkedHashMap<>()
        payload.put(MFAConstant.MFA_PAYLOAD_OPERATION, mfaOperation)
        payload.put(MFAConstant.MFA_PAYLOAD_TOOL_ID, equipment.getSystemId())
        payload.put(MFAConstant.MFA_PAYLOAD_RUNNING_LOT, mfaWipLot)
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