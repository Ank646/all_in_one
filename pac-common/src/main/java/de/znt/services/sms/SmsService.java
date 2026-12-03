package de.znt.services.sms;

import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.sms.operation.*;

public interface SmsService extends ExternalService {

    /**
     * Log a lot into a machine at a specific logpoint and operation.
     *
     * @param request the login request containing lot ID, logpoint, operation, and optional parameters
     * @return the login response with device info, flags, and next logpoint
     * @throws ServiceException if the operation fails
     */
    GetLotLoginResponse lotLogin(GetLotLoginRequest request) throws ServiceException;

    /**
     * Log a lot out from a machine.
     *
     * @param request the logout request containing lot ID, logpoint, and operation
     * @return the logout response
     * @throws ServiceException if the operation fails
     */
    GetLotLogoutResponse lotLogout(GetLotLogoutRequest request) throws ServiceException;

    /**
     * Retrieve lot information.
     *
     * @param request the request containing lot ID and optional facility
     * @return the lot info response with device, recipe, template, and state information
     * @throws ServiceException if the operation fails
     */
    GetLotInfoResponse getLotInfo(GetLotInfoRequest request) throws ServiceException;

    /**
     * Retrieve machine/equipment information.
     *
     * @param request the request containing lot ID, tool ID, facility, and site code
     * @return the machine info response with equipment details
     * @throws ServiceException if the operation fails
     */
    GetMachInfoResponse getMachInfo(GetMachInfoRequest request) throws ServiceException;

    /**
     * Retrieve entity information.
     *
     * @param request the request containing entity ID and type
     * @return the entity info response with state and template information
     * @throws ServiceException if the operation fails
     */
    GetEntityInfoResponse getEntityInfo(GetEntityInfoRequest request) throws ServiceException;

    /**
     * Retrieve spec lot information.
     *
     * @param request the request containing lot ID, logpoint, and operation
     * @return the spec lot response
     * @throws ServiceException if the operation fails
     */
    GetSpecLotResponse getSpecLot(GetSpecLotRequest request) throws ServiceException;

    /**
     * Retrieve template information.
     *
     * @param request the request containing template ID and revision, facility, and site code
     * @return the template response
     * @throws ServiceException if the operation fails
     */
    GetTemplateResponse getTemplate(GetTemplateRequest request) throws ServiceException;

    ResolveKparmResponse resolveKparm(ResolveKparmRequest request) throws ServiceException;

    EntityResponse updateEntity(EntityRequest request) throws ServiceException;

    UnlogResponse unlogLot(UnlogRequest request) throws ServiceException;

    LotHoldResponse holdLot(LotHoldRequest request) throws ServiceException;

    SMSCommentResponse lotComment(SMSCommentRequest request) throws ServiceException;

    MultiSqcResponse multiSqc(MultiSqcRequest request) throws ServiceException;

    DataUploadResponse dataUpload(DataUploadRequest request) throws ServiceException;

    BigDataUploadResponse bigDataUpload(BigDataUploadRequest request) throws ServiceException;

    DeviceInfoResponse_SMF05 getDeviceInfo(DeviceInfoRequest_SMF05 request) throws ServiceException;

    DeviceInfoResponse_SMF06 getDeviceInfo(DeviceInfoRequest_SMF06 request) throws ServiceException;

    FutureHoldResponse futureHold(FutureHoldRequest request) throws ServiceException;

    GetEquipmentStatusResponse getEquipmentStatus(GetEquipmentStatusRequest request) throws ServiceException;

    MachineChangeStatusResponse setMachineState(MachineChangeStatusRequest request) throws ServiceException;

    LotMoveResponse performLotMove(LotMoveRequest request) throws ServiceException;

    void checkSmsResponse(SmsResponseBase response) throws DeoExecutionException;
}
