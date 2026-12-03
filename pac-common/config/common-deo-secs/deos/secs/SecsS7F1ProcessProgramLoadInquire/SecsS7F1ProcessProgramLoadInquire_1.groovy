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

package secs.SecsS7F1ProcessProgramLoadInquire

import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S7F1ProcessProgramLoadInquire
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsDataItem
import de.znt.zsecs.composite.SecsNumberItem
import de.znt.zsecs.sml.SecsItemType
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import de.znt.pac.TiConfig;

@CompileStatic
@Deo(description = '''
This DEO sends an S7F1 Process Program Load Inquire request.<br/><br/>
It performs the following steps:
<ul>
    <li>Retrieves the PPID and length parameters from the input.</li>
    <li>Constructs an S7F1ProcessProgramLoadInquire request with the PPID and length.</li>
    <li>Checks the response and throws a <b>DeoExecutionException</b> if the response indicates an error.</li>
</ul>
''')
class SecsS7F1ProcessProgramLoadInquire_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def ppid = parameters.get(DeoConstant.PARAM_PPID) as String
        def length = parameters.get(DeoConstant.PARAM_LENGTH) as Integer

        def request = new S7F1ProcessProgramLoadInquire()
        request.getData().setPPID(new SecsAsciiItem(ppid))

        request.getData().setLENGTH( TiUtils.createSecsVariableItem(SecsItemType.valueOf(TiConfig.getSecsItemType()), length.toString()) as SecsNumberItem<?>)
        //request.getData().setLENGTH(SecsDataItem.createDataItem( SecsDataItem.ItemName.VID, length) as SecsNumberItem<?>)

        def response = secsGemService.sendS7F1ProcessProgramLoadInquire(request)
        if (!response.getPPGNT() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSS7F1PROCESSPROGRAMLOADINQUIRE_ERROR_MESSAGE, ppid)
            throw new DeoExecutionException(errorMessage)
        }
    }
}