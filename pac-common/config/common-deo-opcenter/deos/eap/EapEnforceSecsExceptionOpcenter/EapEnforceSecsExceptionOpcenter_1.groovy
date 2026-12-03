package eap.EapEnforceSecsExceptionOpcenter

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.message.Message
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound_OPCENTER
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description = '''
Reacts to a specified equipment alarm or event.<br/><br/>
If the triggering <b>EquipmentEvent</b> is an alarm, looks up the
matching Schema Item under the <b>SecsExceptionHandler</b> mapping schema's <b>Alarm</b> component (matched by alarm
name, falling back to alarm ID); otherwise looks it up under the <b>Event</b> component (matched by event name). The
Schema Item's Unit field holds a comma-separated list of exception actions to execute, matching
<code>TiErrorHandler.EXCEPTION_ACTION_*</code>:
<ul>
    <li><b>LotHold</b> - puts the currently processing lot on hold in Opcenter.</li>
    <li><b>EquipmentState</b> - sets the equipment state in Opcenter.</li>
    <li><b>TrackOutZero</b> - cancels the WIP main track in operation for the currently processing lot.</li>
</ul>
''')
class EapEnforceSecsExceptionOpcenter_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutboundOPCENTER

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

    @DeoBinding
    private String equipmentDownState = "DOWN"

    @DeoExecute
    public void execute() {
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

        if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_MES_EQUIPMENT_STATE)) {
            def parameters = new HashMap()
            parameters.put("State", equipmentDownState)
            tiOutboundOPCENTER.handleSetEquipmentState(parameters)
        }

        processingJobs.each { job ->
            job.getContainers().each { container ->
                if (!equipment.getSystemId().equals(container.getCurrentProcessingEquipment())) {
                    return
                }

                if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_MES_TRACK_OUT_ZERO)) {
                    tiOutboundOPCENTER.handleGetWIPFlag(container)
                    if (container.getWIPFlag().equals("TrackOut")) {
                        tiOutboundOPCENTER.handleWIPMainCancelOperation(job, [container], false)

                        if (TiConfig.doLotReworkAfterTrackOutZero()) {
                            try {
                                def reworkReason = TiConfig.getTrackOutZeroLotReworkReason()
                                if (reworkReason.length() > 0) {
                                    tiOutboundOPCENTER.handleLotRework(container, true, reworkReason, "WIPSTEPS", container.getStep())
                                }
                            }
                            catch (Exception ignored) {
                            }
                        }

                        container.setState(TiContainerState.ABORTED)
                    }
                }

                if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD)) {
                    def lotHoldMessage = "[" + container.getId() + "] Putting lot on hold; Hold Reason: " + TiConfig.getEquipmentErrorHoldReason() + "; Comment: " + description
                    messageManager.addMessage(messageManager.createMessage(Message.Level.Error, lotHoldMessage))

                    def parameters = new HashMap()
                    parameters.put(DeoConstant.PARAM_CONTAINER, container.getId())
                    parameters.put(DeoConstant.PARAM_REASON, TiConfig.getEquipmentErrorHoldReason())
                    parameters.put(DeoConstant.PARAM_COMMENT, description)
                    tiOutboundOPCENTER.handleLotOnHold(parameters)

                    container.setState(TiContainerState.ABORTED)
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