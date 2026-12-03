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

package rms.RmsHandleRequestEquipmentStatus

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentStatusReply
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to retrieve the equipment status.<br/><br/>
Upon receiving the request, it constructs a <b>RequestEquipmentStatusReply</b> with a successful message status.   
The constructed reply is then returned to the RMS system.
''')
class RmsHandleRequestEquipmentStatus_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoExecute(result = "Result")
    public RequestEquipmentStatusReply execute()
    {
        def reply = new RequestEquipmentStatusReply()
        reply.setMessageStatus(true, 0, "Successful")
        return reply
    }
}