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

package oeu.OeuSendEventDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.pac.util.TiUtils
import de.znt.services.oeu.OeuService
import de.znt.services.oeu.operation.OeuSendEventRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external OEU service to send the event details.<br/><br/>
It constructs an <b>OeuSendEventRequest</b> with parameters such as message type, machine name, machine model, current process state, previous process state, and event date and time. 
The request is then sent to the configured OEU service topic by the <b>"OeuService.Topic"</b> PAC property.
''')
class OeuSendEventDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "OeuService")
    OeuService oeuService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "EquipmentEvent")
    EquipmentEvent equipmentEvent

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoExecute
    public void execute()
    {
        String msgType = "State"
        String machineName = equipment.getSystemId()
        String machineModel = TiConfig.getMachineModel()

        TiEquipmentEventWrapper tiEquipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
        String processState = tiEquipmentEventWrapper.getCurrentProcessState().toString()
        String prevProcessState = tiEquipmentEventWrapper.getPreviousProcessState().toString()

        long dateTime = equipmentEvent.getExternalEventTime().getTime()

        OeuSendEventRequest request = new OeuSendEventRequest(msgType, machineName, machineModel, processState, prevProcessState, dateTime)

        def reports = equipmentEvent.getEquipmentReports()
        reports.forEach {it ->
            def valueByMappingSet = TiUtils.getPropertyContainerValueByMappingSet(mappingManager, TiMappingConstant.SCHEMA_NAME_OEU, "AdditionalEventFields", it.getPropertyContainer())
            valueByMappingSet.entrySet().forEach {prop ->
                def key = prop.getKey()
                def value = prop.getValue() as String
                request.getContent().put(key, value)
            }
        }

        String topic = TiConfig.getOeuServiceTopic()
        oeuService.sendEvent(topic, request)
    }
}