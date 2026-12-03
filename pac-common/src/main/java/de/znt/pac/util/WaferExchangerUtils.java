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

package de.znt.pac.util;

import de.znt.discretemfg.domainobject.material.Item;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.filter.FilterDomainObject;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class WaferExchangerUtils
{
    public static String getNextSortingJobWaferCount(TiContainer tiContainer)
    {
        String sortingJob = getNextSortingJob(tiContainer);
        DomainObjects.access(() -> {
            tiContainer.getPropertyContainer().setString("JobInProcess", sortingJob);
        });
        List<Item> items = getItemsBySplitId(tiContainer, sortingJob);

        return items.size() + "";
    }

    public static String getNextSortingJob(TiContainer tiContainer)
    {
        String[] splits = tiContainer.getPropertyContainer().getStringArray("Splits", new String[0]);
        AtomicReference<String> nextSortingJob = new AtomicReference<>("");
        for (int i = 0; i < splits.length; i++)
        {
            String split = splits[i];
            String splitDetails = tiContainer.getPropertyContainer().getString(split, "");
            if (splitDetails.length() > 0)
            {
                String[] s = splitDetails.split(",");
                String id = s[0].trim();

                List<Item> itemList = getItemsBySplitId(tiContainer, id);
                itemList.forEach(it -> {
                    boolean sorted = it.getPropertyContainer().getBoolean("SortCompleted", false);
                    if (!sorted)
                    {
                        nextSortingJob.set(id);
                        return;
                    }
                });
            }
        }

        return nextSortingJob.get();
    }

    public static List<Item> getItemsBySplitId(TiContainer tiContainer, String splitId)
    {
        List<Item> itemList = tiContainer.getItems(new FilterDomainObject<Item>()
        {
            @Override
            public boolean select(Item item)
            {
                String id = item.getPropertyContainer().getString("SplitID", "");
                boolean sorted = item.getPropertyContainer().getBoolean("SortCompleted", false);
                return id.equals(splitId) && !sorted;
            }
        });

        return itemList;
    }

    public static boolean isLastWafer(TiContainer tiContainer, String itemId, String splitId)
    {
        List<Item> itemsBySplitId = getItemsBySplitId(tiContainer, splitId);
        if (itemsBySplitId.isEmpty())
        {
            return false;
        }

        Item lastItem = itemsBySplitId.get(itemsBySplitId.size() - 1);
        String lastItemId = lastItem.getId();

        String newScribeId = lastItem.getNewScribeId();
        boolean equals = itemId.equals(lastItemId) || itemId.equals(newScribeId);
        return equals && itemsBySplitId.size() == 1;
    }
}
