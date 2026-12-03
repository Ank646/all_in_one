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
import de.znt.camstar.custom.service.dto.TiLotRejectsTxnRequestDto;

public class TiLotRejectsTxnRequest
        extends TiLotRejectsTxnRequestDto<TiLotRejectsTxnResponse>
{

    public TiLotRejectsTxnRequest()
    {
        getInputData().getDetails().addDetailsItem();
    }
    /**
     * Retrieve reject category
     */
    public void setTiLotRejectsTxnReqeust(String reqeustType)
    {
        RequestData.Details details = getRequestData().getDetails();
        details.setRequestType(reqeustType);

        RequestData.Details.RequestType.RequestSelectionValuesEx.QueryParameters queryParameters = details.getRequestType().getRequestSelectionValuesEx().getQueryParameters();

        RequestData.Details.RequestType.RequestSelectionValuesEx.QueryParameters.QueryParametersItem nameFilterItem = queryParameters.addQueryParametersItem();
        nameFilterItem.setName("NameFilter");
        nameFilterItem.setValue("%");

        RequestData.Details.RequestType.RequestSelectionValuesEx.QueryParameters.QueryParametersItem specificTypeOnlyItem = queryParameters.addQueryParametersItem();
        specificTypeOnlyItem.setName("SpecificTypeOnly");
        specificTypeOnlyItem.setValue("0");
    }
}
