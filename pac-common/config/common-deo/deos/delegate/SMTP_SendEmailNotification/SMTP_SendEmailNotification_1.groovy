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

package delegate.SMTP_SendEmailNotification

import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound_SMTP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to send email notifications to the <b>SMTP</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_SMTP.TRIGGER_SEND_EMAIL_NOTIFICATION, category = TiOutbound_SMTP.CATEGORY_SMTP, provider = TiOutbound_SMTP.PROVIDER)
    ])
class SMTP_SendEmailNotification_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_SMTP")
    TiOutbound_SMTP tiOutbound

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoExecute
    public void execute()
    {
        def header = ""
        def body = ""
        def sender = ""
        def recipientListArr = new ArrayList()

        def emailHeaderSchema = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION, TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_HEADER, TiMappingConstant.SCHEMA_ITEM_NAME_HEADER)
        if (emailHeaderSchema != null)
        {
            if (emailHeaderSchema.getUnit().length() > 0)
            {
                header = emailHeaderSchema.getUnit()
            }
            else
            {
                header = emailHeaderSchema.getDescription() //default value
            }
        }

        def emailBodySchema = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION, TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_BODY, TiMappingConstant.SCHEMA_ITEM_NAME_BODY)
        if (emailBodySchema != null)
        {
            if (emailBodySchema.getUnit().length() > 0)
            {
                body = emailBodySchema.getUnit()
            }
            else
            {
                body = emailBodySchema.getDescription() //default value
            }
        }

        def senderSchema = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION, TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_SENDER, TiMappingConstant.SCHEMA_ITEM_NAME_EMAIL)
        if (senderSchema != null)
        {
            if (senderSchema.getUnit().length() > 0)
            {
                sender = senderSchema.getUnit()
            }
            else
            {
                sender = senderSchema.getDescription() //default value
            }
        }

        def recipientSchema = mappingManager.getSchema(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION)
        if (recipientSchema != null)
        {
            recipientSchema.getSchemaComponents().each {it ->
                if (it.getName().equals(TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_RECIPIENT))
                {
                    def recipientNames = it.getSchemaItems()
                    recipientNames.each {recipient ->
                        if (recipient.getName().startsWith(TiMappingConstant.SCHEMA_ITEM_NAME_EMAIL))
                        {
                            if (recipient.getUnit().length() > 0)
                            {
                                recipientListArr.add(recipient.getUnit())
                            }
                            else
                            {
                                recipientListArr.add(recipient.getDescription()) //default value
                            }
                        }
                    }
                }
            }
        }

        String[] recipientList = recipientListArr.toArray(new String[recipientListArr.size()]) as String[]
        tiOutbound.handleSendEmailNotification(header, body, sender, recipientList)
    }
}