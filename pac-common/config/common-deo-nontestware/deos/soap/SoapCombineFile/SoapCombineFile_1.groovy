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

package soap.SoapCombineFile

import de.znt.pac.NonTestwareConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.nontw.NonTestWareSoapService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends a combineFile command to the to the external Non-Testware SOAP service.<br/><br/>
''')
class SoapCombineFile_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "NonTestWareSoapService")
    NonTestWareSoapService nonTestWareSoapService

    @DeoExecute(input = ["Parameters"], result = "Result")
    public String execute(Map<String, Object> parameters)
    {
        def tiemRemotingWsmx = nonTestWareSoapService.getTIEMRemotingSoap()
        def sourceFolder = parameters.get(NonTestwareConstant.SOURCE_FOLDER) as String
        def originalFileName = parameters.get(NonTestwareConstant.ORIGINAL_FILE_NAME) as String
        def finalPathFileName = parameters.get(NonTestwareConstant.FINAL_PATH_FILE_NAME) as String
        def fileType = parameters.get(NonTestwareConstant.FILE_TYPE) as String
        String result = tiemRemotingWsmx.combineFile(sourceFolder, originalFileName, finalPathFileName, fileType);
        return result;
    }
}