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

package eap.EapCloseCarrierPlaceCommonPopupMessage

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.ItemNotFoundException
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.uiflow.components.popup.ClosePacUIPopup
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapCloseCarrierPlaceCommonPopupMessage_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    EquipmentEvent equipmentEvent

    @DeoBinding
    Equipment equipment

    @DeoBinding
    ClosePacUIPopup closePacUIPopup

    @DeoBinding
    String action

    @DeoExecute
    public void execute()
    {
        try
        {
            def portId = equipmentEvent.getMatchingNumberValueFromAssignedReports("PortID")
            def port = equipment.getPort(portId as Integer)
            if (port.isPresent())
            {
                def portResource = port.get()
                closePacUIPopup.setPopup("port " + portResource.getPtn() + ":" + action)
            }
        }
        catch (ItemNotFoundException exception)
        {
            def name = equipmentEvent.getName()
            def portId = getPtnByEventName(name)
            def port = equipment.getPort(portId as Integer)
            if (port.isPresent())
            {
                def portResource = port.get()
                closePacUIPopup.setPopup("port " + portResource.getPtn() + ":" + action)
            }
        }
    }

    private int getPtnByEventName(String eventName)
    {
        if (eventName.startsWith("Port1"))
        {
            return 1
        }
        else if (eventName.startsWith("Port2"))
        {
            return 2
        }
        else if (eventName.startsWith("Port3"))
        {
            return 3
        }
        else if (eventName.startsWith("Port4"))
        {
            return 4
        }
        else
        {
            return -1
        }
    }
}