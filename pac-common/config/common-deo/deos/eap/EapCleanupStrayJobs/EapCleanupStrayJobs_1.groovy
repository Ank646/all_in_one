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

package eap.EapCleanupStrayJobs

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.DomainObjects
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapCleanupStrayJobs_1
{
    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment mainEquipment

    @DeoBinding
    TiProcessJobManager processsJobManager

    @DeoExecute
    public void execute()
    {
        if (TiConfig.getEquipmentProcessType() == "ByPort")
        {
            def activeCarriers = ""
            def activeContainers = ""
            for (EquipmentPortResource portResource : mainEquipment.getPortResources())
            {
                activeCarriers = activeCarriers + "," + portResource.getCurrentCarrierId()
                activeContainers = activeContainers + "," + portResource.getCurrentContainerId()
            }
            def activeCarrierList = Arrays.asList(activeCarriers.substring(1).split(","))
            def activeContainerList = Arrays.asList(activeContainers.substring(1).split(","))

            def activeJobCarriers = ""
            def activeJobContainers = ""
            processsJobManager.getProcessJobs().each {processJob ->
                def strayJob = true
                processJob.getCarriers().each {
                    if (activeCarrierList.contains(it.getId()))
                    {
                        strayJob = false
                        activeJobCarriers = activeJobCarriers + "," + it.getId()
                    }
                }
                processJob.getContainers().each {
                    if (activeContainerList.contains(it.getId()))
                    {
                        strayJob = false
                        activeJobContainers = activeJobContainers + "," + it.getId()
                    }
                }
                if (strayJob)
                {
                    processsJobManager.removeProcessJob(processJob)
                }
            }
            def activeJobCarrierList = Arrays.asList((activeJobCarriers.length() > 0 ? activeJobCarriers.substring(1) : "").split(","))
            def activeJobContainerList = Arrays.asList((activeJobContainers.length() > 0 ? activeJobContainers.substring(1) : "").split(","))

            for (EquipmentPortResource portResource : mainEquipment.getPortResources())
            {
                if (!activeJobCarrierList.contains(portResource.getCurrentCarrierId()))
                {
                    DomainObjects.access(() -> {
                        portResource.setCurrentCarrierId("")
                    })
                }
                if (!activeJobContainerList.contains(portResource.getCurrentContainerId()))
                {
                    DomainObjects.access(() -> {
                        portResource.setCurrentContainerId("")
                    })
                }
            }
        }
    }
}