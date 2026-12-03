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
//import de.znt.services.camstar.manufacturing.CamstarServiceImpl
//import de.znt.services.camstar.electronicsuite.CamstarService

import de.znt.camstar.custom.service.*;
import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessRequest;
import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessResponse;
import de.znt.camstar.dto.base.*;
import de.znt.camstar.semisuite.service.dto.LotCombineByWafersResponse;
import de.znt.camstar.semisuite.service.dto.TiLotCombineByWafersRequest;
import de.znt.pac.PacConfig;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.services.ConnectionDeoRegistration;
import de.znt.services.base.ServiceException;
import de.znt.services.camstar.semisuite.CamstarServiceImpl;
import de.znt.util.error.ErrorManager;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;
import java.lang.reflect.Field;
import java.util.HashMap;

/**
 * Implementation class of customer specific Camstar service touch points
 */
public class CCamstarServiceImpl
    extends CamstarServiceImpl
    implements CCamstarService, ConnectionDeoRegistration
{

    private static final long serialVersionUID = 1L;

    private final static Log _log = LogFactory.getLog(CCamstarServiceImpl.class);

    private static final String OPERATION_TI_LOT_CARRIER_SETUP      = "TiLotCarrierSetup";
    private static final String OPERATION_TI_LOT_REJECTS_IN_PROCESS = "TiLotRejectsInProcess";
    private static final String OPERATION_TI_LOT_REJECTS_TXN        = "TiLotRejectsTxn";

    private static final String OPERATION_LOT_ADD_COMMENTS = "LotAddComments";

    private static final String OPERATION_TI_EQUIPMENT_MATERIALS_SETUP = "TiEquipmentMaterialsSetup";

    private static final String OPERATION_TI_START_SCHEDULE_PLAN = "TI_StartSchedulePlan";

    private static final String OPERATION_TI_WFR_EXCH_START    = "TI_WfrExchStart";
    private static final String OPERATION_TI_WFR_EXCH_COMPLETE = "TI_WfrExchComplete";
    private static final String OPERATION_TI_WFR_EXCH_QUERY    = "TI_WfrExchQuery";

    private static final String OPERATION_QUERY_LOT_COUNT_VARIANCE = "QueryLotCountVariance";
    private static final String OPERATION_LOT_COUNT_VARIANCE       = "LotCountVariance";
    private static final String OPERATION_QUERY_LOT_MODIFY_WAFERS  = "QueryLotModifyWafers";

    private static final String OPERATION_VALIDATE_CARRIER             = "ValidateCarrier";
    private static final String OPERATION_ASSIGN_CARRIER_SLOT_MAP      = "AssignCarrierSlotMap";
    private static final String OPERATION_QUERY_WAFER_CARRIER_SLOT_MAP = "QueryWaferCarrierSlotMap";

    private static final String OPERATION_QUERY_DOCUMENT_SET         = "QueryDocumentSet";
    private static final String OPERATION_INCREASE_EQUIPMENT_THRUPUT = "IncreaseEquipmentThruput";
    private static final String OPERATION_ADJUST_EQUIPMENT_USAGE     = "AdjustEquipmentUsage";
    private static final String OPERATION_TI_LOT_COMBINE_BY_WAFERS   = "LotCombineByWafers";
    private static final String OPERATION_QUERY_EMPLOYEE   = "QueryEmployee";
    private static final String OPERATION_NEW_CARRIER   = "NewCarrier";
    private static final String OPERATION_TI_LOT_WAFER_RING_SETUP   = "TILotWaferRingSetup";
    private static final String OPERATION_LOT_REWORK                = "LotRework";
    private static final String OPERATION_3WAY_BUYOFF_LABEL         = "TI3WayBuyOffLabel";
    private static final String OPERATION_QUERY_LOT_BINS_IN_PROCESS = "QueryLotBinsInProcess";
    private static final String OPERATION_LOT_BINS_IN_PROCESS       = "LotBinsInProcess";
    private static final String OPERATION_MULTI_LOT_CARRIER_SETUP       = "MultiLotCarrierSetup";
    /**
     * TODO define operations for custom transactions 
     */
    //private static final String OPERATION_CUSTOM_TRANSACTION_XYZ = "CustomTransactionXYZ";

    /**
     * @param name
     */
    public CCamstarServiceImpl(String name, TiCamstarConfigImpl camstarConfig)
        throws ServiceException
    {
        super(name, camstarConfig);
        addOperation(createOperation(OPERATION_TI_LOT_CARRIER_SETUP));
        addOperation(createOperation(OPERATION_TI_LOT_REJECTS_IN_PROCESS));
        addOperation(createOperation(OPERATION_TI_LOT_REJECTS_TXN));
        addOperation(createOperation(OPERATION_LOT_ADD_COMMENTS));
        addOperation(createOperation(OPERATION_TI_EQUIPMENT_MATERIALS_SETUP));
        addOperation(createOperation(OPERATION_TI_START_SCHEDULE_PLAN));
        addOperation(createOperation(OPERATION_TI_WFR_EXCH_START));
        addOperation(createOperation(OPERATION_TI_WFR_EXCH_COMPLETE));
        addOperation(createOperation(OPERATION_TI_WFR_EXCH_QUERY));
        addOperation(createOperation(OPERATION_QUERY_LOT_COUNT_VARIANCE));
        addOperation(createOperation(OPERATION_LOT_COUNT_VARIANCE));
        addOperation(createOperation(OPERATION_QUERY_LOT_MODIFY_WAFERS));
        addOperation(createOperation(OPERATION_VALIDATE_CARRIER));
        addOperation(createOperation(OPERATION_ASSIGN_CARRIER_SLOT_MAP));
        addOperation(createOperation(OPERATION_QUERY_WAFER_CARRIER_SLOT_MAP));
        addOperation(createOperation(OPERATION_QUERY_DOCUMENT_SET));
        addOperation(createOperation(OPERATION_INCREASE_EQUIPMENT_THRUPUT));
        addOperation(createOperation(OPERATION_ADJUST_EQUIPMENT_USAGE));
        addOperation(createOperation(OPERATION_TI_LOT_COMBINE_BY_WAFERS));
        addOperation(createOperation(OPERATION_QUERY_EMPLOYEE));
        addOperation(createOperation(OPERATION_NEW_CARRIER));
        addOperation(createOperation(OPERATION_TI_LOT_WAFER_RING_SETUP));
        addOperation(createOperation(OPERATION_LOT_REWORK));
        addOperation(createOperation(OPERATION_3WAY_BUYOFF_LABEL));
        addOperation(createOperation(OPERATION_QUERY_LOT_BINS_IN_PROCESS));
        addOperation(createOperation(OPERATION_LOT_BINS_IN_PROCESS));
        addOperation(createOperation(OPERATION_MULTI_LOT_CARRIER_SETUP));
        // TODO add operation for each custom transaction
        // addOperation(createOperation(OPERATION_CUSTOM_TRANSACTION_XYZ));
    }

    @Override
    public TiLotCarriersSetupResponse tiLotCarrierSetupRequest(TiLotCarriersSetupRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_LOT_CARRIER_SETUP);
    }

    @Override
    public TiLotRejectsInProcessResponse tiLotRejectsInProcessResponse(TiLotRejectsInProcessRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_LOT_REJECTS_IN_PROCESS);
    }

    @Override
    public TiLotRejectsTxnResponse sendTiLotRejectTxnRequest(TiLotRejectsTxnRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_LOT_REJECTS_TXN);
    }

    @Override
    public TiLotAddCommentsResponse sendLotAddComments(TiLotAddCommentsRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_LOT_ADD_COMMENTS);
    }

    @Override
    public TiEquipmentMaterialSetupResponse sendTiEquipmentMaterialSetup(TiEquipmentMaterialSetupRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_EQUIPMENT_MATERIALS_SETUP);
    }

    @Override
    public TiStartSchedulePlanResponse sendTiStartSchedulePlan(TiStartSchedulePlanRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_START_SCHEDULE_PLAN);
    }

    @Override
    public TiWfrExchStartResponse sendTiWfrExchStart(TiWfrExchStartRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_WFR_EXCH_START);
    }

    @Override
    public TiWfrExchCompleteResponse sendTiWfrExchComplete(TiWfrExchCompleteRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_WFR_EXCH_COMPLETE);
    }

    @Override
    public TiWfrExchQueryResponse sendTiWfrExchQuery(TiWfrExchQueryRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_WFR_EXCH_QUERY);
    }

    @Override
    public QueryLotCountVarianceResponse queryLotCountVariance(QueryLotCountVarianceRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_QUERY_LOT_COUNT_VARIANCE);
    }

    @Override
    public LotCountVarianceResponse sendLotCountVariance(LotCountVarianceRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_LOT_COUNT_VARIANCE);
    }

    @Override
    public QueryLotModifyWafersResponse queryLotModifyWafers(QueryLotModifyWafersRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_QUERY_LOT_MODIFY_WAFERS);
    }

    @Override
    public ValidateCarrierResponse validateCarrier(ValidateCarrierRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_VALIDATE_CARRIER);
    }

    @Override
    public CarrierAssignSlotMapResponse assignCarrierSlotMap(CarrierAssignSlotMapRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_ASSIGN_CARRIER_SLOT_MAP);
    }

    @Override
    public QueryWaferCarrierSlotMapResponse queryWaferCarrierSlotMap(QueryWaferCarrierSlotMapRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_QUERY_WAFER_CARRIER_SLOT_MAP);
    }

    @Override
    public DocumentSetsResponse queryDocumentSets(DocumentSetsRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_QUERY_DOCUMENT_SET);
    }

    @Override
    public TIEquipmentThruputIncreaseResponse increaseEquipmentThruput(TIEquipmentThruputIncreaseRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_INCREASE_EQUIPMENT_THRUPUT);
    }

    public TIEquipmentUsageAdjustResponse adjustEquipmentUsage(TIEquipmentUsageAdjustRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_ADJUST_EQUIPMENT_USAGE);
    }

    @Override
    public LotCombineByWafersResponse sendTiLotCombineByWafersRequest(TiLotCombineByWafersRequest request)
        throws ServiceException
    {
        return sendRequest(request, OPERATION_TI_LOT_COMBINE_BY_WAFERS);
    }

    @Override
    public EmployeeMaintResponse queryEmployeeId(EmployeeMaintRequest request)
            throws ServiceException {
        return sendRequest(request, OPERATION_QUERY_EMPLOYEE);
    }

    @Override
    public CarrierMaintResponse sendCarrierRequest(CarrierMaintRequest request) throws ServiceException {
        return sendRequest(request, OPERATION_NEW_CARRIER);
    }

    @Override
    public TILotWaferRingsSetupResponse sendLotWaferRingSetupRequest(TILotWaferRingsSetupRequest request) throws ServiceException {
        return sendRequest(request, OPERATION_TI_LOT_WAFER_RING_SETUP);
    }

    @Override
    public LotReworkResponse lotRework(LotReworkRequest request)
            throws ServiceException
    {
        return sendRequest(request, OPERATION_LOT_REWORK);
    }

    @Override
    public TI3WaybuyOffLabelTxnResponse send3WaybuyOffLabel(TI3WaybuyOffLabelTxnRequest request) throws ServiceException {
        return sendRequest(request, OPERATION_3WAY_BUYOFF_LABEL);
    }

    @Override
    public LotBinsInProcessResponse sendQueryLotBinsInProcess(LotBinsInProcessRequest request) throws ServiceException {
        return sendRequest(request, OPERATION_QUERY_LOT_BINS_IN_PROCESS);
    }

    @Override
    public LotBinsInProcessResponse sendLotBinsInProcess(LotBinsInProcessRequest request) throws ServiceException {
        return sendRequest(request, OPERATION_LOT_BINS_IN_PROCESS);
    }

    @Override
    public TIMultiLotCarriersSetupResponse sendMultiLotCarrierSetup(TIMultiLotCarriersSetupRequest request) throws ServiceException {
        return sendRequest(request, OPERATION_MULTI_LOT_CARRIER_SETUP);
    }

    @Override
    public <E extends CsResponse> E sendRequest(CsRequest<E> request, String operationName)
        throws ServiceException
    {
        // TODO Auto-generated method stub
        try
        {
            _log.info("[" + operationName + "]: Send request message: " + request.toXmlString());
        }
        catch (ParserConfigurationException | TransformerException e)
        {
            ErrorManager.handleError(e, this);
        }
        E reply = super.sendRequest(request, operationName);
        try
        {
            _log.info("[" + operationName + "]: Received reply message: " + reply.toXmlString());
            if (!reply.isSuccessful())
            {
                /*
                 * 1. Detect if reply message is contain lock model message
                 * 2. retry 2 more time only throw error
                 */

                if (isReplyContainRetryKeyword(reply.getExceptionData().getErrorCode()))
                {
                    int count = 1;
                    _log.error("[" + operationName + "]: Received error reply " + reply.getExceptionData().getErrorCode() + ":" + reply.getExceptionData().getErrorDescription());
                    _log.error("[" + operationName + "]: Retry count " + count);

                    while (count < PacConfig.getIntProperty("CamstarService.RetryCount", 3))
                    {
                        Thread.sleep(500);

                        request.removeChildNode("__responseData");
                        request.removeChildNode("__debugResponse");

                        try
                        {
                            _log.info("[" + operationName + "|Retry: " + count + " ]: Sending request " + request.toXmlString());

                            reply = super.sendRequest(request, operationName);
                        }
                        catch (Exception e)
                        {
                            ErrorManager.handleError(e, this);
                        }
                        count++;
                        if (reply.isSuccessful() || !isReplyContainRetryKeyword(reply.getExceptionData().getErrorCode()))
                        {
                            break;
                        }
                        else
                        {
                            _log.error("[" + operationName + "]: Received error reply " + reply.getExceptionData().getErrorCode() + ":" + reply.getExceptionData().getErrorDescription());
                            _log.error("[" + operationName + "]: Retry count " + count);
                        }
                    }
                }
                else
                {
                    _log.error("[" + operationName + "]: Received error reply " + reply.getExceptionData().getErrorCode() + ":" + reply.getExceptionData().getErrorDescription());
                }
            }
            else if (reply.isSuccessful())
            {
                CsNode responseData = reply.getChildNode("__responseData");
                CsParameter completionMsg = responseData.getChildParameter("CompletionMsg");
                if (completionMsg != null)
                {
                    String msgValue = completionMsg.getValue();
                    if (msgValue != null && msgValue.startsWith("Completed with ERROR"))
                    {
                        try
                        {
                            Field f = CsResponse.class.getDeclaredField("_exceptionData");
                            f.setAccessible(true);

                            CsExceptionData ex = new CsExceptionData();
                            ex.setErrorCode(String.valueOf(-999));
                            ex.setErrorDescription(msgValue);

                            f.set(reply, ex);
                            _log.error("[" + operationName + "]: Received Completed with ERROR reply " + reply.getExceptionData().getErrorCode() + ":" + reply.getExceptionData().getErrorDescription());
                        }
                        catch (NoSuchFieldException | IllegalAccessException e)
                        {
                            throw new RuntimeException(e);
                        }
                    }
                }
            }
        }
        catch (Exception e)
        {
            ErrorManager.handleError(e, this);
        }

        return reply;
    }

    protected boolean isReplyContainRetryKeyword(String errorMessage)
    {
        String[] retryErrorKeywords = PacConfig.getStringArrayProperty("CamstarService.RetryErrorKeyword", "13500638", ",");

        if (retryErrorKeywords != null && retryErrorKeywords.length > 0)
        {
            for (String keyword : retryErrorKeywords)
            {
                if (errorMessage.toLowerCase().contains(keyword.toLowerCase()))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * TODO implement custom transactions
     */
    //public CustomTransactionXYZResponse confirmLabelRequest(CustomTransactionXYZRequest request)
    //{
    //    return sendRequest(request, OPERATION_CUSTOM_TRANSACTION_XYZ);
    //}
    @Override
    public boolean isConnected()
    {
        boolean connected = super.isConnected();
        try
        {
            if (connected)
            {
                dispatchConnectedTrigger();
            }
        }
        catch (DeoExecutionException e)
        {
            //throw new RuntimeException(e);
        }

        return connected;
    }

    @DeoTrigger(id = DEO_TRIGGER_ID_CONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchConnectedTrigger()
        throws DeoExecutionException
    {
        getDeoEventDispatcher().notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_CONNECTED, new HashMap<>());
    }

    @DeoTrigger(id = DEO_TRIGGER_ID_DISCONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchDisconnectedTrigger()
        throws DeoExecutionException
    {
        getDeoEventDispatcher().notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_DISCONNECTED, new HashMap<>());
    }
}
// $RCSfile: CCamstarServiceImpl.groovy,v $
