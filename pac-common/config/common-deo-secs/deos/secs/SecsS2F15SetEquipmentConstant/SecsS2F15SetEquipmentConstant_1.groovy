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

package secs.SecsS2F15SetEquipmentConstant

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsControl
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S2F15NewEquipmentConstantSend
import de.znt.zsecs.composite.SecsDataItem
import de.znt.zsecs.composite.SecsU2Item
import de.znt.zsecs.sml.SecsItemType
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends a request directly to the SECS/GEM service to set new equipment constants.<br/><br/>
It retrieves the parameter names and values from the provided input and constructs an <b>S2F15NewEquipmentConstantSend</b> request.
For each parameter:
<ul>
    <li>It translates the parameter name to the corresponding ECID.</li>
    <li>Creates the corresponding SECS data items for ECID and ECV based on the parameter name and value.</li>
    <li>Adds these items to the request.</li>
</ul>
The constructed request is then sent to the SECS/GEM service using the <b>sendS2F15NewEquipmentConstantSend</b> method.
''')
class SecsS2F15SetEquipmentConstant_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    SecsControl secsControl

    Equipment equipment

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        secsControl = TiUtils.getSecsControl(serviceName)
        equipment = TiUtils.getEquipment(serviceName)

        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
        def request = new S2F15NewEquipmentConstantSend()
        parameters.entrySet().forEach {it ->
            def parameterName = it.getKey()
            def value = it.getValue() as String

            def ecid = secsControl.translateEcVid(parameterName)

//            def ecidComponent = new SecsU2Item([ecid.toInteger()])//SecsDataItem.createDataItem(SecsDataItem.ItemName.VID, ecid)
            def ecidComponent = SecsDataItem.createDataItem(SecsDataItem.ItemName.VID, ecid)

            SecsItemType dataType = tiEquipmentWrapper.getECSecsItemType(parameterName)
            def ecvComponent = TiUtils.createSecsVariableItem(dataType, value)

            request.addEquipmentConstant(ecidComponent, ecvComponent)
        }

        def response = secsGemService.sendS2F15NewEquipmentConstantSend(request)
    }
}