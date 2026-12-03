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

package eap.EapEventLogging

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsEvent
import de.znt.pac.domainobject.message.Message
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.mapping.MappingManager
import de.znt.pac.mapping.data.SchemaItemType
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO performs equipment event logging based on mapping defined.
''')
class EapEventLogging_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "SecsEvent")
    private SecsEvent secsEvent

    @DeoExecute
    public void execute()
    {
        def eventName = secsEvent.getName()
        def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_EVENT_LOGGING, eventName)
        if (schemaComponent == null)
        {
            return
        }
        def eventDescription = schemaComponent.getDescription() != "" ? schemaComponent.getDescription() : eventName
        def eventVariableList = schemaComponent.getSchemaItems()

        def eventDetails = new HashMap<Object, String>()
        def count = 0
        eventVariableList.each {
            count++
            def vidName = it.getName()
            def vidType = it.getType()
            def order = it.getUnit().toInteger() > 0 ? it.getUnit().toInteger() : count
            def vidDesciption = it.getDescription()

            def vidValue = ""
            if (vidType == SchemaItemType.STRING || vidType == SchemaItemType.BOOLEAN)
            {
                vidValue = secsEvent.getStringValueFromAssignedReports(vidName)
            }
            else if (vidType == SchemaItemType.DOUBLE || vidType == SchemaItemType.FLOAT || vidType == SchemaItemType.INTEGER || vidType == SchemaItemType.LONG || vidType == SchemaItemType.SHORT)
            {
                vidValue = secsEvent.getNumberValueFromAssignedReports(vidName).toString()
            }
            eventDetails.put("EventVariable_" + order, vidDesciption + "=" + vidValue)
        }

        def message = "[EVENT] " + eventDescription
        if (count > 0)
        {
            message = message + ": "
        }
        for (int i = 1; i <= count; i++)
        {
            message = message + " " + eventDetails.get("EventVariable_" + i) + " "
        }
        messageManager.addMessage(messageManager.createMessage(Message.Level.Info, message))
    }
}