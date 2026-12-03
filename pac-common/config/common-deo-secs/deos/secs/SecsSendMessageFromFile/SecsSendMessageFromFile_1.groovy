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

package secs.SecsSendMessageFromFile

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.ti.scenario.TiOutbound_FILE
import de.znt.zsecs.sml.SmlAsciiParser
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.nio.charset.StandardCharsets

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to send a secs message in a file.<br/><br/>
Intended to be used for performing equipment characterization for fine tuning message to be sent to equipment 
''')
class SecsSendMessageFromFile_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    String secsMessageFileDir

    @DeoBinding
    String secsMessageFile

    @DeoBinding(id = "Ti-Outbound_FILE")
    TiOutbound_FILE tiOutboundFile

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(equipment.getId())

        if (isSecsMessageFileExist(secsMessageFile))
        {
            def secsMessageRaw = ""

            def fileContentInByte = readSecsMessageFile(secsMessageFile)
            def fileContent = new String(fileContentInByte, StandardCharsets.UTF_8)
            def contentByLine = fileContent.split("\n")
            for (int i = 0; i < contentByLine.size(); i++)
            {
                secsMessageRaw = secsMessageRaw + " " + contentByLine[i].trim()
            }

            SmlAsciiParser smlParser = new SmlAsciiParser()
            def secsMessage = smlParser.parse(secsMessageRaw)

            secsGemService.requestMessage(secsMessage)
        }
    }

    boolean isSecsMessageFileExist(String secsMessageFile)
    {
        Map<String, Object> fileParameters = new HashMap<>()
        fileParameters.put(TiOutbound_FILE.BINDING_SOURCE, secsMessageFileDir)
        fileParameters.put(TiOutbound_FILE.BINDING_FILE_NAME, secsMessageFile)
        fileParameters.put(TiOutbound_FILE.BINDING_USER_NAME, "")
        fileParameters.put(TiOutbound_FILE.BINDING_ENCRYPTED_PASSWORD, "")
        return tiOutboundFile.handleValidateFileExistence(fileParameters)
    }

    byte[] readSecsMessageFile(String secsMessageFile)
    {
        Map<String, Object> fileParameters = new HashMap<>()
        fileParameters.put(TiOutbound_FILE.BINDING_SOURCE, secsMessageFileDir)
        fileParameters.put(TiOutbound_FILE.BINDING_FILE_NAME, secsMessageFile)
        fileParameters.put(TiOutbound_FILE.BINDING_USER_NAME, "")
        fileParameters.put(TiOutbound_FILE.BINDING_ENCRYPTED_PASSWORD, "")
        def result = tiOutboundFile.handleReadFile(fileParameters)

        return (result.get(DeoConstant.PARAM_FILE_CONTENT) as byte[])
    }
}