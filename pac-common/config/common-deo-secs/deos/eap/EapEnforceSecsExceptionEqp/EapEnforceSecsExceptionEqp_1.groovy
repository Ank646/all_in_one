package eap.EapEnforceSecsExceptionEqp

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.PacConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Reacts to a specified equipment alarm or event.<br/><br/>
If the triggering <b>EquipmentEvent</b> is an alarm, looks up the
matching Schema Item under the <b>SecsExceptionHandler</b> mapping schema's <b>Alarm</b> component (matched by alarm
name, falling back to alarm ID); otherwise looks it up under the <b>Event</b> component (matched by event name). The
Schema Item's Unit field holds a comma-separated list of exception actions to execute, matching
<code>TiErrorHandler.EXCEPTION_ACTION_*</code>:
<ul>
    <li><b>TerminalMessage</b> - sends a terminal message with the alarm/event description.</li>
    <li><b>CarrierAction</b> - cancels verified carriers on the equipment.</li>
    <li><b>ProcessJobAction</b> - cancels the currently processing lot's process job.</li>
    <li><b>StopEquipment</b> - stops the equipment.</li>
</ul>
''')
class EapEnforceSecsExceptionEqp_1 {

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "EquipmentEvent")
    private EquipmentEvent equipmentEvent

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutbound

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

        if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_EQ_TERMINAL_MESSAGE)) {
            def parameters = new HashMap()
            parameters.put(DeoConstant.PARAM_MESSAGE, description)
            try {
                tiOutbound.handleS10F3SendTerminalMessage(equipment.getId(), parameters)
            }
            catch (Exception ignored) {
            }
        }

        if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_EQ_CARRIER_ACTION)) {
            processingJobs.each { job ->
                if (!job.getContainers().any { equipment.getSystemId().equals(it.getCurrentProcessingEquipment()) }) {
                    return
                }
                job.getCarriers().each {
                    if (it.getPropertyContainer().getString("E87-CarrierIdStatus", "") == "Verified") {
                        def carrierId = it.getId()
                        def portId = it.getPropertyContainer().getInteger("Ptn", 0)
                        def eqpPortId = it.getPropertyContainer().getInteger("EquipmentPortId", 0)
                        eqpPortId = eqpPortId > 0 ? eqpPortId : portId

                        def serviceName = PacConfig.getStringProperty("EquipmentScenario.PortEquipmentMap." + portId.toString(), equipment.getId() as String)
                        Map<String, Object> parameters = new HashMap<>()
                        parameters.put(DeoConstant.PARAM_DATA_ID, "1")
                        parameters.put(DeoConstant.PARAM_CARRIER_ACTION, "CancelCarrier")
                        parameters.put(DeoConstant.PARAM_CARRIER_ID, carrierId)
                        parameters.put(DeoConstant.PARAM_PTN, eqpPortId)

                        try {
                            tiOutbound.handleS3F17CarrierAction(serviceName, parameters)
                        }
                        catch (Exception ignored) {
                        }
                    }
                }
            }
        }

        if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_EQ_PROCESS_JOB_ACTION)) {
            processingJobs.each { job ->
                job.getContainers().each { container ->
                    if (!equipment.getSystemId().equals(container.getCurrentProcessingEquipment())) {
                        return
                    }
                    def pjid = container.getProcessJobId()
                    if (pjid.length() > 0) {
                        def parameters = new HashMap<String, Object>()
                        parameters.put(DeoConstant.PARAM_PJ_ID, pjid)
                        parameters.put(DeoConstant.PARAM_CMD, "CANCEL")
                        try {
                            tiOutbound.handleS16F5ProcessJobCommand(equipment.getId(), parameters)
                        }
                        catch (Exception ignored) {
                        }
                    }
                }
            }
        }

        if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_EQ_STOP_EQUIPMENT)) {
            def parameters = new HashMap<String, Object>()
            parameters.put("Cmd", "STOP")
            try {
                tiOutbound.handleS2F41StopEquipment(equipment.getId(), parameters)
            }
            catch (Exception ignored) {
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
