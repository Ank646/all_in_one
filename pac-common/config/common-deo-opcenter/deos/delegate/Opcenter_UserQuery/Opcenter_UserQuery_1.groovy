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

package delegate.Opcenter_UserQuery

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class Opcenter_UserQuery_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>()
        parameters.put(DeoConstant.PARAM_USER_QUERY_NAME, "DACountVarianceDetermination")

        def params = new HashMap<String, Object>()
        params.put("LotId", "TI005")
        parameters.put(DeoConstant.PARAM_QUERY_PARAMETERS, params)

        def result = tiOutbound.handleUserQuery(parameters)
        result.entrySet().forEach {it ->
            {
                def key = it.getKey() as String
                def record = it.getValue() as HashMap
                record.entrySet().forEach {rec ->
                    {
                        println(key + " : " + rec.getKey() + " : " + rec.getValue())
                    }
                }
            }
        }
    }
}