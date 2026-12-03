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

package delegate.SECS_S2F41_SendGeneralHostCommandWithSecsComponent

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComponent
import de.znt.zsecs.composite.SecsU1Item
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to send general host commands to the equipment as per the S2F41 SECS message specification to the <b>Equipment</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S2F41_GENERAL_HOST_COMMAND, category = TiOutbound_EQUIPMENT.CATEGORY_EQUIPMENT, provider = TiOutbound_EQUIPMENT.PROVIDER)
    ])
class SECS_S2F41_SendGeneralHostCommandWithSecsComponent_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "Cmd")
    String cmd

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def cmdParameters = new HashMap<SecsComponent, SecsComponent>()
        cmdParameters.put(new SecsAsciiItem("PORTID"), new SecsU1Item((byte) 1))

        def parameters = new HashMap<String, Object>()
        parameters.put(DeoConstant.PARAM_CMD, cmd)
        parameters.put(DeoConstant.PARAM_CMD_PARAMETERS, cmdParameters)

        tiOutbound.handleS2F41GeneralHostCommandWithSecsComponent(equipment.getId(), parameters)
    }
}