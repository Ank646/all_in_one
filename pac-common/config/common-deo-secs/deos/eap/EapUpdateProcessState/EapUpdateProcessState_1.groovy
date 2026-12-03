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

package eap.EapUpdateProcessState

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.ProcessAutomationController
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sets the process state of the equipment based on a numeric value obtained from an assigned report.<br/><br/>
''')
class EapUpdateProcessState_1
{

    public static final String PROCESS_STATE = "ProcessState"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "EquipmentEvent")
    EquipmentEvent equipmentEvent

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        int numberValue = getNumberValue()
        if (numberValue == -1)
        {
            throw new DeoExecutionException(PROCESS_STATE + " value not set!")
        }
        else
        {
            def allMachines = ProcessAutomationController.getProcessAutomationController().getMachineManager().getAllMachines()
            for (def machine in allMachines)
            {
                if (machine.getId().equals(equipment.getId()))
                {
                    machine.getMachineState().getProcessState().setState(numberValue)
                }
            }
        }

        def processState = new TiEquipmentWrapper(equipment).getProcessState()
        if (processState.isProcessing())
        {
            new TiEquipmentWrapper((equipment)).setProcessStateCategory("IsProcessing")
        }
        else if (processState.isReady2Start())
        {
            new TiEquipmentWrapper((equipment)).setProcessStateCategory("IsReady2Start")
        }
        else
        {
            new TiEquipmentWrapper((equipment)).setProcessStateCategory("Error")
        }

        def finalStateName = processState.getStateName()
        if (finalStateName.trim().length() == 0)
        {
            finalStateName = "Invalid"
        }
        equipment.setProcessStateName(finalStateName)
    }

    int getNumberValue()
    {
        def numberValue
        try
        {
            numberValue = equipmentEvent.getNumberValueFromAssignedReports(PROCESS_STATE)
            return numberValue.intValue()
        }
        catch (Exception e)
        {
            logger.warn("Number value of " + PROCESS_STATE + " value not exist.")
        }

        return -1
    }
}