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

package debug.PopUpSecsMessage

import de.znt.pac.ProcessAutomationController
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.zsecs.SecsMessage
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO displays an information message with equipment event SML to the PAC Admin user session.<br/><br/>
''')
class PopUpSecsMessage_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SecsMessage")
    SecsMessage secsMessage

    @DeoExecute
    public void execute()
    {
        def user = ProcessAutomationController.getProcessAutomationController().getPacUserManager().getUser(0)
        def sml = secsMessage.getSML(true)
        ProcessAutomationController.getProcessAutomationController().getPacUserManager().showInfoMessage(user, "Generic Trigger Test", sml, true)
    }
}