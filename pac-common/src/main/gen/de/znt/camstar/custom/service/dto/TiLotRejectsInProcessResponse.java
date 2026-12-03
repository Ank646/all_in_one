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

package de.znt.camstar.custom.service.dto;

import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessResponseDto.ResponseData.LossReason.SelectionValuesEx.RecordSet.RecordSetItem;
import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessResponseDto.ResponseData.WafersDetailsSelection.WafersDetailsSelectionItem;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


public class TiLotRejectsInProcessResponse
        extends TiLotRejectsInProcessResponseDto
{
    /**
     * @return a list of query loss reason
     */
    public List<String> getLossReasonRecordSets()
    {
        List<String> lossReasonList = new ArrayList<String>();

        Iterator<RecordSetItem> recordSetItems = getResponseData().getLossReason().getSelectionValuesEx().getRecordSet().getRecordSetItems();
        while (recordSetItems.hasNext())
        {
            RecordSetItem item = recordSetItems.next();
            lossReasonList.add(item.getName());
        }
        return lossReasonList;
    }

    /**
     * @return a list of wafer scribe number
     */
    public List<String> getWaferScribeNumberList()
    {
        List<String> waferScribeNumberList = new ArrayList<String>();

        Iterator<WafersDetailsSelectionItem> wafersDetailsSelectionItems = getResponseData().getWafersDetailsSelection().getWafersDetailsSelectionItems();
        while (wafersDetailsSelectionItems.hasNext())
        {
            WafersDetailsSelectionItem item = wafersDetailsSelectionItems.next();
            waferScribeNumberList.add(item.getWaferScribeNumber());
        }
        return waferScribeNumberList;
    }
}
