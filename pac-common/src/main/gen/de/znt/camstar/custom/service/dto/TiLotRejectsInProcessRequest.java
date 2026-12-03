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
import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessRequestDto.RequestData.LossReason.RequestSelectionValuesEx.QueryParameters;
import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessRequestDto.RequestData.LossReason.RequestSelectionValuesEx.QueryParameters.QueryParametersItem;

public class TiLotRejectsInProcessRequest
        extends TiLotRejectsInProcessRequestDto<TiLotRejectsInProcessResponse>
{
    public TiLotRejectsInProcessRequest()
    {
    }

    /**
     * Method to get current lot reject details from MES
     * @param containerId to submit in LotRejectsInProcess call
     * @param equipmentId to submit in LotRejectsInProcess call
     * @param isSubmit true when submit LotRejects, false when get LotRejects
     */
    public TiLotRejectsInProcessRequest(String containerId, String equipmentId, Boolean isSubmit)
    {
        getInputData().setContainer(containerId);
        getInputData().setEquipment(equipmentId);

        if (isSubmit)
        {
            getRequestData().removeParameter("AllowDefectQty");
            getRequestData().removeParameter("AllowReworkableRejectQty");
            getRequestData().removeParameter("AllowUnidentifiableRejectQty");
            getRequestData().removeChildNode("CurrentDetails");
            getRequestData().removeParameter("IsWaferProcessing");
            getRequestData().removeChildNode("LossReason");
            getRequestData().removeChildNode("WafersDetailsSelection");
        }
        else
        {
            getInputData().removeChildNodeList("Details");
            removeExecute();

            QueryParameters queryParameters = getRequestData().getLossReason().getRequestSelectionValuesEx().getQueryParameters();

            QueryParametersItem nameFilterItem = queryParameters.addQueryParametersItem();
            nameFilterItem.setName("NameFilter");
            nameFilterItem.setValue("%");

            QueryParametersItem specificTypeOnlyItem = queryParameters.addQueryParametersItem();
            specificTypeOnlyItem.setName("SpecificTypeOnly");
            specificTypeOnlyItem.setValue("0");
        }
    }

    public TiLotRejectsInProcessRequest(String containerId, String equipmentId, boolean isSubmit, boolean useLotReject)
    {
        this(containerId, equipmentId, isSubmit);
        if (useLotReject)
        {
            getInputData().removeChildNode("ProcessType");
            getInputData().removeParameter("Equipment");

            getRequestData().removeParameter("AllowDefectQty");
            getRequestData().removeParameter("AllowReworkableRejectQty");
            getRequestData().removeParameter("AllowUnidentifiableRejectQty");
            getRequestData().removeParameter("IsWaferProcessing");
            getRequestData().removeParameter("MaxRejectQty");
            getRequestData().removeParameter("MaxInProcessQty");
            getRequestData().removeParameter("MaxProcessedQty");
            getRequestData().removeParameter("MaxQtyToProcess");
            getRequestData().removeParameter("MaxStandbyQty");
            getRequestData().removeChildNode("LossReason");
        }
    }
}
