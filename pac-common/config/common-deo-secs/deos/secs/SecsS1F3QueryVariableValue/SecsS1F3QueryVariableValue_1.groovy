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

package secs.SecsS1F3QueryVariableValue

import de.znt.pac.DeoConstant
import de.znt.pac.ItemNotFoundException
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsControl
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S1F3SelectedEquipmentStatusRequest
import de.znt.zsecs.composite.SecsDataItem
import de.znt.zsecs.sml.SecsItemType
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends an S1F3 request directly to the external SECS/GEM service to query selected equipment status variables.<br/><br/>
It constructs an <b>S1F3SelectedEquipmentStatusRequest</b> with the provided list of variable names, translating each name into its corresponding VID (Variable Identifier) and adding it to the request. 
The DEO then sends the request through the SECS/GEM service and processes the response to extract the variable values. 
These values are collected in a result map with the key "ValueList" and returned for further use.
''')
class SecsS1F3QueryVariableValue_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    SecsControl secsControl

    @DeoExecute(result = "Result")
    public Map execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        secsControl = TiUtils.getSecsControl(serviceName)

        def request = new S1F3SelectedEquipmentStatusRequest()

        List<String> variableNameList = parameters.get(DeoConstant.PARAM_VARIABLE_NAME_LIST) as List<String>
        def result = new HashMap()
        if (variableNameList.size() > 0)
        {
            variableNameList.forEach {it ->
                def variableName = it
                def vid = -1
                try
                {
                    vid = secsControl.translateSvVid(variableName)
                }
                catch (ItemNotFoundException e)
                {
                    vid = secsControl.translateDvVid(variableName)
                }

                if (vid != -1)
                {
                    def secsComponent = SecsDataItem.createDataItem(SecsDataItem.ItemName.VID, SecsItemType.U4, vid)

                    request.addSVID(secsComponent)
                }
            }
            def response = secsGemService.sendS1F3SelectedEquipmentStatusRequest(request)
            def valueList = new ArrayList()
            for (i in 0..<response.getData().getSize())
            {
                def variableValue = response.getData().getSV(i)
                if (variableNameList.size() > i)
                {
                    def variableName = variableNameList.get(i)
                    def value = TiUtils.getStatusVariableValueAsString(variableValue)
                    valueList.add(value)
                }
            }

            result.put(DeoConstant.PARAM_VALUE_LIST, valueList)
        }
        return result
    }
}