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

package soap.SoapConvertProberMapToNamMap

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
This DEO sends a convertProberMapToNamMap command to the to the external Non-Testware SOAP service.<br/><br/>
''')
class SoapConvertProberMapToNamMap_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "NonTestWareSoapService")
    private NonTestWareSoapService nonTestWareSoapService

    @DeoExecute(input = ["Parameters"], result = "Result")
    public String execute(Map<String, Object> parameters)
    {
        def tiemRemotingWsmx = nonTestWareSoapService.getTIEMRemotingSoap()
        def strDierun = parameters.get(NonTestwareConstant.STR_DIERUN) as String
        def strWaferNo = parameters.get(NonTestwareConstant.STR_WAFER_NO) as String
        def strProber = parameters.get(NonTestwareConstant.STR_PROBER) as String
        def strAccBin1 = parameters.get(NonTestwareConstant.STR_ACC_BIN1) as String
        def strAccBin2 = parameters.get(NonTestwareConstant.STR_ACC_BIN2) as String
        def boolSBL = parameters.get(NonTestwareConstant.BOOL_SBL) as Boolean
        def strRenameDierun = parameters.get(NonTestwareConstant.STR_RENAME_DIERUN) as String
        def boolAugustech = parameters.get(NonTestwareConstant.BOOL_AUGUSTECH) as Boolean
        def boolNinja = parameters.get(NonTestwareConstant.BOOL_NINJA) as Boolean
        def strAugustechMap = parameters.get(NonTestwareConstant.STR_AUGUSTECH_MAP) as String
        def strInspMapName = parameters.get(NonTestwareConstant.STR_INSP_MAP_NAME) as String
        def strInspMapPath = parameters.get(NonTestwareConstant.STR_INSP_MAP_PATH) as String
        def boolOrej = parameters.get(NonTestwareConstant.BOOL_OREJ) as Boolean
        def strTesterID = parameters.get(NonTestwareConstant.STR_TESTER_ID) as String
        def boolSkipCM = parameters.get(NonTestwareConstant.BOOL_SKIP_CM) as Boolean
        def strScribe = parameters.get(NonTestwareConstant.STR_SCRIBE) as String

        String result =
            tiemRemotingWsmx
                .convertProberMapToNamMap(strDierun, strWaferNo, strProber, strAccBin1, strAccBin2, boolSBL, strRenameDierun, boolAugustech, boolNinja, strAugustechMap, strInspMapName, strInspMapPath, boolOrej, strTesterID, boolSkipCM, strScribe);
        return result;
    }
}