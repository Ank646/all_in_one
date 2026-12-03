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

package eap.EapAssignPort

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.DomainObjects
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO assigns the port to containers in a process job.<br/><br/>
''')
class EapAssignPort_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "EquipmentPortResource")
    private EquipmentPortResource equipmentPortResource

    @DeoExecute(input = ["TiProcessJob"])
    public void execute(TiProcessJob processJob)
    {
        def mainContainer = processJob.getMainContainer().get()

        if (equipmentPortResource != null)
        {
            DomainObjects.access(() -> {
                equipmentPortResource.setCurrentContainerId(mainContainer.getId())
            })

            def ptn =equipmentPortResource.getPtn()
            processJob.getContainers().each {container ->
                container.setPtn(ptn)
            }
        }
    }
}