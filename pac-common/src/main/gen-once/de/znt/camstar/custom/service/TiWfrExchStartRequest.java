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

package de.znt.camstar.custom.service;

import de.znt.camstar.custom.service.dto.TiWfrExchStartRequestDto;

import java.util.List;

public class TiWfrExchStartRequest
    extends TiWfrExchStartRequestDto<TiWfrExchStartResponse>
{
    public TiWfrExchStartRequest()
    {
    }

    public TiWfrExchStartRequest(String computerName, List<InputData.SplitDetail.SplitDetailItem> splitDetailItemList, List<InputData.ItemDetail.ItemDetailItem> itemDetailItemList, String waferExchange, String selectionId, String selectionType,
                                 String carrierId)
    {
        getInputData().setComputerName(computerName);

        for (int x = 0; x < splitDetailItemList.size(); x++)
        {
            InputData.SplitDetail.SplitDetailItem splitDetailItems = getInputData().getSplitDetail().addSplitDetailItem();
            splitDetailItems.setSplitSequence(splitDetailItemList.get(x).getSplitSequence());
            splitDetailItems.setScheduleData(splitDetailItemList.get(x).getScheduleData());
            splitDetailItems.setToContainerName(splitDetailItemList.get(x).getToContainerName());
            splitDetailItems.setToCarrier(splitDetailItemList.get(x).getToCarrier());
            splitDetailItems.setToWaferSetID(splitDetailItemList.get(x).getToWaferSetID());
        }

        for (int i = 0; i < itemDetailItemList.size(); i++)
        {
            InputData.ItemDetail.ItemDetailItem itemDetailItems = getInputData().getItemDetail().addItemDetailItem();
            itemDetailItems.setToWaferSetID(itemDetailItemList.get(i).getToWaferSetID());
            itemDetailItems.setWaferScribeNumber(itemDetailItemList.get(i).getWaferScribeNumber());
            itemDetailItems.setWaferNumber(itemDetailItemList.get(i).getWaferNumber());
            itemDetailItems.setToContainerName(itemDetailItemList.get(i).getToContainerName());
        }

        getInputData().setWaferExchanger(waferExchange);
        getInputData().setSelectionId(selectionId);
        getInputData().setSelectionType(selectionType);
        getInputData().setCarrier(carrierId);
        getInputData().setServerName("TI_WfrExchStart");
    }
}
