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

package de.znt.pac.eventdispatcher;

import de.znt.discretemfg.domainobject.job.TiProcessJobManager;
import de.znt.discretemfg.domainobject.material.MaterialManager;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.event.EquipmentEvent;
import de.znt.pac.mapping.MappingManager;

public interface TiDispatchExecutorWithContext<E>
    extends DispatchExecutorWithContext<E>
{
    void dispatchEvent(Equipment equipment, EquipmentEvent equipmentEvent, TiProcessJobManager jobManager, MaterialManager materialManager, MappingManager mappingManager, E eventContextProvider)
        throws DeoExecutionException;
}
