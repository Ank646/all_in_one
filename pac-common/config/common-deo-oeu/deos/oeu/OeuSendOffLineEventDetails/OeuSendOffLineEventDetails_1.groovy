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

package oeu.OeuSendOffLineEventDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.services.oeu.OeuService
import de.znt.services.oeu.operation.OeuSendEventRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Sending Offline event to OEU Kafka
''')
class OeuSendOffLineEventDetails_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    OeuService oeuService

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        String msgType = "State"
        String machineName = equipment.getSystemId()
        String machineModel = TiConfig.getMachineModel()

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def controlState = equipmentWrapper.getControlState()
        controlState.setOffline()

        Date offLineDate = new Date()

        OeuSendEventRequest request = new OeuSendEventRequest(msgType, machineName, machineModel, controlState.getState().toString(), "",
                                                              offLineDate.getTime())
        String topic = TiConfig.getOeuServiceTopic()
        oeuService.sendEvent(topic, request)
    }
}