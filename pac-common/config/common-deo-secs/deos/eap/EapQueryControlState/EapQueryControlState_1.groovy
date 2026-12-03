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

package eap.EapQueryControlState

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.ProcessAutomationController
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO updates the control state of the equipment based on the queried variable value.<br/><br/>
It performs the following steps:
<ul>
    <li>Constructs a list of variable names to query, including the control state variable.</li>
    <li>Delegates the request to query the variable value to the <b>Equipment</b> outbound trigger.</li>
    <li>If a valid control state value is returned, parses it to an integer and updates the control state of the corresponding equipment.</li>
    <li>Sets the control state category (Online Local, Online Remote, Offline, Unknown) based on the retrieved value.</li>
    <li>Updates the control state name of the equipment, ensuring it is valid.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S1F3_QUERY_VARIABLE_VALUE, category = TiOutbound_EQUIPMENT.CATEGORY_EQUIPMENT, provider = TiOutbound_EQUIPMENT.PROVIDER)
    ])
class EapQueryControlState_1
{

    public static final String CONTROL_STATE = "ControlState"
    public static final String INVALID       = "Invalid"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>()
        def variableNameList = new ArrayList<>()
        variableNameList.add(CONTROL_STATE)

        parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, variableNameList)
        def result = tiOutbound.handleS1F3QueryVariableValue(equipment.getId(), parameters)
        def valueList = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList
        if (valueList != null && valueList.size() > 0)
        {
            def controlStateValue = valueList.get(0) as String
            if (controlStateValue != null && controlStateValue.length() > 0)
            {
                def numberValue = Integer.parseInt(controlStateValue)
                def allMachines = ProcessAutomationController.getProcessAutomationController().getMachineManager().getAllMachines()
                for (def machine in allMachines)
                {
                    if (machine.getId().equals(equipment.getId()))
                    {
                        machine.getMachineState().getControlState().setState(numberValue)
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
        }
    }
}