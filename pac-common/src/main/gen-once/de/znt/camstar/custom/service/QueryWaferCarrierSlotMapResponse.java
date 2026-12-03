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

package de.znt.camstar.custom.service;

import de.znt.camstar.custom.service.dto.QueryWaferCarrierSlotMapResponseDto;
import de.znt.discretemfg.domainobject.material.Item;
import de.znt.pac.DeoConstant;
import de.znt.pac.TiConfig;
import de.znt.pac.domainobject.wrapper.TiItemWrapper;

import java.util.*;

public class QueryWaferCarrierSlotMapResponse
    extends QueryWaferCarrierSlotMapResponseDto
{
    public String getCompletionMsg()
    {
        return getResponseData().getCompletionMsg();
    }

    public String getCarrierId()
    {
        return getResponseData().getAssignedCarrier().getName();
    }

    public String getMainContainerId()
    {
        for (Integer i = 1; i <= TiConfig.getWaferCarrierCapacity(); i++)
        {
            String slotNumber = "0000" + i.toString();
            slotNumber = slotNumber.substring(slotNumber.length() - TiConfig.getWaferCarrierSlotLength());
            if (!getDetailsBySlot(slotNumber).get(DeoConstant.PARAM_CARRIER_SLOT_CONTAINER).toString().isEmpty())
                return getDetailsBySlot(slotNumber).get(DeoConstant.PARAM_CARRIER_SLOT_CONTAINER).toString();
        }
        return "";
        //        if (getResponseData().getContainers().getContainersItems().hasNext())
        //            return getResponseData().getContainers().getContainersItems().next().getName();
        //        else return "";
    }

    public List<String> getContainerList()
    {
        List<String> containerList = new ArrayList<>();
        Iterator<ResponseData.Containers.ContainersItem> listIterator = getResponseData().getContainers().getContainersItems();
        while (listIterator.hasNext())
        {
            containerList.add(listIterator.next().getName());
        }
        return containerList;
    }

    public Map<String, Object> getCarrierDetails()
    {
        Map<String, Object> carrierDetails = new HashMap<String, Object>();
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> listIterator = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        while (listIterator.hasNext())
        {
            ResponseData.SlotMapSelection.SlotMapSelectionItem waferCarrierSlot = listIterator.next();
            String slotNumber = waferCarrierSlot.getSlotNumber();

            carrierDetails.put(DeoConstant.PARAM_CARRIER_SLOT_CONTAINER + slotNumber, waferCarrierSlot.getLot().getName());
            carrierDetails.put(DeoConstant.PARAM_CARRIER_SLOT_WAFER_NUMBER + slotNumber, waferCarrierSlot.getWaferNumber());
            carrierDetails.put(DeoConstant.PARAM_CARRIER_SLOT_WAFER_SCRIBE + slotNumber, waferCarrierSlot.getWaferScribeNumber());
        }
        return carrierDetails;
    }

    public Map<String, Object> getDetailsBySlot(String slotId)
    {
        Map<String, Object> slotDetails = new HashMap<String, Object>();
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> listIterator = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        while (listIterator.hasNext())
        {
            ResponseData.SlotMapSelection.SlotMapSelectionItem waferCarrierSlot = listIterator.next();
            String slotNumber = waferCarrierSlot.getSlotNumber();
            if (slotNumber.equals(slotId))
            {
                slotDetails.put(DeoConstant.PARAM_CARRIER_SLOT_CONTAINER, waferCarrierSlot.getLot().getName());
                slotDetails.put(DeoConstant.PARAM_CARRIER_SLOT_WAFER_NUMBER, waferCarrierSlot.getWaferNumber());
                slotDetails.put(DeoConstant.PARAM_CARRIER_SLOT_WAFER_SCRIBE, waferCarrierSlot.getWaferScribeNumber());
                return slotDetails;
            }
        }
        slotDetails.put(DeoConstant.PARAM_CARRIER_SLOT_CONTAINER, "");
        slotDetails.put(DeoConstant.PARAM_CARRIER_SLOT_WAFER_NUMBER, "");
        slotDetails.put(DeoConstant.PARAM_CARRIER_SLOT_WAFER_SCRIBE, "");
        return slotDetails;
    }

    public Integer getWaferCount()
    {
        Integer waferCount = 0;
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> listIterator = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        while (listIterator.hasNext())
        {
            ResponseData.SlotMapSelection.SlotMapSelectionItem waferCarrierSlot = listIterator.next();
            if (waferCarrierSlot.getLot().getName() != null && !waferCarrierSlot.getLot().getName().isEmpty() && !waferCarrierSlot.getWaferScribeNumber().isEmpty())
            {
                waferCount++;
            }
        }
        return waferCount;
    }

    public List<String> getEmptySlots()
    {
        List<String> slotList = new ArrayList<>();
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> listIterator = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        while (listIterator.hasNext())
        {
            ResponseData.SlotMapSelection.SlotMapSelectionItem waferCarrierSlot = listIterator.next();
            if (waferCarrierSlot.getLot().getName() == null || waferCarrierSlot.getLot().getName().isEmpty() && waferCarrierSlot.getWaferScribeNumber().isEmpty())
                slotList.add(waferCarrierSlot.getSlotNumber());
        }
        return slotList;
    }

    public List<String> getOccupiedSlots()
    {
        List<String> slotList = new ArrayList<>();
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> listIterator = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        while (listIterator.hasNext())
        {
            ResponseData.SlotMapSelection.SlotMapSelectionItem waferCarrierSlot = listIterator.next();
            if (waferCarrierSlot.getLot().getName() != null && !waferCarrierSlot.getLot().getName().isEmpty() && !waferCarrierSlot.getWaferScribeNumber().isEmpty())
                slotList.add(waferCarrierSlot.getSlotNumber());
        }
        return slotList;
    }

    public List<String> getContainerSlots(String containerId)
    {
        List<String> slotList = new ArrayList<>();
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> listIterator = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        while (listIterator.hasNext())
        {
            ResponseData.SlotMapSelection.SlotMapSelectionItem waferCarrierSlot = listIterator.next();
            if (waferCarrierSlot.getLot().getName() != null && waferCarrierSlot.getLot().getName().equals(containerId))
                slotList.add(waferCarrierSlot.getSlotNumber());
        }
        return slotList;
    }

    public String getSlotByWaferScribe(String waferScribe)
    {
        String slot = "";
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> listIterator = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        while (listIterator.hasNext())
        {
            ResponseData.SlotMapSelection.SlotMapSelectionItem waferCarrierSlot = listIterator.next();
            if (waferCarrierSlot.getWaferScribeNumber().equals(waferScribe))
            {
                slot = waferCarrierSlot.getSlotNumber();
                break;
            }
        }
        return slot;
    }

    public List<Item> getCarrierSlots()
    {
        List<Item> itemList = new ArrayList<>();
        Iterator<ResponseData.SlotMapSelection.SlotMapSelectionItem> slotMapSelectionItems = getResponseData().getSlotMapSelection().getSlotMapSelectionItems();
        slotMapSelectionItems.forEachRemaining(slotMapSelectionItem -> {
            ResponseData.SlotMapSelection.SlotMapSelectionItem.Lot lot = slotMapSelectionItem.getLot();
            String lotId = lot.getName();
            String slotNumber = slotMapSelectionItem.getSlotNumber();
            String waferNumber = slotMapSelectionItem.getWaferNumber();
            String waferScribeNumber = slotMapSelectionItem.getWaferScribeNumber();

            Item item = new Item(slotNumber);
            item.setInputSlotNo(Integer.valueOf(slotNumber));
            item.setScribeId(waferScribeNumber);
            item.setItemNumber(waferNumber);
            new TiItemWrapper(item).setContainerId(lotId);

            itemList.add(item);
        });

        getResponseData().getLotWafers().getLotWafersItems().forEachRemaining(lotWafersItem -> {
            String waferScribeNumber = lotWafersItem.getWaferScribeNumber();
            itemList.forEach(item -> {
                String scribeId = item.getScribeId();
                if (scribeId.equals(waferScribeNumber))
                {
                    if (item.getItemNumber().length() == 0)
                    {
                        String waferNumber = lotWafersItem.getWaferNumber();
                        item.setItemNumber(waferNumber);
                    }
                    String ndpw = lotWafersItem.getNDPW();
                    new TiItemWrapper(item).setNDPW(ndpw);
                }
            });
        });

        return itemList;
    }
}
