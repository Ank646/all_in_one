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
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.event.TiEventContext
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.mapping.MappingManager
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

/**
 * Implementation of the CommonContextProvider interface defined in the common layer.
 * Methods resolve the binding parameters and create the event context on application layer.
 */
@CompileStatic
@DeoParameterRegistration(name = "TI-ScenarioContextProvider", type = TiContextProvider.class)
public class TiContextProviderImpl
    implements TiContextProvider
{
    private static final Log _logger = LogFactory.getLog(TiContextProviderImpl.class)

    @Override
    TiEventContext getCommonEventContext(EquipmentEvent event, Equipment equipment, TiProcessJobManager processJobManager, MaterialManager materialManager, MappingManager mappingManager)
    {
        def context = new TiEventContext()
        // TODO Resolve DomainObjects and set in context
        context.setEquipmentPortResource(null)

        TiProcessJob job = resolveProcessJob(event, equipment, mappingManager, processJobManager)
        if (job != null)
        {
            context.setTiProcessJob(job)
        }

        return context
    }

    @Override
    TiProcessJob resolveProcessJob(EquipmentEvent event, Equipment equipment, MappingManager mappingManager, TiProcessJobManager processJobManager)
    {
        //get process job base on lot id in event
        def eventItemLotId = resolveEventItemNamedMapping(mappingManager, event, TiMappingConstant.SCHEMA_ITEM_NAME_EVENT_ITEM_LOT_ID)
        if (!eventItemLotId.isEmpty())
        {
            def lotId = event.getStringValueFromAssignedReports(eventItemLotId)
            if (lotId != null && lotId.length() > 0)
            {
                def processJobByContainerId = processJobManager.getProcessJobByContainerId(lotId)
                if (processJobByContainerId.isPresent())
                {
                    return processJobByContainerId.get()
                }
            }
        }

        //get process job base on carrier id in event
        def eventItemCarrierId = resolveEventItemNamedMapping(mappingManager, event, TiMappingConstant.SCHEMA_ITEM_NAME_EVENT_ITEM_CARRIER_ID)
        if (!eventItemCarrierId.isEmpty())
        {
            def carrierId = event.getStringValueFromAssignedReports(eventItemCarrierId)
            if (carrierId != null && carrierId.length() > 0)
            {
                def processJobByCarrierId = processJobManager.getProcessJobByCarrierId(carrierId)
                if (processJobByCarrierId.isPresent())
                {
                    return processJobByCarrierId.get()
                }
            }
        }

        //get process job base on strip id or wafer id in event
        def eventItemStripId = resolveEventItemNamedMapping(mappingManager, event, TiMappingConstant.SCHEMA_ITEM_NAME_EVENT_ITEM_STRIP_ID)
        if (!eventItemStripId.isEmpty())
        {
            def itemId = event.getStringValueFromAssignedReports(eventItemStripId)
            if (itemId != null && itemId.length() > 0)
            {
                def processJobsByItemId = processJobManager.getProcessJobsByItemId(itemId)
                if (processJobsByItemId != null && processJobsByItemId.size() > 0)
                {
                    def processJob = processJobsByItemId.get(0)
                    if (processJob != null)
                    {
                        return processJob
                    }
                }
            }
        }
        else
        {
            def eventItemWaferId = resolveEventItemNamedMapping(mappingManager, event, TiMappingConstant.SCHEMA_ITEM_NAME_EVENT_ITEM_WAFER_ID)
            if (!eventItemWaferId.isEmpty())
            {
                def itemId = event.getStringValueFromAssignedReports(eventItemWaferId)
                if (itemId != null && itemId.length() > 0)
                {
                    def processJobsByItemId = processJobManager.getProcessJobsByItemId(itemId)
                    if (processJobsByItemId != null && processJobsByItemId.size() > 0)
                    {
                        def processJob = processJobsByItemId.get(0)
                        if (processJob != null)
                        {
                            return processJob
                        }
                    }
                }
            }
        }

        TiEquipmentWrapper equipmentWrapper = new TiEquipmentWrapper(equipment);
        def equipmentContainerId = equipmentWrapper.getCurrentContainerId();
        if (equipmentContainerId.length() > 0)
        {
            def tiProcessJob = processJobManager.getProcessJobByContainerId(equipmentContainerId)
            if (tiProcessJob.isPresent())
            {
                def processJob = tiProcessJob.get()
                if (processJob != null)
                {
                    return processJob
                }
            }
        }

        return null
    }

    String resolveEventItemNamedMapping(MappingManager mappingManager, EquipmentEvent event, String schemaItemName)
    {
        def schemaItem = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_EVENT_CONTEXT, event.getName(), schemaItemName)
        if (schemaItem != null)
        {
            def eventItemName = schemaItem.getUnit()

            return eventItemName
        }
        else
        {
            return ""
        }
    }
}
