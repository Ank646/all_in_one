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

package debug.EapUpdatePortStateForTesting

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO updates the resource state of each port resource of the equipment, sets its resource state to a random state generated.<br/><br/>
''')
class EapUpdatePortStateForTesting_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute
    public void execute()
    {
        def resources = equipment.getPortResources()
        resources.stream().iterator().forEachRemaining {
            //            it.setResourceState(randomStat())
            new TiEquipmentResourceWrapper(it).setPortTransferState(randomStat())
        }
    }

    String randomStat()
    {
        def nextInt = new Random().nextInt(3)
        switch (nextInt)
        {
            case 1: return "Ready to Load";
            case 2: return "Waiting for Host";
            case 3: return "Transfer Blocked";
            default: return "Invalid State";
        }
    }
}