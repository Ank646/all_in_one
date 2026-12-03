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

package oeu.OeuSendAlarmDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.services.oeu.OeuService
import de.znt.services.oeu.operation.OeuSendAlarmRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external OEU service to send the alarm details.<br/><br/>
It constructs an <b>OeuSendAlarmRequest</b> with parameters such as message type, machine ID, machine model, alarm type (set or reset), alarm ID, alarm text, production state date, and event date and time. 
The request is then sent to the configured OEU service topic by the <b>"OeuService.Topic"</b> PAC property.
''')
class OeuSendAlarmDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "OeuService")
    OeuService oeuService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "EquipmentEvent")
    EquipmentEvent equipmentEvent

    @DeoExecute
    public void execute()
    {
        TiEquipmentEventWrapper tiEquipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)

        String msgType = "Alarm"
        String machine = equipment.getSystemId()
        String machineModel = TiConfig.getMachineModel()
        String type = ""
        if (tiEquipmentEventWrapper.isSet())
        {
            type = "set"
        }
        else
        {
            type = "reset"
        }
        String alarmId = tiEquipmentEventWrapper.getAlarmId()
        String alarmText = tiEquipmentEventWrapper.getAlarmText()
        //        long prodStateDate = equipmentEvent.getReceivedTime().getTime() //??
        long prodStateDate = equipmentEvent.getExternalEventTime().getTime()
        long datetime = equipmentEvent.getExternalEventTime().getTime()

        OeuSendAlarmRequest request = new OeuSendAlarmRequest(msgType, machine, machineModel, type, alarmId, alarmText, prodStateDate, datetime)

        String topic = TiConfig.getOeuServiceTopic()
        oeuService.sendAlarm(topic, request)
    }
}