/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.pac.uiflow.pages;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vaadin.flow.component.*;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.server.VaadinSession;
import de.znt.ZModels.Event.ModelChangedEvent;
import de.znt.ZModels.Event.ModelChangedListener;
import de.znt.ZModels.ZModel;
import de.znt.ZTypes.ZString;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.job.TiProcessJobManager;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.recipe.Recipe;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.discretemfg.uiflow.DiscreteMfgUIModel;
import de.znt.discretemfg.uiflow.DiscreteMfgUIModelProvider;
import de.znt.pac.ProcessAutomationController;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.component.MessageGridComponent;
import de.znt.pac.uiflow.components.dialog.ActionDialog;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.dialog.TiNotificationDialog;
import de.znt.pac.uiflow.components.job.*;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.components.popup.PacUIEvent;
import de.znt.pac.uiflow.components.popup.PacUIPopup;
import de.znt.pac.uiflow.model.TiUIModel;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.registration.VaadinUserInterfaceRegistration;
import de.znt.pac.util.TiUtils;
import de.znt.services.mcmc.McmcConstant;
import de.znt.ti.scenario.*;
import de.znt.util.error.ErrorManager;

import java.util.*;

@NavigationItem(title = "Main Page")
@Route(value = "operatorMainPage", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiOperatorMainPage.DEO_TRIGGER_CATEGORY, sortSequence = 0)
    })
