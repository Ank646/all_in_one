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

package zam.EapValidateCoordinatedExecutionRequest

import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.remote.coordinatedexecution.CoordinatedExecution
import de.znt.pac.resources.i18n.PacAllI18n
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO validates if there is a pending request for coordinated execution.<br/><br/>
If a request is pending, it throws a <b>DeoExecutionException</b> with a localized error message indicating that a request is already pending.
''')
class EapValidateCoordinatedExecutionRequest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CoordinatedExecution")
    private CoordinatedExecution coordinatedExecution

    @DeoExecute
    public void execute()
    {
        if (coordinatedExecution.isRequestPending())
        {
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.EAPVALIDATECOORDINATEDEXECUTIONREQUEST_REQUEST_PENDING_MESSAGE))
        }
    }
}