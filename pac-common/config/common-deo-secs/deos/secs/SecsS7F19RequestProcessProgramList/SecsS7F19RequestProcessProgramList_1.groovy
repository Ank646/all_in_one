/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package secs.SecsS7F19RequestProcessProgramList

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S7F19CurrentEPPDRequest
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComposite
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to retrieve the current list of equipment process programs (PPIDs).<br/><br/>
It sends an <b>S7F19CurrentEPPDRequest</b> and processes the response to extract the list of PPIDs. 
Each PPID is added to a final list, which is then stored in a parameter map under the key "PpidList" and returned as the result.
''')
class SecsS7F19RequestProcessProgramList_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute(result = "PpidList")
    public Map execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def request = new S7F19CurrentEPPDRequest()
        def response = secsGemService.sendS7F19CurrentEPPDRequest(request)

        def finalList = new ArrayList()
        def list = response.getPpidList()
        for (i in 0..<list.getSize())
        {
            def ppId = list.getPPID(i)
            if (ppId instanceof SecsAsciiItem)
            {
                def value = ppId.getValueList().get(0)
                finalList.add(value)
            }
            else if (ppId instanceof SecsComposite) // Custom format
            {
                def path = ppId.getValueList().get(0) as SecsAsciiItem
                def value = ppId.getValueList().get(1)
                if (value instanceof SecsComposite)
                {
                    value.getValueList().forEach(ppidName -> {
                        def finalPpidValue = path.getString() + "\\" + ((SecsAsciiItem) ppidName).getString()
                        finalList.add(finalPpidValue)
                    })
                }
            }
            else
            {
                throw new DeoExecutionException(ppId.getClass().getSimpleName() + " is not supported")
            }
        }

        def parameters = new HashMap()
        parameters.put(DeoConstant.PARAM_PPID_LIST, finalList)

        return parameters
    }
}