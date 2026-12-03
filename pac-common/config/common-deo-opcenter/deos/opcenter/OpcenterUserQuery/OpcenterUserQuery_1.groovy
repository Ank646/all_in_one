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

package opcenter.OpcenterUserQuery

import de.znt.camstar.semisuite.service.dto.UserQueryRequest
import de.znt.camstar.semisuite.service.dto.UserQueryResponseDto
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterUserQuery_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute(result = "Map")
    public Map execute()
    {
        def queryName = parameters.get(DeoConstant.PARAM_USER_QUERY_NAME)
        def queryParameters = parameters.get(DeoConstant.PARAM_QUERY_PARAMETERS) as Map

        def request = new UserQueryRequest()
        request.setQueryType("user")
        request.setChangeCount("0")
        request.setQueryName(queryName as String)

        queryParameters.entrySet().forEach {it ->
            {
                def queryParamName = it.getKey()
                def queryParamValue = it.getValue()

                def attrNameParam = request.createQueryParameter()
                attrNameParam.setName(queryParamName as String)
                attrNameParam.setValue(queryParamValue as String)
            }
        }

        def response = cCamstarService.userQuery(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def headerSet = response.getRecordSetHeader()
        def columns = headerSet.getRecordSetColumns()
        def recordSet = response.getRecordSet()
        def rows = recordSet.getRecordSetRows()

        def results = new LinkedHashMap<String, Object>()
        int count = 1
        rows.iterator().forEachRemaining {it ->
            {
                def rowRecord = new HashMap()
                headerSet.getRecordSetColumns().iterator().forEachRemaining {header ->
                    {
                        def name = header.getName()
                        def childParameter = ((UserQueryResponseDto.GenericRow) it).getChildParameter(name)
                        rowRecord.put(name, childParameter.getValue())
                    }
                }

                results.put(count + "", rowRecord)
                count++
            }
        }

        return results
    }
}