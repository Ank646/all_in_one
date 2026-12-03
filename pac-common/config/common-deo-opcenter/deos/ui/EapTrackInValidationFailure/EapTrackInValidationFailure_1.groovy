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

package ui.EapTrackInValidationFailure

import de.znt.pac.EAPConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapTrackInValidationFailure_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Exception")
    Throwable exception

    @DeoExecute(result = "Boolean")
    public Map execute()
    {
        def rootCause = TiUtils.getExceptionRootCause(exception).getMessage().replace("\"", "\\\"")

        def replyMap = new HashMap<>()
        replyMap.put(EAPConstant.EAP_PAYLOAD_COMMAND_RESULT, rootCause)
        replyMap.put(EAPConstant.EAP_PAYLOAD_COMMAND_STATUS, false)
        return replyMap
    }
}