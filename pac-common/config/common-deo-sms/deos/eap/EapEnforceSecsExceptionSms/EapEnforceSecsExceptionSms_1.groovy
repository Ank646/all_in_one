package eap.EapEnforceSecsExceptionSms

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.TiConfig
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.message.Message
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.services.sms.SmsConstant
import de.znt.ti.scenario.TiOutbound_SMS
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Reacts to a specified equipment alarm or event.<br/><br/>
If the triggering <b>EquipmentEvent</b> is an alarm, looks up the
matching Schema Item under the <b>SecsExceptionHandler</b> mapping schema's <b>Alarm</b> component (matched by alarm
name, falling back to alarm ID); otherwise looks it up under the <b>Event</b> component (matched by event name). The
Schema Item's Unit field holds a comma-separated list of exception actions to execute, matching
<code>TiErrorHandler.EXCEPTION_ACTION_*</code>:
<ul>
    <li><b>LotHold</b> - puts every lot currently processing on the equipment on hold in SMS (W17).</li>
    <li><b>EquipmentState</b> - updates the SMS machine state for every lot currently processing on the equipment.</li>
</ul>
''')
class EapEnforceSecsExceptionSms_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_SMS tiOutbound

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "EquipmentEvent")
    private EquipmentEvent equipmentEvent

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoExecute
    public void execute()
    {
        def wrapper = new TiEquipmentEventWrapper(equipmentEvent)

        def logName
        def description
        def schemaItem

        if (wrapper.isSet()) {
            def alarmName = wrapper.getAlarmName()
            def alarmId = wrapper.getAlarmId().toString()
            logName = alarmName
            description = wrapper.getAlarmText()

            schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_SECS_EXCEPTION_HANDLER, TiMappingConstant.SCHEMA_COMPONENT_NAME_ALARM, alarmName)
            if (schemaItem == null) {
                schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_SECS_EXCEPTION_HANDLER, TiMappingConstant.SCHEMA_COMPONENT_NAME_ALARM, alarmId)
            }
        } else {
            def eventName = equipmentEvent.getName()
            logName = eventName
            description = eventName

            schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_SECS_EXCEPTION_HANDLER, TiMappingConstant.SCHEMA_COMPONENT_NAME_EVENT, eventName)
        }

        if (schemaItem == null || schemaItem.getUnit() == null || schemaItem.getUnit().trim().length() == 0) {
            return
        }

        List<String> actions = new ArrayList<String>()
        for (String action : schemaItem.getUnit().split(",")) {
            def trimmedAction = action.trim()
            if (trimmedAction.length() == 0) {
                continue
            }
            if (KNOWN_EXCEPTION_ACTIONS.contains(trimmedAction)) {
                actions.add(trimmedAction)
            } else {
                logger.warn("[" + logName + "] Unrecognized SecsExceptionHandler action '" + trimmedAction + "' in Unit; ignoring. Valid values: " + KNOWN_EXCEPTION_ACTIONS)
            }
        }

        List<TiProcessJob> processingJobs = processJobManager.getProcessJobs()

        processingJobs.each { job ->
            job.getContainers().each { container ->
                if (!equipment.getSystemId().equals(container.getCurrentProcessingEquipment())) {
                    return
                }

                if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD)) {
                    def lotHoldMessage = "[" + container.getId() + "] Putting lot on hold; Hold Reason: " + TiConfig.getEquipmentErrorHoldReason() + "; Comment: " + description
                    messageManager.addMessage(messageManager.createMessage(Message.Level.Error, lotHoldMessage))

                    def parameters = new HashMap()
                    parameters.put(SmsConstant.LOT_ID, container.getId())
                    parameters.put(SmsConstant.OPERATOR, "AUTO")
                    parameters.put(SmsConstant.COMMENT, TiConfig.getEquipmentErrorHoldReason())
                    parameters.put(SmsConstant.MANUFACTURING_FLAG, "Y")
                    tiOutbound.handleW17(parameters)

                    container.setState(TiContainerState.ABORTED)
                }

                if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_MES_EQUIPMENT_STATE)) {
                    def state = container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_EQUIPMENT_STATE).get().getPropertyContainer().getString("EquipmentState", "DOWN")
                    def parameters = new HashMap()
                    parameters.put(SmsConstant.LOT_ID, container.getId())
                    parameters.put(SmsConstant.ENTITY_ID, TiConfig.getPacService())
                    parameters.put(SmsConstant.ENTITY_TYPE, "720")
                    parameters.put(SmsConstant.ENTITY_STATE, state)
                    tiOutbound.handleUpdateMachineState(equipment, parameters)
                }
            }
        }
    }

    private static final List<String> KNOWN_EXCEPTION_ACTIONS = [
            TiErrorHandler.EXCEPTION_ACTION_MES_TRACK_OUT_ZERO,
            TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD,
            TiErrorHandler.EXCEPTION_ACTION_MES_EQUIPMENT_STATE,
            TiErrorHandler.EXCEPTION_ACTION_EQ_CARRIER_ACTION,
            TiErrorHandler.EXCEPTION_ACTION_EQ_PROCESS_JOB_ACTION,
            TiErrorHandler.EXCEPTION_ACTION_EQ_STOP_EQUIPMENT,
            TiErrorHandler.EXCEPTION_ACTION_EQ_TERMINAL_MESSAGE,
            TiErrorHandler.EXCEPTION_ACTION_SEND_EMAIL
    ]
}