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

package eap.EapSetLotDetailsEquipmentConstant

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.mapping.MappingManager
import de.znt.pac.util.TiUtils
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>Equipment</b> outbound trigger to set the equipment constants.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Retrieves equipment constants from the property container using the specified mapping set and operation. 
    The retrieval process involves the `getPropertyContainerValueByMappingSet` method, which fetches the schema by name, iterates through its components, matches the operation, and retrieves values either from the property container or the default values provided in the schema items.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S2F15_SET_EQUIPMENT_CONSTANT, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class EapSetLotDetailsEquipmentConstant_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoBinding(id = "Operation")
    String operation

    @DeoBinding(id = "TiContainer")
    TiContainer tiContainer

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        Map<String, Object> equipmentConstants = TiUtils.getECByMappingSet(mappingManager, operation, tiContainer.getPropertyContainer(), equipment.getPropertyContainer())
        if (equipmentConstants.isEmpty())
        {
            logger.info("Execution skipped: No mapping defined.")
        }
        else
        {
            tiOutbound.handleS2F15SetEquipmentConstant(equipment.getId(), equipmentConstants)
        }
    }
}