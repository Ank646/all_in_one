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

package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.dialog.DialogVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.HeaderRow;
import com.vaadin.flow.component.grid.editor.Editor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.provider.hierarchy.HierarchicalQuery;
import com.vaadin.flow.data.provider.hierarchy.TreeData;
import com.vaadin.flow.data.provider.hierarchy.TreeDataProvider;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import de.znt.ZModels.Event.ModelChangedEvent;
import de.znt.ZModels.Event.ModelChangedListener;
import de.znt.ZModels.ZModel;
import de.znt.ZTypes.ZString;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.Item;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.recipematrix.TiRecipeMatrixEntry;
import de.znt.pac.domainobject.recipematrix.TiRecipeMatrixManager;
import de.znt.pac.mapping.data.SchemaItem;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.ActionDialog;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.components.navigation.bar.TitleBar;
import de.znt.pac.uiflow.components.popup.WaferExchangerPacUIAction;
import de.znt.pac.uiflow.model.SplitItem;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;

import java.util.*;
import java.util.stream.Collectors;

@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiStartWaferExchangerPage.DEO_TRIGGER_CATEGORY, sortSequence = 6)
    })
public class TiStartWaferExchangerPage
    extends TiViewFrame
    implements ModelChangedListener
{

    public static final  String DEO_TRIGGER_CATEGORY                    = "WaferExchanger";
    private static final String DEO_TRIGGER_ID_QUERY_SELECTION_TYPE     = "QuerySelectionType";
    private static final String DEO_TRIGGER_ID_QUERY_ITEM_DETAIL        = "QueryItemDetail";
    private static final String DEO_TRIGGER_ID_START_WAFER_EXCHANGER    = "StartWaferExchanger";
    private static final String DEO_TRIGGER_ID_COMPLETE_WAFER_EXCHANGER = "CompleteWaferExchanger";
    private static final String DEO_TRIGGER_ID_CANCEL_WAFER_EXCHANGER   = "CancelWaferExchanger";
    public static final  String DEO_PARAMETER_PROCESS_JOB               = "ProcessJob";
    public static final  String DEO_PARAMETER_CONTAINER                 = "Container";
    public static final  String DEO_PARAMETER_SELECTION_TYPE            = "SelectionType";
    public static final  String DEO_PARAMETER_RESULT                    = "Result";
    public static final  String DEO_PARAMETER_OUTPUT_CARRIER            = "OutputCarrier";

    public static final String TI_START_WAFER_EXCHANGER_PAGE_START_WAFER_EXCHANGER_BUTTON = "TiStartWaferExchangerPage.StartWaferExchanger.Button";

    public static final String SELECTION_TYPE = "SelectionType";

    public static final String MAPPING_SCHEMA_WAFER_EXCHANGER_CARRIER_PLACE = "WaferExchangerCarrierPlace";
    public static final String MAPPING_SCHEMA_COMPONENT_CANISTER_TYPE_EVENT = "CanisterTypeEvent";
    public static final String MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE_EVENT = "CassetteTypeEvent";
    public static final String PAC_WIP_OPERATION = "WIPOperation";

    private final String CLASS_NAME = "start-wafer-exchanger";

    private FlexBoxLayout mainLayout;
    private TextField     carrier;
    private TextField     waferSize;
    private TextField     waferThickness;
    private TextField     wipOperation;
    private TextField     originalFactory;
    private TextField     recipe;

    private TextField        outputCarrier;
    private ComboBox<String> jobType;
    private ComboBox<String> selectionType;
    private ComboBox<String> canisterType;
    private ComboBox<String> foup1CassetteType;
    private ComboBox<String> foup2CassetteType;
    private ComboBox<String> waferSeparator;
    private TabSheet         tabSheet;
    protected Button           cancel;
    private Button           waferExchangerOperation;
    private Button           defineRecipeMatrix;

    WaferExchangerPacUIAction waferExchangerPacUIAction;

    TreeGrid<SplitItem>         treeGrid;
    TreeData<SplitItem>         treeData;
    TreeDataProvider<SplitItem> treeDataProvider;

    FlexBoxLayout actionLayout;

    private final TiProcessJob _job;

    public TiStartWaferExchangerPage(TiProcessJob job)
    {
        _job = job;
        setId(CLASS_NAME);
        setViewContent(createContent());
        populateUIFromData();

        if (!getContainer().isState(TiContainerState.INIT))
        {
            disableSortingJob();
            disableSelectionType();
            disableCanisterType();
            disableFoup1CassetteType();
            disableFoup2CassetteType();
            disableWaferSeperator();
            hideRecipeMatrixSelectionComponent();
            addButtons(getActionLayout());

            loadSplitDetailsFromPersistent();
        }
        registerActionListener();
        enablingOperationButton();

        waferExchangerPacUIAction = getUIModel().getDeoManager().getGlobalBindingParameter("WaferExchangerPacUIAction", WaferExchangerPacUIAction.class);
        waferExchangerPacUIAction.getActionModel().addModelChangedListener(this);
    }

    protected void enablingOperationButton()
    {
        boolean recipeSelected = recipe.getValue() != null && recipe.getValue().length() > 0;
        boolean selectionTypeSelected = false;
        if (selectionType.getValue() != null)
        {
            if (selectionType.getValue().toUpperCase().contains("MANUAL"))
            {
                boolean splitDetailExist = treeData.getRootItems().size() > 0;
                selectionTypeSelected = splitDetailExist;
            }
            else
            {
                selectionTypeSelected = true;
            }
        }
        waferExchangerOperation.setEnabled(recipeSelected && selectionTypeSelected);
    }

    protected void registerActionListener()
    {
        selectionType.addValueChangeListener(event -> {
            enablingOperationButton();
            if (event.isFromClient())
            {
                String value = event.getValue();
                if (value != null)
                {
                    queryItemDetail();

                    loadSplitDetailsFromPersistent(); // Load data to tree data
                }
                else
                {
                    treeData.clear(); // Remove all data from tree data
                }
                treeGrid.getDataProvider().refreshAll(); // Refresh tree data binding on UI

                DomainObjects.access(() -> {
                    getContainer().getPropertyContainer().setString(SELECTION_TYPE, value);
                });
            }
        });

        jobType.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                List<TiRecipeMatrixEntry> recipes = findRecipe();
                if (recipes.size() > 0)
                {
                    TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);
                    recipe.setValue(tiRecipeMatrixEntry.getRecipe());
                }
                else
                {
                    recipe.clear();
                }
            }
        });

        recipe.addValueChangeListener(event -> {
            enablingOperationButton();
            DomainObjects.access(() -> {
                getContainer().setRecipe(recipe.getValue());
            });
        });

        canisterType.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                List<TiRecipeMatrixEntry> recipes = findRecipe();
                if (recipes.size() > 0)
                {
                    TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);
                    recipe.setValue(tiRecipeMatrixEntry.getRecipe());
                }
                else
                {
                    recipe.clear();
                }
            }
        });

        foup1CassetteType.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                List<TiRecipeMatrixEntry> recipes = findRecipe();
                if (recipes.size() > 0)
                {
                    TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);
                    recipe.setValue(tiRecipeMatrixEntry.getRecipe());
                }
                else
                {
                    recipe.clear();
                }
            }
        });

        foup2CassetteType.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                List<TiRecipeMatrixEntry> recipes = findRecipe();
                if (recipes.size() > 0)
                {
                    TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);
                    recipe.setValue(tiRecipeMatrixEntry.getRecipe());
                }
                else
                {
                    recipe.clear();
                }
            }
        });

        waferSeparator.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                List<TiRecipeMatrixEntry> recipes = findRecipe();
                if (recipes.size() > 0)
                {
                    TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);
                    recipe.setValue(tiRecipeMatrixEntry.getRecipe());
                }
                else
                {
                    recipe.clear();
                }
            }
        });

        treeDataProvider.addDataProviderListener(event -> {
            enablingOperationButton();
        });

        cancel.addClickListener(event -> {
            ActionDialog dialog = ActionDialog.createWarn(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.AbortOperation.Label"), PacAllI18n.localize(TiWipBasePage.class, "TiWipBasePage.AbortContainer.Message", getContainer().getId()));
            dialog.hideReject();
            dialog.getConfirm().addClickListener(l -> {
                cancelWaferExchanger();
            });
            dialog.open();
        });
    }

    protected void populateUIFromData()
    {
        querySelectionType();

        Optional<TiContainer> mainContainer = _job.getMainContainer();
        if (mainContainer.isPresent())
        {
            TiContainer tiContainer = mainContainer.get();
            String carrierId = "";
            if (_job.getCarriers() != null && !_job.getCarriers().isEmpty())
            {
                carrierId = _job.getCarriers().get(0).getId();
            }
            String waferSizeProp = tiContainer.getPropertyContainer().getString("WaferSize", "");
            String tiWaferThicknessProp = tiContainer.getPropertyContainer().getString("TI_WaferThickness", "");
            String tiOriginalFactoryProp = tiContainer.getPropertyContainer().getString("TI_OriginalFactory", "");
            String stepProp = tiContainer.getStep();

            carrier.setValue(carrierId);
            waferSize.setValue(waferSizeProp);
            waferThickness.setValue(tiWaferThicknessProp);
            originalFactory.setValue(tiOriginalFactoryProp);
            wipOperation.setValue(stepProp);
        }

        List<String> jobTypeItems = new ArrayList<>();
        List<String> canisterTypeItems = new ArrayList<>();
        List<String> foup1CassetteTypeItems = new ArrayList<>();
        List<String> foup2CassetteTypeItems = new ArrayList<>();
        List<String> waferSeparatorItems = new ArrayList<>();

        for (TiRecipeMatrixEntry recipeMatrixEntry : getRecipeMatrixEntry())
        {
            String jType = recipeMatrixEntry.getJobType();
            if (jType != null && jType.length() > 0)
            {
                if (!jobTypeItems.contains(jType))
                {
                    jobTypeItems.add(jType);
                }
            }
            String cType = recipeMatrixEntry.getCanisterType();
            if (cType != null && cType.length() > 0)
            {
                if (!canisterTypeItems.contains(cType))
                {
                    canisterTypeItems.add(cType);
                }
            }
            String foup1CasType = recipeMatrixEntry.getFoup1CassetteType();
            if (foup1CasType != null && foup1CasType.length() > 0)
            {
                if (!foup1CassetteTypeItems.contains(foup1CasType))
                {
                    foup1CassetteTypeItems.add(foup1CasType);
                }
            }
            String foup2CasType = recipeMatrixEntry.getFoup2CassetteType();
            if (foup2CasType != null && foup2CasType.length() > 0)
            {
                if (!foup2CassetteTypeItems.contains(foup2CasType))
                {
                    foup2CassetteTypeItems.add(foup2CasType);
                }
            }
            String wSeparator = recipeMatrixEntry.getWaferSeparator();
            if (wSeparator != null && wSeparator.length() > 0)
            {
                if (!waferSeparatorItems.contains(wSeparator))
                {
                    waferSeparatorItems.add(wSeparator);
                }
            }
        }

        jobType.setItems(jobTypeItems);
        canisterType.setItems(canisterTypeItems);
        foup1CassetteType.setItems(foup1CassetteTypeItems);
        foup2CassetteType.setItems(foup2CassetteTypeItems);
        waferSeparator.setItems(waferSeparatorItems);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_QUERY_SELECTION_TYPE, sortSequence = 0,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_RESULT, type = List.class))
    public void querySelectionType()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

        try
        {
            List<String> result = (List<String>) getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_QUERY_SELECTION_TYPE, bindingParameters);
            result.add(PAC_WIP_OPERATION);
            selectionType.setItems(result);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_QUERY_ITEM_DETAIL, sortSequence = 1,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_SELECTION_TYPE, type = String.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_RESULT, type = List.class))
    public void queryItemDetail()
    {
        String value = selectionType.getValue();
        String selectionTypeItem = value.replace(" ", "").split("-")[0];

        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());
        bindingParameters.put(DEO_PARAMETER_SELECTION_TYPE, selectionTypeItem);

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_QUERY_ITEM_DETAIL, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_START_WAFER_EXCHANGER, sortSequence = 2,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_SELECTION_TYPE, type = String.class)
        })
    public void startWaferExchanger()
    {
        if (selectionType.getValue() == null)
        {
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), "Selection Type cannot be empty").open();
            return;
        }
        if (recipe.getValue() == null || recipe.getValue().length() == 0)
        {
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), "Recipe cannot be empty").open();
            return;
        }

        DomainObjects.access(() -> {
            getContainer().getPropertyContainer().setString("SelectionTypeId", (String) resolveSelectionTypeId((String) selectionType.getValue()));
        });

        String outputCarrierValue = outputCarrier.getValue() == null ? "" : outputCarrier.getValue();
        DomainObjects.access(() -> {
            getContainer().getPropertyContainer().setString("OutputCarrierId", outputCarrierValue);
        });
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());
        //        bindingParameters.put(DEO_PARAMETER_SELECTION_TYPE, resolveSelectionTypeId((String) selectionType.getValue()));

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_START_WAFER_EXCHANGER, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }

        displayInstructionDialog("load");
    }

    private void displayInstructionDialog(String action)
    {
        List<TiWaferExchangerInstructionPage.PortInfo> messageList = new ArrayList<>();

        String foup1CassetteTypeValue = foup1CassetteType.getValue();
        if (foup1CassetteTypeValue != null && foup1CassetteTypeValue.length() > 0)
        {
            TiWaferExchangerInstructionPage.PortInfo row = new TiWaferExchangerInstructionPage.PortInfo(messageList.size() + 1 + "", "Please " + action + " cassette '" + foup1CassetteTypeValue + "'", "Waiting");
            messageList.add(row);
        }

        String foup2CassetteTypeValue = foup2CassetteType.getValue();
        if (foup2CassetteTypeValue != null && foup2CassetteTypeValue.length() > 0)
        {
            TiWaferExchangerInstructionPage.PortInfo row = new TiWaferExchangerInstructionPage.PortInfo(messageList.size() + 1 + "", "Please " + action + " cassette '" + foup2CassetteTypeValue + "'", "Waiting");
            messageList.add(row);
        }

        String canisterTypeValue = canisterType.getValue();
        if (canisterTypeValue != null && canisterTypeValue.length() > 0)
        {
            TiWaferExchangerInstructionPage.PortInfo row = new TiWaferExchangerInstructionPage.PortInfo(messageList.size() + 1 + "", "Please " + action + " canister '" + canisterTypeValue + "'", "Waiting");
            messageList.add(row);
        }

        TiWaferExchangerInstructionPage tiWaferExchangerInstructionPage = new TiWaferExchangerInstructionPage(messageList, _job, getContainer(), action);
        tiWaferExchangerInstructionPage.open();
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_COMPLETE_WAFER_EXCHANGER, sortSequence = 4,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void completeWaferExchanger()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_COMPLETE_WAFER_EXCHANGER, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_CANCEL_WAFER_EXCHANGER, sortSequence = 5,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void cancelWaferExchanger()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_CANCEL_WAFER_EXCHANGER, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    private Object resolveSelectionTypeId(String value)
    {
        String[] split = value.replace(" ", "").split("-");
        return split[0];
    }

    public void hideRecipeMatrixSelectionComponent()
    {
        String recipeId = getContainer().getRecipe();
        TiRecipeMatrixManager recipeMatrixManager = getUIModel().getDeoManager().getGlobalBindingParameter(TiRecipeMatrixManager.class);
        List<TiRecipeMatrixEntry> recipes = recipeMatrixManager.getTiRecipeMatrixEntries(new FilterDomainObject<TiRecipeMatrixEntry>()
        {
            @Override
            public boolean select(TiRecipeMatrixEntry object)
            {
                if (isMatch(object.getRecipe(), recipeId))
                {
                    return true;
                }
                return false;
            }
        });

        if (recipes.size() > 0)
        {
            TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);

            String waferSeparator1 = tiRecipeMatrixEntry.getWaferSeparator();
            if (waferSeparator1 != null && waferSeparator1.length() > 0)
            {
                waferSeparator.setValue(waferSeparator1);
            }

            String foup1CassetteType1 = tiRecipeMatrixEntry.getFoup1CassetteType();
            if (foup1CassetteType1 != null && foup1CassetteType1.length() > 0)
            {
                foup1CassetteType.setValue(foup1CassetteType1);
            }

            String foup2CassetteType1 = tiRecipeMatrixEntry.getFoup2CassetteType();
            if (foup2CassetteType1 != null && foup2CassetteType1.length() > 0)
            {
                foup2CassetteType.setValue(foup2CassetteType1);
            }

            String canisterType1 = tiRecipeMatrixEntry.getCanisterType();
            if (canisterType1 != null && canisterType1.length() > 0)
            {
                canisterType.setValue(canisterType1);
            }

            String jobType1 = tiRecipeMatrixEntry.getJobType();
            if (jobType1 != null && jobType1.length() > 0)
            {
                jobType.setValue(jobType1);
            }

            recipe.setValue(tiRecipeMatrixEntry.getRecipe());
        }

        String selectionTypeItem = getContainer().getPropertyContainer().getString(SELECTION_TYPE, "");
        selectionType.setEnabled(false);
        selectionType.setItems(Arrays.copyOf(new String[] {selectionTypeItem}, 1));
        selectionType.setValue(selectionTypeItem);

        Grid.Column actionColumn = (Grid.Column) getTreeGrid().getColumns().get(getTreeGrid().getColumns().size() - 1);
        actionColumn.setVisible(false);

        //        enablingOperationButton();
    }

    private List<TiRecipeMatrixEntry> getRecipeMatrixEntry()
    {
        String propWaferSize = getContainer().getWaferSize();
        String propTiWaferThickness = getContainer().getTiWaferThickness();
        String propTiOriginalFactory = getContainer().getTiOriginalFactory();

        TiRecipeMatrixManager recipeMatrixManager = getUIModel().getDeoManager().getGlobalBindingParameter(TiRecipeMatrixManager.class);
        List<TiRecipeMatrixEntry> recipes = recipeMatrixManager.getTiRecipeMatrixEntries(new FilterDomainObject<TiRecipeMatrixEntry>()
        {
            @Override
            public boolean select(TiRecipeMatrixEntry object)
            {
                if (isMatch(object.getWaferSize(), propWaferSize) &&
                    isWaferThicknessInRange(object.getWaferThickness(), propTiWaferThickness) &&
                    isFactoryMatch(object.getOriginalFactory(), propTiOriginalFactory))
                {
                    return true;
                }

                return false;
            }
        });

        return recipes;
    }

    private List<TiRecipeMatrixEntry> findRecipe()
    {
        filterComboBoxes();

        TiRecipeMatrixManager recipeMatrixManager = getUIModel().getDeoManager().getGlobalBindingParameter(TiRecipeMatrixManager.class);
        List<TiRecipeMatrixEntry> recipes = recipeMatrixManager.getTiRecipeMatrixEntries(new FilterDomainObject<TiRecipeMatrixEntry>()
        {
            @Override
            public boolean select(TiRecipeMatrixEntry object)
            {
                if (isMatch(object.getJobType(), jobType.getValue()) &&
                    isMatch(object.getCanisterType(), canisterType.getValue()) &&
                    isMatch(object.getFoup1CassetteType(), foup1CassetteType.getValue()) &&
                    isMatch(object.getFoup2CassetteType(), foup2CassetteType.getValue()) &&
                    isMatch(object.getWaferSeparator(), waferSeparator.getValue()) &&
                    isMatch(object.getWaferSize(), waferSize.getValue()) &&
                    isWaferThicknessInRange(object.getWaferThickness(), waferThickness.getValue()) &&
                    isFactoryMatch(object.getOriginalFactory(), originalFactory.getValue()))
                {
                    return true;
                }
                return false;
            }
        });

        return recipes;
    }

    private void filterComboBoxes()
    {
        String selectedJobType = jobType.getValue();
        String selectedCanisterType = canisterType.getValue();
        String selectedFoup1CassetteType = foup1CassetteType.getValue();
        String selectedFoup2CassetteType = foup2CassetteType.getValue();
        String selectedWaferSeparator = waferSeparator.getValue();

        List<TiRecipeMatrixEntry> recipeMatrixEntry = getRecipeMatrixEntry();
        List<TiRecipeMatrixEntry> filteredList = recipeMatrixEntry.stream()
                                                                  .filter(entry -> {
                                                                      if (selectedJobType == null)
                                                                      {
                                                                          return true;
                                                                      }
                                                                      else
                                                                      {
                                                                          String jobType1 = entry.getJobType();
                                                                          if (jobType1 != null)
                                                                          {
                                                                              return selectedJobType.equals(jobType1);
                                                                          }
                                                                      }

                                                                      return false;
                                                                  })
                                                                  .filter(entry -> {
                                                                      if (selectedCanisterType == null)
                                                                      {
                                                                          return true;
                                                                      }
                                                                      else
                                                                      {
                                                                          String canisterType1 = entry.getCanisterType();
                                                                          if (canisterType1 != null)
                                                                          {
                                                                              return selectedCanisterType.equals(canisterType1);
                                                                          }
                                                                      }

                                                                      return false;
                                                                  })
                                                                  .filter(entry -> {
                                                                      if (selectedFoup1CassetteType == null)
                                                                      {
                                                                          return true;
                                                                      }
                                                                      else
                                                                      {
                                                                          String foup1CassetteType1 = entry.getFoup1CassetteType();
                                                                          if (foup1CassetteType1 != null)
                                                                          {
                                                                              return selectedFoup1CassetteType.equals(foup1CassetteType1);
                                                                          }
                                                                      }

                                                                      return false;
                                                                  })
                                                                  .filter(entry -> {
                                                                      if (selectedFoup2CassetteType == null)
                                                                      {
                                                                          return true;
                                                                      }
                                                                      else
                                                                      {
                                                                          String foup2CassetteType1 = entry.getFoup2CassetteType();
                                                                          if (foup2CassetteType1 != null)
                                                                          {
                                                                              return selectedFoup2CassetteType.equals(foup2CassetteType1);
                                                                          }
                                                                      }

                                                                      return false;
                                                                  })
                                                                  .filter(entry -> {
                                                                      if (selectedWaferSeparator == null)
                                                                      {
                                                                          return true;
                                                                      }
                                                                      else
                                                                      {
                                                                          String waferSeparator1 = entry.getWaferSeparator();
                                                                          if (waferSeparator1 != null)
                                                                          {
                                                                              return selectedWaferSeparator.equals(waferSeparator1);
                                                                          }
                                                                      }

                                                                      return false;
                                                                  })
                                                                  .collect(Collectors.toList());

        List<String> collect = filteredList.stream().map(TiRecipeMatrixEntry::getJobType).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        jobType.setItems(collect);
        jobType.setValue(selectedJobType != null ? selectedJobType : null);
        jobType.setEnabled(collect.size() != 0);
        List<String> collect1 = filteredList.stream().map(TiRecipeMatrixEntry::getCanisterType).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        canisterType.setItems(collect1);
        canisterType.setValue(selectedCanisterType != null ? selectedCanisterType : null);
        canisterType.setEnabled(collect1.size() != 0);
        List<String> collect2 = filteredList.stream().map(TiRecipeMatrixEntry::getFoup1CassetteType).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        foup1CassetteType.setItems(collect2);
        foup1CassetteType.setValue(selectedFoup1CassetteType != null ? selectedFoup1CassetteType : null);
        foup1CassetteType.setEnabled(collect2.size() != 0);
        List<String> collect3 = filteredList.stream().map(TiRecipeMatrixEntry::getFoup2CassetteType).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        foup2CassetteType.setItems(collect3);
        foup2CassetteType.setValue(selectedFoup2CassetteType != null ? selectedFoup2CassetteType : null);
        foup2CassetteType.setEnabled(collect3.size() != 0);
        List<String> collect4 = filteredList.stream().map(TiRecipeMatrixEntry::getWaferSeparator).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        waferSeparator.setItems(collect4);
        waferSeparator.setValue(selectedWaferSeparator != null ? selectedWaferSeparator : null);
        waferSeparator.setEnabled(collect4.size() != 0);
    }

    private boolean isWaferThicknessInRange(String range, String value)
    {
        if (range == null || range.length() == 0)
        {
            return true;
        }

        if (value == null || value.length() == 0)
        {
            return false;
        }

        try
        {
            float waferSize = Float.parseFloat(value.trim());

            if (range.contains("-"))
            {
                String[] parts = range.split("-");
                float minSize = Float.parseFloat(parts[0].trim());
                float maxSize = Float.parseFloat(parts[1].trim());

                return waferSize >= minSize && waferSize <= maxSize;
            }
            else
            {
                return Integer.parseInt(range.trim()) == waferSize;
            }
        }
        catch (NumberFormatException e)
        {
            e.printStackTrace();
            return false;
        }
    }

    private boolean isFactoryMatch(String stringValue, String anotherStringValue)
    {
        if (anotherStringValue == null || anotherStringValue.length() == 0)
        {
            return true;
        }

        if (stringValue != null && stringValue.length() > 0)
        {
            return stringValue.equals(anotherStringValue);
        }

        return stringValue == null || stringValue.length() == 0;
    }

    private boolean isMatch(String stringValue, String anotherStringValue)
    {
        if (stringValue == null || stringValue.length() == 0)
        {
            if (anotherStringValue == null || anotherStringValue.length() == 0)
            {
                return true;
            }
        }
        else
        {
            if (anotherStringValue == null || anotherStringValue.length() == 0)
            {
                return false;
            }

            return stringValue.equals(anotherStringValue);
        }

        return false;
    }

    private boolean isMatch(String stringValue, ComboBox<SchemaItem> comboBox)
    {
        SchemaItem value = comboBox.getValue();
        if (stringValue == null)
        {
            if (value == null)
            {
                return true;
            }
            else if (value.getName().length() == 0)
            {
                return true;
            }
        }
        else
        {
            if (value == null)
            {
                return false;
            }

            return stringValue.equals(value.getName());
        }

        return false;
    }

    private Component createContent()
    {
        initComponents();
        updateTabSheet(false);

        FormLayout.FormItem carrier1 = createFormItem(carrier, PacAllI18n.localize("TiStartWaferExchangerPage.Carrier.Label"));
        FormLayout.FormItem waferSize1 = createFormItem(waferSize, PacAllI18n.localize("TiStartWaferExchangerPage.WaferSize.Label"));
        FormLayout.FormItem waferThickness1 = createFormItem(waferThickness, PacAllI18n.localize("TiStartWaferExchangerPage.WaferThickness.Label"));
        FormLayout.FormItem wipOperation1 = createFormItem(wipOperation, PacAllI18n.localize("TiStartWaferExchangerPage.WipOperation.Label"));
        FormLayout.FormItem originalFactory1 = createFormItem(originalFactory, PacAllI18n.localize("TiStartWaferExchangerPage.OriginalFactory.Label"));
        FormLayout.FormItem recipe1 = createFormItem(recipe, PacAllI18n.localize("CommonUiPage.Recipe.Grid.Header"));
        recipe1.add(defineRecipeMatrix);
        FormLayout.FormItem sortingJob1 = createFormItem(jobType, PacAllI18n.localize("TiStartWaferExchangerPage.Job.Label"));
        FormLayout.FormItem selectionType1 = createFormItem(selectionType, PacAllI18n.localize("TiStartWaferExchangerPage.SelectionType.Label"));
        FormLayout.FormItem canisterType1 = createFormItem(canisterType, PacAllI18n.localize("TiStartWaferExchangerPage.CanisterType.Label"));
        FormLayout.FormItem foup1CassetteType1 = createFormItem(foup1CassetteType, PacAllI18n.localize("TiStartWaferExchangerPage.Foup1CassetteType.Label"));
        FormLayout.FormItem foup2CassetteType1 = createFormItem(foup2CassetteType, PacAllI18n.localize("TiStartWaferExchangerPage.Foup2CassetteType.Label"));
        FormLayout.FormItem waferSeparator1 = createFormItem(waferSeparator, PacAllI18n.localize("TiStartWaferExchangerPage.WaferSeparator.Label"));
        FormLayout.FormItem outputCarrier1 = createFormItem(outputCarrier, PacAllI18n.localize("TiStartWaferExchangerPage.OutputCarrier.Label"));

        FormLayout formLayout = new FormLayout();
        formLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0px", 2));
        formLayout.add(carrier1);
        formLayout.add(waferSize1);
        formLayout.add(waferThickness1);
        formLayout.add(wipOperation1);
        formLayout.add(originalFactory1);
        formLayout.add(selectionType1);
        formLayout.add(sortingJob1);
        formLayout.add(canisterType1);
        formLayout.add(foup1CassetteType1);
        formLayout.add(foup2CassetteType1);
        formLayout.add(waferSeparator1);
        formLayout.add(recipe1);
        formLayout.add(outputCarrier1);

        VerticalLayout spacer = new VerticalLayout();
        spacer.setWidth("100%");
        spacer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        spacer.setPadding(false);

        FlexBoxLayout inputLayout = new FlexBoxLayout();
        inputLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        inputLayout.add(formLayout, spacer);

        actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        //        actionLayout.setMargin(Top.L);
        addButtons(actionLayout);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.add(inputLayout, tabSheet, actionLayout);

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        //        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.add(detailLayout);
        return mainLayout;
    }

    public void addButtons(FlexBoxLayout actionLayout)
    {
        actionLayout.add(waferExchangerOperation);

        if (!getContainer().isState(TiContainerState.INIT))
        {
            cancel.setVisible(true);
//            cancel.addClickListener(event -> {
//                cancelWaferExchanger();
//            });

            actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            actionLayout.add(cancel, waferExchangerOperation);
        }
    }

    public FlexBoxLayout getActionLayout()
    {
        return actionLayout;
    }

    protected void updateTabSheet(boolean readOnly)
    {
        treeData = new TreeData<>();
        treeDataProvider = new TreeDataProvider<>(treeData);

        treeGrid = new TreeGrid<>();
        //        treeGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        treeGrid.setAllRowsVisible(true);
        treeGrid.addThemeVariants(GridVariant.LUMO_COMPACT);
        treeGrid.setPageSize(25);
        treeGrid.setDataProvider(treeDataProvider);

        treeGrid.addHierarchyColumn(SplitItem::getSplitSequence).setHeader("Split Sequence");
        Grid.Column<SplitItem> scheduleDataColumn = treeGrid.addColumn(SplitItem::getScheduleData).setHeader("Schedule Data");
        Grid.Column<SplitItem> toLotIdColumn = treeGrid.addColumn(SplitItem::getToLotId).setHeader("To Lot Id");
        Grid.Column<SplitItem> toCarrierColumn = treeGrid.addColumn(SplitItem::getToCarrier).setHeader("To Carrier");
        Grid.Column<SplitItem> idColumn = treeGrid.addColumn(SplitItem::getId).setHeader("ID");

        Editor<SplitItem> editor = treeGrid.getEditor();
        Binder<SplitItem> binder = new Binder<>(SplitItem.class);
        editor.setBinder(binder);
        editor.setBuffered(true);

        TextField scheduleDataField = new TextField();
        scheduleDataField.setWidthFull();
        binder.bind(scheduleDataField, SplitItem::getScheduleData, SplitItem::setScheduleData);
        scheduleDataColumn.setEditorComponent(scheduleDataField);

        Grid.Column<SplitItem> actionColumn = treeGrid.addColumn(
            new ComponentRenderer<>(splitDetail -> {
                HorizontalLayout actions = new HorizontalLayout();

                if (splitDetail.getChildWafers() != null && splitDetail.getChildWafers().size() > 0)
                {
                    Button editButton = new Button(VaadinIcon.EDIT.create());
                    editButton.addClickListener(event -> {
                        if (event.isFromClient())
                        {
                            // In case, user press edit on next row, then PAC should force save the current editing
                            if (editor.isOpen())
                            {
                                editor.save();
                            }

                            editor.editItem(splitDetail);
                        }
                    });
                    editButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY);

                    actions.add(editButton);
                }

                Button deleteButton = new Button(VaadinIcon.TRASH.create());
                deleteButton.addClickListener(event -> {
                    if (splitDetail.getChildWafers() != null && splitDetail.getChildWafers().size() > 0) // Parent object
                    {
                        for (SplitItem childWafer : splitDetail.getChildWafers())
                        {
                            String itemId = childWafer.getSplitSequence(); // This is item id for child
                            Optional<Item> itemById = getContainer().getItemById(itemId);
                            if (itemById.isPresent())
                            {
                                Item item = itemById.get();
                                DomainObjects.access(() -> item.getPropertyContainer().removeProperty("SplitID"));
                            }
                        }

                        String[] splits = getContainer().getPropertyContainer().getStringArray("Splits", new String[0]);
                        List<String> newSplits = new ArrayList();
                        List<String> removePropList = new ArrayList();
                        for (int i = 0; i < splits.length; i++)
                        {
                            String split = splits[i];
                            String splitD = getContainer().getPropertyContainer().getString(split, "");
                            String[] s = splitD.split(",");
                            if (s[0].equals(splitDetail.getId()))
                            {
                                removePropList.add(split);
                            }
                            else
                            {
                                newSplits.add(split);
                            }
                        }
                        if (removePropList.size() > 0)
                        {
                            removePropList.forEach(it -> {
                                DomainObjects.access(() -> {
                                    getContainer().getPropertyContainer().removeProperty(it);

                                    if (newSplits.size() == 0)
                                    {
                                        getContainer().getPropertyContainer().removeProperty("Splits");
                                    }
                                    else
                                    {
                                        getContainer().getPropertyContainer().setStringArray("Splits", newSplits.toArray(new String[0]));
                                    }
                                });
                            });
                        }
                    }
                    else
                    {
                        String itemId = splitDetail.getSplitSequence(); // This is item id for child
                        Optional<Item> itemById = getContainer().getItemById(itemId);
                        if (itemById.isPresent())
                        {
                            Item item = itemById.get();
                            DomainObjects.access(() -> item.getPropertyContainer().removeProperty("SplitID"));
                        }
                    }

                    treeData.removeItem(splitDetail);
                    treeGrid.getDataProvider().refreshAll();
                });
                deleteButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);

                actions.add(deleteButton);
                return actions;
            })
        ).setHeader(createHeaderButtons(binder, editor, scheduleDataField));

        Button saveButton = new Button(VaadinIcon.CHECK.create(), e -> editor.save());
        saveButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        HorizontalLayout actions = new HorizontalLayout(saveButton);
        actions.setPadding(false);
        actions.setMargin(false);
        actionColumn.setEditorComponent(actions);

        TextField toLotIdField = new TextField();
        toLotIdField.setWidthFull();
        binder.bind(toLotIdField, SplitItem::getToLotId, SplitItem::setToLotId);
        toLotIdColumn.setEditorComponent(toLotIdField);

        TextField toCarrierField = new TextField();
        toCarrierField.setWidthFull();
        binder.bind(toCarrierField, SplitItem::getToCarrier, SplitItem::setToCarrier);
        toCarrierColumn.setEditorComponent(toCarrierField);

        treeGrid.getEditor().addSaveListener(event -> {
            SplitItem splitItem = event.getItem();
            String[] splits = getContainer().getPropertyContainer().getStringArray("Splits", new String[0]);
            for (int i = 0; i < splits.length; i++)
            {
                String propString = splits[i];
                String split = getContainer().getPropertyContainer().getString(propString, "");
                String[] s = split.split(",");
                if (s[0].equals(splitItem.getId()))
                {
                    DomainObjects.access(() -> getContainer().getPropertyContainer().setString(propString, splitItem.toString()));
                }
            }

            treeDataProvider.refreshItem(splitItem);
        });

        HeaderRow headerRow = treeGrid.getHeaderRows().get(0);
        headerRow.getCell(actionColumn).setComponent(createHeaderButtons(binder, editor, scheduleDataField));

        VerticalLayout layout = new VerticalLayout(treeGrid);
        layout.setPadding(false);
        tabSheet.add("Split Details", layout);

        //loadSplitDetailsFromPersistent();
    }

    private HorizontalLayout createHeaderButtons(Binder<SplitItem> binder, Editor<SplitItem> editor, TextField scheduleDataField)
    {
        HorizontalLayout headerLayout = new HorizontalLayout();

        Button addButton = new Button(VaadinIcon.PLUS.create());
        addButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_SUCCESS);
        addButton.addClickListener(event -> {
            openSelectionDialog(binder, editor, scheduleDataField);
        });

        headerLayout.add(addButton);
        return headerLayout;
    }

    private void openSelectionDialog(Binder<SplitItem> binder, Editor<SplitItem> editor, TextField scheduleDataField)
    {
        Dialog selectionDialog = new Dialog();
        Button closeButton = new Button(VaadinIcon.CLOSE.create(), evt -> selectionDialog.close());
        closeButton.getStyle().set("color", "white");
        closeButton.getStyle().set("margin-left", "auto");
        closeButton.getStyle().set("margin", "0").set("padding", "0");

        TitleBar titleBar = new TitleBar("Select Item(s)");
        titleBar.setWidthFull();
        titleBar.getStyle().set("flex-shrink", "0");
        UIUtils.setTheme("zTheme", titleBar);

        Grid<Item> selectionGrid = new Grid<>(Item.class, false);
        selectionGrid.setItems(getSelectableItems());
        selectionGrid.setSelectionMode(Grid.SelectionMode.MULTI);

        selectionGrid.addColumn(Item::getScribeId).setHeader("Item Id");
        selectionGrid.addColumn(Item::getItemNumber).setHeader("Item Number");

        Button okButton = new Button("OK", event -> {
            if (event.isFromClient())
            {
                Set<Item> selectedItems = selectionGrid.getSelectedItems();
                if (selectedItems.size() > 0)
                {
                    SplitItem newSplit = addSplit(binder, selectedItems);
                    treeGrid.expand(newSplit);
                    editor.editItem(newSplit);
                    scheduleDataField.focus();
                }
                selectionDialog.close();
            }
        });
        okButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        FlexBoxLayout container = (FlexBoxLayout) titleBar.getComponentAt(0);
        container.add(closeButton);

        this.getStyle().set("overflow", "auto");
        Div mainLayout = new Div(titleBar, selectionGrid);
        mainLayout.setSizeFull();
        mainLayout.getStyle().set("display", "flex");
        mainLayout.getStyle().set("flex-direction", "column");

        selectionDialog.getFooter().add(okButton);
        selectionDialog.add(mainLayout);
        selectionDialog.setWidth("30%");
        selectionDialog.setModal(true);
        selectionDialog.setResizable(true);
        selectionDialog.setDraggable(true);
        selectionDialog.setCloseOnOutsideClick(false);
        selectionDialog.addThemeVariants(DialogVariant.LUMO_NO_PADDING);
        selectionDialog.open();
    }

    private List<Item> getSelectableItems()
    {
        List<Item> items = getContainer().getItems(new FilterDomainObject<Item>()
        {
            @Override
            public boolean select(Item object)
            {
                String splitId = object.getPropertyContainer().getString("SplitID", "");
                return (splitId.length() == 0);
            }
        });
        return items;
    }

    private void removeSelectedSplits()
    {
    }

    private void removeSplit(SplitItem splitDetail)
    {
        treeGrid.getDataProvider().refreshAll();
    }

    private void loadSplitDetailsFromPersistent()
    {
        String[] splits = getContainer().getPropertyContainer().getStringArray("Splits", new String[0]);
        for (int i = 0; i < splits.length; i++)
        {
            String splitDetail = splits[i];
            String splitDetails = getContainer().getPropertyContainer().getString(splitDetail, "");
            if (splitDetails.length() > 0)
            {
                String[] split = splitDetails.split(",");
                String id = split[0].trim();
                String splitSequence = split[1].trim();
                String scheduleData = split[2].trim();
                String toLotId = split[3].trim();
                String toCarrier = split[4].trim();

                SplitItem item = new SplitItem(id, splitSequence, scheduleData, toLotId, toCarrier);
                List<SplitItem> wafers = new ArrayList<>();
                getContainer().getItems(new FilterDomainObject<Item>()
                {
                    @Override
                    public boolean select(Item object)
                    {
                        return object.getPropertyContainer().getString("SplitID", "").equals(id);
                    }
                }).forEach(item1 -> {
                    wafers.add(new SplitItem("", item1.getScribeId(), item1.getId()));
                });

                item.setChildWafers(wafers);
                treeData.addItem(null, item);
                treeData.addItems(item, wafers);
            }
        }
    }

    private SplitItem addSplit(Binder<SplitItem> editor, Set<Item> selectedItems)
    {
        int rootItemCount = treeGrid.getDataProvider().size(new HierarchicalQuery<>(null, null));
        String newSplitId = rootItemCount + ""; //String.format("%06d", rootItemCount);

        SplitItem newSplit = new SplitItem(newSplitId, (rootItemCount + 1) + "", "", "", "");

        List<SplitItem> wafers = new ArrayList<>();
        selectedItems.forEach(item -> {
            SplitItem newWafer = new SplitItem("", item.getScribeId(), item.getId());
            wafers.add(newWafer);

            DomainObjects.access(() -> {
                item.getPropertyContainer().setString("SplitID", newSplitId);
            });
        });

        String[] splits = getContainer().getPropertyContainer().getStringArray("Splits", new String[0]);
        List<String> list = new ArrayList<>();
        for (int i = 0; i < splits.length; i++)
        {
            list.add(splits[i]);
        }
        list.add("SplitDetail." + (rootItemCount + 1));

        splits = list.toArray(new String[list.size()]);
        String[] finalSplits = splits;
        DomainObjects.access(() -> {
            getContainer().getPropertyContainer().setStringArray("Splits", finalSplits);
            getContainer().getPropertyContainer().setString("SplitDetail." + (rootItemCount + 1), newSplit.toString());
        });

        wafers.sort(Comparator.comparing(SplitItem::getSplitSequence));
        newSplit.setChildWafers(wafers);
        treeData.addItem(null, newSplit);
        treeData.addItems(newSplit, wafers);

        treeDataProvider.refreshAll();

        return newSplit;
    }

    private void initComponents()
    {
        carrier = createReadOnlyTextField(carrier);
        waferSize = createReadOnlyTextField(waferSize);
        waferThickness = createReadOnlyTextField(waferThickness);
        wipOperation = createReadOnlyTextField(wipOperation);
        originalFactory = createReadOnlyTextField(originalFactory);
        recipe = createReadOnlyTextField(recipe);
        outputCarrier = new TextField();
        outputCarrier.setWidth("100%");

        jobType = new ComboBox();
        jobType.setClearButtonVisible(true);
        selectionType = new ComboBox();
        selectionType.setClearButtonVisible(true);
        canisterType = new ComboBox();
        canisterType.setClearButtonVisible(true);
        foup1CassetteType = new ComboBox();
        foup1CassetteType.setClearButtonVisible(true);
        foup2CassetteType = new ComboBox();
        foup2CassetteType.setClearButtonVisible(true);
        waferSeparator = new ComboBox();
        waferSeparator.setClearButtonVisible(true);

        tabSheet = new TabSheet();
        tabSheet.getStyle().set("padding-top", "var(--lumo-space-m)");

        defineRecipeMatrix = UIUtils.createSuccessButton(VaadinIcon.TABLE);
        defineRecipeMatrix.setTooltipText("Define recipe matrix");
        defineRecipeMatrix.addClickListener(event -> {
            TiWaferExchangerRecipeMatrixPage recipeMatrixPage = new TiWaferExchangerRecipeMatrixPage();
            recipeMatrixPage.open();
        });
        defineRecipeMatrix.setVisible(false);

        changeWaferExchangerOperation(PacAllI18n.localize("TiStartWaferExchangerPage.StartWaferExchanger.Button"));
        cancel = UIUtils.createPrimaryButton(PacAllI18n.localize("TiStartWaferExchangerPage.Cancel.Button"));
        cancel.setVisible(false);
    }

    public TreeGrid getTreeGrid()
    {
        return treeGrid;
    }

    public Button getCancelButton()
    {
        return cancel;
    }

    public Button getWaferExchangerOperation()
    {
        return waferExchangerOperation;
    }

    private TextField createReadOnlyTextField(TextField textField)
    {
        textField = new TextField();
        textField.setWidth("100%");
        textField.setReadOnly(true);
        return textField;
    }

    private FormLayout.FormItem createFormItem(Component component, String labelText)
    {
        FormLayout layout = new FormLayout();
        FormLayout.FormItem item = layout.addFormItem(component, labelText);
        item.getElement().getStyle().set("--vaadin-form-item-label-width", "8.5em");
        return item;
    }

    protected void changeWaferExchangerOperation(String operation)
    {
        waferExchangerOperation = UIUtils.createPrimaryButton(operation);
        waferExchangerOperation.addClickListener(event -> {
            if (waferExchangerOperation.getText().equals(PacAllI18n.localize(TI_START_WAFER_EXCHANGER_PAGE_START_WAFER_EXCHANGER_BUTTON)))
            {
                startWaferExchanger();
            }
            else
            {
                completeWaferExchanger();
            }
        });
    }

    protected void disableSelectionType()
    {
        selectionType.setReadOnly(true);
    }

    protected void disableSortingJob()
    {
        jobType.setReadOnly(true);
    }

    protected void disableCanisterType()
    {
        canisterType.setReadOnly(true);
    }

    protected void disableFoup1CassetteType()
    {
        foup1CassetteType.setReadOnly(true);
    }

    protected void disableFoup2CassetteType()
    {
        foup2CassetteType.setReadOnly(true);
    }

    protected void disableWaferSeperator()
    {
        waferSeparator.setReadOnly(true);
    }

    public static TiStartWaferExchangerPage createTiStartWaferExchangerPage(TiProcessJob job)
    {
        return new TiStartWaferExchangerPage(job);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize("TiStartWaferExchangerPage.Tab.Label");
    }

    public TiContainer getContainer()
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

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        cleanupModelChangedListeners();
    }

    private void cleanupModelChangedListeners()
    {
        // Idempotent: cleanup can be called from both onDetach() and the
        // session-destroy fallback. Null the field so the second call is a
        // no-op and the global singleton listener is only removed once.
        if (waferExchangerPacUIAction != null)
        {
            waferExchangerPacUIAction.getActionModel().removeModelChangedListener(this);
            waferExchangerPacUIAction = null;
        }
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
    }

    @Override
    public void modelChanged(ModelChangedEvent modelChangedEvent)
    {
        ZModel zModel = modelChangedEvent.getSource();
        getUI().ifPresent(ui -> ui.access(() -> {
            String text = ((ZString) zModel).getStringValue();
            if (text.equals("CompleteJob"))
            {
                displayInstructionDialog("unload");
            }
            else if (text.equals("StartNextJob"))
            {
                displayInstructionDialog("load");
            }
        }));
    }

    class TiChildCarrierComponent
        extends Tab
    {
        private Grid<Item> parent;
        private Grid<Item> child;
        FlexBoxLayout content;

        public TiChildCarrierComponent(boolean readOnly)
        {
            parent = new Grid<>();
            parent.addThemeVariants(GridVariant.LUMO_COMPACT);
            if (readOnly)
            {
                parent.setSelectionMode(Grid.SelectionMode.NONE);
            }
            else
            {
                parent.setSelectionMode(Grid.SelectionMode.MULTI);
            }

            parent.addColumn(source -> {
                return "";
            }).setHeader(PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.ItemID.Label"));
            parent.addColumn(source -> {
                return "";
            }).setHeader(PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.Scribe.Label"));

            child = new Grid<>();
            child.addThemeVariants(GridVariant.LUMO_COMPACT);
            child.addColumn(source -> {
                return "";
            }).setHeader(PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.ItemID.Label"));
            child.addColumn(source -> {
                return "";
            }).setHeader(PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.Scribe.Label"));

            VerticalLayout parent1 = createGridLayout(PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.Parent.Label"), parent);
            VerticalLayout child1 = createGridLayout(PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.Child.Label"), child);
            child1.getStyle().set("padding-left", "var(--lumo-space-s)");

            content = new FlexBoxLayout();
            content.setFlexDirection(FlexLayout.FlexDirection.ROW);
            content.setJustifyContentMode(FlexComponent.JustifyContentMode.AROUND);
            content.add(parent1);
            content.add(child1);
        }

        private VerticalLayout createGridLayout(String title, Grid grid)
        {
            VerticalLayout layout = new VerticalLayout();
            layout.setPadding(false);
            if (title != null)
            {
                NativeLabel h5Label = UIUtils.createH5NativeLabel(title);
                h5Label.getStyle().set("padding-top", "var(--lumo-space-m)");
                layout.add(h5Label);
            }
            layout.add(grid);

            return layout;
        }

        public FlexBoxLayout getContent()
        {
            return content;
        }
    }
}
