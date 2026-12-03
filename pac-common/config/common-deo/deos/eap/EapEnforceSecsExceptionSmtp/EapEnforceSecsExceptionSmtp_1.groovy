package eap.EapEnforceSecsExceptionSmtp

import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound_SMTP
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
    <li><b>SendEmail</b> - sends an email notification (recipients from the <b>EmailNotification</b> schema) with the alarm/event text.</li>
</ul>
''')
class EapEnforceSecsExceptionSmtp_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_SMTP tiOutboundSMTP

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "EquipmentEvent")
    private EquipmentEvent equipmentEvent

    @DeoExecute
    public void execute() {
        def wrapper = new TiEquipmentEventWrapper(equipmentEvent)

        def logName
        def description
        def typeLabel
        def schemaItem

        if (wrapper.isSet()) {
            def alarmName = wrapper.getAlarmName()
            def alarmId = wrapper.getAlarmId().toString()
            logName = alarmName
            description = wrapper.getAlarmText()
            typeLabel = "Alarm"

            schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_SECS_EXCEPTION_HANDLER, TiMappingConstant.SCHEMA_COMPONENT_NAME_ALARM, alarmName)
            if (schemaItem == null) {
                schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_SECS_EXCEPTION_HANDLER, TiMappingConstant.SCHEMA_COMPONENT_NAME_ALARM, alarmId)
            }
        } else {
            def eventName = equipmentEvent.getName()
            logName = eventName
            description = eventName
            typeLabel = "Event"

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

        if (actions.contains(TiErrorHandler.EXCEPTION_ACTION_SEND_EMAIL)) {
            sendEmailNotification(typeLabel, description)
        }
    }

    void sendEmailNotification(String typeLabel, String message)
    {
        def header = equipment.getSystemId() + " " + typeLabel
        def body = message
        def sender = ""
        def recipientListArr = new ArrayList()

        def senderSchema = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION, TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_SENDER, TiMappingConstant.SCHEMA_ITEM_NAME_EMAIL)
        if (senderSchema != null) {
            sender = senderSchema.getUnit().length() > 0 ? senderSchema.getUnit() : senderSchema.getDescription()
        }

        def recipientSchema = mappingManager.getSchemaByName(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION)
        if (recipientSchema != null) {
            recipientSchema.getSchemaComponents().each { it ->
                if (it.getName().equals(TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_RECIPIENT)) {
                    it.getSchemaItems().each { recipient ->
                        if (recipient.getName().startsWith(TiMappingConstant.SCHEMA_ITEM_NAME_EMAIL)) {
                            recipientListArr.add(recipient.getUnit().length() > 0 ? recipient.getUnit() : recipient.getDescription())
                        }
                    }
                }
            }
        }

        String[] recipientList = recipientListArr.toArray(new String[recipientListArr.size()]) as String[]
        tiOutboundSMTP.handleSendEmailNotification(header, body, sender, recipientList)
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
