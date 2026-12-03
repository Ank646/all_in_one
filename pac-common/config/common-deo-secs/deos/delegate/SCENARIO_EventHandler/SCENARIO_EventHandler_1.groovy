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

package delegate.SCENARIO_EventHandler

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.triggerprovider.secs.SecsEvent
import de.znt.pac.domainobject.event.EquipmentEventFactory
import de.znt.pac.domainobject.event.EquipmentEventManager
import de.znt.pac.eventdispatcher.TiDispatchExecutorWithContext
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiScenario
import de.znt.ti.scenario.context.TiContextProvider
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the handling of received equipment events to specific Equipment Event Scenarios based on predefined mappings
''',
    delegates = [
        @DeoTriggerReference(id = "<Mapped Event>", category = TiScenario.CATEGORY_EQUIPMENT, provider = "TI-<Area>-Scenario")
    ])
class SCENARIO_EventHandler_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MaterialManager")
    private MaterialManager materialManager

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "EquipmentEventManager")
    private EquipmentEventManager equipmentEventManager

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "SecsEvent")
    private SecsEvent secsEvent

    @DeoBinding(id = "TiContextProvider")
    private TiContextProvider tiContextProvider

    @DeoBinding(id = "TiDispatchExecutorWithContext")
    private TiDispatchExecutorWithContext scenario

    @DeoBinding(id = "KeepEventInPersistent")
    private String keepEventInPersistent

    @DeoExecute
    public void execute()
    {
        def event = EquipmentEventFactory.createEquipmentEvent(secsEvent, equipment)
        if (keepEventInPersistent.equalsIgnoreCase("True"))
        {
            equipmentEventManager.addEquipmentEvent(event)
        }
        scenario.dispatchEvent(equipment, event, processJobManager, materialManager, mappingManager, tiContextProvider)
        if (!keepEventInPersistent.equalsIgnoreCase("True"))
        {
            equipmentEventManager.removeEquipmentEvent(event)
        }
    }

}