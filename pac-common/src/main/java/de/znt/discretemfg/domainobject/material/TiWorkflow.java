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

package de.znt.discretemfg.domainobject.material;

import de.znt.oistarter.logging.Log;
import de.znt.oistarter.logging.LogFactory;
import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;
import de.znt.pac.domainobject.filter.FilterAllDomainObjects;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class TiWorkflow
    extends DomainObjectImpl
{
    public static final String PROCESS_JOB      = "ProcessJob";
    public static final String ACTION           = "Action";
    public static final String TRIGGER          = "Trigger";
    public static final String SOURCE_PORT      = "SourcePort";
    public static final String DESTINATION_PORT = "DestinationPort";
    public static final String WAFER_SLOTS      = "WaferSlots";
    public static final String RECIPE           = "Recipe";
    private static      Log    _logger          = LogFactory.getLog(TiWorkflow.class);

    public static final DomainObjectType TYPE = new DomainObjectType("TiWorkflow");

    public TiWorkflow()
    {
        super();
    }

    /**
     * Constructor
     *
     * @param id
     */
    public TiWorkflow(String id)
    {
        super(id, TYPE);
        initializeReferenceList(Item.TYPE);
    }

    /**
     * Adds list of items to the workflow
     *
     * @param itemList
     */
    public void addItems(List<Item> itemList)
    {
        itemList.forEach(this::addItem);
    }

    /**
     * Adds an item to the workflow
     *
     * @param item to add
     */
    public void addItem(Item item)
    {
        addReference(item);
    }

    public List<Item> getItemList()
    {
        return getAll(new FilterAllDomainObjects(), Item.TYPE);
    }

    public String getProcessJob()
    {
        return getPropertyContainer().getString(PROCESS_JOB, "");
    }

    public void setProcessJob(String processJob)
    {
        getPropertyContainer().setString(PROCESS_JOB, processJob);
    }

    public String getAction()
    {
        return getPropertyContainer().getString(ACTION, "");
    }

    public void setAction(String action)
    {
        getPropertyContainer().setString(ACTION, action);
    }

    public void setSplitRequired()
    {
        if (getAction().equalsIgnoreCase("Split"))
        {
            getPropertyContainer().setBoolean("SplitRequired", true);
        }
    }

    public String getTrigger()
    {
        return getPropertyContainer().getString(TRIGGER, "");
    }

    public void setTrigger(String trigger)
    {
        getPropertyContainer().setString(TRIGGER, trigger);
    }

    public List<Integer> getWaferSlots()
    {
        int[] waferSlots = getPropertyContainer().getIntegerArray(WAFER_SLOTS, new int[0]);
        return Arrays.stream(waferSlots)
                     .boxed()
                     .collect(Collectors.toList());
    }

    public void setWaferSlots(List<Integer> waferSlots)
    {
        int[] array = waferSlots.stream().mapToInt(Integer::intValue).toArray();
        getPropertyContainer().setIntegerArray(WAFER_SLOTS, array);
    }

    public String getRecipe()
    {
        return getPropertyContainer().getString(RECIPE, "");
    }

    public void setRecipe(String recipe)
    {
        getPropertyContainer().setString(RECIPE, recipe);
    }

    public int getSourcePort()
    {
        return getPropertyContainer().getInteger(SOURCE_PORT, -1);
    }

    public void setSourcePort(int sourcePort)
    {
        getPropertyContainer().setInteger(SOURCE_PORT, sourcePort);
    }

    public int getDestinationPort()
    {
        return getPropertyContainer().getInteger(DESTINATION_PORT, -1);
    }

    public void setDestinationPort(int destinationPort)
    {
        getPropertyContainer().setInteger(DESTINATION_PORT, destinationPort);
    }

    public void assignWaferSlotsFromItems(List<Item> items)
    {
        List<Integer> waferSlots = new ArrayList<>();

        for (Item item : items)
        {
            if (item.getInputSlotNo() != null)
            {
                waferSlots.add(item.getInputSlotNo());
            }
        }

        setWaferSlots(waferSlots);
    }
}
