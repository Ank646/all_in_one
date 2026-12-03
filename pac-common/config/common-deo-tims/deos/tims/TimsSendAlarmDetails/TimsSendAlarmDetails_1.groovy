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

package tims.TimsSendAlarmDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.PacAllConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.tims.TimsService
import de.znt.services.tims.eventrequest.TimsMachineAlarmRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external TIMS service to send the alarm details.<br/><br/>
It constructs a <b>TimsSendAlarmRequest</b> with parameters such as equipment ID, alarm base time, alarm name, alarm state (set or reset), and alarm message.   
If the alarm state is reset, the base time of the most recent alarm clear event is included. 
The request is then sent to the TIMS service topic via Kafka. 
If the response indicates a failure, an exception is thrown. 
If successful, an information message is logged indicating the successful sending of the alarm event.
''')
class TimsSendAlarmDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TimsService")
    TimsService timsService

    @DeoBinding(id = "MessageManager")
    private MessageManager messageManager

    @DeoExecute(input = ["Equipment", "EquipmentEvent"])
    public void execute(Equipment equipment, EquipmentEvent equipmentEvent)
    {
        def tiEquipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent);
        def alarmId = tiEquipmentEventWrapper.getAlarmId()
        def alarmMessage = tiEquipmentEventWrapper.getAlarmText() == "Not-Def" ? "Missing Value" : (String) tiEquipmentEventWrapper.getAlarmText()
        def alarmCode = tiEquipmentEventWrapper.getAlarmCode()

        def timsRequest = new TimsMachineAlarmRequest()
        timsRequest.setMachineId(equipment.getSystemId())
        timsRequest.setEpoch(TiUtils.getCurrentEpochTimeInMillis())
        timsRequest.setId(alarmId)
        timsRequest.setText(alarmMessage)
        timsRequest.setCode(alarmCode)

        def timsTopic = TiConfig.getTimsServiceTopic() + PacAllConfig.getStringProperty("PacService","")
        def response = timsService.sendAlarm(timsTopic, timsRequest)

        if (!response.isSuccess())
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.TIMSSENDALARMDETAILS_ERROR_MESSAGE, alarmId)
            throw new DeoExecutionException(errorMessage)
        }
        else
        {
            logger.info("TIMS service successfully sent status alarm event '${alarmId}' message.")
        }
    }
}