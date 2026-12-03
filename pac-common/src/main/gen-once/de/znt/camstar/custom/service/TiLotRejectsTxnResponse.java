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

import de.znt.camstar.custom.service.dto.TiLotRejectsTxnResponseDto;
import de.znt.camstar.custom.service.dto.TiLotRejectsTxnResponseDto.ResponseData.Details.DetailsItem;
import de.znt.camstar.custom.service.dto.TiLotRejectsTxnResponseDto.ResponseData.Details.DetailsItem.RejectCategory.SelectionValuesEx.RecordSet.RecordSetItem;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


public class TiLotRejectsTxnResponse
        extends TiLotRejectsTxnResponseDto
{
    public List<String> getRejectCategoryList()
    {
        List<String> rejectCategoryList = new ArrayList<String>();

        if (getResponseData().getDetails().getDetailsItems() != null)
        {
            Iterator<DetailsItem> detailsItems = getResponseData().getDetails().getDetailsItems();

            while (detailsItems.hasNext())
            {
                DetailsItem detailsItem = detailsItems.next();

                if (detailsItem != null)
                {
                    if (detailsItem.getRejectCategory().getSelectionValuesEx().getRecordSet().getRecordSetItems() != null)
                    {
                        Iterator<RecordSetItem> recordSetItems = detailsItem.getRejectCategory().getSelectionValuesEx().getRecordSet().getRecordSetItems();

                        while (recordSetItems.hasNext())
                        {
                            RecordSetItem recordSetItem = recordSetItems.next();

                            if (recordSetItem != null)
                            {
                                if (recordSetItem.getName() != null && !recordSetItem.getName().isEmpty())
                                {
                                    rejectCategoryList.add(recordSetItem.getName());
                                }
                            }
                        }
                    }
                }
            }
        }
        return rejectCategoryList;
    }

    public List<String> getWaferRejectTypeList()
    {
        List<String> waferRejectTypeList = new ArrayList<String>();

        if (getResponseData().getDetails().getDetailsItems() != null)
        {
            Iterator<DetailsItem> detailsItems = getResponseData().getDetails().getDetailsItems();

            while (detailsItems.hasNext())
            {
                DetailsItem detailsItem = detailsItems.next();

                if (detailsItem != null)
                {
                    if (detailsItem.getWaferRejectType().getSelectionValuesEx().getRecordSet().getRecordSetItems() != null)
                    {
                        Iterator<DetailsItem.WaferRejectType.SelectionValuesEx.RecordSet.RecordSetItem> recordSetItems = detailsItem.getWaferRejectType().getSelectionValuesEx().getRecordSet().getRecordSetItems();

                        while (recordSetItems.hasNext())
                        {
                            DetailsItem.WaferRejectType.SelectionValuesEx.RecordSet.RecordSetItem recordSetItem = recordSetItems.next();

                            if (recordSetItem != null)
                            {
                                if (recordSetItem.getName() != null && !recordSetItem.getName().isEmpty())
                                {
                                    waferRejectTypeList.add(recordSetItem.getName());
                                }
                            }
                        }
                    }
                }
            }
        }
        return waferRejectTypeList;
    }
}
