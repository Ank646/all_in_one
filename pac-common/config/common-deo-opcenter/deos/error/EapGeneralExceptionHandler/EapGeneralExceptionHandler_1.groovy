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

package error.EapGeneralExceptionHandler

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.PacConfig
import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.message.Message
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.pac.uiflow.components.popup.PacUIPopup
import de.znt.pac.util.TiUtils
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.ti.scenario.TiOutbound_OPCENTER
import de.znt.ti.scenario.TiOutbound_SMTP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles various error handling by delegating specific tasks to the appropriate outbound trigger.<br/><br/>
It performs the following actions based on exception defined in ErrorHandler domain object:
<ul>
    <li>If enabled, sets the lot on hold in Opcenter.</li>
    <li>If enabled, sets the equipment state in Opcenter.</li>
    <li>If enabled, handles WIP main cancel track in operation in Opcenter.</li>
    <li>If enabled, cancels the carrier.</li>
    <li>If enabled, stops the equipment.</li>
    <li>If enabled, sends a terminal message with the root cause of the exception.</li>
    <li>If enabled, sends an email notification with the error message.</li>
</ul>
''')
class EapGeneralExceptionHandler_1
{
    public static final String KEY_ON_HOLD    = "On Hold"
    public static final String REASON_ON_HOLD = "Reason On Hold"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "Exception")
    Throwable exception = new Throwable("Aborted")

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob tiProcessJob = new TiProcessJob("NULL")

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager processJobManager

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "Enable.LotOnHoldProperty")
    boolean setLotOnHoldProperty

    @DeoBinding(id = "Enable.PromptErrorOnUI")
    boolean promptErrorOnUI = true

    @DeoBinding(id = "Enable.DisplayMessageOnUI")
    boolean displayMessageOnUI = true

    @DeoBinding(id = "Enable.CleanUpProcessJob")
    boolean cleanUpProcessJob = false

    @DeoBinding
    PacUIPopup pacUiPopup

    @DeoBinding
    String overrideErrorMessage = ""

    @DeoExecute
    public void execute()
    {
        def containerId = new TiEquipmentWrapper(equipment).getCurrentContainerId()
        def context = containerId
        if (tiProcessJob != null && tiProcessJob.getId().equals("NULL"))
        {
            if (containerId.length() > 0)
            {
                def optTiProcessJob = getTiProcessJobManager().getProcessJobByContainerId(containerId)
                if (optTiProcessJob.isPresent())
                {
                    tiProcessJob = optTiProcessJob.get()
                    context = tiProcessJob.getId()
                }
            }
            else
            {
                logger.error("Container ID must be set first")
            }
        }
        else if (tiProcessJob != null)
        {
            context = tiProcessJob.getId()
        }
        def rootCause = TiUtils.getExceptionRootCause(exception)

        // Prompt error on PAC UI, turned on by default
        if (promptErrorOnUI || displayMessageOnUI)
        {
            def errorMessage
            if (overrideErrorMessage.length() == 0) {
                errorMessage = rootCause.getMessage().replace("\"", "\\\"")
            }
            else
            {
                errorMessage = overrideErrorMessage
            }
            if (TiConfig.includeMessageContextEnable() && context != "")
            {
                errorMessage = "[" + context + "] " + errorMessage
            }
            if (promptErrorOnUI)
            {
                pacUiPopup.setPopupMessage("Execution Error", errorMessage, PacUIPopup.MessageType.ERROR)
            }
            if (displayMessageOnUI)
            {
                messageManager.addMessage(messageManager.createMessage(Message.Level.Error, errorMessage))
            }
        }

        if (tiProcessJob.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_EQ_TERMINAL_MESSAGE))
        {
            def message = rootCause.getMessage()
            def parameters = new HashMap()
            parameters.put(DeoConstant.PARAM_MESSAGE, message)
            try
            {
                getEquipmentOutbound().handleS10F3SendTerminalMessage(equipment.getId(), parameters)
            }
            catch (Exception ignored) {}
        }

        if (tiProcessJob.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_MES_EQUIPMENT_STATE))
        {
            def state = tiProcessJob.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_EQUIPMENT_STATE).get().getPropertyContainer().getString("EquipmentState", "UDT")
            def parameters = new HashMap()
            parameters.put("State", state)
            getOpCenterOutbound().handleSetEquipmentState(parameters)
        }

        if (tiProcessJob.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_EQ_CARRIER_ACTION))
        {
            def carrierAction = tiProcessJob.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_EQ_CARRIER_ACTION).get().getPropertyContainer().getString("CarrierAction", "CancelCarrier")
            def carrierStates = Arrays.asList(tiProcessJob.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_EQ_CARRIER_ACTION).get().getPropertyContainer().getString("CarrierStates", "").split(","))
            tiProcessJob.getCarriers().each {
                if (it.getPropertyContainer().getString("E87-CarrierIdStatus","") == "Verified" || carrierStates.contains(it.getPropertyContainer().getString("E87-CarrierIdStatus","")))
                {
                    def carrierId = it.getId()
                    def portId = it.getPropertyContainer().getInteger("Ptn", 0)
                    def eqpPortId = it.getPropertyContainer().getInteger("EquipmentPortId", 0)
                    eqpPortId = eqpPortId > 0 ? eqpPortId : portId

                    def serviceName = PacConfig.getStringProperty("EquipmentScenario.PortEquipmentMap." + portId.toString(), equipment.getId() as String)
                    Map<String, Object> parameters = new HashMap<>()
                    parameters.put(DeoConstant.PARAM_DATA_ID, "1")
                    parameters.put(DeoConstant.PARAM_CARRIER_ACTION, carrierAction)
                    parameters.put(DeoConstant.PARAM_CARRIER_ID, carrierId)
                    parameters.put(DeoConstant.PARAM_PTN, eqpPortId)

                    try
                    {
                        getEquipmentOutbound().handleS3F17CarrierAction(serviceName, parameters)
                    }
                    catch (Exception ignored) {}
                }
            }
        }

        tiProcessJob.getContainers().each {container ->
            if (container.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_MES_TRACK_OUT_ZERO))
            {
                getOpCenterOutbound().handleGetWIPFlag(container)
                if (container.getWIPFlag().equals("TrackOut"))
                {
                    getOpCenterOutbound().handleWIPMainCancelOperation(tiProcessJob, [container], false)

                    if (TiConfig.doLotReworkAfterTrackOutZero())
                    {
                        try
                        {
                            def reworkReason = container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_TRACK_OUT_ZERO).get().getPropertyContainer().getString(DeoConstant.PARAM_REASON, TiConfig.getTrackOutZeroLotReworkReason())
                            if (reworkReason.length() > 0)
                            {
                                getOpCenterOutbound().handleLotRework(container, true, reworkReason, "WIPSTEPS", container.getStep())
                            }
                        }
                        catch (Exception ignored)
                        {

                        }
                    }

                    container.setState(TiContainerState.ABORTED)
                }
            }

            if (container.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD))
            {
                if (setLotOnHoldProperty)
                {
                    def message = rootCause.getMessage()
                    container.getPropertyContainer().setBoolean(KEY_ON_HOLD, true)
                    container.getPropertyContainer().setString(REASON_ON_HOLD, message)
                }

                def holdReason = container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD).get().getPropertyContainer().getString(DeoConstant.PARAM_REASON,"")
                if (holdReason == "")
                {
                    holdReason = (TiConfig.getDefaultHoldReason() != "") ? TiConfig.getDefaultHoldReason() : rootCause.getMessage()
                }
                def holdComment = container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD).get().getPropertyContainer().getString(DeoConstant.PARAM_COMMENT,"")
                if (holdComment == "")
                {
                    holdComment = (TiConfig.getDefaultHoldComment() != "") ? TiConfig.getDefaultHoldComment() : rootCause.getMessage()
                }
                def lotHoldMessage = "[" + container.getId() + "] Putting lot on hold; Hold Reason: " + holdReason + "; Comment: " + holdComment
                messageManager.addMessage(messageManager.createMessage(Message.Level.Error, lotHoldMessage))

                def parameters = new HashMap()
                parameters.put(DeoConstant.PARAM_CONTAINER, container.getId())
                parameters.put(DeoConstant.PARAM_REASON, holdReason)
                parameters.put(DeoConstant.PARAM_COMMENT, holdComment)
                getOpCenterOutbound().handleLotOnHold(parameters)

                container.setState(TiContainerState.ABORTED)
            }
        }

        if (tiProcessJob.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_SEND_EMAIL))
        {
            def message = rootCause.getMessage()
            sendEmailNotification(message)
        }

        tiProcessJob.getContainers().each { container ->
            if (container.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_EQ_PROCESS_JOB_ACTION)) {
                def pjid = container.getProcessJobId()
                if (pjid.length() > 0)
                {
                    def pjcmd = container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_EQ_PROCESS_JOB_ACTION).get().getPropertyContainer().getString(DeoConstant.PARAM_CMD,"CANCEL")
                    def parameters = new HashMap<String, Object>()
                    parameters.put(DeoConstant.PARAM_PJ_ID, pjid)
                    parameters.put(DeoConstant.PARAM_CMD, pjcmd)
                    try
                    {
                        getEquipmentOutbound().handleS16F5ProcessJobCommand(equipment.getId(), parameters)
                    }
                    catch (Exception ignored) {}
                }
            }
        }

        if (tiProcessJob.isErrorHandlerSet(TiErrorHandler.EXCEPTION_ACTION_EQ_STOP_EQUIPMENT))
        {
            def parameters = new HashMap<String, Object>()
            def stopCmd = tiProcessJob.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_EQ_STOP_EQUIPMENT).get().getPropertyContainer().getString(DeoConstant.PARAM_CMD,"STOP")
            parameters.put("Cmd", stopCmd)

            try
            {
                getEquipmentOutbound().handleS2F41StopEquipment(equipment.getId(), parameters)
            }
            catch (Exception ignored) {}
        }

        def removeProcessJob = true
        tiProcessJob.getContainers().each {container ->
            if (container.getDOState() != TiContainerState.ABORTED)
            {
                removeProcessJob = false
            }
        }
        if (removeProcessJob)
        {
            if (cleanUpProcessJob)
            {
                tiProcessJobManager.removeProcessJob(tiProcessJob)
            }
            else
            {
                tiProcessJob.setAborted(new Date())
            }
            tiProcessJob.notifyListeners()
        }
    }

    TiOutbound_EQUIPMENT getEquipmentOutbound()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiOutbound_EQUIPMENT.class)
    }

    TiOutbound_OPCENTER getOpCenterOutbound()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiOutbound_OPCENTER.class)
    }

    TiOutbound_SMTP getSmtpOutbound()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiOutbound_SMTP.class)
    }

    void sendEmailNotification(String errorMessage)
    {
        def header = equipment.getSystemId() + " having error"
        def body = errorMessage
        def sender = ""
        def recipientListArr = new ArrayList()

        /*def emailHeaderSchema = mappingManager.getSchemaItemByName(TiSmtpConstant.MAPPING_EMAIL_NOTIFICATION, TiSmtpConstant.MAPPING_EMAIL_HEADER, TiSmtpConstant.MAPPING_SCHEMA_ITEM_HEADER)
        if (emailHeaderSchema != null)
        {
            if (emailHeaderSchema.getUnit().length() > 0)
            {
                header = emailHeaderSchema.getUnit()
            }
            else
            {
                header = emailHeaderSchema.getDescription() //default value
            }
        }

        def emailBodySchema = mappingManager.getSchemaItemByName(TiSmtpConstant.MAPPING_EMAIL_NOTIFICATION, TiSmtpConstant.MAPPING_EMAIL_BODY, TiSmtpConstant.MAPPING_SCHEMA_ITEM_BODY)
        if (emailBodySchema != null)
        {
            if (emailBodySchema.getUnit().length() > 0)
            {
                body = emailBodySchema.getUnit()
            }
            else
            {
                body = emailBodySchema.getDescription() //default value
            }
        }*/

        def senderSchema = mappingManager.getSchemaItemByName(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION, TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_SENDER, TiMappingConstant.SCHEMA_ITEM_NAME_EMAIL)
        if (senderSchema != null)
        {
            if (senderSchema.getUnit().length() > 0)
            {
                sender = senderSchema.getUnit()
            }
            else
            {
                sender = senderSchema.getDescription() //default value
            }
        }

        def recipientSchema = mappingManager.getSchemaByName(TiMappingConstant.SCHEMA_NAME_EMAIL_NOTIFICATION)
        if (recipientSchema != null)
        {
            recipientSchema.getSchemaComponents().each {it ->
                if (it.getName().equals(TiMappingConstant.SCHEMA_COMPONENT_NAME_EMAIL_RECIPIENT))
                {
                    def recipientNames = it.getSchemaItems()
                    recipientNames.each {recipient ->
                        if (recipient.getName().startsWith(TiMappingConstant.SCHEMA_ITEM_NAME_EMAIL))
                        {
                            if (recipient.getUnit().length() > 0)
                            {
                                recipientListArr.add(recipient.getUnit())
                            }
                            else
                            {
                                recipientListArr.add(recipient.getDescription()) //default value
                            }
                        }
                    }
                }
            }
        }

        String[] recipientList = recipientListArr.toArray(new String[recipientListArr.size()]) as String[]
        getSmtpOutbound().handleSendEmailNotification(header, body, sender, recipientList)
    }

    TiProcessJobManager getTiProcessJobManager()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiProcessJobManager.class)
    }
}