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

package emap.EmapGetApiVersion

import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiEmapConstant
import de.znt.pac.connection.ConnectionManager
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.emap.EmapService
import de.znt.services.emap.operation.GetApiVersionRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external eMap service to retrieve the API version information.<br/><br/>
It sends a <b>GetApiVersionRequest</b> and processes the response to extract the group ID, version, and timestamp. 
These values are then stored in the ESA connection's domain object property container for further use
''')
class EmapGetApiVersion_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "EmapService")
    EmapService emapService

    @DeoExecute
    public void execute()
    {
        def request = new GetApiVersionRequest()
        def response = emapService.getApiVersion(request)

        def esaConnection = getConnectionManager().getEsaConnection(emapService.getName())
        def groupId = response.getGroupId()
        esaConnection.getPropertyContainer().setString("GroupId", groupId)

        def build = response.getBuild()
        def version = build.getVersion()
        def timeStamp = build.getTimeStamp()
        esaConnection.getPropertyContainer().setString(TiEmapConstant.VERSION, version)
        esaConnection.getPropertyContainer().setString(TiEmapConstant.TIME_STAMP, timeStamp)
    }

    ConnectionManager getConnectionManager()
    {
        return ProcessAutomationController.getProcessAutomationController().getConnectionManager()
    }
}