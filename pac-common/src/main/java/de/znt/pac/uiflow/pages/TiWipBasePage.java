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

package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.data.renderer.Renderer;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.job.TiProcessJobManager;
import de.znt.discretemfg.domainobject.material.Item;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.discretemfg.domainobject.recipe.Recipe;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.pac.*;
import de.znt.util.exception.*;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObject;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.observer.DomainObjectChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectEventListener;
import de.znt.pac.domainobject.wrapper.TiItemWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.ActionDialog;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.job.TiJobDetailComponent;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.services.sms.SmsConstant;
import de.znt.ti.scenario.TiOutbound_SMS;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;
import de.znt.zutil.container.PropertyContainer;

import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;

@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiWipBasePage.DEO_TRIGGER_CATEGORY, sortSequence = 1)
    })
@CssImport(value = "./styles/components/lot-detail-form.css", themeFor = "vaadin-form-item")
public class TiWipBasePage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final String DEO_TRIGGER_CATEGORY              = "WIPOperation";
    public static final String DEO_TRIGGER_MOVE_IN               = "MoveIn";
    public static final String DEO_TRIGGER_TRACK_IN_VALIDATION   = "TrackInValidation";
    public static final String DEO_TRIGGER_TRACK_IN              = "TrackIn";
    public static final String DEO_TRIGGER_TRACK_IN_SOURCE_LOT   = "TrackInSourceLot";
    public static final String DEO_TRIGGER_HANDLE_TARGET_LOTS    = "HandleTargetLots";
    public static final String DEO_TRIGGER_TRACK_OUT             = "TrackOut";
    public static final String DEO_TRIGGER_MOVE_OUT              = "MoveOut";
    public static final String DEO_TRIGGER_MOVE_OUT_REFRESH      = "MoveOutRefreshContainers";
    public static final String DEO_TRIGGER_ABORT                 = "Abort";
    public static final String DEO_TRIGGER_LOT_HOLD_STATUS_QUERY = "LotHoldStatusQuery";
    public static final String DEO_TRIGGER_START_MACHINE         = "StartMachine";
    public static final String DEO_TRIGGER_FORCE_COMPLETE        = "ForceComplete";
    public static final String DEO_TRIGGER_NEXT_STEP_POST_INIT   = "NextStepUIPostInit";
    public static final String DEO_PARAMETER_PROCESSJOB          = "ProcessJob";
    public static final String DEO_PARAMETER_CONTAINER           = "Container";
    public static final String DEO_PARAMETER_LOT_CARRIER         = "LotCarrier";
    public static final String DEO_PARAMETER_EQUIPMENT           = "Equipment";

    public static final String DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER = "WipOpByMainContainer";
    public static final String DEO_PARAMETER_TRACK_IN_SUCCESS         = "TrackInSuccess";
    public static final String DEO_PARAMETER_TRACK_OUT_SUCCESS        = "TrackOutSuccess";
    public static final String DEO_PARAMETER_TRACK_IN_VALIDATION_RESULT  = "TrackInValidationResult";
    public static final String DEO_PARAMETER_TRACK_IN_VALIDATION_TEXT    = "TrackInValidationText";
    public static final String DEO_PARAMETER_TRACK_IN_VALIDATION_SUCCESS = "TrackInValidationSuccess";

    private final        String CLASS_NAME                    = "wip-operation";
    private static final String I18N_LABEL_LOT_INFO           = "JobDetailComponent.Label.LotInfo";
    private static final String PROPERTY_JOB_DETAIL_COMPONENT = "JobDetailComponent.";
    private static final String PROPERTY_JOB_DETAIL           = "WIP.JobDetail.Properties";

    public static final String SMS_ABORT_ACTION = "SmsAbortAction";
    public static final String SMS_ABORT_HOLD_LOT      = "HoldLot";
    public static final String SMS_ABORT_CANCEL_LOGIN  = "CancelLogin";
    public static final String SMS_ABORT_HOLD_AND_CANCEL_LOGIN  = "HoldAndCancelLogin";

    private final TiProcessJob _job;
    private final TiContainer  _container;

    private FlexBoxLayout mainLayout;
    private FlexBoxLayout itemLayout;
    private FlexBoxLayout actionLayout;
    private Button        wipOperation;
    private Button        abortOperation;
    private Equipment     _equipment;
    private Grid<Item>    itemGrid;

    private       int currentPage  = 0;
    private final int itemsPerPage = 25;

    private boolean _hideTrackInButton = false;

    private IntegerField trackOutQtyField;
    private List<DataCollectionItem> trackOutQtyItems = Collections.emptyList();
    private DomainObjectEventListener trackOutQtyListener;

    public TiWipBasePage(TiProcessJob job, TiContainer container, boolean hideTrackInButton)
    {
        _job = job;
        _container = container;
        _hideTrackInButton = hideTrackInButton; // Hide TrackIn button only for now
        trackOutQtyListener = event -> {
            if (event.getEventType() == DomainObjectChangedEvent.EVENT_UPDATED
                    && trackOutQtyField != null
                    && getUI().isPresent()) {
                UI ui = getUI().get();
                ui.access(() -> {
                    _job.getMainContainer().ifPresent(c -> {
                        Integer latestQty = c.getTrackOutQty();
                        if (!Objects.equals(trackOutQtyField.getValue(), latestQty)) {
                            trackOutQtyField.setValue(latestQty);
                        }
                    });
                });
            }
        };
        setId(CLASS_NAME);
        setViewContent(createContent());
        registerActionListener();
        lotHoldStatusQuery();
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_LOT_HOLD_STATUS_QUERY, sortSequence = 6,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class)
        })
    public void lotHoldStatusQuery()
    {
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            localContainer = getMainContainer();
        }
        if (localContainer.getWIPFlag().equals("MoveOut"))
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
            bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
            try
            {
                getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_LOT_HOLD_STATUS_QUERY, bindingMap);
            }
            catch (DeoExecutionException e)
            {
                throw new RuntimeException(e);
            }
        }
    }

    private void registerActionListener()
    {
        wipOperation.addClickListener(buttonClickEvent -> {
            try
            {
                executeOperation();
                //                _job.notifyListeners();
                Optional<Component> parent = this.getParent();
                while (parent.isPresent())
                {
                    Component component = parent.get();
                    if (component instanceof TiJobDetailComponent)
                    {
                        ((TiJobDetailComponent) component).removeAll();
                    }
                    parent = component.getParent();
                }
            }
            catch (Exception e)
            {
                e.printStackTrace();
                _job.notifyListeners();
                Optional<Component> parent = this.getParent();
                while (parent.isPresent())
                {
                    Component component = parent.get();
                    if (component instanceof TiJobDetailComponent)
                    {
                        //                        ((TiJobDetailComponent) component).removeAll();
                    }
                    parent = component.getParent();
                }

                Throwable rootCause = TiUtils.getExceptionRootCause(e);
                String message = rootCause.getMessage();
                NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.ErrorOnAction.Title"), message);
                errorOnAction.open();
            }
        });

        abortOperation.addClickListener(buttonClickEvent -> {

            ActionDialog deleteDialog = ActionDialog.createWarn(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.AbortOperation.Label"),
                    PacAllI18n.localize(TiWipBasePage.class, "TiWipBasePage.AbortContainer.Message", getMainContainer().getId()));
            deleteDialog.hideReject();
            deleteDialog.getConfirm().addClickListener(l -> {
                if (TiConfig.isSmsIntegrationEnabled() && TiConfig.showSmsAbortOptions())
                {
                    deleteDialog.close();
                    Dialog smsAbortDialog = new Dialog();
                    smsAbortDialog.setHeaderTitle(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.AbortOperation.Label"));
                    smsAbortDialog.add(new Div(new NativeLabel(PacAllI18n.localize(TiWipBasePage.class, "TiWipBasePage.AbortContainer.SmsActions.Message", getMainContainer().getId()))));

                    Button holdLotBtn = new Button("Hold Lot");
                    holdLotBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
                    holdLotBtn.addClickListener(holdEvent -> {
                        smsAbortDialog.close();
                        DomainObjects.access(() -> getMainContainer().getPropertyContainer().setString(SMS_ABORT_ACTION, SMS_ABORT_HOLD_LOT));
                        executeHold();
                    });

                    Button cancelLoginBtn = new Button("Cancel Login");
                    cancelLoginBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                    cancelLoginBtn.addClickListener(cancelEvent -> {
                        smsAbortDialog.close();
                        DomainObjects.access(() -> getMainContainer().getPropertyContainer().setString(SMS_ABORT_ACTION, SMS_ABORT_CANCEL_LOGIN));
                        executeAbort();
                    });

                    Button holdAndCancelBtn = new Button("Hold And Cancel Login");
                    holdAndCancelBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
                    holdAndCancelBtn.addClickListener(holdAndCancelEvent -> {
                        smsAbortDialog.close();
                        DomainObjects.access(() -> getMainContainer().getPropertyContainer().setString(SMS_ABORT_ACTION, SMS_ABORT_HOLD_AND_CANCEL_LOGIN));
                        executeAbort();
                        executeHold();
                    });

                    Button dismissBtn = new Button("Dismiss");
                    dismissBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
                    dismissBtn.addClickListener(dismissEvent -> smsAbortDialog.close());

                    HorizontalLayout footerLayout = new HorizontalLayout();

                    if (TiConfig.isSmsAbortHoldAndCancelLoginEnabled()){
                        footerLayout.add(holdAndCancelBtn, dismissBtn);
                    }
                    else if (TiConfig.isSmsAbortHoldEnabled())
                    {
                        footerLayout.add(holdLotBtn, cancelLoginBtn, dismissBtn);
                    }
                    smsAbortDialog.getFooter().add(footerLayout);
                    smsAbortDialog.open();
                }
                else
                {
                    executeAbort();
                }
            });
            deleteDialog.open();
        });
    }

    private void executeAbort()
    {
        try
        {
            abortOperation();
            _job.notifyListeners();
            Optional<Component> parent = this.getParent();
            while (parent.isPresent())
            {
                Component component = parent.get();
                if (component instanceof TiJobDetailComponent)
                {
                    ((TiJobDetailComponent) component).removeAll();
                }
                parent = component.getParent();
            }
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            String message = rootCause.getMessage();
            NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.ErrorOnAction.Title"), message);
            errorOnAction.open();
        }
    }

    private void executeHold()
    {
        try
        {
            smsAbortHoldOperation();
            _job.notifyListeners();
            Optional<Component> parent = this.getParent();
            while (parent.isPresent())
            {
                Component component = parent.get();
                if (component instanceof TiJobDetailComponent)
                {
                    ((TiJobDetailComponent) component).removeAll();
                }
                parent = component.getParent();
            }
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            String message = rootCause.getMessage();
            NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.ErrorOnAction.Title"), message);
            errorOnAction.open();
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ABORT, sortSequence = 6,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
        })
    public void abortOperation()
        throws DeoExecutionException
    {
        boolean wipOpByMainContainer = false;
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            wipOpByMainContainer = true;
            localContainer = _job.getMainContainer().get();
        }
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
        bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
        bindingMap.put(DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, wipOpByMainContainer);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ABORT, bindingMap);
    }

    public void smsAbortHoldOperation()
            throws DeoExecutionException
    {
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            localContainer = _job.getMainContainer().get();
        }

        Map<String, Object> parameters = new HashMap<>();
        parameters.put(SmsConstant.LOT_ID, localContainer.getId());
        parameters.put(SmsConstant.OPERATOR, localContainer.getOperatorId());
        parameters.put(SmsConstant.COMMENT, "Operator aborted lot.");
        parameters.put(SmsConstant.MANUFACTURING_FLAG, "Y");

        getSmsOutbound().handleW17(parameters);
    }

    public void smsAbortUnlogOperation()
            throws DeoExecutionException
    {
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            localContainer = _job.getMainContainer().get();
        }

        getSmsOutbound().handleMoveLotToPreviousLogpoint(localContainer);
    }

    TiOutbound_SMS getSmsOutbound()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiOutbound_SMS.class);
    }

    private TiContainer getMainContainer()
    {
        Optional<TiContainer> mainContainer = _job.getMainContainer();
        if (mainContainer.isPresent())
        {
            TiContainer tiContainer = mainContainer.get();
            return tiContainer;
        }
        else
        {
            String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, _job.getId());
            throw new RuntimeException(localizedMessage);
        }
    }

    public void executeOperation()
        throws DeoExecutionException
    {
        String operation = getWipOperation();
        switch (operation)
        {
            case "Move In":
                moveIn();
                break;
            case "Track In":
                boolean success = trackIn();
                if (success && TiConfig.isAutoStartMachineEnabled())
                {
                    startMachine();
                }
                break;
            case "Track Out":
                if (!getMainContainer().isDOState(TiContainerState.ERROR))
                {
                    trackOut();
                }
                break;
            case "Start Machine":
                if (getMainContainer().isDOState(TiContainerState.ERROR))
                {
                    startMachine();
                }
                break;
            case "Waiting Lot Start":
                forceComplete();
                break;
            case "Waiting Lot Complete":
                forceComplete();
                break;
            case "Move Out":
                moveOut();
                break;
        }
    }

    private void startMachine()
    {
        try
        {
            startMachine(_equipment);
        }
        catch (DeoExecutionException exception)
        {
            handleException(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
        }

    }

    private void forceComplete()
    {
        try
        {
            forceCompleteTrigger();
        }
        catch (DeoExecutionException exception)
        {
            handleException(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
        }

    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_MOVE_IN, sortSequence = 1,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class)
        })
    public void moveIn()
        throws RuntimeException
    {
        if (_container == null)
        {
            _job.getContainers().forEach(container -> {
                Map<String, Object> bindingMap = new HashMap<>();
                bindingMap.put(DEO_PARAMETER_CONTAINER, container);
                bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
                try
                {
                    getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_MOVE_IN, bindingMap);
                }
                catch (DeoExecutionException e)
                {
                    throw new RuntimeException(e);
                }
            });
        }
        else
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_CONTAINER, _container);
            bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
            try
            {
                getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_MOVE_IN, bindingMap);
            }
            catch (DeoExecutionException e)
            {
                throw new RuntimeException(e);
            }
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_TRACK_IN_VALIDATION, sortSequence = 2,
            input = {
                    @DeoParameter(id = DEO_PARAMETER_LOT_CARRIER, type = String.class),
                    @DeoParameter(id = DEO_PARAMETER_EQUIPMENT, type = Equipment.class),
            }, result = @DeoParameter(id = DEO_PARAMETER_TRACK_IN_VALIDATION_RESULT, type = Map.class))
    public Map trackInValidation(String lotCarrier, Equipment equipment)
            throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_LOT_CARRIER, lotCarrier);
        bindingMap.put(DEO_PARAMETER_EQUIPMENT, equipment);
        return (Map) getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_TRACK_IN_VALIDATION, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_TRACK_IN, sortSequence = 2,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_TRACK_IN_SUCCESS, type = Boolean.class))
    public boolean trackIn()
        throws DeoExecutionException
    {

        boolean wipOpByMainContainer = false;
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            wipOpByMainContainer = true;
            localContainer = _job.getMainContainer().get();
        }
        // Use TrackInSourceLot if the container is a SourceLot
        if (localContainer.isSourceLot())
        {
            trackInSourceLot(localContainer, wipOpByMainContainer);
            TiContainer trackedInSourceLot = getTiProcessJobManager().getContainerByContainerId(localContainer.getId()).get();
            return handleTargetLots(trackedInSourceLot, wipOpByMainContainer);
        }
        else
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
            bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
            bindingMap.put(DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, wipOpByMainContainer);
            return (boolean) getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_TRACK_IN, bindingMap);
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_TRACK_IN_SOURCE_LOT, sortSequence = 9,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
        }
    )
    public void trackInSourceLot(TiContainer tiContainer, Boolean wipOpByMainContainer)
        throws DeoExecutionException
    {

        //            perform source lot track in
        //            get target lots
        //            remove source lot object
        //            re-create target lots object
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, tiContainer);
        bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
        bindingMap.put(DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, wipOpByMainContainer);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_TRACK_IN_SOURCE_LOT, bindingMap);

    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_HANDLE_TARGET_LOTS, sortSequence = 10,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
        }
        , result = @DeoParameter(id = DEO_PARAMETER_TRACK_IN_SUCCESS, type = Boolean.class)
    )
    public boolean handleTargetLots(TiContainer tiContainer, Boolean wipOpByMainContainer)
        throws DeoExecutionException
    {

        List<String> targetLots = tiContainer.getTargetLots();
        String mainContainerId = targetLots.get(0);
        boolean isProcessJobAdded = false;
        boolean trackInSuccess = true;

        TiProcessJob tiProcessJob = getTiProcessJobManager().createProcessJob(mainContainerId);
        for (String targetLotId : targetLots)
        {
            TiContainer targetLot = tiProcessJob.addContainer(targetLotId);
            TiProcessJob targetJob = targetLot.getProcessJob();
        }

        for (TiContainer container : tiProcessJob.getContainers())
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_CONTAINER, container);
            bindingMap.put(DEO_PARAMETER_PROCESSJOB, tiProcessJob);
            bindingMap.put(DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, wipOpByMainContainer);
            trackInSuccess = trackInSuccess && (boolean) getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_HANDLE_TARGET_LOTS, bindingMap);
        }

        if (!getTiProcessJobManager().getProcessJob(mainContainerId).isPresent())
        {
            DomainObjects.access(() -> {
                try
                {
                    getTiProcessJobManager().addProcessJob(tiProcessJob);
                }
                catch (DuplicateItemException e)
                {
                    throw new RuntimeException(e);
                }

                TiProcessJob sourceJob = getTiProcessJobManager().getProcessJobByContainerId(tiContainer.getId()).get();
                List<Recipe> recipeList = sourceJob.getRecipes();

                for (Recipe recipe : recipeList)
                {
                    tiProcessJob.addRecipe(recipe);
                }

                getTiProcessJobManager().removeProcessJob(sourceJob);
            });
        }

        return trackInSuccess;
    }

    public TiProcessJobManager getTiProcessJobManager()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiProcessJobManager.class);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_TRACK_OUT, sortSequence = 3,
            input = {
                    @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class),
                    @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
            }, result = @DeoParameter(id = DEO_PARAMETER_TRACK_OUT_SUCCESS, type = Boolean.class))
    public boolean trackOut()
            throws DeoExecutionException
    {
        boolean wipOpByMainContainer = false;
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            wipOpByMainContainer = true;
            localContainer = _job.getMainContainer().get();
        }
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
        bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
        bindingMap.put(DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, wipOpByMainContainer);
        return (boolean) getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_TRACK_OUT, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_MOVE_OUT, sortSequence = 4,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class)
        })
    public void moveOut()
        throws RuntimeException
    {
        checkWIPDataCollection();

        if (_container == null)
        {
            _job.getContainers().forEach(container -> {
                Map<String, Object> bindingMap = new HashMap<>();
                bindingMap.put(DEO_PARAMETER_CONTAINER, container);
                bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
                try
                {
                    getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_MOVE_OUT, bindingMap);
                }
                catch (DeoExecutionException e)
                {
                    throw new RuntimeException(e);
                }
            });
        }
        else
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_CONTAINER, _container);
            bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
            try
            {
                getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_MOVE_OUT, bindingMap);
            }
            catch (DeoExecutionException e)
            {
                throw new RuntimeException(e);
            }
        }

        moveOutRefreshContainers();
    }

    private void checkWIPDataCollection()
    {
        List<String> pendingContainers = new ArrayList<>();
        if (_container == null)
        {
            _job.getContainers().forEach(container -> {
                String dataCollectionPlanId = container.getId() + "_" + container.getDataCollectionPlan();
                DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
                if (dataCollectionPlan != null)
                {
                    outerloop:
                    for (DataCollectionItem dataCollectionItem : dataCollectionPlan.getDataCollectionItems())
                    {
                        boolean isRequired = dataCollectionItem.getPropertyContainer().getBoolean("IsRequired", false);
                        if (isRequired)
                        {
                            String currentValue = dataCollectionItem.getPropertyContainer().getString("CurrentValue", null);
                            if (currentValue == null || currentValue.equals(""))
                            {
                                pendingContainers.add(container.getId());
                            }
                        }
                    }
                }
            });
        }
        else
        {
            String dataCollectionPlanId = _container.getId() + "_" + _container.getDataCollectionPlan();
            DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
            if (dataCollectionPlan != null)
            {
                outerloop:
                for (DataCollectionItem dataCollectionItem : dataCollectionPlan.getDataCollectionItems())
                {
                    boolean isRequired = dataCollectionItem.getPropertyContainer().getBoolean("IsRequired", false);
                    if (isRequired)
                    {
                        String currentValue = dataCollectionItem.getPropertyContainer().getString("CurrentValue", null);
                        if (currentValue == null || currentValue.equals(""))
                        {
                            pendingContainers.add(_container.getId());
                        }
                    }
                }
            }
        }

        if (pendingContainers.size() > 0)
        {
            String pendingContainersString = String.join(", ", pendingContainers);
            throw new RuntimeException("Containers pending for data collection: " + pendingContainersString);
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_MOVE_OUT_REFRESH, sortSequence = 5,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class)
        })
    public void moveOutRefreshContainers()
        throws RuntimeException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, _container);
        bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
        try
        {
            getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_MOVE_OUT_REFRESH, bindingMap);
        }
        catch (DeoExecutionException e)
        {
            throw new RuntimeException(e);
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_START_MACHINE, sortSequence = 7,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_EQUIPMENT, type = Equipment.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
        })
    public void startMachine(Equipment equipment)
        throws DeoExecutionException
    {
        boolean wipOpByMainContainer = false;
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            wipOpByMainContainer = true;
            localContainer = _job.getMainContainer().get();
        }

        if (localContainer.isSourceLot())
        {
            List<String> targetLots = localContainer.getTargetLots();
            for (String lotId : targetLots)
            {
                localContainer = getTiProcessJobManager().getContainerByContainerId(lotId).get();

                Map<String, Object> bindingMap = new HashMap<>();
                bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
                bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
                bindingMap.put(DEO_PARAMETER_EQUIPMENT, equipment);
                bindingMap.put(DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, wipOpByMainContainer);
                getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_START_MACHINE, bindingMap);
            }
        }
        else
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
            bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
            bindingMap.put(DEO_PARAMETER_EQUIPMENT, equipment);
            bindingMap.put(DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, wipOpByMainContainer);
            getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_START_MACHINE, bindingMap);
        }

    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_FORCE_COMPLETE, sortSequence = 8,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_EQUIPMENT, type = Equipment.class)
        })
    public void forceCompleteTrigger()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, _container);
        bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
        bindingMap.put(DEO_PARAMETER_EQUIPMENT, _equipment);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_FORCE_COMPLETE, bindingMap);
    }

    public static TiWipBasePage createTiWipOperationPage(TiProcessJob job, TiContainer container, boolean useMainContainer, boolean hideTrackInButton)
    {
        TiContainer localContainer = container;
        if (useMainContainer)
        {
            localContainer = null;
        }
        return new TiWipBasePage(job, localContainer, hideTrackInButton);
    }

    public static TiWipBasePage createTiStartMachinePage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = container;
        if (useMainContainer)
        {
            localContainer = null;
        }
        return new TiWipBasePage(job, localContainer, false);
    }

    /**
     * Initializes lot detail layout and content
     */
    private FlexBoxLayout createContent()
    {
        String wipInstruction = I18N_LABEL_LOT_INFO;
        _equipment = getDeoManager().getGlobalBindingParameter(Equipment.class);
        mainLayout = new FlexBoxLayout();
        FormLayout detailLayout = new FormLayout();
        detailLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0px", 1));

        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            localContainer = _job.getMainContainer().get();
        }

        boolean isItemProcessing = localContainer.isItemProcessing();
        boolean batchProcessingEnable = TiConfig.isBatchProcessingEnable();
        if (batchProcessingEnable)
        {
            batchProcessingEnable = (_container == null);
        }
        if (batchProcessingEnable)
        {
            List<TiContainer> containers = _job.getContainers().stream().collect(Collectors.toList());
            createItemGrid(localContainer, true, TiConfig.lockItemGrid());
            addChildContainerItemToGrid(localContainer, containers);

            for (TiContainer container : containers)
            {
                selectItemBasedOnSelectionFlag(container);
            }
            // Batch processing
            //            FlexBoxLayout innerDetailLayout = new FlexBoxLayout();
            //            innerDetailLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);

            Div innerDetailLayout = new Div();
            innerDetailLayout.setSizeFull();
            innerDetailLayout.getStyle().set("display", "flex");
            innerDetailLayout.getStyle().set("flex-direction", "row");
            innerDetailLayout.getStyle().set("overflow", "auto");

            Grid<TiContainer> grid = new Grid<>();

            String[] displayItems = getDisplayItem();
            containers.add(0, createHeaderColumnRenderer(displayItems));
            grid.setItems(containers);

            Renderer<TiContainer> columnRenderer = createColumnRenderer(displayItems);
            grid.addColumn(columnRenderer)/*.setHeader(columnComponent)*/.setResizable(true).setAutoWidth(true);

            innerDetailLayout.add(grid);
            detailLayout.add(innerDetailLayout);

            PropertyContainer propertyContainer = localContainer.getPropertyContainer();

            String validateNoOfStripsTxn = propertyContainer.getString("TI_ValidateNoOfStripsTxn", "0");
            if (localContainer.getWIPFlag().equals("TrackIn") && (validateNoOfStripsTxn.equals("1") || validateNoOfStripsTxn.equals("3") || validateNoOfStripsTxn.equals("5")) ||
                localContainer.getWIPFlag().equals("TrackOut") && (validateNoOfStripsTxn.equals("4") || validateNoOfStripsTxn.equals("5")) ||
                localContainer.getWIPFlag().equals("MoveOut") && (validateNoOfStripsTxn.equals("2") || validateNoOfStripsTxn.equals("3")))
            {
                TextField numberOfStrips = createFormEditableItem("0", "Number of Strips", detailLayout);
                TiContainer finalLocalContainer = localContainer;
                numberOfStrips.addValueChangeListener(event -> {
                    if (event.isFromClient())
                    {
                        String value = event.getValue();
                        DomainObjects.access(() -> {
                            finalLocalContainer.setValidateStripCount(finalLocalContainer.getWIPFlag(), value);
                        });
                    }
                });
            }
        }
        else
        {
            // Single lot processing
            PropertyContainer propertyContainer = localContainer.getPropertyContainer();

            if (localContainer.getOperatorInstruction().length() > 0)
            {
                wipInstruction = localContainer.getOperatorInstruction();
                //                createFormItemWithoutLabel(localContainer.getOperatorInstruction(), detailLayout);
            }

            createItemInfo(detailLayout, localContainer);

            String[] displayItems = getDisplayItem();
            for (String property : displayItems)
            {
                createFormItem(propertyContainer.getValueAsString(property.trim(), ""), property.trim(), detailLayout);
            }

            String validateNoOfStripsTxn = propertyContainer.getString("TI_ValidateNoOfStripsTxn", "0");
            if (localContainer.getWIPFlag().equals("TrackIn") && (validateNoOfStripsTxn.equals("1") || validateNoOfStripsTxn.equals("3") || validateNoOfStripsTxn.equals("5")) ||
                localContainer.getWIPFlag().equals("TrackOut") && (validateNoOfStripsTxn.equals("4") || validateNoOfStripsTxn.equals("5")) ||
                localContainer.getWIPFlag().equals("MoveOut") && (validateNoOfStripsTxn.equals("2") || validateNoOfStripsTxn.equals("3")))
            {
                TextField numberOfStrips = createFormEditableItem("0", "Number of Strips", detailLayout);
                TiContainer finalLocalContainer = localContainer;
                numberOfStrips.addValueChangeListener(event -> {
                    if (event.isFromClient())
                    {
                        String value = event.getValue();
                        DomainObjects.access(() -> {
                            finalLocalContainer.setValidateStripCount(finalLocalContainer.getWIPFlag(), value);
                        });
                    }
                });
            }

            if (_job.getContainers().size() > 0)
            {
                NativeLabel wipInstructionLabel = createWipInstruction(wipInstruction, localContainer, true);
                mainLayout.add(wipInstructionLabel);
            }
        }

        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);

        if (isItemProcessing)
        {
            if (itemLayout != null)
            {
                detailLayout.setWidth("75%");
                itemLayout.setWidth("25%");
                HorizontalLayout horizontalLayout = new HorizontalLayout(detailLayout, itemLayout);
                mainLayout.add(horizontalLayout);

                if (!getTabLabelText().equals("Track In") && !getTabLabelText().equals("Track Out") && !getTabLabelText().equals("Start Machine") &&
                        !getTabLabelText().equals("Waiting Lot Start") && !getTabLabelText().equals("Waiting Lot Complete"))
                {
                    itemLayout.setVisible(false);
                    detailLayout.setWidthFull();
                }
            }
            else
            {
                mainLayout.add(detailLayout);
            }
        }
        else
        {
            mainLayout.add(detailLayout);
        }

        wipOperation = UIUtils.createPrimaryButton(getButtonWipOperation());
        if (getMainContainer().isDOState(TiContainerState.START_READY) || getMainContainer().isDOState(TiContainerState.PROCESSING))
        {
            wipOperation.setVisible(true);
        }

        if (TiConfig.allowHideTrackInButton() && getMainContainer().getFormattedWIPFlagText().equals("Track In"))
        {
            if (isHideTrackInButton())
            {
                wipOperation.setVisible(false);
            }
        }
        abortOperation = UIUtils.createPrimaryButton(getButtonAbortCaptionBasedOnWipOperation());
        actionLayout = new FlexBoxLayout(abortOperation, wipOperation);
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setMargin(Top.L);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        mainLayout.add(actionLayout);

        return mainLayout;
    }

    private TiContainer createHeaderColumnRenderer(String[] displayItems)
    {
        TiContainer tiContainer = new TiContainer("Container");
        tiContainer.setRecipe("Recipe");
        tiContainer.setRecipeRevision("Rev");
        tiContainer.setProduct("Product");
        tiContainer.setStep("Step");
        tiContainer.getPropertyContainer().setBoolean("IsColumnHeader", true);
        for (String property : displayItems)
        {
            tiContainer.getPropertyContainer().setString(property, property);
        }

        return tiContainer;
    }

    private Renderer<TiContainer> createColumnRenderer(String[] displayItems)
    {
        StringBuilder tableRowsBuilder = new StringBuilder();

        int colWidth = 100 / (displayItems.length + 3);
        // Build table rows for dynamic properties
        for (String property : displayItems)
        {
            tableRowsBuilder.append("<td style='padding: 5px; width: " + colWidth + "%;${item.headerattribute}'>")
                            .append("${item.").append(property).append("}</td>");
        }

        // Complete LitRenderer with table
        LitRenderer<TiContainer> completeRenderer = LitRenderer.<TiContainer>of(
                                                                   "<table style='width: 100%; border-collapse: collapse; line-height: var(--lumo-line-height-m);'>"
                                                                   + "  <tr>"
                                                                   + "    <td style='padding: 5px; width: " + colWidth + "%;${item.headerattribute}'>${item.id}</td>"
                                                                   + "    <td style='padding: 5px; width: " + colWidth + "%;${item.headerattribute}'>${item.qty} / ${item.qty2}</td>"
                                                                   + "    <td style='padding: 5px; width: " + colWidth + "%;${item.headerattribute}'>${item.recipe} / ${item.recipeRevision}</td>"
                                                                   + tableRowsBuilder.toString() // Add dynamic rows
                                                                   + "  </tr>"
                                                                   + "  <tr>"
                                                                   + "    <td colspan='" + displayItems.length + 3 + "' style='padding: 5px; text-indent: 20px; font-size: var(--lumo-font-size-l); color: var(--lumo-error-color);'>"
                                                                   + "      ${item.instruction}"
                                                                   + "    </td>"
                                                                   + "  </tr>"
                                                                   + "</table>"
                                                               )
                                                               .withProperty("id", TiContainer::getId)
                                                               .withProperty("qty", TiContainer -> {
                                                                   Number qty = TiContainer.getQty();
                                                                   return (qty == null) ? "Qty" : String.valueOf(qty.intValue());
                                                               })
                                                               .withProperty("qty2", TiContainer -> {
                                                                   Number qty2 = TiContainer.getQty2();
                                                                   return (qty2 == null) ? "Qty2" : String.valueOf(qty2.intValue());
                                                               })
                                                               .withProperty("recipe", TiContainer::getRecipe)
                                                               .withProperty("recipeRevision", TiContainer::getRecipeRevision)
                                                               .withProperty("instruction", TiContainer::getOperatorInstruction)
                                                               .withProperty("headerattribute", TiContainer -> {
                                                                   return getHeaderAttribute(TiContainer);
                                                               });

        // Add dynamic properties
        for (String property : displayItems)
        {
            completeRenderer = completeRenderer.withProperty(property,
                                                             TiContainer -> TiContainer.getPropertyContainer().getValueAsString(property, ""));
        }

        return completeRenderer;
    }

    private String getHeaderAttribute(TiContainer tiContainer)
    {
        if (tiContainer.getPropertyContainer().getBoolean("IsColumnHeader", false))
        {
            return " padding-top: 4px; padding-bottom: 4px; font-weight: 500; font-size: 14px";
        }
        else
        {
            return "";
        }
    }

    protected NativeLabel createWipInstruction(String wipInstruction, TiContainer localContainer, boolean displayWipInstruction)
    {
        if (displayWipInstruction)
        {
            return UIUtils.createH3NativeLabel(PacAllI18n.localize(getClass(), wipInstruction, localContainer.getId()));
        }
        else
        {
            return UIUtils.createH3NativeLabel(PacAllI18n.localize(getClass(), I18N_LABEL_LOT_INFO, localContainer.getId()));
        }
    }

    private void addChildContainerItemToGrid(TiContainer mainContainer, List<TiContainer> containers)
    {
        List<Item> allItems = new ArrayList<>();

        ListDataProvider<Item> mainDataProvider = getDataProviderByWipFlag(mainContainer);
        allItems.addAll(mainDataProvider.getItems());

        for (TiContainer container : containers)
        {
            if (!container.getId().equals(mainContainer.getId()))
            {
                ListDataProvider<Item> childDataProvider = getDataProviderByWipFlag(container);
                Collection<Item> items = childDataProvider.getItems();
                allItems.addAll(items);
            }
        }

        ListDataProvider<Item> unifiedDataProvider = new ListDataProvider<>(allItems);
        itemGrid.setDataProvider(unifiedDataProvider);
    }

    private String getButtonAbortCaptionBasedOnWipOperation()
    {
        TiContainer container = getMainContainer();
        String wipFlag = container.getWIPFlag();
        String abortButtonCaption = PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.Abort.Label." + wipFlag);
        return abortButtonCaption;
    }

    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);

        Throwable rootCause = TiUtils.getExceptionRootCause(th);

        String message = rootCause.getMessage();
        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
    }

    protected FlexBoxLayout getActionLayout()
    {
        return actionLayout;
    }

    protected String[] getDisplayItem()
    {
        return PacConfig.getStringArrayProperty(PROPERTY_JOB_DETAIL, "", ",");
    }

    /**
     * Utility method to create a FormItem
     *
     * @param value        the value to show
     * @param label        the label
     * @param detailLayout the layout
     */
    private void createFormItem(String value, String label, FormLayout detailLayout)
    {
        if (value == null || value.startsWith("null"))
        {
            value = "";
        }
        TextField propertyValue = new TextField();
        propertyValue.setWidth("100%");
        propertyValue.setValue(value);
        propertyValue.setReadOnly(true);

        String propKey = PROPERTY_JOB_DETAIL_COMPONENT + label;
        detailLayout.addFormItem(propertyValue, PacAllI18n.localize(this.getClass(), propKey, label));
    }

    /**
     * Utility method to create a FormItem
     *
     * @param value        the value to show
     * @param label        the label
     * @param detailLayout the layout
     */
    private TextField createFormEditableItem(String value, String label, FormLayout detailLayout)
    {
        if (value == null || value.startsWith("null"))
        {
            value = "";
        }
        TextField propertyValue = new TextField();
        propertyValue.setWidth("100%");
        propertyValue.setValue(value);

        detailLayout.addFormItem(propertyValue, label);

        return propertyValue;
    }

    /**
     * Utility method to create a FormItem
     *
     * @param value        the value to show
     * @param detailLayout the layout
     */
    private void createFormItem(String value, FormLayout detailLayout)
    {
        if (value == null || value.startsWith("null"))
        {
            value = "";
        }
        TextField propertyValue = new TextField();
        propertyValue.setWidth("100%");
        propertyValue.setValue(value);
        propertyValue.setReadOnly(true);

        detailLayout.addFormItem(propertyValue, "");
    }

    /**
     * Utility method to create a FormItem without label for child container
     *
     * @param value        the value to show
     * @param detailLayout the layout
     */
    private void createFormItemWithoutLabel(String value, FormLayout detailLayout)
    {
        if (value == null || value.startsWith("null"))
        {
            value = "";
        }
        TextField propertyValue = new TextField();
        propertyValue.setWidth("100%");
        propertyValue.setValue(value);
        propertyValue.setReadOnly(true);

        detailLayout.add(propertyValue);
    }

    private void createFormItemWithComponent(TiContainer container, String label, FormLayout detailLayout)
    {
        HorizontalLayout panelLayout = new HorizontalLayout();
        panelLayout.setWidthFull();

        if (container.isItemProcessing())
        {
            createItemGrid(container, false, TiConfig.lockItemGrid());
            selectItemBasedOnSelectionFlag(container);
        }
        else if (container.isRequiredTrackInQty())
        {
            IntegerField numericField = new IntegerField();
            numericField.setWidthFull();
            if (container.getWIPDataServiceNameByWipFlag().equals("TrackInLot"))
            {
                if (TiConfig.isForceKeyInTrackOutQty() && container.getTrackOutQty() == -1) {
                    numericField.setValue(null);
                } else {
                    numericField.setValue(container.getTrackInQty());
                }
                if (!TiConfig.allowPartialTrackIn()) {
                    numericField.setReadOnly(true);
                }

                numericField.addValueChangeListener(event -> {
                    if (event.isFromClient())
                    {
                        Integer value = event.getValue();
                        if (value != null)
                        {
                            DomainObjects.access(() -> {
                                container.setTrackInQty(value);
                            });
                        }
                    }
                });
                numericField.addBlurListener(event -> {
                    if (event.isFromClient())
                    {
                        Integer value = event.getSource().getValue();
                        if (value != null)
                        {
                            DomainObjects.access(() -> {
                                container.setTrackInQty(value);
                            });
                        }
                    }
                });
            }
            else
            {
                if (TiConfig.isForceKeyInTrackOutQty() && container.getTrackOutQty() == -1) {
                    numericField.setValue(null);
                }
                else {
                    numericField.setValue(container.getTrackOutQty());
                }
                if (!TiConfig.allowPartialTrackOut()) {
                    numericField.setReadOnly(true);
                }

                trackOutQtyField = numericField;

                // Find Data Collection Item that is linked with TrackOut Qty
                String dataCollectionPlanName = container.getId() + "_" +
                        container.getPropertyContainer()
                                .getString("DataCollectionPlanName", "");

                if (super.getDomainObjectManager().
                        get(DataCollectionPlan.TYPE, dataCollectionPlanName)
                        instanceof DataCollectionPlan dataCollectionPlan) {
                    trackOutQtyItems = dataCollectionPlan.getDataCollectionItems(
                            item ->
                            item.getPropertyContainer()
                                    .getBoolean("isTrackOutQtyParm", false)
                        );
                } else {
                    trackOutQtyItems = Collections.emptyList();
                }

                // Register listener so WIP Data tab changes are reflected here in real time
                trackOutQtyItems.forEach(item -> item.addListener(trackOutQtyListener));

                numericField.addValueChangeListener(event -> {
                    if (event.isFromClient())
                    {
                        final Integer value = event.getValue();
                        final String stringValue;
                        if (value == null || value == -1) {
                            stringValue = null;
                        } else {
                            stringValue = Integer.toString(value);
                        }
                        DomainObjects.access(() -> {
                            if (value == null) {
                                container.setTrackOutQty(-1);
                                numericField.setValue(null);
                            } else {
                                container.setTrackOutQty(value);
                            }
                            // Update WIP Data Collection Item
                            trackOutQtyItems.forEach(item ->
                                item.getPropertyContainer()
                                    .setString("WipDataValue", stringValue));
                            });
                    }
                });

                numericField.addBlurListener(event -> {
                    if (event.isFromClient())
                    {
                        Integer value = event.getSource().getValue();
                        DomainObjects.access(() -> {
                            if (value == null) {
                                container.setTrackOutQty(-1);
                            } else {
                                container.setTrackOutQty(value);
                            }
                        });
                    }
                });
            }

            panelLayout.add(numericField);

            detailLayout.addFormItem(panelLayout, PacAllI18n.localize(this.getClass(), PROPERTY_JOB_DETAIL_COMPONENT + label, label));
        }
    }

    private String previousContainerId = "";

    private boolean shouldShowContainer(Item item)
    {
        DomainObject doParent = item.getDOParent();
        String currentContainerId = doParent.getId();
        boolean showContainer = !currentContainerId.equals(previousContainerId);
        previousContainerId = currentContainerId;
        return showContainer;
    }

    private void createItemGrid(TiContainer container, boolean isBatchProcessing, boolean lockItemGrid)
    {
        itemGrid = new Grid<>(Item.class, false);
        itemGrid.addThemeVariants(GridVariant.LUMO_COMPACT);
        itemGrid.setSizeFull();
        if (lockItemGrid)
        {
            itemGrid.setSelectionMode(Grid.SelectionMode.NONE);
        }
        else
        {
            itemGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        }

        if (isBatchProcessing)
        {
            //            itemGrid.addColumn(new ComponentRenderer<>(item -> {
            //                DomainObject doParent = item.getDOParent();
            //                boolean showContainer = shouldShowContainer(item);
            //
            //                Label containerLabel = new Label(showContainer ? doParent.getId() : "");
            //                return containerLabel;
            //            })).setHeader("Container").setAutoWidth(true);

            itemGrid.addColumn(item -> {
                DomainObject doParent = item.getDOParent();
                return doParent.getId();
            }).setHeader("Container").setAutoWidth(true);

            itemGrid.addColumn(Item::getId).setHeader("Item ID").setAutoWidth(true);
            if (!lockItemGrid)
            {
                itemGrid.addSelectionListener(event -> {
                    if (event.isFromClient())
                    {
                        Grid<Item> source = event.getSource();
                        _job.getContainers().forEach(childContainer -> {
                            childContainer.clearTrackInItemSelections();

                            for (Item selectedItem : source.getSelectedItems())
                            {
                                DomainObjects.access(() -> {
                                    new TiItemWrapper(selectedItem).setTrackInSelected(true);
                                });
                            }
                        });
                    }
                });
            }
        }
        else
        {
            itemGrid.addColumn(Item::getId).setHeader("Item ID").setAutoWidth(true);
            if (!lockItemGrid)
            {
                itemGrid.addSelectionListener(event -> {
                    if (event.isFromClient())
                    {
                        Grid<Item> source = event.getSource();
                        container.clearTrackInItemSelections();

                        for (Item selectedItem : source.getSelectedItems())
                        {
                            DomainObjects.access(() -> {
                                new TiItemWrapper(selectedItem).setTrackInSelected(true);
                            });
                        }
                    }
                });
            }

        }

        ListDataProvider<Item> dataProvider = getDataProviderByWipFlag(container);
        itemGrid.setDataProvider(dataProvider);

        // Set the initial items
        updateGridItems(itemGrid, dataProvider, new ArrayList<>(getItems(container)));

        // Create pagination buttons
        Button previousButton = new Button("Previous", event -> {
            if (currentPage > 0)
            {
                currentPage--;
                updateGridItems(itemGrid, dataProvider, new ArrayList<>(getItems(container)));
            }
        });
        previousButton.addThemeVariants(ButtonVariant.LUMO_SMALL);

        Button nextButton = new Button("Next", event -> {
            if ((currentPage + 1) * itemsPerPage < getItems(container).size())
            {
                currentPage++;
                updateGridItems(itemGrid, dataProvider, new ArrayList<>(getItems(container)));
            }
        });
        nextButton.addThemeVariants(ButtonVariant.LUMO_SMALL);

        if (getItems(container).size() <= itemsPerPage)
        {
            previousButton.setVisible(false);
            nextButton.setVisible(false);
        }
        else
        {
            previousButton.setVisible(true);
            nextButton.setVisible(true);
        }

        Div div = new Div(itemGrid);
        div.setHeightFull();
        div.getStyle().set("overflow", "auto");

        itemLayout = new FlexBoxLayout();
        itemLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        itemLayout.add(div, new HorizontalLayout(previousButton, nextButton));
    }

    private void selectItemBasedOnSelectionFlag(TiContainer container)
    {
        // Select all by default when there is no selection at all
        if (container.getTrackInSelection().size() == 0)
        {
            container.setAllTrackInItemSelection();
            container.getItems().forEach(it -> itemGrid.select(it));
        }
        else
        {
            container.getItems().forEach(it -> {
                if (new TiItemWrapper(it).isTrackInSelection())
                {
                    itemGrid.select(it);
                }
            });
        }
    }

    private List<Item> getItems(TiContainer container)
    {
        if (isTrackInOperation(container))
        {
            return container.getItems();
        }
        else
        {
            return container.getItems(new FilterDomainObject<Item>()
            {
                @Override
                public boolean select(Item object)
                {
                    boolean trackInSelection = new TiItemWrapper(object).isTrackInSelection();
                    return trackInSelection;
                }
            });
        }
    }

    private boolean isTrackInOperation(TiContainer container)
    {
        return container.getWIPDataServiceNameByWipFlag().equals("TrackInLot");
    }

    private static ListDataProvider<Item> getDataProviderByWipFlag(TiContainer container)
    {
        if (container.getWIPDataServiceNameByWipFlag().equals("TrackInLot"))
        {
            return new ListDataProvider<>(container.getItems());
        }
        else
        {
            return new ListDataProvider<>(container.getItems(new FilterDomainObject<Item>()
            {
                @Override
                public boolean select(Item object)
                {
                    boolean trackInSelection = new TiItemWrapper(object).isTrackInSelection();
                    return trackInSelection;
                }
            }));
        }
    }

    private void updateGridItems(Grid<Item> grid, ListDataProvider<Item> dataProvider, List<Item> allItems)
    {
        int start = currentPage * itemsPerPage;
        int end = Math.min(start + itemsPerPage, allItems.size());
        List<Item> pageItems = allItems.subList(start, end);
        dataProvider.getItems().clear();
        dataProvider.getItems().addAll(pageItems);
        dataProvider.refreshAll();
    }

    /**
     * Utility method to create a information item
     *
     * @param detailLayout the current detailLayout
     * @param container    the container
     */
    private void createItemInfo(FormLayout detailLayout, TiContainer container)
    {
        createFormItem(container.getId(), "Id", detailLayout);
        if (container.getWIPDataServiceNameByWipFlag().equals("TrackInLot") || container.getWIPDataServiceNameByWipFlag().equals("TrackOutLot"))
        {
            createFormItemWithComponent(container, "PartialProcessQuantity", detailLayout);
        }

        if (TiConfig.isSmsIntegrationEnabled()){
            createFormItem(container.getRecipe() /*+ ":" + container.getRecipeRevision()*/, "Recipe", detailLayout);
            Number qty = container.getQty();
            createFormItem(qty != null ? qty.toString() : "", "Qty", detailLayout);
        } else {
            createFormItem(container.getRecipe() + ":" + container.getRecipeRevision(), "Recipe", detailLayout);
            Number qty = container.getQty();
            Number qty2 = container.getQty2();
            createFormItem((qty != null ? qty : "") + " / " + (qty2 != null ? qty2 : ""), "Qty/Qty2", detailLayout);
        }

    }

    /**
     * Utility method to create a information item with label for child container
     *
     * @param detailLayout the current detailLayout
     * @param container    the container
     */
    private void createItemInfoWithoutLabel(FormLayout detailLayout, TiContainer container)
    {
        createFormItemWithoutLabel(container.getId(), detailLayout);
        if (container.getWIPDataServiceNameByWipFlag().equals("TrackInLot") || container.getWIPDataServiceNameByWipFlag().equals("TrackOutLot"))
        {
            //            createFormItemWithComponent(container, "", detailLayout);
        }
        Number qty = container.getQty();
        Number qty2 = container.getQty2();
        createFormItemWithoutLabel((qty != null ? qty : "") + " / " + (qty2 != null ? qty2 : ""), detailLayout);
        createFormItemWithoutLabel(container.getRecipe() + ":" + container.getRecipeRevision(), detailLayout);
    }

    @Override
    public String getTabLabelText()
    {
        return getWipOperation();
    }

    private String getWipOperation()
    {
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            localContainer = getMainContainer();
        }
        String wipFlag = localContainer.getWIPFlag();
        switch (wipFlag)
        {
            case "MoveIn":
                return "Move In";
            case "TrackIn":
                return "Track In";
            case "TrackOut":
                if (localContainer.isDOState(TiContainerState.ERROR))
                {
                    return "Start Machine";
                }
                else if (localContainer.isDOState(TiContainerState.START_READY))
                {
                    return "Waiting Lot Start";
                }
                else if (localContainer.isDOState(TiContainerState.PROCESSING))
                {
                    return "Waiting Lot Complete";
                }
                else
                {
                    return "Track Out";
                }
            case "MoveOut":
                return "Move Out";
            default:
                return "";
        }
    }

    private String getButtonWipOperation()
    {
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            localContainer = getMainContainer();
        }
        String wipFlag = localContainer.getWIPFlag();
        switch (wipFlag)
        {
            case "MoveIn":
                return "Move In";
            case "TrackIn":
                return "Track In";
            case "TrackOut":
                if (localContainer.isDOState(TiContainerState.ERROR))
                {
                    return "Start Machine";
                }
                else
                {
                    return "Track Out";
                }
            case "MoveOut":
                return "Move Out";
            default:
                return "";
        }
    }

    public boolean isHideTrackInButton()
    {
        return _hideTrackInButton;
    }

    public void setHideTrackInButton(boolean _hideTrackInButton)
    {
        this._hideTrackInButton = _hideTrackInButton;
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
        // Refresh from container on first attach
        if (trackOutQtyField != null) {
            _job.getMainContainer().ifPresent(container -> {
                Integer latestQty = container.getTrackOutQty();
                if (latestQty == -1) {
                    trackOutQtyField.setValue(null);
                } else {
                    trackOutQtyField.setValue(latestQty);
                }
            });
        }
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        // Break child->parent lambda-closure chains BEFORE super.onDetach().
        // Children registered via Vaadin's beforeClientResponse capture their
        // parent; removeAll() detaches them so pending client-response entries
        // in StateTree can be collected along with the page.
        try {
            getElement().removeAllChildren();
        } catch (Exception ignored) {
        }
        super.onDetach(detachEvent);
        cleanupPageResources();
        // Null large UI graph fields so the detached page's retained graph
        // (grids, listeners, data providers) is reachable only from local vars
        // and becomes eligible for GC immediately.
        mainLayout = null;
        itemGrid = null;
    }

    @Override
    public void cleanupPageResources() {
        try {
            trackOutQtyItems.forEach(item -> item.removeListener(trackOutQtyListener));
            trackOutQtyField = null;
            if (itemGrid != null) {
                // CRITICAL FIX: Clear old data provider items BEFORE replacement
                // This ensures listeners are properly unregistered, preventing memory accumulation
                try {
                    var oldProvider = itemGrid.getDataProvider();
                    if (oldProvider != null) {
                        clearDataProviderItems(oldProvider);
                    }
                } catch (Exception e) {
                    // Log but don't fail on cleanup
                }
                itemGrid.setDataProvider(new ListDataProvider<>(List.of()));
            }
        } catch (Exception ex) {
            // Log but don't fail on cleanup
        }
    }

    private void clearDataProviderItems(Object provider) throws Exception {
        if (provider == null) {
            return;
        }

        // Try direct cast for ListDataProvider (most common case)
        if (provider instanceof ListDataProvider) {
            try {
                ((ListDataProvider<?>) provider).getItems().clear();
                return;
            } catch (Exception e) {
                // Failed direct approach, try reflection
            }
        }

        // Try reflection-based approach for wrapped or other provider types
        try {
            Method getItemsMethod = provider.getClass().getMethod("getItems");
            Object items = getItemsMethod.invoke(provider);
            if (items instanceof Collection) {
                ((Collection<?>) items).clear();
                return;
            }
        } catch (NoSuchMethodException e) {
            // Provider doesn't have getItems() method
        } catch (Exception e) {
            // Failed reflection approach
        }

        // Try to unwrap ConfigurableFilterDataProvider or other decorator patterns
        try {
            Method getWrappedMethod = provider.getClass().getMethod("getDataProvider");
            Object wrappedProvider = getWrappedMethod.invoke(provider);
            if (wrappedProvider != null && wrappedProvider != provider) {
                clearDataProviderItems(wrappedProvider);
            }
        } catch (NoSuchMethodException e) {
            // Not a decorator provider
        } catch (Exception e) {
            // Failed unwrapping
        }
    }
}
