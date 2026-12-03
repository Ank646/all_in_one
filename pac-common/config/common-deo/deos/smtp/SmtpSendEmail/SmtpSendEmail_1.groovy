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

package smtp.SmtpSendEmail

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.smtp.MailService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the SMTP service to send an email notification.<br/><br/>
It retrieves parameters such as the email header, body, sender, and recipients from the input.  
The constructed email is then sent using the <b>SMTP</b> service with the provided details.
''')
class SmtpSendEmail_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmtpService")
    private MailService smtpService

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        def header = parameters.get("Header") as String
        def emailBody = parameters.get("Body") as String
        def sender = parameters.get("Sender") as String
        def recipients = parameters.get("Recipient") as String[]

        smtpService.sendMail(header, emailBody, sender, recipients)
    }
}