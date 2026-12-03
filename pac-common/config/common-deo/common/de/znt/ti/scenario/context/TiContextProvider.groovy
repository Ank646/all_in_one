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
package de.znt.ti.scenario.context

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.event.TiEventContext
import de.znt.pac.mapping.MappingManager

/**
 * Interface that defines methods to provide the event context for CommonScenario equipment events.
 * The implementation of this interface is done on application layer.
 * The event context provides domain objects (item, job, location, etc.) that are required to fire the according trigger 
 */
public interface TiContextProvider
{
    /**
     * Resolves the required binding parameters and provides them as event context for the custom common equipment event.
     * @param event EquipmentEvent which contains identifying information to resolve the binding parameters
     * @param equipment Equipment domain object
     * @param processJobManager the processJobManager to create or look for ProcessJobs
     * @param materialManager to create or look for materials
     * @param mappingManager to create or look for mapping of event item name
     * @return event context for the custom common equipment in event
     */
    TiEventContext getCommonEventContext(EquipmentEvent event, Equipment equipment, TiProcessJobManager processJobManager, MaterialManager materialManager, MappingManager mappingManager)

    /**
     * Resolves the required process job
     * @param event EquipmentEvent which contains identifying information to resolve the binding parameters
     * @param processJobManager the processJobManager to create or look for ProcessJobs
     * @return the process job base on event content
     */
    TiProcessJob resolveProcessJob(EquipmentEvent event, Equipment equipment, MappingManager mappingManager, TiProcessJobManager processJobManager)
}
