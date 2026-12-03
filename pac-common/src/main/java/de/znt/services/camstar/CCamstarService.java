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
package de.znt.services.camstar;

// TODO  select the correct suite
// import de.znt.services.camstar.manufacturing.CamstarService
//import de.znt.services.camstar.electronicsuite.CamstarService

import de.znt.camstar.custom.service.*;
import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessRequest;
import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessResponse;
import de.znt.camstar.semisuite.service.dto.LotCombineByWafersResponse;
import de.znt.camstar.semisuite.service.dto.TiLotCombineByWafersRequest;
import de.znt.services.base.ServiceException;
import de.znt.services.camstar.semisuite.CamstarService;


/**
 * Customer specific Camstar service touch points.
 * Extends OOB service calls from the Opcenter
 */
public interface CCamstarService
    extends CamstarService
{
    TiLotCarriersSetupResponse tiLotCarrierSetupRequest(TiLotCarriersSetupRequest request)
        throws ServiceException;

    TiLotRejectsInProcessResponse tiLotRejectsInProcessResponse(TiLotRejectsInProcessRequest request)
        throws ServiceException;

    TiLotRejectsTxnResponse sendTiLotRejectTxnRequest(TiLotRejectsTxnRequest request)
        throws ServiceException;

    TiLotAddCommentsResponse sendLotAddComments(TiLotAddCommentsRequest request)
        throws ServiceException;

    TiEquipmentMaterialSetupResponse sendTiEquipmentMaterialSetup(TiEquipmentMaterialSetupRequest request)
        throws ServiceException;

    TiStartSchedulePlanResponse sendTiStartSchedulePlan(TiStartSchedulePlanRequest request)
        throws ServiceException;

    TiWfrExchStartResponse sendTiWfrExchStart(TiWfrExchStartRequest request)
        throws ServiceException;

    TiWfrExchCompleteResponse sendTiWfrExchComplete(TiWfrExchCompleteRequest request)
        throws ServiceException;

    TiWfrExchQueryResponse sendTiWfrExchQuery(TiWfrExchQueryRequest request)
        throws ServiceException;

    QueryLotCountVarianceResponse queryLotCountVariance(QueryLotCountVarianceRequest request)
        throws ServiceException;

    LotCountVarianceResponse sendLotCountVariance(LotCountVarianceRequest request)
        throws ServiceException;

    QueryLotModifyWafersResponse queryLotModifyWafers(QueryLotModifyWafersRequest request)
        throws ServiceException;

    ValidateCarrierResponse validateCarrier(ValidateCarrierRequest request)
        throws ServiceException;

    CarrierAssignSlotMapResponse assignCarrierSlotMap(CarrierAssignSlotMapRequest request)
        throws ServiceException;

    QueryWaferCarrierSlotMapResponse queryWaferCarrierSlotMap(QueryWaferCarrierSlotMapRequest request)
        throws ServiceException;

    DocumentSetsResponse queryDocumentSets(DocumentSetsRequest request)
        throws ServiceException;

    TIEquipmentThruputIncreaseResponse increaseEquipmentThruput(TIEquipmentThruputIncreaseRequest request)
        throws ServiceException;

    TIEquipmentUsageAdjustResponse adjustEquipmentUsage(TIEquipmentUsageAdjustRequest request)
            throws ServiceException;

    LotCombineByWafersResponse sendTiLotCombineByWafersRequest(TiLotCombineByWafersRequest request)
        throws ServiceException;

    EmployeeMaintResponse queryEmployeeId(EmployeeMaintRequest request)
        throws ServiceException;

    CarrierMaintResponse sendCarrierRequest(CarrierMaintRequest request)
        throws ServiceException;

    TILotWaferRingsSetupResponse sendLotWaferRingSetupRequest(TILotWaferRingsSetupRequest request)
            throws ServiceException;

    LotReworkResponse lotRework(LotReworkRequest request)
            throws ServiceException;

    TI3WaybuyOffLabelTxnResponse send3WaybuyOffLabel(TI3WaybuyOffLabelTxnRequest request)
        throws ServiceException;

    LotBinsInProcessResponse sendQueryLotBinsInProcess(LotBinsInProcessRequest request)
        throws ServiceException;

    LotBinsInProcessResponse sendLotBinsInProcess(LotBinsInProcessRequest request)
        throws ServiceException;

    TIMultiLotCarriersSetupResponse sendMultiLotCarrierSetup(TIMultiLotCarriersSetupRequest request)
        throws ServiceException;
}