package mfa.MfaReceiveCarrierPlaceOnToolLoadPort

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.pac.uiflow.pages.TiWipBasePage
import de.znt.ti.scenario.TiOutbound_MFA
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description = '''
This DEO handle the Kafka message carrier place on tool.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Verify that the tool id in the message matches the machine. If it matches, create a job; if it does not matches, send Kafka message Carrier Load Reject</li>
</ul>
''',
        delegates = [
                @DeoTriggerReference(id = TiOperatorMainPage.DEO_TRIGGER_CREATE_JOB_CLICKED, category = TiOperatorMainPage.DEO_TRIGGER_CATEGORY, provider = TiOperatorMainPage.DEO_TRIGGER_PROVIDER),
                @DeoTriggerReference(id = TiWipBasePage.DEO_TRIGGER_TRACK_IN, category = TiWipBasePage.DEO_TRIGGER_CATEGORY, provider = TiOperatorMainPage.DEO_TRIGGER_PROVIDER)
        ])
class MfaReceiveCarrierPlaceOnToolLoadPort_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "KafkaMessage")
    String kafkaMessage

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding(id = "DeoEventDispatcher")
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding(id="TiOutbound_MFA")
    TiOutbound_MFA tiOutbound_mfa

    @DeoExecute
    public void execute()
    {
        def operatorId = TiConfig.getOpcenterUser()
        def mapper = new ObjectMapper()

        JsonNode root = mapper.readTree(kafkaMessage)
        JsonNode reportId = root.path("reportId")

        if(!reportId.asText().equalsIgnoreCase("CarrierPlacedOnToolLoadPort"))
        {
            logger.info("MFA report Id received : "+reportId.asText())
            throw new DeoExecutionException("Incorrect kafka report received")
        }

        uiLogger.info("Receive MFA Msg : CarrierPlaceOnToolLoadPort")
        def payload = root.path("payload")
        def toolId = payload.path("toolId")
        def carrierId = payload.path("carrierId").asText()
        def portId = payload.path("portId").asInt()
        if(!toolId.isMissingNode() && toolId.asText().equalsIgnoreCase(equipment.systemId))
        {
            def lotId = ResolveLotID(carrierId)

            TiProcessJob tiProcessJob = new TiProcessJob(lotId)

            TiContainer tiContainer = tiProcessJob.addContainer(lotId)
            tiContainer.setOperatorId(operatorId)
            tiContainer.setCarrierId(carrierId)

            Map<String, Object> bindingMap_CreateJob = new HashMap<>();
            bindingMap_CreateJob.put(TiOperatorMainPage.DEO_PARAMETER_USER_INPUT,carrierId)
            bindingMap_CreateJob.put(TiOperatorMainPage.DEO_PARAMETER_OPERATOR_ID,operatorId)
            bindingMap_CreateJob.put(TiOperatorMainPage.DEO_PARAMETER_LOT_ID,lotId)
            bindingMap_CreateJob.put(TiOperatorMainPage.DEO_PARAMETER_PORT_RESOURCE,null)
            bindingMap_CreateJob.put(TiOperatorMainPage.DEO_PARAMETER_PROCESS_JOB,tiProcessJob)
            bindingMap_CreateJob.put(TiOperatorMainPage.DEO_PARAMETER_CONTAINER,tiProcessJob.getMainContainer().get())
            TriggerCreateJob(bindingMap_CreateJob)
        }
        else
        {
            Map<String, Object> parameters = new HashMap<>();
            parameters.put(MFAConstant.PORT_ID, portId.toString())
            parameters.put(MFAConstant.CARRIER_ID,carrierId)

            tiOutbound_mfa.handleCarrierLoadRejected(equipment, parameters)
        }
    }

    String ResolveLotID(String carrierId) throws DeoExecutionException
    {
        Map<String, Object> bindingMap_ResolveLotId = new HashMap<>();
        bindingMap_ResolveLotId.put(TiOperatorMainPage.DEO_PARAMETER_USER_INPUT,carrierId)
        try {
            def lotID = deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiOperatorMainPage.DEO_TRIGGER_CATEGORY, TiOperatorMainPage.DEO_TRIGGER_RESOLVE_LOT_ID, bindingMap_ResolveLotId)

            return lotID
        }catch (Exception e)
        {
            throw  new DeoExecutionException(e)
        }
    }
    Object TriggerCreateJob(Map<String, Object> bindingMap) throws DeoExecutionException
    {
        try
        {
            uiLogger.info("Init : Create Job")
            deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER,TiOperatorMainPage.DEO_TRIGGER_CATEGORY,TiOperatorMainPage.DEO_TRIGGER_CREATE_JOB_CLICKED,bindingMap)
        }
        catch (Exception e)
        {
            logger.error(e)
            throw new DeoExecutionException(e)
        }
    }
}