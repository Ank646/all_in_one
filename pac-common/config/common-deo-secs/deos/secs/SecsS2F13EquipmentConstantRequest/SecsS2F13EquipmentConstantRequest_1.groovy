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

package secs.SecsS2F13EquipmentConstantRequest

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsControl
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S2F13EquipmentConstantRequest
import de.znt.zsecs.composite.SecsDataItem
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class SecsS2F13EquipmentConstantRequest_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    SecsControl secsControl

    Equipment equipment

    @DeoExecute(result = "Result")
    public Map execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        secsControl = TiUtils.getSecsControl(serviceName)
        equipment = TiUtils.getEquipment(serviceName)

        def request = new S2F13EquipmentConstantRequest()

        List<String> variableNameList = parameters.get(DeoConstant.PARAM_VARIABLE_NAME_LIST) as List<String>
        def result = new HashMap()
        if (variableNameList.size() > 0)
        {
            variableNameList.forEach {it ->
                def variableName = it
                def vid = secsControl.translateEcVid(variableName)
                def secsComponent = SecsDataItem.createDataItem(SecsDataItem.ItemName.VID, vid)

                request.addECID(secsComponent)
            }
            def response = secsGemService.sendS2F13EquipmentConstantRequest(request)
            def valueList = new ArrayList()
            for (i in 0..<response.getData().getSize())
            {
                def variableValue = response.getData().getECV(i)
                def variableName = variableNameList.get(i)
                def value = TiUtils.getStatusVariableValueAsString(variableValue)
                valueList.add(value)
            }

            result.put(DeoConstant.PARAM_VALUE_LIST, valueList)
        }
        return result
    }
}