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
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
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
import de.znt.discretemfg.domainobject.job.ProcessJobState;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.job.TiProcessJobManager;
import de.znt.discretemfg.domainobject.material.*;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.recipematrix.TiRecipeMatrixEntry;
import de.znt.pac.domainobject.recipematrix.TiRecipeMatrixManager;
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper;
import de.znt.pac.mapping.data.Schema;
import de.znt.pac.mapping.data.SchemaComponent;
import de.znt.pac.mapping.data.SchemaItem;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.TiSorterPortPanel;
import de.znt.pac.uiflow.components.TiSorterPortPanelManager;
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
    categories = {@DeoCategory(id = TiSorterPage.DEO_TRIGGER_CATEGORY, sortSequence = 99)
    })
public class TiSorterPage
    extends TiViewFrame
    implements ModelChangedListener
{

    public static final  String DEO_TRIGGER_CATEGORY                  = "Sorter";
    private static final String DEO_TRIGGER_ID_QUERY_ITEM_DETAIL      = "QueryItemDetail";
    private static final String DEO_TRIGGER_ID_START_SORTER           = "StartSorter";
    private static final String DEO_TRIGGER_ID_START_NEXT_JOB         = "StartNextJob";
    private static final String DEO_TRIGGER_ID_COMPLETE_SORTER        = "CompleteSorter";
    private static final String DEO_TRIGGER_ID_CANCEL_WAFER_EXCHANGER = "CancelWaferExchanger";
    private static final String DEO_TRIGGER_ID_JOB_ACTION_READ        = "JobActionRead";
    private static final String DEO_TRIGGER_ID_JOB_ACTION_SPLIT       = "JobActionSplit";
    public static final  String DEO_PARAMETER_PROCESS_JOB             = "ProcessJob";
    public static final  String DEO_PARAMETER_CONTAINER               = "Container";
    public static final  String DEO_PARAMETER_RESULT                  = "Result";
    public static final  String DEP_PARAMETER_ASSIGNED_WAFERS         = "AssignedWafers";
    public static final  String DEO_PARAMETER_OUTPUT_CARRIER          = "OutputCarrier";
    public static final  String DEO_PARAMETER_WORK_FLOWS              = "Workflows";

    public static final String TI_SORTER_PAGE_START_SORTER_BUTTON    = "TiSorterPage.StartSorter.Button";
    public static final String TI_SORTER_PAGE_COMPLETE_SORTER_BUTTON = "TiSorterPage.CompleteSorter.Button";

    public static final String MAPPING_SCHEMA_SORTER_JOB_SELECTION = "SorterJobSelection";

    private static final String CLASS_NAME = "sorter";

    public static final String ACTION_LOAD   = "load";
    public static final String ACTION_UNLOAD = "unload";
    public static final String INFORMATION   = "Information";

    private FlexBoxLayout _mainLayout;
    private TextField     _carrier;
    private TextField     _waferSize;
    private TextField     _waferThickness;
    private TextField     _wipOperation;
    private TextField     _originalFactory;
    private TextField     _recipe;

    private TextField        _outputCarrier;
    private ComboBox<String> _jobType;
    private TabSheet         _tabSheet;
    private Button           _cancel;
    private Button           _sorterOperation;
    private Button           _defineRecipeMatrix;

    private WaferExchangerPacUIAction _waferExchangerPacUIAction;

    private TreeGrid<SplitItem>         _treeGrid;
    private TreeData<SplitItem>         _treeData;
    private TreeDataProvider<SplitItem> _treeDataProvider;

    private FlexBoxLayout _actionLayout;

    private final TiProcessJob             _job;
    private final Equipment                _equipment;
    private       TiSorterPortPanelManager _sorterPortPanelManager;

    private boolean disableSelection;

    public TiSorterPage(TiProcessJob job, Equipment equipment, boolean disableSelection)
    {
        _job = job;
        _equipment = equipment;
        this.disableSelection = disableSelection;
        setId(CLASS_NAME);
        setViewContent(createContent());
        populateUIFromData();

        if (!getContainer().isState(TiContainerState.INIT))
        {
            disableSortingJob();

            hideRecipeMatrixSelectionComponent();
            addButtons(getActionLayout());

            loadSplitDetailsFromPersistent();
        }
        registerActionListener();
        enablingOperationButton();

        _waferExchangerPacUIAction = getUIModel().getDeoManager().getGlobalBindingParameter("WaferExchangerPacUIAction", WaferExchangerPacUIAction.class);
        _waferExchangerPacUIAction.getActionModel().addModelChangedListener(this);
    }

    protected void enablingOperationButton()
    {
        boolean recipeSelected = _recipe.getValue() != null && _recipe.getValue().length() > 0;

        _sorterOperation.setEnabled(recipeSelected);
        _sorterOperation.setEnabled(true);
    }

    protected void registerActionListener()
    {
        _jobType.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                List<TiRecipeMatrixEntry> recipes = findRecipe();
                if (recipes.size() > 0)
                {
                    TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);
                    _recipe.setValue(tiRecipeMatrixEntry.getRecipe());
                }
                else
                {
                    _recipe.clear();
                }
            }
        });

        _recipe.addValueChangeListener(event -> {
            enablingOperationButton();
            DomainObjects.access(() -> {
                getContainer().setRecipe(_recipe.getValue());
            });
        });

        _cancel.addClickListener(event -> {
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

            _carrier.setValue(carrierId);
            _waferSize.setValue(waferSizeProp);
            _waferThickness.setValue(tiWaferThicknessProp);
            _originalFactory.setValue(tiOriginalFactoryProp);
            _wipOperation.setValue(stepProp);
        }

        List<String> jobTypeItems = new ArrayList<>(getSorterJobSelections());

        _jobType.setItems(jobTypeItems);
    }

    public List<String> getSorterJobSelections()
    {
        List<String> sorterJobSelections = new ArrayList<>();
        Schema jobSelectionSchema = getUIModel().getMappingManager().getSchemaByName(MAPPING_SCHEMA_SORTER_JOB_SELECTION);
        if (jobSelectionSchema != null)
        {
            List<SchemaComponent> schemaComponentList = jobSelectionSchema.getSchemaComponents();
            if (!schemaComponentList.isEmpty())
            {
                for (SchemaComponent schemaComponent : schemaComponentList)
                {
                    sorterJobSelections.add(schemaComponent.getName());
                }
            }
        }
        return sorterJobSelections;
    }

    public List<String> getSorterJobSelectionActions(String jobSelection)
    {
        List<String> sorterJobSelectionActions = new ArrayList<>();
        SchemaComponent schemaComponent = getUIModel().getMappingManager().getSchemaComponentByName(MAPPING_SCHEMA_SORTER_JOB_SELECTION, jobSelection);
        if (schemaComponent != null)
        {
            List<SchemaItem> schemaItems = schemaComponent.getSchemaItems();
            if (!schemaItems.isEmpty())
            {
                for (SchemaItem schemaItem : schemaItems)
                {
                    sorterJobSelectionActions.add(schemaItem.getName());
                }
            }
        }
        return sorterJobSelectionActions;
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_QUERY_ITEM_DETAIL, sortSequence = 1,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_RESULT, type = List.class))
    public void queryItemDetail()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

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

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_START_SORTER, sortSequence = 2,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEP_PARAMETER_ASSIGNED_WAFERS, type = List.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_WORK_FLOWS, type = List.class))
    public void startSorter()
    {
        List<TiSorterPortPanel.SorterPortData> sortPortData = getSorterPortPanelManager().getAllAssignedWafers();
        if (sortPortData.isEmpty())
        {
            showError("No wafer has been assigned.");
            return;
        }

        boolean anySelected = sortPortData.stream().anyMatch(TiSorterPortPanel.SorterPortData::getIsSelected);
        if (!anySelected)
        {
            showError("Please select at least one wafer.");
            return;
        }

        boolean allAssigned = sortPortData.stream().filter(TiSorterPortPanel.SorterPortData::getIsSelected).allMatch(d -> d.getTargetLot() != null && !d.getTargetLot().isEmpty());
        if (!allAssigned)
        {
            showError("Some selected wafers do not have a target lot assigned.");
            return;
        }

        if (_jobType.getValue() == null || _jobType.getValue().isEmpty())
        {
            showError("Please select a sorting job.");
            return;
        }

        if (_recipe.getValue() == null || _recipe.getValue().isEmpty())
        {
            showError("Sorting cannot proceed because no recipe is defined for the selected job. Please configure the recipe in the Recipe Matrix page before starting the sorter.");
            return;
        }

        String outputCarrierValue = _outputCarrier.getValue() == null ? "" : _outputCarrier.getValue();
        String sortingJob = _jobType.getValue();
        sortPortData.forEach(wafer -> {
            wafer.setSortingJob(sortingJob);
            wafer.setRecipe(findRecipe(sortingJob));
            wafer.setFromPort(String.valueOf(getContainer().getPtn()));
        });
        DomainObjects.access(() -> {
            getContainer().getPropertyContainer().setString("OutputCarrierId", outputCarrierValue);
        });
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());
        bindingParameters.put(DEP_PARAMETER_ASSIGNED_WAFERS, sortPortData);

        List<TiWorkflow> workflows = null;
        try
        {
            workflows = (List<TiWorkflow>) getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_START_SORTER, bindingParameters);

            sortPortData.forEach(wafer -> {
                wafer.updateItemWithSortingTargetLot();
            });
        }
        catch (DeoExecutionException e)
        {
            e.printStackTrace();
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }

        displayInstructionDialogByWorkflow(ACTION_LOAD);
    }

    private void showError(String message)
    {
        NotificationDialog.createError(
            PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"),
            message
        ).open();
    }

    private void displayInstructionDialogByWorkflow(String sortingAction)
    {
        List<TiWaferExchangerInstructionPage.PortInfo> messageList = getWorkflowManager().processNextWorkflow(new TiWorkflowManager.EquipmentPortResolver()
        {
            @Override
            public EquipmentPortResource resolve(int portNo)
            {
                List<EquipmentPortResource> portResources = _equipment.getPortResources();
                return portResources.stream()
                                    .filter(portResource -> portResource.getPtn() == portNo)
                                    .findFirst()
                                    .orElse(null);
            }

            @Override
            public EquipmentPortResource[] emptyPort()
            {
                List<EquipmentPortResource> portResources = _equipment.getPortResources();

                List<EquipmentPortResource> emptyPorts = portResources.stream()
                                                                      .filter(portResource -> {
                                                                          boolean noCarrier = portResource.getCurrentCarrierId() == null || portResource.getCurrentCarrierId().isEmpty();
                                                                          TiEquipmentResourceWrapper tiEquipmentResourceWrapper = new TiEquipmentResourceWrapper(portResource);
                                                                          String portTransferState = tiEquipmentResourceWrapper.getPortTransferState();
                                                                          boolean isAvailable = tiEquipmentResourceWrapper.isAvailable() && (portTransferState.equalsIgnoreCase("Ready To Load") || portTransferState.equalsIgnoreCase("In Service"));

                                                                          return noCarrier && isAvailable;
                                                                      }).collect(Collectors.toList());

                return emptyPorts.toArray(new EquipmentPortResource[emptyPorts.size()]);
            }

        }, this._equipment.getPortResources(), getTiProcessJobManager());

        if (messageList != null && messageList.size() > 0)
        {
            TiWaferExchangerInstructionPage tiWaferExchangerInstructionPage = new TiWaferExchangerInstructionPage(messageList, _job, getContainer(), sortingAction);
            tiWaferExchangerInstructionPage.open();
            tiWaferExchangerInstructionPage.addAttachListener(event -> {
                TiWaferExchangerInstructionPage source = (TiWaferExchangerInstructionPage) event.getSource();
                source.checkAllPortStatus(false);
            });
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

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_JOB_ACTION_READ, sortSequence = 6,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void performJobActionRead()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_JOB_ACTION_READ, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_JOB_ACTION_SPLIT, sortSequence = 7,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void performJobActionSplit()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_JOB_ACTION_SPLIT, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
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

        if (!recipes.isEmpty())
        {
            TiRecipeMatrixEntry tiRecipeMatrixEntry = recipes.get(0);

            String jobType1 = tiRecipeMatrixEntry.getJobType();
            if (jobType1 != null && !jobType1.isEmpty())
            {
                _jobType.setValue(jobType1);
            }

            _recipe.setValue(tiRecipeMatrixEntry.getRecipe());
        }

        /*Grid.Column actionColumn = (Grid.Column) getTreeGrid().getColumns().get(getTreeGrid().getColumns().size() - 1);
        actionColumn.setVisible(false);*/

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
                if (isMatch(object.getJobType(), _jobType.getValue()) &&
                    isMatch(object.getWaferSize(), _waferSize.getValue()) &&
                    isWaferThicknessInRange(object.getWaferThickness(), _waferThickness.getValue()) &&
                    isFactoryMatch(object.getOriginalFactory(), _originalFactory.getValue()))
                {
                    return true;
                }
                return false;
            }
        });

        return recipes;
    }

    private String findRecipe(String jobType)
    {
        TiRecipeMatrixManager recipeMatrixManager = getUIModel().getDeoManager().getGlobalBindingParameter(TiRecipeMatrixManager.class);
        List<TiRecipeMatrixEntry> recipes = recipeMatrixManager.getTiRecipeMatrixEntries(new FilterDomainObject<TiRecipeMatrixEntry>()
        {
            @Override
            public boolean select(TiRecipeMatrixEntry object)
            {
                if (isMatch(object.getJobType(), jobType) /*&&
                    isMatch(object.getWaferSize(), _waferSize.getValue()) &&
                    isWaferThicknessInRange(object.getWaferThickness(), _waferThickness.getValue()) &&
                    isFactoryMatch(object.getOriginalFactory(), _originalFactory.getValue())*/)
                {
                    return true;
                }
                return false;
            }
        });

        return recipes.get(0).getRecipe();
    }

    private void filterComboBoxes()
    {
        String selectedJobType = _jobType.getValue();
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
                                                                  .collect(Collectors.toList());

        List<String> collect = filteredList.stream().map(TiRecipeMatrixEntry::getJobType).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        _jobType.setItems(collect);
        _jobType.setValue(selectedJobType != null ? selectedJobType : null);
        _jobType.setEnabled(!collect.isEmpty());

    }

    private boolean isWaferThicknessInRange(String range, String value)
    {
        if (range == null || range.isEmpty())
        {
            return true;
        }

        if (value == null || value.isEmpty())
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
        if (anotherStringValue == null || anotherStringValue.isEmpty())
        {
            return true;
        }

        if (stringValue != null && !stringValue.isEmpty())
        {
            return stringValue.equals(anotherStringValue);
        }

        return stringValue == null || stringValue.isEmpty();
    }

    private boolean isMatch(String stringValue, String anotherStringValue)
    {
        if (stringValue == null || stringValue.isEmpty())
        {
            if (anotherStringValue == null || anotherStringValue.isEmpty())
            {
                return true;
            }
        }
        else
        {
            if (anotherStringValue == null || anotherStringValue.isEmpty())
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
            else if (value.getName().isEmpty())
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

        addSorterPortPanel();

        //        updateTabSheet(false);

        FormLayout.FormItem carrier1 = createFormItem(_carrier, PacAllI18n.localize("TiSorterPage.Carrier.Label"));
        FormLayout.FormItem waferSize1 = createFormItem(_waferSize, PacAllI18n.localize("TiSorterPage.WaferSize.Label"));
        FormLayout.FormItem waferThickness1 = createFormItem(_waferThickness, PacAllI18n.localize("TiSorterPage.WaferThickness.Label"));
        FormLayout.FormItem wipOperation1 = createFormItem(_wipOperation, PacAllI18n.localize("TiSorterPage.WipOperation.Label"));
        FormLayout.FormItem originalFactory1 = createFormItem(_originalFactory, PacAllI18n.localize("TiSorterPage.OriginalFactory.Label"));
        FormLayout.FormItem recipe1 = createFormItem(_recipe, PacAllI18n.localize("CommonUiPage.Recipe.Grid.Header"));
        recipe1.add(_defineRecipeMatrix);
        FormLayout.FormItem sortingJob1 = createFormItem(_jobType, PacAllI18n.localize("TiSorterPage.Job.Label"));

        FormLayout.FormItem outputCarrier1 = createFormItem(_outputCarrier, PacAllI18n.localize("TiSorterPage.OutputCarrier.Label"));

        FormLayout formLayout = new FormLayout();
        formLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0px", 2));
        formLayout.add(carrier1);
        formLayout.add(waferSize1);
        formLayout.add(waferThickness1);
        formLayout.add(wipOperation1);
        formLayout.add(originalFactory1);
        formLayout.add(sortingJob1);
        //        formLayout.add(recipe1);
        //        formLayout.add(outputCarrier1);

        VerticalLayout spacer = new VerticalLayout();
        spacer.setWidth("100%");
        spacer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        spacer.setPadding(false);

        FlexBoxLayout inputLayout = new FlexBoxLayout();
        inputLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        inputLayout.add(formLayout, spacer);

        _actionLayout = new FlexBoxLayout();
        _actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        _actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        //        actionLayout.setMargin(Top.L);
        addButtons(_actionLayout);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.add(inputLayout, _tabSheet, _actionLayout);

        _mainLayout = new FlexBoxLayout();
        _mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        //        TiUtils.applyMainLayoutMargin(mainLayout);
        _mainLayout.add(detailLayout);
        return _mainLayout;
    }

    public TiSorterPortPanelManager getSorterPortPanelManager()
    {
        if (_sorterPortPanelManager == null)
        {
            _sorterPortPanelManager = new TiSorterPortPanelManager();
        }

        return _sorterPortPanelManager;
    }

    private void addSorterPortPanel()
    {
        List<EquipmentPortResource> portResourceList = _equipment.getPortResources();

        FlexLayout layout = new FlexLayout();
        layout.setHeightFull(); // Optional but helpful if parent supports it
        layout.setWidthFull();
        layout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        layout.getStyle()
              .set("flex-wrap", "wrap")           // Enable wrapping
              .set("display", "flex")             // Ensure it's a flex container
              .set("gap", "10px")                // Optional spacing between panels
              .set("align-items", "flex-start");

        TiSorterPortPanelManager sorterPortPanelManager = getSorterPortPanelManager();

        for (EquipmentPortResource equipmentPortResource : portResourceList)
        {
            String portId = String.valueOf(equipmentPortResource.getPtn());
            Optional<TiContainer> mainContainer = _job.getMainContainer();
            if (mainContainer.isPresent())
            {
                TiContainer tiContainer = mainContainer.get();
                Carrier carrier = _job.getCarriers().get(0);
                if (tiContainer.getPtn().equals(equipmentPortResource.getPtn()))
                {
                    int maxSlotCount = TiConfig.getSorterWaferMaxCount(); // e.g., 25 or 15
                    int[] chunkSizes = {10, 10}; // Define default chunks
                    List<Integer> sections = new ArrayList<>();

                    int sum = 0;
                    for (int size : chunkSizes)
                    {
                        if (sum + size < maxSlotCount)
                        {
                            sections.add(size);
                            sum += size;
                        }
                        else
                        {
                            break;
                        }
                    }

                    if (sum < maxSlotCount)
                    {
                        sections.add(maxSlotCount - sum); // Add remaining as last panel
                    }

                    int currentSlot = 1;
                    for (int i = 0; i < sections.size(); i++)
                    {
                        int sectionSize = sections.get(i);
                        int sectionStartSlot = currentSlot;
                        int sectionEndSlot = currentSlot + sectionSize - 1;

                        TiSorterPortPanel sectionPanel = new TiSorterPortPanel(
                            portId,
                            carrier,
                            tiContainer,
                            sectionStartSlot,
                            sectionEndSlot,
                            panel -> {
                                layout.add(panel);
                                sorterPortPanelManager.register(panel);
                                panel.setPanelManager(sorterPortPanelManager);
                            }, disableSelection
                        );

                        sectionPanel.setWidth("calc(33.33% - 10px)");
                        sectionPanel.getStyle().set("minWidth", "300px");
                        layout.add(sectionPanel);
                        layout.setHeight(null); // Not layout.setHeightFull()
                        layout.getStyle().set("overflow", "visible");

                        sorterPortPanelManager.register(sectionPanel);
                        sectionPanel.setPanelManager(sorterPortPanelManager);

                        currentSlot += sectionSize;

                    }
                }
            }
        }

        _tabSheet.add("Split Details", layout);
    }

    public void addButtons(FlexBoxLayout actionLayout)
    {
        actionLayout.add(_sorterOperation);

        if (!getContainer().isState(TiContainerState.INIT))
        {
            _cancel.setVisible(true);
            //            cancel.addClickListener(event -> {
            //                cancelWaferExchanger();
            //            });

            actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            actionLayout.add(_cancel, _sorterOperation);
        }
    }

    public FlexBoxLayout getActionLayout()
    {
        return _actionLayout;
    }

    protected void updateTabSheet(boolean readOnly)
    {
        _treeData = new TreeData<>();
        _treeDataProvider = new TreeDataProvider<>(_treeData);

        _treeGrid = new TreeGrid<>();
        //        treeGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        _treeGrid.setAllRowsVisible(true);
        _treeGrid.addThemeVariants(GridVariant.LUMO_COMPACT);
        _treeGrid.setPageSize(25);
        _treeGrid.setDataProvider(_treeDataProvider);

        _treeGrid.addHierarchyColumn(SplitItem::getSplitSequence).setHeader("Split Sequence");
        Grid.Column<SplitItem> scheduleDataColumn = _treeGrid.addColumn(SplitItem::getScheduleData).setHeader("Schedule Data");
        Grid.Column<SplitItem> toLotIdColumn = _treeGrid.addColumn(SplitItem::getToLotId).setHeader("To Lot Id");
        Grid.Column<SplitItem> toCarrierColumn = _treeGrid.addColumn(SplitItem::getToCarrier).setHeader("To Carrier");
        Grid.Column<SplitItem> idColumn = _treeGrid.addColumn(SplitItem::getId).setHeader("ID");

        Editor<SplitItem> editor = _treeGrid.getEditor();
        Binder<SplitItem> binder = new Binder<>(SplitItem.class);
        editor.setBinder(binder);
        editor.setBuffered(true);

        TextField scheduleDataField = new TextField();
        scheduleDataField.setWidthFull();
        binder.bind(scheduleDataField, SplitItem::getScheduleData, SplitItem::setScheduleData);
        scheduleDataColumn.setEditorComponent(scheduleDataField);

        Grid.Column<SplitItem> actionColumn = _treeGrid.addColumn(
            new ComponentRenderer<>(splitDetail -> {
                HorizontalLayout actions = new HorizontalLayout();

                if (splitDetail.getChildWafers() != null && !splitDetail.getChildWafers().isEmpty())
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
                    if (splitDetail.getChildWafers() != null && !splitDetail.getChildWafers().isEmpty()) // Parent object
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
                        if (!removePropList.isEmpty())
                        {
                            removePropList.forEach(it -> {
                                DomainObjects.access(() -> {
                                    getContainer().getPropertyContainer().removeProperty(it);

                                    if (newSplits.isEmpty())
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

                    _treeData.removeItem(splitDetail);
                    _treeGrid.getDataProvider().refreshAll();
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

        _treeGrid.getEditor().addSaveListener(event -> {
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

            _treeDataProvider.refreshItem(splitItem);
        });

        HeaderRow headerRow = _treeGrid.getHeaderRows().get(0);
        headerRow.getCell(actionColumn).setComponent(createHeaderButtons(binder, editor, scheduleDataField));

        VerticalLayout layout = new VerticalLayout(_treeGrid);
        layout.setPadding(false);
        _tabSheet.add("Split Details", layout);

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
                if (!selectedItems.isEmpty())
                {
                    SplitItem newSplit = addSplit(binder, selectedItems);
                    _treeGrid.expand(newSplit);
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

    private void loadSplitDetailsFromPersistent()
    {
        String[] splits = getContainer().getPropertyContainer().getStringArray("Splits", new String[0]);
        for (int i = 0; i < splits.length; i++)
        {
            String splitDetail = splits[i];
            String splitDetails = getContainer().getPropertyContainer().getString(splitDetail, "");
            if (!splitDetails.isEmpty())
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
                _treeData.addItem(null, item);
                _treeData.addItems(item, wafers);
            }
        }
    }

    private SplitItem addSplit(Binder<SplitItem> editor, Set<Item> selectedItems)
    {
        int rootItemCount = _treeGrid.getDataProvider().size(new HierarchicalQuery<>(null, null));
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
        _treeData.addItem(null, newSplit);
        _treeData.addItems(newSplit, wafers);

        _treeDataProvider.refreshAll();

        return newSplit;
    }

    private void initComponents()
    {
        _carrier = createReadOnlyTextField(_carrier);
        _waferSize = createReadOnlyTextField(_waferSize);
        _waferThickness = createReadOnlyTextField(_waferThickness);
        _wipOperation = createReadOnlyTextField(_wipOperation);
        _originalFactory = createReadOnlyTextField(_originalFactory);
        _recipe = createReadOnlyTextField(_recipe);
        _outputCarrier = new TextField();
        _outputCarrier.setWidth("100%");

        _jobType = new ComboBox();
        _jobType.setClearButtonVisible(true);

        _tabSheet = new TabSheet();
        _tabSheet.getStyle().set("padding-top", "var(--lumo-space-m)");

        _defineRecipeMatrix = UIUtils.createSuccessButton(VaadinIcon.TABLE);
        _defineRecipeMatrix.setTooltipText("Define recipe matrix");
        _defineRecipeMatrix.addClickListener(event -> {
            TiWaferExchangerRecipeMatrixPage recipeMatrixPage = new TiWaferExchangerRecipeMatrixPage();
            recipeMatrixPage.open();
        });
        _defineRecipeMatrix.setVisible(false);

        if (this.getContainer().isState(TiContainerState.PROCESSING, TiContainerState.COMPLETED))
        {
            changeSorterOperation(PacAllI18n.localize(TI_SORTER_PAGE_COMPLETE_SORTER_BUTTON));
        }
        else
        {
            changeSorterOperation(PacAllI18n.localize(TI_SORTER_PAGE_START_SORTER_BUTTON));
        }
        _cancel = UIUtils.createPrimaryButton(PacAllI18n.localize("TiSorterPage.Cancel.Button"));
        _cancel.setVisible(false);
    }

    public TreeGrid getTreeGrid()
    {
        return _treeGrid;
    }

    public Button getCancelButton()
    {
        return _cancel;
    }

    public Button getSorterOperation()
    {
        return _sorterOperation;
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

    protected void changeSorterOperation(String operation)
    {
        _sorterOperation = UIUtils.createPrimaryButton(operation);
        _sorterOperation.addClickListener(event -> {
            if (_sorterOperation.getText().equals(PacAllI18n.localize(TI_SORTER_PAGE_START_SORTER_BUTTON)))
            {
                startSorter();
            }
            else
            {
                completeSorter();
            }
        });
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_COMPLETE_SORTER, sortSequence = 2,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void completeSorter()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_COMPLETE_SORTER, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            e.printStackTrace();
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    protected void disableSortingJob()
    {
        _jobType.setReadOnly(true);
    }

    public static TiSorterPage createTiSorterPage(TiProcessJob job, Equipment equipment, boolean disableSelection)
    {
        return new TiSorterPage(job, equipment, disableSelection);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize("TiSorterPage.Tab.Label");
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
        if (_waferExchangerPacUIAction != null)
        {
            _waferExchangerPacUIAction.getActionModel().removeModelChangedListener(this);
            _waferExchangerPacUIAction = null;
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
                getWorkflowManager().completeCurrentWorkflow();
                TiWorkflow currentWorkflow = getWorkflowManager().getCurrentWorkflow();
                if (currentWorkflow != null)
                {
                    String processJobId = currentWorkflow.getProcessJob();
                    Optional<TiProcessJob> processJob = getTiProcessJobManager().getProcessJob(processJobId);
                    if (processJob.isPresent())
                    {
                        TiProcessJob tiProcessJob = processJob.get();
                        tiProcessJob.setState(ProcessJobState.INIT);
                        tiProcessJob.getMainContainer().get().setState(TiContainerState.INIT);
                        tiProcessJob.notifyListeners();
                    }
                }
                else
                {
                    displayInstructionDialogByWorkflow(ACTION_UNLOAD);
                }
            }
            else if (text.equals("StartNextJob"))
            {
                if (getWorkflowManager().getPendingWorkflows().size() > 0)
                {
                    startNextJob();
                    displayInstructionDialogByWorkflow(ACTION_LOAD);
                }
            }
        }));
    }

    private TiProcessJobManager getTiProcessJobManager()
    {
        return getDeoManager().getGlobalBindingParameter(TiProcessJobManager.class);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_START_NEXT_JOB, sortSequence = 2,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void startNextJob()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, _job);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, getContainer());

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_START_NEXT_JOB, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            e.printStackTrace();
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    protected TiWorkflowManager getWorkflowManager()
    {
        TiWorkflowManager tiWorkflowManager = getDeoManager().getGlobalBindingParameter(TiWorkflowManager.class);
        return tiWorkflowManager;
    }
}
