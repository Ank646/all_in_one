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

package secs.SecsReserveEquipmentPort

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO reserves a port for the container by delegating to the <b>Equipment</b> outbound trigger.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S3F25_RESERVE_AT_PORT, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class SecsReserveEquipmentPort_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "TiContainer")
    TiContainer tiContainer

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def ptn = tiContainer.getPtn()
        if (ptn != null)
        {
            Map<String, Object> parameters = new HashMap<>()
            parameters.put(DeoConstant.PARAM_PORT_ACTION, "ReserveAtPort")
            parameters.put(DeoConstant.PARAM_PTN, ptn)

            tiOutbound.handleS3F25ReserveAtPort(equipment.getId(), parameters)
        }
    }
}