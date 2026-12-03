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

package error.EapGeneralErrorHandler

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.uiflow.components.popup.PacUIPopup
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.pac.uiflow.pages.TiWipBasePage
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
It performs the following actions:
<ul>
    <li>If enabled, sends a terminal message with the root cause of the exception.</li>
    <li>If enabled, sets the lot on hold in Opcenter.</li>
    <li>If enabled, sets the equipment state in Opcenter.</li>
    <li>If enabled, handles WIP main cancel track in operation in Opcenter.</li>
    <li>If enabled, sends an email notification with the error message.</li>
    <li>If enabled, stops the equipment.</li>
    <li>If enabled, cancels the carrier.</li>
</ul>
''')
class EapGeneralErrorHandler_1
{
    public static final String KEY_ON_HOLD    = "On Hold"
    public static final String REASON_ON_HOLD = "Reason On Hold"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Exception")
    Throwable exception

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob tiProcessJob = new TiProcessJob("NULL")

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "Enable.SendTerminalMessage")
    boolean sendTerminalMessageEnable

    @DeoBinding(id = "Enable.LotOnHoldInOpcenter")
    boolean setLotOnHoldInOpcenter

    @DeoBinding(id = "Enable.LotOnHoldProperty")
    boolean setLotOnHoldProperty

    @DeoBinding(id = "Enable.EquipmentState")
    boolean setEquipmentState

    @DeoBinding(id = "Enable.WipMainTrackOut")
    boolean handleWipMainTrackOut

    @DeoBinding(id = "Enable.SendEmailNotification")
    boolean sendEmailNotification

    @DeoBinding(id = "Enable.StopEquipment")
    boolean stopEquipment

    @DeoBinding(id = "Enable.CancelCarrier")
    boolean cancelCarrier

    @DeoBinding(id = "Enable.CancelCarrierAction")
    String carrierAction = "CancelCarrier"

    @DeoBinding(id = "Enable.PromptErrorOnUI")
    boolean promptErrorOnUI = true

    @DeoBinding
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding
    PacUIPopup pacUiPopup

    @DeoBinding
    String overrideErrorMessage = ""

    @DeoExecute
    public void execute()
    {
        def containerId = new TiEquipmentWrapper(equipment).getCurrentContainerId()
        if (tiProcessJob != null && tiProcessJob.getId().equals("NULL"))
        {
            if (containerId.length() > 0)
            {
                def optTiProcessJob = getTiProcessJobManager().getProcessJobByContainerId(containerId)
                if (optTiProcessJob.isPresent())
                {
                    tiProcessJob = optTiProcessJob.get()
                }
            }
            else
            {
                logger.error("Container ID must be set first")
            }
        }
        def rootCause = TiUtils.getExceptionRootCause(exception)

        // Prompt error on PAC UI, turned on by default
        if (promptErrorOnUI)
        {
            if (overrideErrorMessage.length() == 0)
            {
                def errorMessage = rootCause.getMessage().replace("\"", "\\\"")
                pacUiPopup.setPopupMessage("Execution Error", errorMessage, PacUIPopup.MessageType.ERROR)
            }
            else
            {
                pacUiPopup.setPopupMessage("Execution Error", overrideErrorMessage, PacUIPopup.MessageType.ERROR)
            }
        }

        if (sendTerminalMessageEnable)
        {
            def message = rootCause.getMessage()
            def parameters = new HashMap()
            parameters.put(DeoConstant.PARAM_MESSAGE, message)
            getEquipmentOutbound().handleS10F3SendTerminalMessage(equipment.getId(), parameters)
        }

        if (setLotOnHoldProperty)
        {
            Optional<TiContainer> mainContainer = tiProcessJob.getMainContainer()
            if (mainContainer.isPresent())
            {
                def message = rootCause.getMessage()
                def container = mainContainer.get()
                container.getPropertyContainer().setBoolean(KEY_ON_HOLD, true)
                container.getPropertyContainer().setString(REASON_ON_HOLD, message)
            }
            else
            {
                String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, tiProcessJob.getId())
                throw new DeoExecutionException(localizedMessage)
            }
        }

        if (setLotOnHoldInOpcenter)
        {
            Optional<TiContainer> mainContainer = tiProcessJob.getMainContainer()
            if (mainContainer.isPresent())
            {
                def container = mainContainer.get()
                def message = rootCause.getMessage()
                def parameters = new HashMap()
                def containerId1 = container.getId()
                parameters.put("Container", containerId1)
                parameters.put("Reason", message)
                getOpCenterOutbound().handleLotOnHold(parameters)
            }
            else
            {
                String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, tiProcessJob.getId())
                throw new DeoExecutionException(localizedMessage)
            }
        }

        if (setEquipmentState)
        {
            //TI_DEV
            def state = "UDT"
            def parameters = new HashMap()
            parameters.put("State", state)
            getOpCenterOutbound().handleSetEquipmentState(parameters)
        }

        if (cancelCarrier)
        {
            Optional<TiContainer> mainContainer = tiProcessJob.getMainContainer()
            if (mainContainer.isPresent())
            {
                def container = mainContainer.get()

                def parameters = new HashMap<String, Object>()
                parameters.put(DeoConstant.PARAM_DATA_ID, "1")
                parameters.put(DeoConstant.PARAM_CARRIER_ACTION, carrierAction)
                parameters.put(DeoConstant.PARAM_CARRIER_ID, container.getCarrierId())
                parameters.put(DeoConstant.PARAM_PTN, container.getPtn())

                getEquipmentOutbound().handleS3F17CarrierAction(equipment.getId(), parameters)
            }
            else
            {
                String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, tiProcessJob.getId())
                throw new DeoExecutionException(localizedMessage)
            }
        }

        if (handleWipMainTrackOut)
        {
            Optional<TiContainer> mainContainer = tiProcessJob.getMainContainer()
            if (mainContainer.isPresent())
            {
                def container = mainContainer.get()
                getOpCenterOutbound().handleGetWIPFlag(container)
                /*getOpCenterOutbound().handleWIPMainCancelOperation(container)*/
                if (container.getWIPFlag().equals("TrackOut"))
                {
                    def bindingParameters = new HashMap<String, Object>()
                    bindingParameters.put(TiWipBasePage.DEO_PARAMETER_PROCESSJOB, tiProcessJob)
                    bindingParameters.put(TiWipBasePage.DEO_PARAMETER_CONTAINER, container)

                    deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiWipBasePage.DEO_TRIGGER_CATEGORY, TiWipBasePage.DEO_TRIGGER_ABORT, bindingParameters)
                }

            }
            else
            {
                String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, tiProcessJob.getId())
                throw new DeoExecutionException(localizedMessage)
            }
        }

        if (sendEmailNotification)
        {
            def message = rootCause.getMessage()
            sendEmailNotification(message)
        }

        if (stopEquipment)
        {
            def parameters = new HashMap<String, Object>()
            parameters.put("Cmd", "STOP")

            getEquipmentOutbound().handleS2F41StopEquipment(equipment.getId(), parameters)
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