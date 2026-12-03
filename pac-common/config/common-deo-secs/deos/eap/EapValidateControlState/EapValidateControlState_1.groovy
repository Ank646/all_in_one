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

package eap.EapValidateControlState

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO validates the equipment's control and connection states.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Checks if the equipment is connected. If not, it throws a `DeoExecutionException` with the error description.</li>
    <li>Checks if the equipment is in a remote control state. If not, it throws a `DeoExecutionException` with the error description.</li>
</ul>
''')
class EapValidateControlState_1
{
    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        TiEquipmentWrapper tiEquipment = new TiEquipmentWrapper(equipment)
        def controlState = tiEquipment.getControlState()
        def connectionState = tiEquipment.getConnectionState()

        if (!connectionState.isConnected())
        {
            String errorDescription = PacAllI18n.localize(TiCommonI18n.EAPVALIDATECONTROLSTATE_ERROR_NOCONNECTION)
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        if (!controlState.isRemote())
        {
            String errorDescription = PacAllI18n.localize(TiCommonI18n.EAPVALIDATECONTROLSTATE_ERROR_NOTREMOTE)
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
    }
}