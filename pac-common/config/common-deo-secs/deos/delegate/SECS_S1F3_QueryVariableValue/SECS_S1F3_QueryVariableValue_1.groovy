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

package delegate.SECS_S1F3_QueryVariableValue

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to query variable values as per the S1F3 SECS message specification to the <b>Equipment</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S1F3_QUERY_VARIABLE_VALUE, category = TiOutbound_EQUIPMENT.CATEGORY_EQUIPMENT, provider = TiOutbound_EQUIPMENT.PROVIDER)
    ])
class SECS_S1F3_QueryVariableValue_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>()
        def variableNameList = new ArrayList<>()
        variableNameList.add("ControlState")
        variableNameList.add("ProcessState")
        variableNameList.add("f4")
        variableNameList.add("B")
        variableNameList.add("Bool")
        variableNameList.add("F8")
        variableNameList.add("i1")
        variableNameList.add("i2")
        variableNameList.add("i4")
        variableNameList.add("i8")
        variableNameList.add("u1")
        variableNameList.add("u2")
        variableNameList.add("u4")
        variableNameList.add("u8")

        parameters.put("VariableNameList", variableNameList)
        def result = tiOutbound.handleS1F3QueryVariableValue(equipment.getId(), parameters)
        def valueList = result.get("ValueList")
        logger.info("Value List = $valueList")
    }
}