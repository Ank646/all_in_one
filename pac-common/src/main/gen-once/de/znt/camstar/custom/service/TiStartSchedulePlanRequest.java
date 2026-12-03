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

import de.znt.camstar.custom.service.dto.TiStartSchedulePlanRequestDto;

import java.util.List;

public class TiStartSchedulePlanRequest
    extends TiStartSchedulePlanRequestDto<TiStartSchedulePlanResponse>
{
    public TiStartSchedulePlanRequest()
    {
    }

    public TiStartSchedulePlanRequest(String schedulePlanInstaceId, List<InputData.SelectedLotWafers.SelectedLotWafersItem> selectedLotWafersItemList, List<InputData.SummaryLotWafers.SummaryLotWafersItem> summaryLotWafersItemList)
    {
        getInputData().setSchedulePlanInstanceId(schedulePlanInstaceId);

        for (int x = 0; x < selectedLotWafersItemList.size(); x++)
        {
            InputData.SelectedLotWafers.SelectedLotWafersItem selectedLotWafersItem = getInputData().getSelectedLotWafers().addSelectedLotWafersItem();
            selectedLotWafersItem.setInventoryId(selectedLotWafersItemList.get(x).getInventoryId());
            selectedLotWafersItem.setNDPW(selectedLotWafersItemList.get(x).getNDPW());
            selectedLotWafersItem.setTIWaferIdentified(selectedLotWafersItemList.get(x).getTIWaferIdentified());
            selectedLotWafersItem.setWaferNumber(selectedLotWafersItemList.get(x).getWaferNumber());
            selectedLotWafersItem.setWaferScribeNumber(selectedLotWafersItemList.get(x).getWaferScribeNumber());
        }

        for (int i = 0; i < summaryLotWafersItemList.size(); i++)
        {
            InputData.SummaryLotWafers.SummaryLotWafersItem wafersItem = getInputData().getSummaryLotWafers().addSummaryLotWafersItem();
            wafersItem.setNDPW(summaryLotWafersItemList.get(i).getNDPW());
            wafersItem.setWaferNumber(summaryLotWafersItemList.get(i).getWaferNumber());
        }
    }
}