public class TiOperatorMainPage
    extends TiViewFrame
    implements DiscreteMfgUIModelProvider, ModelChangedListener
{

    public static final  String DEO_TRIGGER_PROVIDER                = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY                = "OperatorMainPage";
    public static final  String DEO_TRIGGER_CREATE_JOB_CLICKED      = "CreateJobClicked";
    public static final  String DEO_TRIGGER_GET_LOT_CARRIER         = "GetLotCarrier";
    public static final  String DEO_TRIGGER_GET_SMS_LOT_CARRIER         = "GetSmsLotCarrier";
    public static final  String DEO_TRIGGER_RESOLVE_LOT_ID          = "ResolveLotId";
    public static final  String DEO_TRIGGER_RESOLVE_SMS_LOT_ID          = "ResolveSmsLotId";
    private static final String DEO_TRIGGER_DELETE_CLICKED          = "DeleteClicked";
    private static final String DEO_TRIGGER_DELETE_CLICKED_FOR_PORT = DEO_TRIGGER_DELETE_CLICKED + "_PortList";
    private static final String DEO_TRIGGER_UPDATE_CLICKED          = "UpdateClicked";
    public static final  String DEO_PARAMETER_USER_INPUT            = "UserInput";
    public static final  String DEO_PARAMETER_LOT_ID                = "LotId";
    public static final  String DEO_PARAMETER_PROCESS_JOB           = "TiProcessJob";
    public static final  String DEO_PARAMETER_CONTAINER             = "Container";
    private static final String DEO_PARAMETER_RECIPE                = "Recipe";
    public static final  String DEO_PARAMETER_PORT_RESOURCE         = "EquipmentPortResource";
    public static final  String DEO_PARAMETER_OPERATOR_ID           = "OperatorId";

    public static final String BINDING_TI_PROCESS_JOB = "TiProcessJob";

    private static final String DEO_PARAMETER_TI_CONTAINER   = "TiContainer";
    private static final String I18N_CREATE_JOB_DIALOG_TITLE = "OperatorMainPage.CreateJob.Title";
    private static final String I18N_DELETE_JOB_DIALOG_TITLE = "OperatorMainPage.DeleteJob.Title";
    private static final String I18N_UPDATE_JOB_DIALOG_TITLE = "OperatorMainPage.UpdateJob.Title";
    private static final String I18N_DELETE_DIALOG_TITLE     = "OperatorMainPage.DeleteConfirmation.Title";
    private static final String I18N_DELETE_DIALOG_BODY      = "OperatorMainPage.DeleteConfirmation.Body";

    public static final String CLASS_NAME = "operator-main-page";

    private TiUIModel            _model;
    private FlexBoxLayout        topContent;
    private TiJobDetailComponent jobDetail;
    private TiJobListComponent   jobList;
    private TiProcessJob         _selectedJob;
    private Equipment            _equipment;
    private Registration         registration;

    private EquipmentPortResource _selectedPortResrouce;

    PacUIPopup pacUiPopup;
    PacUIEvent pacUIEvent;

    public TiOperatorMainPage()
    {
        this(VaadinUserInterfaceRegistration.getUserInterfaceModel(TiUIModel.class));
    }

    public TiOperatorMainPage(TiUIModel model)
    {
        this._model = model;
        setId(CLASS_NAME);
        setViewContent(createContent());
        registerUiPopupListener();
    }

    /**
     * Creates the content of this component
     *
     * @return content of this component
     */
    private Component createContent()
    {
        initJobList();
        initJobSelection();

        _equipment = getDeoManager().getGlobalBindingParameter(Equipment.class);
        jobDetail = new TiJobDetailComponent(_selectedJob, getContainer(_selectedJob), _equipment, jobList);

        jobDetail.setWidthFull();

        MessageGridComponent messageGridComponent = new MessageGridComponent(getDomainObjectManager());
        messageGridComponent.getGrid().addThemeVariants(GridVariant.LUMO_COMPACT);
        messageGridComponent.setHeight("20%");

        topContent = new FlexBoxLayout(jobList, jobDetail);
        topContent.setFlexDirection(FlexLayout.FlexDirection.ROW);
        topContent.setWidthFull();
        topContent.setHeight("80%");

        FlexBoxLayout content = new FlexBoxLayout(topContent, messageGridComponent);
        content.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        content.setSizeFull();
        return content;
    }

    private void initJobRefresh()
    {
        if (registration != null)
        {
            registration.remove();
        }

        if (jobDetail.getUpdate() != null)
        {
            registration = jobDetail.getUpdate().addClickListener(a -> {
                update(_selectedJob);
                switchDetailComponent(_selectedJob, null, false);
            });
        }
    }

    /**
     * On event JobListChangeEvent. Can remove ListItems and remove details, or switch to the selected job's details.
     */
    private void initJobSelection()
    {
        jobList.addSelectionListener(e -> {
            TiJobListChangeEvent.Type type = e.getType();
            if (type == TiJobListChangeEvent.Type.REMOVED)
            {
                if (e.getJob().equals(_selectedJob))
                {
                    if (!jobDetail.isShowingNextStep())
                    {
                        setEmptyLayouts();
                    }
                    _selectedJob = null;
                }
            }
            else if (type == TiJobListChangeEvent.Type.DELETE_BUTTON)
            {
                if (e.getJob() != null)
                {
                    ActionDialog deleteDialog = ActionDialog.createDelete(PacAllI18n.localize(getClass(), I18N_DELETE_DIALOG_TITLE), PacAllI18n.localize(getClass(), I18N_DELETE_DIALOG_BODY, e.getJob().getId()));
                    deleteDialog.getConfirm().addClickListener(l -> {
                        TiProcessJob job = e.getJob();

                        try
                        {
                            if (jobList.getClass().equals(TiJobListComponent.class))
                            {
                                deleteJob(job);
                            }
                            else if (jobList.getClass().equals(TiPortListComponent.class))
                            {
                                EquipmentPortResource portResource = TiUtils.findPort(getDeoManager(), job);
                                deleteJob(job, portResource);

                                //clear focus on portResource
                                _selectedPortResrouce = null;
                            }
                        }
                        catch (DeoExecutionException exception)
                        {
                            handleException(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), exception); //TI_DEV: convert to I18N
                        }
                    });
                    deleteDialog.open();
                }
            }
            else if (type == TiJobListChangeEvent.Type.CLICKED || type == TiJobListChangeEvent.Type.ADDED)
            {
                TiContainer container = e.getContainer();
                if (container == null)
                {
                    switchDetailComponent(e.getJob(), null, (type == TiJobListChangeEvent.Type.ADDED));
                }
                else
                {
                    Optional<TiContainer> containerByContainerId = getTiProcessJobManager().getContainerByContainerId(container.getId());
                    if (containerByContainerId.isEmpty())
                    {
                        switchDetailComponent(e.getJob(), null, false);
                    }
                    else
                    {
                        switchDetailComponent(e.getJob(), container, false);
                    }
                }

                refreshFocus(e);
                if (e.getJob() != null)
                {
                    initJobRefresh();
                }
            }
        });
    }

    public void showWarningDialog(String title, String message)
    {
        NotificationDialog notificationDialog = NotificationDialog.createWarn(title, message);
        notificationDialog.open();
    }

    public void showErrorDialog(String title, String message)
    {
        NotificationDialog notificationDialog = NotificationDialog.createError(title, message);
        notificationDialog.open();
    }

    /**
     * Inits job list
     */
    private void initJobList()
    {
        if (TiConfig.getEquipmentProcessType().equalsIgnoreCase("ByPort")) //lot processing
        {
            jobList = new TiPortListComponent(new ArrayList<>(getTiProcessJobManager().getProcessJobs()), getDomainObjectManager());
            jobList.getCreateJob().addClickListener(e -> {
                jobList.getOperatorId().setValueChangeMode(ValueChangeMode.EAGER);
                String operatorId = jobList.getOperatorId().getValue();
                if (operatorId.trim().length() == 0)
                {
                    String message = PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.OperatorId.Validate.Error");
                    NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), message);
                    errorOnAction.open();

                    return;
                }

                if (!TiConfig.isSmsIntegrationEnabled()) {
                    Map<String, Object> bindingMap = new HashMap<>();
                    bindingMap.put(TiOutbound_OPCENTER.BINDING_EQUIPMENT, _equipment);
                    try {
                        getDeoEventDispatcher().notifyEvent(TiOutbound.PROVIDER, TiOutbound.CATEGORY_OPCENTER, TiOutbound_OPCENTER.TRIGGER_QUERY_EMPLOYEE, bindingMap);
                    } catch (DeoExecutionException ex) {
                        String message = PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.OperatorId.NotFound.Error");
                        NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), message);
                        errorOnAction.open();

                        return;
                    }
                }

                jobList.getInputLotId().setValueChangeMode(ValueChangeMode.EAGER);
                String userInput = jobList.getInputLotId().getValue();
                String lotId = "";

                EquipmentPortResource activePort = null;

                if (_selectedPortResrouce == null)
                {
                    String title = PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title");
                    String message = PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.PortResourceNotSelected.Error.Message");
                    showErrorDialog(title, message);
                    return;
                }

                if (isPortValidToTrackIn(_selectedPortResrouce))
                {
                    activePort = _selectedPortResrouce;
                }

                //                for (EquipmentPortResource portResource : _equipment.getPortResources())
                //                {
                //                    //search for port with resource state Waiting for Host
                //                    String currentContainerId = portResource.getCurrentContainerId();
                //                    String[] portStateForProcess = TiConfig.getPortStateForProcess();
                //                    if (Arrays.asList(portStateForProcess).contains(portResource.getResourceState()) && currentContainerId.length() == 0)
                //                    {
                //                        activePort = portResource;
                //                        break;
                //                    }
                //                }
                Optional<TiProcessJob> job = null;
                try
                {
                    if (activePort != null)
                    {
                        if (!TiConfig.isSmsIntegrationEnabled()){
                            lotId = resolveLotId(userInput);
                        } else {
                            lotId = resolveSmsLotId(userInput);
                        }
                        TiProcessJob tiProcessJob = new TiProcessJob(lotId);
                        createJob(operatorId, userInput, lotId, activePort, tiProcessJob);
                    }
                    else
                    {
                        //TI_DEV: convert title and message to I18N
                        NotificationDialog.createWarn(PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.NoAvailableEqPort.Error"),
                                                      PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.NoAvailableEqPort.Error.Message")).open();
                    }

                    job = getTiProcessJobManager().getProcessJobByContainerId(userInput);
                    if (job.isPresent())
                    {
                        switchDetailComponent(job.get(), null, false);
                        jobList.getInputLotId().clear();
                    }
                    else
                    {
                        job = getTiProcessJobManager().getProcessJobByCarrierId(userInput);
                        if (job.isPresent())
                        {
                            switchDetailComponent(job.get(), null, false);
                            jobList.getInputLotId().clear();
                        }
                    }
                }
                catch (DeoExecutionException exception)
                {
                    EquipmentPortResource finalActivePort = activePort;
                    DomainObjects.access(() -> {
                        finalActivePort.setCurrentContainerId("");
                        finalActivePort.setCurrentCarrierId("");
                        finalActivePort.notifyListeners();
                    });

                    job = getTiProcessJobManager().getProcessJobByContainerId(lotId);
                    if (job.isPresent())
                    {
                        TiProcessJob tiProcessJob = job.get();
                        DomainObjects.access(() -> {
                            getTiProcessJobManager().removeProcessJob(tiProcessJob);
                        });
                    }
                    else
                    {
                        job = getTiProcessJobManager().getProcessJobByCarrierId(lotId);
                        if (job.isPresent())
                        {
                            TiProcessJob tiProcessJob = job.get();
                            DomainObjects.access(() -> {
                                getTiProcessJobManager().removeProcessJob(tiProcessJob);
                            });
                        }
                    }

                    handleException(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), exception); //TI_DEV: convert to I18N
                }
            });
        }
        else if (TiConfig.getEquipmentProcessType().equalsIgnoreCase("ByJob")) //batch processing
        {
            jobList = new TiJobListComponent(new ArrayList<>(getTiProcessJobManager().getProcessJobs()), getDomainObjectManager());
            jobList.getCreateJob().addClickListener(e -> {
                jobList.getOperatorId().setValueChangeMode(ValueChangeMode.EAGER);
                String operatorId = jobList.getOperatorId().getValue();
                if (operatorId.trim().length() == 0)
                {
                    String message = PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.OperatorId.Validate.Error");
                    NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), message);
                    errorOnAction.open();

                    return;
                }

                if (!TiConfig.isSmsIntegrationEnabled()){
                    Map<String, Object> bindingMap = new HashMap<>();
                    bindingMap.put(TiOutbound_OPCENTER.BINDING_EQUIPMENT, _equipment);
                    try
                    {
                        getDeoEventDispatcher().notifyEvent(TiOutbound.PROVIDER, TiOutbound.CATEGORY_OPCENTER, TiOutbound_OPCENTER.TRIGGER_QUERY_EMPLOYEE, bindingMap);
                    }
                    catch (DeoExecutionException ex)
                    {
                        String message = PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.OperatorId.NotFound.Error");
                        NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), message);
                        errorOnAction.open();

                        return;
                    }
                }

                jobList.getInputLotId().setValueChangeMode(ValueChangeMode.EAGER);
                String userInput = jobList.getInputLotId().getValue();
                String lotId = "";
                Optional<TiProcessJob> job = null;
                try
                {
                    if (!TiConfig.isSmsIntegrationEnabled()){
                        lotId = resolveLotId(userInput);
                    } else {
                        lotId = resolveSmsLotId(userInput);
                    }

                    TiProcessJob tiProcessJob = new TiProcessJob(lotId);
                    createJob(operatorId, userInput, lotId, null, tiProcessJob);

                    job = getTiProcessJobManager().getProcessJobByContainerId(userInput);
                    if (job.isPresent())
                    {
                        switchDetailComponent(job.get(), null, false);
                        jobList.getInputLotId().clear();
                    }
                    else
                    {
                        job = getTiProcessJobManager().getProcessJobByCarrierId(userInput);
                        if (job.isPresent())
                        {
                            switchDetailComponent(job.get(), null, false);
                            jobList.getInputLotId().clear();
                        }
                    }
                }
                catch (DeoExecutionException exception)
                {
                    job = getTiProcessJobManager().getProcessJobByContainerId(lotId);
                    if (job.isPresent())
                    {
                        TiProcessJob tiProcessJob = job.get();
                        DomainObjects.access(() -> {
                            getTiProcessJobManager().removeProcessJob(tiProcessJob);
                        });
                    }
                    else
                    {
                        job = getTiProcessJobManager().getProcessJobByCarrierId(lotId);
                        if (job.isPresent())
                        {
                            TiProcessJob tiProcessJob = job.get();
                            DomainObjects.access(() -> {
                                getTiProcessJobManager().removeProcessJob(tiProcessJob);
                            });
                        }
                    }

                    handleException(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), exception); //TI_DEV: convert to I18N
                }
            });
        }
    }

    public boolean isPortValidToTrackIn(EquipmentPortResource portResource)
    {
        //search for port with resource state Waiting for Host
        boolean isValid = false;
        String currentContainerId = portResource.getCurrentContainerId();

        if (!currentContainerId.isEmpty())
        {
            //Check the lot against the process job.
            Optional<TiContainer> tiContainer = getTiProcessJobManager().getContainerByContainerId(currentContainerId);
            if (tiContainer.isPresent())
            {
                if (tiContainer.get().getPtn() != portResource.getPtn())
                {
                    DomainObjects.access(() -> {
                        portResource.setCurrentContainerId(""); //clear port
                        portResource.setCurrentCarrierId("");
                    });
                    currentContainerId = "";
                }
            }
            else
            {
                //Remove the hanging lot
                DomainObjects.access(() -> {
                    portResource.setCurrentContainerId(""); //clear port
                    portResource.setCurrentCarrierId("");
                });
                currentContainerId = "";
            }
        }
        if (currentContainerId.isEmpty())
        {
            String[] portEquipmentStateForProcess = TiConfig.getPortEquipmentStateForProcess();
            String equipmentState = new TiEquipmentResourceWrapper(portResource).getPortTransferState();

            String[] portResourceStateForProcess = TiConfig.getPortResourceStateForProcess();
            String resourceState = portResource.getResourceState();
            boolean eqpStateMatch = false;
            boolean resourceStateMatch = false;

            if (TiConfig.getSkipPortStateValidation())
            {
                eqpStateMatch = true;
                resourceStateMatch = true;
            }
            else
            {
                eqpStateMatch = portEquipmentStateForProcess.length > 0 ? Arrays.asList(portEquipmentStateForProcess).contains(equipmentState) : true;
                resourceStateMatch = portResourceStateForProcess.length > 0 ? Arrays.asList(portResourceStateForProcess).contains(resourceState) : true;
            }

            if (eqpStateMatch && resourceStateMatch)
            {
                isValid = true;
            }
        }
        else
        {
            showWarningDialog("Port Unavailable in PAC", "Port is associated with '" + currentContainerId + "'.");
        }

        if (TiConfig.isRunningTestMode())
        {
            return true;
        }

        return isValid;
    }

    /**
     * @param userInput
     * @throws DeoExecutionException
     */
    @DeoTrigger(id = DEO_TRIGGER_RESOLVE_LOT_ID, sortSequence = 10,
        input = {
            @DeoParameter(id = DEO_PARAMETER_USER_INPUT, type = String.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_LOT_ID, type = String.class))
    public String resolveLotId(String userInput)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_USER_INPUT, userInput);
        return (String) getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_RESOLVE_LOT_ID, bindingMap);
    }

    /**
     * @param userInput
     * @throws DeoExecutionException
     */
    @DeoTrigger(id = DEO_TRIGGER_RESOLVE_SMS_LOT_ID, sortSequence = 10,
            input = {
                    @DeoParameter(id = DEO_PARAMETER_USER_INPUT, type = String.class)
            }, result = @DeoParameter(id = DEO_PARAMETER_LOT_ID, type = String.class))
    public String resolveSmsLotId(String userInput)
            throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_USER_INPUT, userInput);
        return (String) getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_RESOLVE_SMS_LOT_ID, bindingMap);
    }

    /**
     * Method to create error dialogs
     *
     * @param title of the error
     * @param th    throwable
     */
    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);

        Throwable rootCause = TiUtils.getExceptionRootCause(th);

        String message = rootCause.getMessage();
        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
    }

    /**
     * Change css class for focus style
     *
     * @param event the TiJobListChangeEvent
     */
    private void refreshFocus(TiJobListChangeEvent event)
    {
        EquipmentPortResource portResource = event.getPortResource();
        TiProcessJob job = event.getJob();
        for (TiJobListItemComponent item : jobList.getItems())
        {
            //            if (jobList instanceof TiJobListComponent) // cannot use insteadof, it will lead to parent class always
            if (jobList.getClass().equals(TiJobListComponent.class))
            {
                if (item.getJob() == job)
                {
                    setFocus(item);
                }
                else
                {
                    removeFocus(item);
                }
            }
            else if (jobList.getClass().equals(TiPortListComponent.class))
            {
                if (portResource == null && job != null)
                {
                    portResource = TiUtils.findPort(getDeoManager(), job);
                }
                if (portResource != null && portResource.equals(item.getPortResource()))
                {
                    setFocus(item);
                    _selectedPortResrouce = portResource;
                }
                else
                {
                    removeFocus(item);
                }
            }
        }
    }

    private void setFocus(TiJobListItemComponent item)
    {
        item.removeClassName("job-list-item");
        item.addClassName("job-list-item__focused");
    }

    private void removeFocus(TiJobListItemComponent item)
    {
        item.removeClassName("job-list-item__focused");
        item.addClassName("job-list-item");
    }

    private TiContainer getContainer(TiProcessJob job)
    {
        if (job != null)
        {
            Optional<TiContainer> mainContainer = job.getMainContainer();
            if (mainContainer.isPresent())
            {
                TiContainer tiContainer = mainContainer.get();
                return tiContainer;
            }
            else
            {
                String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, job.getId());
                throw new RuntimeException(localizedMessage);
            }
        }
        else
        {
            return null;
        }
    }

    /**
     * Exchanges old components
     *
     * @param job the job
     */
    private void switchDetailComponent(TiProcessJob job, TiContainer tiContainer, boolean hideTrackInButton)
    {
        if (job == null)
        {
            _selectedJob = job;
            jobDetail.deselectChildLot();
            jobDetail.removeAll();
            return;
        }

        _selectedJob = job;
        //        jobDetail.update(_selectedJob, _equipment);

        jobDetail.deselectChildLot();

        // --- Fixing UI list item component state discrepancy issue
        jobList.getItems().forEach(tiJobListItemComponent -> {
            if (tiJobListItemComponent instanceof TiJobListItemComponent)
            {
                TiProcessJob processJob = tiJobListItemComponent.getJob();
                if (processJob == job)
                {
                    Optional<TiContainer> mainContainer = processJob.getMainContainer();
                    if (mainContainer.isPresent())
                    {
                        if (tiJobListItemComponent.getWipOperationLabel() != null)
                        {
                            String uiContainerWipFlagText = tiJobListItemComponent.getWipOperationLabel().getValue();

                            Optional<TiContainer> persistedContainer = job.getMainContainer();
                            TiContainer tiContainer1 = persistedContainer.get();
                            String persistedContainerWipFlagText = tiContainer1.getFormattedWIPFlagText();
                            if (uiContainerWipFlagText.equalsIgnoreCase(persistedContainerWipFlagText))
                            {
                                // Do nothing
                            }
                            else
                            {
                                processJob.notifyListeners();
                            }
                        }
                    }
                }
                else
                {
                    // Do nothing
                }
            }
            else
            {
                // Leaving this part empty for TiPortListItemComponent, in case similar issue happens
            }
        });
        // --- Fixing UI list item component state discrepancy issue

        jobDetail.showUiBasedOnContainerState(job, tiContainer, hideTrackInButton);

        //        _jobDetail.getStart().addClickListener(a -> {
        //            Optional<EquipmentPortResource> portOpt = _equipment.getPort(_jobDetail.getPortSelect().getValue());
        //            if (portOpt.isPresent())
        //            {
        //                start(_selectedJob, portOpt.get(), employee);
        //            }
        //            else
        //            {
        //                NotificationDialog.createWarn(PacAllI18n.localize(getClass(), I18N_ERROR_TITLE_LOADPORT), PacAllI18n.localize(getClass(), I18N_ERROR_BODY_LOADPORT)).open();
        //            }
        //        });
        //        _jobDetail.getMoveOut().addClickListener(a -> moveOut(_selectedJob, employee));
        //
        //        initJobDetail(job, _jobDetail);
    }

    /**
     * Clear detail layouts
     */
    private void setEmptyLayouts()
    {
        jobDetail.removeAll();
    }

    @DeoTrigger(id = DEO_TRIGGER_CREATE_JOB_CLICKED, sortSequence = 11,
        input = {
            @DeoParameter(id = DEO_PARAMETER_USER_INPUT, type = String.class),
            @DeoParameter(id = DEO_PARAMETER_OPERATOR_ID, type = String.class),
            @DeoParameter(id = DEO_PARAMETER_LOT_ID, type = String.class),
            @DeoParameter(id = DEO_PARAMETER_PORT_RESOURCE, type = EquipmentPortResource.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void createJob(String operatorId, String userInput, String lotId, EquipmentPortResource portResource, TiProcessJob tiProcessJob)
        throws DeoExecutionException
    {
        TiContainer tiContainer = tiProcessJob.addContainer(lotId);
        tiContainer.setOperatorId(operatorId);
        if (portResource != null)
        {
            int ptn = portResource.getPtn();
            tiContainer.setPtn(ptn);
        }

        if (portResource != null)
        {
            DomainObjects.access(() -> {
                portResource.setCurrentContainerId(tiContainer.getId());
                portResource.setCurrentCarrierId(tiContainer.getCarrierId());
            });
        }

        if (!TiConfig.isSmsIntegrationEnabled()){
            getLotCarrier(tiProcessJob, tiContainer);
        } else {
            getSmsLotCarrier(tiProcessJob, tiContainer);
        }

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_USER_INPUT, userInput);
        bindingMap.put(DEO_PARAMETER_OPERATOR_ID, operatorId);
        bindingMap.put(DEO_PARAMETER_LOT_ID, lotId);
        bindingMap.put(DEO_PARAMETER_PORT_RESOURCE, portResource);
        bindingMap.put(DEO_PARAMETER_PROCESS_JOB, tiProcessJob);
        bindingMap.put(DEO_PARAMETER_CONTAINER, tiContainer);

        if (TiConfig.isSmsIntegrationEnabled())
        {
            showMcmPairLotInputDialog(tiContainer, portResource, () -> {
                try
                {
                    getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_CREATE_JOB_CLICKED, bindingMap);
                    postProcessPortInstructions(portResource, tiProcessJob, tiContainer);
                    postProcessJobAdded(userInput);
                }
                catch (DeoExecutionException ex)
                {
                    handleException(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), ex);
                }
            });
        }
        else
        {
            try
            {
                getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_CREATE_JOB_CLICKED, bindingMap);
                postProcessPortInstructions(portResource, tiProcessJob, tiContainer);
            }
            catch (Exception ex)
            {
                throw ex;
            }
        }
    }

    TiOutbound_SMS getSmsOutbound()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiOutbound_SMS.class);
    }

    TiOutbound_MCMC getMcmcOutbound()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiOutbound_MCMC.class);
    }

    private void showMcmPairLotInputDialog(TiContainer tiContainer, EquipmentPortResource portResource, Runnable onConfirm)
    {
        int currentMcmSeq;
        try
        {
            getSmsOutbound().handleLotInfoRequest(tiContainer);
            String lotDevice = tiContainer.getProduct();

            Map<String,Object> parameters = new HashMap<>();
            parameters.put(McmcConstant.LOT_DEVICE, lotDevice);
            getMcmcOutbound().handleGetMcmSequence(tiContainer, parameters);

            boolean isMcmLot = tiContainer.getPropertyContainer().getBoolean("IsMcmLot", false);
            currentMcmSeq = tiContainer.getPropertyContainer().getInteger("CurrentMcmPass", 1);

            if (!isMcmLot)
            {
                onConfirm.run();
                return;
            }
        }
        catch (Exception e)
        {
            onConfirm.run();
            return;
        }

        Dialog dialog = new Dialog();
        dialog.setCloseOnOutsideClick(false);
        dialog.setCloseOnEsc(false);

        TextField pairLotIdField = new TextField("MCM SMS A");
        pairLotIdField.setRequired(currentMcmSeq >= 2);
        pairLotIdField.setVisible(currentMcmSeq >= 2);
        pairLotIdField.setWidthFull();

        TextField pairLotIdField2 = new TextField("MCM SMS B");
        pairLotIdField2.setRequired(currentMcmSeq >= 3);
        pairLotIdField2.setVisible(currentMcmSeq >= 3);
        pairLotIdField2.setWidthFull();

        TextField pairLotIdField3 = new TextField("MCM SMS C");
        pairLotIdField3.setRequired(currentMcmSeq == 4);
        pairLotIdField3.setVisible(currentMcmSeq == 4);
        pairLotIdField3.setWidthFull();

        Button confirmBtn = new Button("Confirm", e -> {
            String pairLotId = pairLotIdField.getValue();
            String pairLotId2 = pairLotIdField2.getValue();
            String pairLotId3 = pairLotIdField3.getValue();
            if (pairLotIdField.isVisible() && (pairLotId == null || pairLotId.trim().isEmpty()))
            {
                pairLotIdField.setInvalid(true);
                pairLotIdField.setErrorMessage("Pair Lot ID is required for MCM lots.");
                return;
            }
            if (pairLotIdField2.isVisible() && (pairLotId2 == null || pairLotId2.trim().isEmpty()))
            {
                pairLotIdField2.setInvalid(true);
                pairLotIdField2.setErrorMessage("Pair Lot ID is required for MCM lots.");
                return;
            }
            if (pairLotIdField3.isVisible() && (pairLotId3 == null || pairLotId3.trim().isEmpty()))
            {
                pairLotIdField3.setInvalid(true);
                pairLotIdField3.setErrorMessage("Pair Lot ID is required for MCM lots.");
                return;
            }

            tiContainer.getPropertyContainer().setString("McmPairLot1", pairLotId.trim());
            tiContainer.getPropertyContainer().setString("McmPairLot2", pairLotId2.trim());
            tiContainer.getPropertyContainer().setString("McmPairLot3", pairLotId3.trim());
            dialog.close();
            onConfirm.run();
        });

        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelBtn = new Button("Cancel", e -> {
            if (portResource != null)
            {
                DomainObjects.access(() -> {
                    portResource.setCurrentContainerId("");
                    portResource.setCurrentCarrierId("");
                    portResource.notifyListeners();
                });
            }
            dialog.close();
        });

        VerticalLayout content = new VerticalLayout(
            new H3("MCM Lot Detected"),
            new Paragraph("This is an MCM lot. Please enter the pair lot ID."),
            pairLotIdField, pairLotIdField2, pairLotIdField3,
            new HorizontalLayout(confirmBtn, cancelBtn)
        );
        content.setPadding(true);
        dialog.add(content);
        dialog.open();
    }

    private void postProcessPortInstructions(EquipmentPortResource portResource, TiProcessJob tiProcessJob, TiContainer tiContainer)
    {
        TiProcessJobManager _jobMgr = getDeoManager().getGlobalBindingParameter(TiProcessJobManager.class);
        if (_jobMgr != null)
        {
            if (!_jobMgr.getProcessJobs().isEmpty())
            {
                String[] dialogPort = TiConfig.getCommonInsPagePort().split(",");
                if ((dialogPort.length > 0) && (!Objects.equals(dialogPort[0], "")))
                {
                    for (String port : dialogPort)
                    {
                        if (portResource != null)
                        {
                            List<TiCommonInstructionPage.PortInfo> messageList = new ArrayList<>();
                            if (Objects.equals(port, String.valueOf(portResource.getPtn())))
                            {
                                TiCommonInstructionPage.PortInfo row = new TiCommonInstructionPage.PortInfo(messageList.size() + 1 + "", "Please load source cassette to port " + portResource.getPtn(), "Waiting");
                                messageList.add(row);
                                TiCommonInstructionPage tiCommonInstructionPage = new TiCommonInstructionPage(messageList, tiProcessJob, tiContainer, "load");
                                tiCommonInstructionPage.open();
                            }
                        }
                    }
                }
            }
        }
    }

    private void postProcessJobAdded(String userInput)
    {
        Optional<TiProcessJob> job = getTiProcessJobManager().getProcessJobByContainerId(userInput);
        if (job.isPresent())
        {
            switchDetailComponent(job.get(), null, false);
            jobList.getInputLotId().clear();
        }
        else
        {
            job = getTiProcessJobManager().getProcessJobByCarrierId(userInput);
            if (job.isPresent())
            {
                switchDetailComponent(job.get(), null, false);
                jobList.getInputLotId().clear();
            }
        }
    }

    @DeoTrigger(id = DEO_TRIGGER_GET_LOT_CARRIER, sortSequence = 12,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void getLotCarrier(TiProcessJob tiProcessJob, TiContainer tiContainer)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_PROCESS_JOB, tiProcessJob);
        bindingMap.put(DEO_PARAMETER_CONTAINER, tiContainer);
        getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_GET_LOT_CARRIER, bindingMap);
    }

    @DeoTrigger(id = DEO_TRIGGER_GET_SMS_LOT_CARRIER, sortSequence = 12,
            input = {
                    @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
                    @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
            })
    public void getSmsLotCarrier(TiProcessJob tiProcessJob, TiContainer tiContainer)
            throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_PROCESS_JOB, tiProcessJob);
        bindingMap.put(DEO_PARAMETER_CONTAINER, tiContainer);
        getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_GET_SMS_LOT_CARRIER, bindingMap);
    }

    /**
     * Trigger to delete a job
     *
     * @param job selected job
     */
    @DeoTrigger(id = DEO_TRIGGER_DELETE_CLICKED, sortSequence = 13, input = {@DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class)})
    public void deleteJob(TiProcessJob job)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_PROCESS_JOB, job);
        getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_DELETE_CLICKED, bindingMap);
    }

    @DeoTrigger(id = DEO_TRIGGER_DELETE_CLICKED_FOR_PORT, sortSequence = 14,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_PORT_RESOURCE, type = EquipmentPortResource.class)
        })
    public void deleteJob(TiProcessJob job, EquipmentPortResource portResource)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_PROCESS_JOB, job);
        bindingMap.put(DEO_PARAMETER_PORT_RESOURCE, portResource);
        getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_DELETE_CLICKED_FOR_PORT, bindingMap);
    }

    /**
     * Trigger to update a job
     *
     * @param job selected job
     */
    @DeoTrigger(id = DEO_TRIGGER_UPDATE_CLICKED, sortSequence = 15,
        input = {@DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
                 @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
                 @DeoParameter(id = DEO_PARAMETER_RECIPE, type = Recipe.class)})
    public void update(TiProcessJob job)
    {
        List<TiContainer> containers = job.getContainers();
        for (TiContainer container : containers)
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_PROCESS_JOB, job);
            bindingMap.put(DEO_PARAMETER_CONTAINER, container);
            bindingMap.put(DEO_PARAMETER_RECIPE, job.getRecipes().stream().findFirst().orElse(null));
            try
            {
                getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_UPDATE_CLICKED, bindingMap);
            }
            catch (DeoExecutionException e)
            {
                handleException(PacAllI18n.localize(getClass(), I18N_UPDATE_JOB_DIALOG_TITLE), e);
            }
        }
    }

    public TiProcessJobManager getTiProcessJobManager()
    {
        return VaadinUserInterfaceRegistration.getUserInterfaceModel(DiscreteMfgUIModel.class).getDeoManager().getGlobalBindingParameter(TiProcessJobManager.class);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiOperatorMainPage.class, "TiOperatorMainPage.OperatorMainPage.Label");
    }

    @Override
    protected void onAttach(AttachEvent attachEvent)
    {
        super.onAttach(attachEvent);

        VaadinSession mySession = attachEvent.getUI().getSession();
        final Registration[] holder = new Registration[1];
        holder[0] = mySession.addSessionDestroyListener(e -> {
            if (e.getSession() == mySession) {
                cleanupModelChangedListeners();
                holder[0].remove();
                holder[0] = null;
            }
        });
        addDetachListener(e -> {
            if (holder[0] != null) {
                holder[0].remove();
                holder[0] = null;
            }
        });

        UI ui = attachEvent.getUI();
        ui.getPage().executeJs(
            "let inactivityTime = function () {" +
            "    let time;" +
            "    window.onload = resetTimer;" +
            "    window.onmousemove = resetTimer;" +
            "    window.onmousedown = resetTimer;" +
            "    window.ontouchstart = resetTimer;" +
            "    window.onclick = resetTimer;" +
            "    window.onkeypress = resetTimer;" +
            "    window.addEventListener('scroll', resetTimer, true);" +
            "    function resetTimer() {" +
            "        clearTimeout(time);" +
            "        time = setTimeout(logout, " + TiConfig.getClientUiInactivityTimeout() + ");" +
            "    }" +
            "    function logout() {" +
            "        $0.$server.onInactive();" +
            "    }" +
            "};" +
            "inactivityTime();", this);
    }

    @ClientCallable
    public void onInactive()
    {
        // Handle inactivity
        UI.getCurrent().access(() -> {
            Notification.show("You have been inactive for " + (TiConfig.getClientUiInactivityTimeout() / 1000) + "sec. Redirect to operator main page.");
            UI.getCurrent().navigate("ui/operatorMainPage"); // Redirect to main view
        });
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        cleanupModelChangedListeners();
    }

    private void cleanupModelChangedListeners()
    {
        if (pacUiPopup != null)
        {
            pacUiPopup.getPopupModel().removeModelChangedListener(this);
            pacUiPopup = null;
        }
        if (pacUIEvent != null)
        {
            pacUIEvent.getUiEventModel().removeModelChangedListener(this);
            pacUIEvent = null;
        }
    }

    private void registerUiPopupListener()
    {
        pacUiPopup = getUIModel().getDeoManager().getGlobalBindingParameter("PacUIPopup", PacUIPopup.class);
        pacUiPopup.getPopupModel().addModelChangedListener(this);

        pacUIEvent = getUIModel().getDeoManager().getGlobalBindingParameter("PacUIEvent", PacUIEvent.class);
        pacUIEvent.getUiEventModel().addModelChangedListener(this);

        // CRITICAL LEAK FIX: tie listener lifecycle to the VaadinSession as
        // well as to component detach. Heap analysis (AfterSession14) showed
        // 14 TiOperatorMainPage instances stuck as listeners on the global
        // PacUIEvent singleton (ModelChangedEventMultiCaster), anchoring
        // 32 UIs, 488 TiMagazineRegistrationPage and 67K StateNode entries.
        // onDetach() does not fire reliably when a browser dies or when a
        // push UI is replaced in-place, so the Component-detach cleanup is
        // not sufficient. Register a session-destroy fallback so the global
        // singleton releases this page even without a clean detach.
        try
        {
            final com.vaadin.flow.server.VaadinSession session =
                com.vaadin.flow.component.UI.getCurrent() != null
                    ? com.vaadin.flow.component.UI.getCurrent().getSession()
                    : null;
            if (session != null)
            {
                final com.vaadin.flow.shared.Registration[] holder =
                    new com.vaadin.flow.shared.Registration[1];
                holder[0] = session.addSessionDestroyListener(e -> {
                    try
                    {
                        cleanupModelChangedListeners();
                    }
                    finally
                    {
                        if (holder[0] != null)
                        {
                            holder[0].remove();
                            holder[0] = null;
                        }
                    }
                });
                // Remove this session-destroy fallback on normal detach so
                // we do not accumulate destroy listeners per attach cycle.
                addDetachListener(detachEvent -> {
                    if (holder[0] != null)
                    {
                        holder[0].remove();
                        holder[0] = null;
                    }
                });
            }
        }
        catch (Exception ignored)
        {
            // Must not block attach
        }
    }

    @Override
    public void modelChanged(ModelChangedEvent modelChangedEvent)
    {
        ZModel zModel = modelChangedEvent.getSource();
        getUI().ifPresent(ui -> {
            // Dead-browser guard: if push is configured but the client is gone
            // (browser closed / network dropped), skip ui.access(). Otherwise
            // every SECS event resets this session's activity timer and
            // closeIdleSessions can never reap the zombie session.
            // Note: we skip the event but do NOT self-deregister, so a brief
            // network blip and reconnect still receives events normally.
            // Permanent cleanup happens via onDetach() when the session is
            // eventually reaped by closeIdleSessions (now able to run).
            try {
                if (ui.isClosing()) {
                    return;
                }
                if (ui.getPushConfiguration().getPushMode().isEnabled()) {
                    com.vaadin.flow.server.communication.PushConnection pc =
                        ui.getInternals().getPushConnection();
                    if (pc == null || !pc.isConnected()) {
                        return;
                    }
                }
            } catch (Exception ignored) {
                // Fall through on any detection failure - don't break UI
            }

            String jsonString = ((ZString) zModel).getStringValue();
            JsonObject jsonObject = JsonParser.parseString(jsonString).getAsJsonObject();

            String title = jsonObject.has("title") ? jsonObject.get("title").getAsString() : "";
            String message = jsonObject.has("message") ? jsonObject.get("message").getAsString() : "";
            String messageType = jsonObject.has("messageType") ? jsonObject.get("messageType").getAsString() : "";
            String port = jsonObject.has("port") ? jsonObject.get("port").getAsString() : "";
            String eventType = jsonObject.has("eventType") ? jsonObject.get("eventType").getAsString() : "";

            if (eventType.isEmpty())
            {
                ui.access(() -> {
                    if (messageType.equals(PacUIPopup.MessageType.ERROR.toString()))
                    {
                        TiNotificationDialog.createErrorWithHtml(title, message).open();
                    }
                    else if (messageType.equals(PacUIPopup.MessageType.WARNING.toString()))
                    {
                        TiNotificationDialog.createWarnWithHtml(title, message).open();
                    }
                    else if (messageType.equals(PacUIPopup.MessageType.INFO.toString()))
                    {
                        TiNotificationDialog.createInfoWithHtml(title, message).open();
                    }
                    else if (messageType.equals(PacUIPopup.MessageType.SUCCESS.toString()))
                    {
                        TiNotificationDialog.createSuccessWithHtml(title, message).open();
                    }
                });
            }
            else
            {
                ui.access(() -> {
                    if (jobList.getClass().equals(TiPortListComponent.class))
                    {
                        TiJobListItemComponent item = jobList.getItemByPortID(Integer.valueOf(port));
                        if (eventType.equals(PacUIEvent.EventType.FOCUS_PORT.toString()))
                        {
                            TiJobListChangeEvent event = new TiJobListChangeEvent(item, true, null, TiJobListChangeEvent.Type.CLICKED);
                            refreshFocus(event);
                        }
                        else if (eventType.equals(PacUIEvent.EventType.FOCUS_PORT_CONTAINER.toString()))
                        {
                            String portContainer = TiUtils.findPortContainerId(getDeoManager(), Integer.valueOf(port));
                            if (portContainer != null)
                            {
                                Optional<TiProcessJob> tiProcessJob = getTiProcessJobManager().getProcessJobByContainerId(portContainer);
                                if (tiProcessJob.isPresent())
                                {
                                    TiProcessJob job = tiProcessJob.get();
                                    TiJobListChangeEvent event = new TiJobListChangeEvent(item, true, job, TiJobListChangeEvent.Type.CLICKED);
                                    switchDetailComponent(event.getJob(), event.getContainer(), false);
                                    refreshFocus(event);
                                    if (event.getJob() != null)
                                    {
                                        initJobRefresh();
                                    }
                                }
                            }
                        }
                    }
                });
            }
        });
    }
}
