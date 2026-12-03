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

package eap.EapValidateOpcenterEquipmentState

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.filter.FilterDomainObject
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO checks the equipment resource state and availability.<br/><br/>
If the equipment is not available, it throws a `DeoExecutionException` with the error description.
''')
class EapValidateOpcenterEquipmentState_1
{
    public static final String I18N_REMOTE_COMMAND_CONTROL_STATE_ERROR_MSG = "EapValidateOpcenterEquipmentState.Message.Error"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding
    TiContainer tiContainer

    @DeoExecute
    public void execute()
    {
        def resourceState = equipment.getResourceState()
        logger.info("Equipment Resource State = " + resourceState)

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def availability = equipmentWrapper.getAvailability()

        if (availability == false)
        {
            String errorDescription = PacAllI18n.localize(I18N_REMOTE_COMMAND_CONTROL_STATE_ERROR_MSG, equipment.getSystemId(), resourceState)
            throw new DeoExecutionException(errorDescription)
        }

        def ports = equipment.getPortResources(new FilterDomainObject<EquipmentPortResource>() {
            @Override
            boolean select(EquipmentPortResource object)
            {
                if (object.getCurrentContainerId().equals(tiContainer.getId()))
                {
                    return true
                }

                return false
            }
        })

        if (ports != null && ports.size() > 0)
        {
            ports.forEach {port ->
                {
                    def portAvailability = port.getPropertyContainer().getBoolean(TiEquipmentWrapper.AVAILABILITY, false)

                    if (!portAvailability)
                    {
                        String errorDescription = PacAllI18n.localize(I18N_REMOTE_COMMAND_CONTROL_STATE_ERROR_MSG, port.getId(), port.getResourceState())
                        throw new DeoExecutionException(errorDescription)
                    }
                }
            }
        }
    }
}