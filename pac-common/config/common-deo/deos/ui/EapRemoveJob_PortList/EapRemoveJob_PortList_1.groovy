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

package ui.EapRemoveJob_PortList

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the deletion of a process job.<br/><br/>
It takes a <b>TiProcessJob</b> object as input and uses the <b>processJobManager.removeProcessJob</b> method to delete the specified process job.  
If an <b>equipmentPortResource</b> object is provided, it sets the current container ID to an empty string.
''')
class EapRemoveJob_PortList_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "EquipmentPortResource")
    EquipmentPortResource equipmentPortResource = null

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoExecute
    public void execute()
    {
        processJobManager.removeProcessJob(processJob)
        //Below codes are comment out due to the setCurrentContainerId and setCurrentCarrierId
        //to empty is handled in TiPortListComponent in EVENT_DOMAINOBJECT_REMOVED
        /*if (equipmentPortResource != null)
        {
            equipmentPortResource.setCurrentContainerId("");
            equipmentPortResource.setCurrentCarrierId("");
            equipmentPortResource.notifyListeners();
        }
         */
    }
}