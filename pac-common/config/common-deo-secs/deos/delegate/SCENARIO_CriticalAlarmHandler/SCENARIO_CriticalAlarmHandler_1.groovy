/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package delegate.SCENARIO_CriticalAlarmHandler

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.ProcessAutomationController
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.deo.triggerprovider.secs.SecsAlarm
import de.znt.pac.domainobject.event.EquipmentEventFactory
import de.znt.pac.domainobject.event.EquipmentEventManager
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.eventdispatcher.TiDispatchExecutorWithContext
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiScenario
import de.znt.ti.scenario.context.TiContextProvider
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the handling of received equipment alarm to specific Equipment Event Scenarios based on predefined mappings
''',
    delegates = [
        @DeoTriggerReference(id = "<Mapped Event>", category = TiScenario.CATEGORY_EQUIPMENT, provider = "TI-<Area>-Scenario")
    ])
class SCENARIO_CriticalAlarmHandler_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "EquipmentEventManager")
    private EquipmentEventManager equipmentEventManager

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "SecsAlarm")
    private SecsAlarm secsAlarm

    @DeoBinding(id = "TiContextProvider")
    private TiContextProvider tiContextProvider

    @DeoBinding(id = "KeepEventInPersistent")
    private String keepEventInPersistent

    @DeoBinding(id = "TiDispatchExecutorWithContext")
    private TiDispatchExecutorWithContext scenario

    DeoEventDispatcher deoEventDispatcher

    @DeoExecute
    public void execute()
    {
        if (!secsAlarm.isSet()) {
            return
        }
        def event = EquipmentEventFactory.createEquipmentEvent(secsAlarm, equipment)
        if (keepEventInPersistent.equalsIgnoreCase("True"))
        {
            equipmentEventManager.addEquipmentEvent(event)
        }
        new TiEquipmentEventWrapper(event).setAlarmInfo(secsAlarm)

        def alarmEventName = secsAlarm.getName()
        def alarmId = secsAlarm.getIdAsLong().toString()

        def schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_SECS_EXCEPTION_HANDLER, TiMappingConstant.SCHEMA_COMPONENT_NAME_ALARM, alarmEventName)
        if (schemaItem == null) {
            schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_SECS_EXCEPTION_HANDLER, TiMappingConstant.SCHEMA_COMPONENT_NAME_ALARM, alarmId)
        }
        if (schemaItem == null || schemaItem.getUnit() == null || schemaItem.getUnit().trim().length() == 0) {
            if (!keepEventInPersistent.equalsIgnoreCase("True"))
            {
                equipmentEventManager.removeEquipmentEvent(event)
            }
            return;
        }

        def field = scenario.class.getDeclaredField("PROVIDER")
        field.setAccessible(true)
        def provider = field.get(scenario)

        def parameters = new HashMap<String, Object>()
        parameters.put("EquipmentEvent", event)
        parameters.put("Equipment", equipment)
        parameters.put("TiContextProvider", tiContextProvider)

        deoEventDispatcher = ProcessAutomationController.getProcessAutomationController().getDeoManager().getDeoEventDispatcher()
        deoEventDispatcher.notifyEvent(provider as String, "FaultDetection", "CriticalAlarm", parameters)
        if (!keepEventInPersistent.equalsIgnoreCase("True"))
        {
            equipmentEventManager.removeEquipmentEvent(event)
        }
    }
}