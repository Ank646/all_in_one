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

package eap.EapAlarmLogging

import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsAlarm
import de.znt.pac.domainobject.message.Message
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.mapping.MappingManager
import de.znt.pac.uiflow.components.popup.PacUIPopup
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO performs equipment event logging based on mapping defined.
''')
class EapAlarmLogging_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "SecsAlarm")
    private SecsAlarm secsAlarm

    @DeoBinding
    PacUIPopup pacUiPopup

    @DeoBinding(id = "Enable.PromptErrorOnUI")
    boolean promptErrorOnUI = false

    @DeoBinding(id = "Enable.DisplayMessageOnUI")
    boolean displayMessageOnUI = true

    @DeoBinding
    Boolean includeAlarmClear = false

    @DeoExecute
    public void execute()
    {
        if (secsAlarm.isSet() || includeAlarmClear)
        {
            def alarmEventName = secsAlarm.getName()
            def alarmId = secsAlarm.getIdAsLong().toString()
            def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_ALARM_LOGGING, alarmEventName)
            if (schemaComponent == null)
            {
                schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_ALARM_LOGGING, alarmId)
                if (schemaComponent == null)
                {
                    return
                }
            }
            def alarmDescription = schemaComponent.getDescription() != "" ? schemaComponent.getDescription() : (alarmEventName.isInteger() ? "ID="  : "Alarm=") + alarmEventName
            def alarmMessage = secsAlarm.getText()

            def message = "[ALARM " + (secsAlarm.isSet() ? "SET" : "CLEAR") + "] " + alarmDescription + " Message=" + alarmMessage

            if (promptErrorOnUI)
            {
                pacUiPopup.setPopupMessage("Execution Error", message, PacUIPopup.MessageType.ERROR)
            }
            if (displayMessageOnUI)
            {
                messageManager.addMessage(messageManager.createMessage(Message.Level.Error, message))
            }
        }
    }
}