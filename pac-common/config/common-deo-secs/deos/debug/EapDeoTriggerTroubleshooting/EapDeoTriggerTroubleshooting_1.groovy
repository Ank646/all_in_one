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

package debug.EapDeoTriggerTroubleshooting

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.users.PacUser
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO displays an information message with equipment event name to the PAC Admin user session.<br/><br/>
''')
class EapDeoTriggerTroubleshooting_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "PacUser")
    PacUser pacUser

    @DeoBinding(id = "EquipmentEvent")
    EquipmentEvent event

    @DeoExecute
    public void execute()
    {
        def name = event.getName()
        pacUser.showInfoMessage("Debug: $name", true, true)
    }
}