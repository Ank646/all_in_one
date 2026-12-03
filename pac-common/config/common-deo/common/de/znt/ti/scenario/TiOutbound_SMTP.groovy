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

package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger

@DeoParameterRegistration(name = TiOutbound_SMTP.NAME, type = TiOutbound_SMTP.class)
class TiOutbound_SMTP
    extends TiOutbound
{
    public static final String NAME                            = "TI-Outbound_SMTP"
    public static final String TRIGGER_SEND_EMAIL_NOTIFICATION = "SendEmailNotification"
    public static final String BINDING_HEADER                  = "Header"
    public static final String BINDING_BODY                    = "Body"
    public static final String BINDING_SENDER                  = "Sender"
    public static final String BINDING_RECIPIENT               = "Recipient"

    @DeoTrigger(id = TRIGGER_SEND_EMAIL_NOTIFICATION, category = CATEGORY_SMTP, sortSequence = 1000,
        description = "This DEO trigger should be used for sending email notification",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendEmailNotification(String header, String body, String sender, String[] recipient)
    {
        Map<String, Object> parameters = new HashMap<>()
        parameters.put(BINDING_HEADER, header)
        parameters.put(BINDING_BODY, body)
        parameters.put(BINDING_SENDER, sender)
        parameters.put(BINDING_RECIPIENT, recipient)

        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMTP, TRIGGER_SEND_EMAIL_NOTIFICATION, bindingMap)
    }

}
