/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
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

package eap.EapUpdateControlState

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiScenario
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO updates the control state of the equipment.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Retrieves the number value for the control state. If the number value is not found, it throws a <b>DeoExecutionException</b>.</li>
    <li>Sets the control state of all machines with a matching ID to the retrieved number value.</li>
    <li>Updates the control state category of the equipment based on its online or offline status and updates the control state name.</li>
    <li>If the equipment is offline, delegates the request to handle the equipment offline to the <b>Scenario</b> outbound trigger.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiScenario.TRIGGER_EQUIPMENT_OFFLINE_EVENT, category = TiScenario.CATEGORY_EQUIPMENT, provider = TiScenario.PROVIDER)
    ])
class EapUpdateControlState_1
{

    public static final String CONTROL_STATE = "ControlState"
    public static final String INVALID       = "Invalid"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "EquipmentEvent")
    EquipmentEvent equipmentEvent

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiScenario")
    TiScenario tiScenario

    @DeoExecute
    public void execute()
    {
        def numberValue = getNumberValue()
        if (numberValue == -1)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPUPDATECONTROLSTATE_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        else
        {
            def allMachines = ProcessAutomationController.getProcessAutomationController().getMachineManager().getAllMachines()
            for (def machine in allMachines)
            {
                if (machine.getId().equals(equipment.getId()))
                {
                    machine.getMachineState().getControlState().setState(numberValue)
                }
            }
        }

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def controlState = equipmentWrapper.getControlState()
        if (controlState.isOnline())
        {
            if (controlState.isLocal())
            {
                equipmentWrapper.setControlStateCategoryToOnlineLocal()
            }
            else
            {
                equipmentWrapper.setControlStateCategoryToOnlineRemote()
            }
        }
        else if (controlState.isOffline())
        {
            equipmentWrapper.setControlStateCategoryToOffline()
            tiScenario.handleEquipmentOffline(equipment, equipmentEvent, null)
        }
        else
        {
            equipmentWrapper.setControlStateCategoryToUnknown()
        }

        def finalState = controlState.getStateName()
        if (finalState.trim().length() == 0)
        {
            finalState = INVALID
        }
        equipment.setControlStateName(finalState)
    }

    int getNumberValue()
    {
        def numberValue
        try
        {
            numberValue = equipmentEvent.getNumberValueFromAssignedReports(CONTROL_STATE)
            return numberValue.intValue()
        }
        catch (Exception e)
        {
            logger.warn("Number value of " + CONTROL_STATE + " value not exist.")
        }

        return -1
    }
}