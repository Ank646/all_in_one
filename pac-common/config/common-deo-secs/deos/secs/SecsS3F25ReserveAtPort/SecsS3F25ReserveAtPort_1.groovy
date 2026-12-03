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

package secs.SecsS3F25ReserveAtPort

import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComposite
import de.znt.zsecs.composite.SecsU1Item
import de.znt.zsecs.composite.SecsU4Item
import de.znt.zsecs.sml.SmlAsciiParser
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to reserve a port.<br/><br/>
It constructs an <b>S3F25</b> message using SML (SECS Message Language) with parameters such as the port action and PTN. 
The constructed SML message is parsed into a SECS message using <b>SmlAsciiParser</b>.
The request is sent to the SECS/GEM service using the <b>requestMessage</b> method.
The response is processed to extract the following:
<ul>
    <li><b>CAACK</b> (Command Acknowledge Code) is retrieved from the response.</li>
    <li><b>Error Code</b> and <b>Error Message</b> are also extracted from the response.</li>
    <li>If the CAACK indicates an error (values other than 0 and 4), an appropriate error message is localized and an exception is thrown if the error code is invalid.</li>
</ul>
''')
class SecsS3F25ReserveAtPort_1
{

    @DeoBinding(id = "Logger")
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

        def portAction = parameters.get(DeoConstant.PARAM_PORT_ACTION) as String
        def ptn = parameters.get(DeoConstant.PARAM_PTN) as Integer

        def parser = new SmlAsciiParser()
        def primarySml = """
        S3F25 W 0 
        <L 
            <A "$portAction">
            <U1 $ptn>
                <L [1]
                    <L [2]
                        <A "">
                        <U1 >
                    >
                >
        >.
        """

        def request = parser.parse(primarySml)

        def response = secsGemService.requestMessage(request)

        def getResponseValueList = response.getData().getValueList()
        SecsU1Item getSecsCaack = getResponseValueList.get(0) as SecsU1Item
        def caack = getSecsCaack.getShort(0)

        SecsComposite getSecsError = getResponseValueList.get(1) as SecsComposite
        SecsU4Item getSecsErrorCode = getSecsError.getChild(0).getValueList().get(0) as SecsU4Item
        def errorCode = getSecsErrorCode.getLong(0)

        SecsAsciiItem getSecsErrorMsg = getSecsError.getChild(0).getValueList().get(1) as SecsAsciiItem
        def errorMsg = getSecsErrorMsg.getString()

        if (caack != 0 && caack != 4)
        {
            if (caack == 2)
            {
                def valid = TiConfig.isAckCodeValid("S3F25", 2)
                if (!valid)
                {
                    String errorDescription = PacAllI18n.localize(TiCommonI18n.SECSS3F25RESERVEATPORT_ERROR_MESSAGE, 2)
                    throw new DeoExecutionException(errorDescription)
                }
            }
        }
    }
}