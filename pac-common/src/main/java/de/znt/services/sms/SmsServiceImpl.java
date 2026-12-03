package de.znt.services.sms;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.services.ConnectionDeoRegistration;
import de.znt.services.base.ServiceException;
import de.znt.services.restclient.RestException;
import de.znt.services.sms.operation.*;
import de.znt.services.restclient.TiRestClientService;
import de.znt.services.restclient.TiRestClientServiceImpl;
import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.HttpURLConnection;
import java.util.HashMap;

public class SmsServiceImpl implements SmsService, ConnectionDeoRegistration {

    private static final Log _logger = LogFactory.getLog(SmsServiceImpl.class);

    /**
     * Shared ObjectMapper instance. ObjectMapper is thread-safe after configuration.
     */
    private static final ObjectMapper OBJECT_MAPPER = createObjectMapper();

    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }

    @Autowired(required = true)
    DeoEventDispatcher deoEventDispatcher = null;

    TiRestClientServiceImpl _restClient;

    public SmsServiceImpl(TiRestClientServiceImpl restClient) {
        super();
        _restClient = restClient;
    }

    public TiRestClientService getService() {
        return _restClient;
    }

    public void setService(TiRestClientServiceImpl restClient) {
        _restClient = restClient;
    }

    @Override
    public String getName() {
        return _restClient.getName();
    }

    @Override
    public void initialize() throws ServiceException {
        _restClient.initialize();
    }

    @Override
    public void terminate() throws ServiceException {
        _restClient.terminate();
    }

    @Override
    public void testConnection() throws ServiceException {
        _restClient.testConnection();
    }

    @Override
    public boolean isConnected() {
        boolean connected = _restClient.isConnected();
        if (connected) {
            try {
                dispatchConnectedTrigger();
            } catch (DeoExecutionException e) {
                throw new RuntimeException(e);
            }
        } else {
            try {
                dispatchDisconnectedTrigger();
            } catch (DeoExecutionException e) {
                throw new RuntimeException(e);
            }
        }
        return connected;
    }

    @Override
    public void setDeoEventDispatcher(DeoEventDispatcher deoEventDispatcher) {
        this.deoEventDispatcher = deoEventDispatcher;
    }

    @DeoTrigger(id = DEO_TRIGGER_ID_CONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchConnectedTrigger() throws DeoExecutionException {
        deoEventDispatcher.notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_CONNECTED, new HashMap<>());
    }

    @DeoTrigger(id = DEO_TRIGGER_ID_DISCONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchDisconnectedTrigger() throws DeoExecutionException {
        deoEventDispatcher.notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_DISCONNECTED, new HashMap<>());
    }

    // ==================== Factory API Operations ====================

    @Override
    public GetLotLoginResponse lotLogin(GetLotLoginRequest request) throws ServiceException {
        return executePostRequest("lotLogin", request, GetLotLoginResponse.class);
    }

    @Override
    public GetLotLogoutResponse lotLogout(GetLotLogoutRequest request) throws ServiceException {
        return executePostRequest("lotLogout", request, GetLotLogoutResponse.class);
    }

    @Override
    public GetLotInfoResponse getLotInfo(GetLotInfoRequest request) throws ServiceException {
        return executePostRequest("getLotInfo", request, GetLotInfoResponse.class);
    }

    @Override
    public GetMachInfoResponse getMachInfo(GetMachInfoRequest request) throws ServiceException {
        return executePostRequest("getMachInfo", request, GetMachInfoResponse.class);
    }

    @Override
    public GetEntityInfoResponse getEntityInfo(GetEntityInfoRequest request) throws ServiceException {
        return executePostRequest("getEntityInfo", request, GetEntityInfoResponse.class);
    }

    @Override
    public GetSpecLotResponse getSpecLot(GetSpecLotRequest request) throws ServiceException {
        return executePostRequest("getSpecLot", request, GetSpecLotResponse.class);
    }

    @Override
    public GetTemplateResponse getTemplate(GetTemplateRequest request) throws ServiceException {
        return executePostRequest("getTemplate", request, GetTemplateResponse.class);
    }

    @Override
    public ResolveKparmResponse resolveKparm(ResolveKparmRequest request) throws ServiceException {
        return executePostRequest("resolveKparm", request, ResolveKparmResponse.class);
    }

    @Override
    public EntityResponse updateEntity(EntityRequest request) throws ServiceException {
        return executePostRequest("updateEntity", request, EntityResponse.class);
    }

    @Override
    public UnlogResponse unlogLot(UnlogRequest request) throws ServiceException {
        return executePostRequest("unlog", request, UnlogResponse.class);
    }

    @Override
    public LotHoldResponse holdLot(LotHoldRequest request) throws ServiceException {
        return executePostRequest("holdLot", request, LotHoldResponse.class);
    }

    @Override
    public SMSCommentResponse lotComment(SMSCommentRequest request) throws ServiceException {
        return executePostRequest("lotComment", request, SMSCommentResponse.class);
    }

    @Override
    public MultiSqcResponse multiSqc(MultiSqcRequest request) throws ServiceException {
        return executePostRequest("multisqc", request, MultiSqcResponse.class);
    }

    @Override
    public DataUploadResponse dataUpload(DataUploadRequest request) throws ServiceException {
        return executePostRequest("data-upload", request, DataUploadResponse.class);
    }

    @Override
    public BigDataUploadResponse bigDataUpload(BigDataUploadRequest request) throws ServiceException {
        return executePostRequest("bigdataupload", request, BigDataUploadResponse.class);
    }

    @Override
    public DeviceInfoResponse_SMF05 getDeviceInfo(DeviceInfoRequest_SMF05 request) throws ServiceException {
        return executePostRequest("SMF05", request, DeviceInfoResponse_SMF05.class);
    }

    @Override
    public DeviceInfoResponse_SMF06 getDeviceInfo(DeviceInfoRequest_SMF06 request) throws ServiceException {
        return executePostRequest("SMF06", request, DeviceInfoResponse_SMF06.class);
    }

    @Override
    public FutureHoldResponse futureHold(FutureHoldRequest request) throws ServiceException {
        return executePostRequest("future_hold", request, FutureHoldResponse.class);
    }

    @Override
    public GetEquipmentStatusResponse getEquipmentStatus(GetEquipmentStatusRequest request) throws ServiceException {
        return executeGet("getEquipmentStatus", request, GetEquipmentStatusResponse.class);
    }

    @Override
    public MachineChangeStatusResponse setMachineState(MachineChangeStatusRequest request) throws ServiceException {
        return executePostRequest("setMachineState", request, MachineChangeStatusResponse.class);
    }

    @Override
    public LotMoveResponse performLotMove(LotMoveRequest request) throws ServiceException {
        return executePostRequest("performLotMove", request, LotMoveResponse.class);
    }

    // ==================== Common Request Execution Logic ====================

    /**
     * Executes a POST request and deserializes the response.
     *
     * @param operationName name of the operation for error reporting
     * @param request       the request object
     * @param responseClass the class of the expected response
     * @param <REQ>         request type
     * @param <RES>         response type extending FactoryApiResponseBase
     * @return the deserialized response
     * @throws ServiceException if the request fails
     */
    private <REQ extends RestClientRequestBase, RES extends SmsResponseBase> RES executePostRequest(
            String operationName,
            REQ request,
            Class<RES> responseClass) throws ServiceException {

        return executeRequest(operationName, request, responseClass, RequestMethod.POST);
    }

    /**
     * Executes a GET request with body and deserializes the response.
     *
     * @param operationName name of the operation for error reporting
     * @param request       the request object
     * @param responseClass the class of the expected response
     * @param <REQ>         request type
     * @param <RES>         response type extending FactoryApiResponseBase
     * @return the deserialized response
     * @throws ServiceException if the request fails
     */
    private <REQ extends RestClientRequestBase, RES extends SmsResponseBase> RES executeGetWithBodyRequest(
            String operationName,
            REQ request,
            Class<RES> responseClass) throws ServiceException {

        return executeRequest(operationName, request, responseClass, RequestMethod.GET_WITH_BODY);
    }

    private <REQ extends RestClientRequestBase, RES extends SmsResponseBase> RES executeGet(
            String operationName,
            REQ request,
            Class<RES> responseClass) throws ServiceException {

        return executeRequest(operationName, request, responseClass, RequestMethod.GET);
    }

    /**
     * Common request execution logic that handles:
     * - Resource path generation
     * - HTTP request execution
     * - Response deserialization
     * - Error handling with context
     *
     * @param operationName name of the operation for error reporting
     * @param request       the request object
     * @param responseClass the class of the expected response
     * @param method        the HTTP method to use
     * @param <REQ>         request type
     * @param <RES>         response type extending FactoryApiResponseBase
     * @return the deserialized response
     * @throws ServiceException if the request fails
     */
    private <REQ extends RestClientRequestBase, RES extends SmsResponseBase> RES executeRequest(
            String operationName,
            REQ request,
            Class<RES> responseClass,
            RequestMethod method) throws ServiceException {

        String requestDetails = request.toString();
        String httpResponse = null;

        try {
            // Generate the resource path (required before sending)
            invokeGenerateResourcePath(request);

            _logger.debug("Executing " + operationName + ": " + requestDetails);

            // Send the HTTP request
            httpResponse = sendRequest(request, method);

            if (httpResponse == null || httpResponse.isEmpty()) {
                throw new SmsException(operationName, requestDetails,
                        "Empty response received from server");
            }

            // Deserialize the response
            RES response = OBJECT_MAPPER.readValue(httpResponse, responseClass);
            response.setSuccessful(true);

            // Check for SMS-level errors in the response
            if (response.hasSmsError()) {
                _logger.warn(operationName + " returned SMS error: " + response.getSmserr() +
                        " (code: " + response.getSmscode() + ")");
            }

            _logger.debug(operationName + " completed successfully: " + response);
            return response;

        } catch (JsonProcessingException e) {
            _logger.error("Failed to parse response for " + operationName + ": " + e.getMessage(), e);

            // Try to return a response with error info rather than throwing
            RES errorResponse = createErrorResponse(responseClass, operationName, e, httpResponse);
            if (errorResponse != null) {
                return errorResponse;
            }

            throw new SmsException(operationName, requestDetails, httpResponse,
                    "Failed to parse JSON response: " + e.getOriginalMessage(), e);

        } catch (SmsException e) {
            // Re-throw FactoryApiException as-is
            _logger.error(e.getMessage(), e);
            throw e;

        } catch (ServiceException e) {
            _logger.error("Service error during " + operationName + ": " + e.getMessage(), e);
            if (e instanceof RestException) {
                RestException restEx = (RestException) e;
                int statusCode = restEx.getHttpResponseCode();
                String bodyMessage = extractJsonMessage(e.getMessage());
                if (statusCode == HttpURLConnection.HTTP_UNAVAILABLE) {
                    throw new SmsException(operationName, requestDetails,
                            "Service unavailable (503): " + bodyMessage, e);
                }
                throw new SmsException(operationName, requestDetails,
                        "Service error (" + statusCode + "): " + bodyMessage, e);
            }
            throw new SmsException(operationName, requestDetails,
                    "Service error: " + e.getMessage(), e);

        } catch (Exception e) {
            // Catch any unexpected exceptions
            _logger.error("Unexpected error during " + operationName + ": " + e.getMessage(), e);
            throw new SmsException(operationName, requestDetails,
                    "Unexpected error: " + e.getMessage(), e);
        }
    }

    /**
     * Sends the HTTP request using the appropriate method.
     */
    private String sendRequest(RestClientRequestBase request, RequestMethod method) throws ServiceException {
        switch (method) {
            case POST:
                return _restClient.sendPostRequest(request);
            case GET_WITH_BODY:
                return _restClient.sendGetWithBodyRequest(request);
            case GET:
                return _restClient.sendRequest(request);
            default:
                throw new IllegalArgumentException("Unsupported request method: " + method);
        }
    }

    /**
     * Invokes the generateResourcePath method on the request object.
     * Uses reflection since the method is defined in each request class but not in the base class.
     */
    private void invokeGenerateResourcePath(RestClientRequestBase request) {
        try {
            request.getClass().getMethod("generateResourcePath").invoke(request);
        } catch (Exception e) {
            _logger.warn("Could not invoke generateResourcePath on " + request.getClass().getSimpleName() +
                    ": " + e.getMessage());
        }
    }

    /**
     * Attempts to create an error response object when JSON parsing fails.
     * This allows callers to receive a response with error information rather than an exception.
     */
    private <RES extends SmsResponseBase> RES createErrorResponse(
            Class<RES> responseClass,
            String operationName,
            JsonProcessingException parseError,
            String httpResponse) {

        try {
            RES response = responseClass.getDeclaredConstructor().newInstance();
            response.setSuccessful(false);
            response.setErrorMessage("Failed to parse response for " + operationName + ": " +
                    parseError.getOriginalMessage());
            return response;
        } catch (Exception e) {
            _logger.debug("Could not create error response instance: " + e.getMessage());
            return null;
        }
    }

    private String extractJsonMessage(String rawMessage) {
        if (rawMessage == null || rawMessage.isEmpty()) return rawMessage;
        try {
            JsonNode json = OBJECT_MAPPER.readTree(rawMessage);
            if (json.has("message")) return json.get("message").asText();
            if (json.has("error")) return json.get("error").asText();
        } catch (Exception ignored) {
        }
        return rawMessage;
    }

    /**
     * HTTP methods supported by the Factory API.
     */
    private enum RequestMethod {
        POST,
        GET_WITH_BODY,
        GET
    }

    public void checkSmsResponse(SmsResponseBase response) throws DeoExecutionException {
        if (!response.isSuccessful()) {
            String msg = response.getErrorMessage();
            throw new DeoExecutionException(msg);
        }
        if (response.hasBadField()) {
            String msg = "Failed to execute SMS " + response.getCommand() + "; Bad Field : " + response.getBad_field() + " , Comment : " + response.getComment();
            throw new DeoExecutionException(msg);
        }
        if (response.hasSmsError()) {
            String msg = response.getSmserr();
            throw new DeoExecutionException(msg);
        }
        if (response.replyNG()) {
            String msg = "Failed to execute SMS " + response.getCommand() + "; " + response.getComment();
            throw new DeoExecutionException(msg);
        }
    }
}
