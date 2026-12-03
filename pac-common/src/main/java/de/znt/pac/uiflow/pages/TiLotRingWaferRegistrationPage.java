package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.Carrier;
import de.znt.discretemfg.domainobject.material.Item;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiLotWaferRing;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.dialog.SnackBar;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.model.TiUIModel;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.registration.VaadinUserInterfaceRegistration;
import de.znt.pac.uiflow.util.size.Bottom;
import de.znt.pac.uiflow.util.size.Left;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;
import com.vaadin.flow.component.notification.Notification;

import java.util.*;

@NavigationItem(icon = VaadinIcon.STOCK, title = "Ring Wafer Setup")
@Route(value = "ringWaferSetup", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
        categories = {@DeoCategory(id = TiLotRingWaferRegistrationPage.DEO_TRIGGER_CATEGORY, sortSequence = 4)
        })
public class TiLotRingWaferRegistrationPage
        extends TiViewFrame implements TiPageSessionCleanupMixin {
    public static final  String DEO_TRIGGER_CATEGORY                       = "RingWaferSetup";
    private static final String DEO_TRIGGER_SUBMIT                         = "Submit";
    private static final String DEO_TRIGGER_QUERY_CARRIER_SLOT_MAP         = "QueryCarrierSlotMap";
    private static final String DEO_PARAMETER_CARRIER_ID                   = "CarrierId";
    private static final String DEO_PARAMETER_CONTAINER                    = "TiContainer";
    private static final String DEO_PARAMETER_WAFERRING_LIST               = "WaferRingList";

    private final String           CLASS_NAME = "ring-wafer-setup";
    private       TiUIModel        _model;
    private FlexBoxLayout mainLayout;

    // Class-level fields retained for the no-arg triggerSubmitWaferRing() and getWaferRingGrid() accessor
    private Grid<TiLotWaferRing> waferRingGrid;

    private TiProcessJob _job = null;
    private TiContainer _container = null;
    private Equipment _equipment = null;

    public TiLotRingWaferRegistrationPage()
    {
        this(VaadinUserInterfaceRegistration.getUserInterfaceModel(TiUIModel.class));
    }

    public TiLotRingWaferRegistrationPage(TiUIModel model) {
        this._model = model;

        _equipment = getUIModel().getDeoManager().getGlobalBindingParameter(Equipment.class);
        setId(CLASS_NAME);
        setViewContent(createContent(null));
    }

    public TiLotRingWaferRegistrationPage(TiProcessJob job, TiContainer container)
    {
        _job = job;
        _container = container;
        _equipment = getUIModel().getDeoManager().getGlobalBindingParameter(Equipment.class);

        setId(CLASS_NAME);

        boolean batchProcessingEnable = TiConfig.isBatchProcessingEnable();
        if (batchProcessingEnable)
        {
            batchProcessingEnable = (_container == null);
        }
        if (batchProcessingEnable)
        {
            setViewContent(createBatchContent());
        }
        else
        {
            TiContainer localContainer = _container;
            if (localContainer == null)
            {
                localContainer = _job.getMainContainer().get();
            }
            setViewContent(createContent(localContainer));
        }
    }

    private Component createBatchContent()
    {
        ComboBox<String> containerComboBox = new ComboBox<>("Select Container");
        String[] containerNameList = TiUtils.getContainerNameList(_job);
        containerComboBox.setItems(containerNameList);
        String longestId = _job.getContainers().stream()
                               .map(TiContainer::getId)
                               .max(Comparator.comparingInt(String::length))
                               .orElse("Default");
        containerComboBox.setWidth((longestId.length() * 25) + "px");

        Div content = new Div();
        content.setWidthFull();

        Map<String, Component> tabContentMap = new HashMap<>();
        _job.getContainers().forEach(c -> tabContentMap.put(c.getId(), createContent(c)));

        containerComboBox.addValueChangeListener(event -> {
            content.removeAll();
            Component selected = tabContentMap.get(event.getValue());
            if (selected != null)
            {
                content.add(selected);
            }
        });

        if (!tabContentMap.isEmpty())
        {
            String firstId = _job.getContainers().get(0).getId();
            containerComboBox.setValue(firstId);
            Component first = tabContentMap.get(firstId);
            if (first != null)
            {
                content.add(first);
            }
        }

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.add(containerComboBox, content);
        return mainLayout;
    }

    private Component createContent(TiContainer container)
    {
        // Grid
        Grid<TiLotWaferRing> localWaferRingGrid = new Grid<>();
        localWaferRingGrid.addThemeVariants(GridVariant.LUMO_COMPACT);
        localWaferRingGrid.setWidthFull();
        localWaferRingGrid.setColumnReorderingAllowed(true);

        localWaferRingGrid.addColumn(source -> {
            ListDataProvider<TiLotWaferRing> dataProvider = (ListDataProvider<TiLotWaferRing>) localWaferRingGrid.getDataProvider();
            List<TiLotWaferRing> items = new ArrayList<>(dataProvider.getItems());
            return items.indexOf(source) + 1;
        }).setHeader("No.").setWidth("50px").setFlexGrow(0).setResizable(true);

        localWaferRingGrid.addColumn(source -> source.getItemId())
                .setHeader(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ItemID.Label"))
                .setResizable(true);

        localWaferRingGrid.addColumn(source -> source.getItemNumber())
                .setHeader(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ItemNumber.Label"))
                .setResizable(true);

        localWaferRingGrid.addColumn(source -> source.getWaferRing())
                .setHeader(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.WaferRing.Label"))
                .setResizable(true);

        localWaferRingGrid.addComponentColumn(source -> {
            Button deleteButton = new Button();
            deleteButton.addClickListener(event -> {
                try
                {
                    if (container != null)
                    {
                        DomainObjects.access(() -> {
                            container.removeLotWaferRing(source);
                            container.setLotWaferRingSetupCompleted(false);
                        });
                    }
                    ListDataProvider<TiLotWaferRing> dataProvider = (ListDataProvider<TiLotWaferRing>) localWaferRingGrid.getDataProvider();
                    dataProvider.getItems().remove(source);
                    dataProvider.refreshAll();
                    SnackBar snackBar = SnackBar.createSuccess(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.Success.Title"),
                                           PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "TiLotRingWaferRegistrationPage.Delete.Success", source.getId()),
                                           Notification.Position.BOTTOM_END);
                    snackBar.setDuration(3000);
                    snackBar.open();
                }
                catch (Exception exception)
                {
                    handleException(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
                }
            });
            deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            deleteButton.setIcon(new Icon(VaadinIcon.TRASH));
            return deleteButton;
        }).setHeader(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.Actions.Grid.Header"))
                .setResizable(true);

        // Initialize grid data
        List<TiLotWaferRing> initialList = new ArrayList<>();
        if (container != null)
        {
            initialList.addAll(container.getLotWaferRing());
        }
        initialList.sort((a, b) -> a.getItemNumber().compareTo(b.getItemNumber()));
        localWaferRingGrid.setItems(initialList);

        // Retain class-level reference for single-container accessor compatibility
        this.waferRingGrid = localWaferRingGrid;

        // Input fields
        TextField localItemNumberField = new TextField("Item Number");
        localItemNumberField.setPlaceholder("Enter Item Number");
        localItemNumberField.setWidth("250px");
        localItemNumberField.setValueChangeMode(ValueChangeMode.EAGER);

        TextField localWaferRingField = new TextField("Wafer Ring");
        localWaferRingField.setPlaceholder("Enter Wafer Ring");
        localWaferRingField.setWidth("250px");
        localWaferRingField.setValueChangeMode(ValueChangeMode.EAGER);

        localItemNumberField.addKeyPressListener(Key.ENTER, event ->
            addWaferRingToGrid(container, localWaferRingGrid, localItemNumberField, localWaferRingField));
        localWaferRingField.addKeyPressListener(Key.ENTER, event ->
            addWaferRingToGrid(container, localWaferRingGrid, localItemNumberField, localWaferRingField));

        Button addButton = UIUtils.createPrimaryButton(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.Add.Button"));
        addButton.setIcon(VaadinIcon.PLUS.create());
        addButton.addClickListener(event ->
            addWaferRingToGrid(container, localWaferRingGrid, localItemNumberField, localWaferRingField));

        HorizontalLayout mainRowLayout = new HorizontalLayout(localItemNumberField, localWaferRingField, addButton);
        mainRowLayout.setSpacing(true);
        mainRowLayout.setAlignItems(FlexComponent.Alignment.END);

        VerticalLayout formLayout = new VerticalLayout();
        formLayout.setPadding(false);
        formLayout.setSpacing(true);
        formLayout.add(mainRowLayout);

        VerticalLayout gridLayout = createGridLayout(localWaferRingGrid);

        Button submitButton = UIUtils.createPrimaryButton(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "TiLotRingWaferRegistrationPage.Submit.Button"));
        submitButton.addClickListener((event) -> {
            try
            {
                if (container != null)
                {
                    submitWaferRing(container, localWaferRingGrid);
                    DomainObjects.access(() -> {
                        container.setLotWaferRingSetupCompleted(true);
                    });
                    SnackBar snackBar = SnackBar.createSuccess(
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.Success.Title"),
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "TiLotRingWaferRegistrationPage.Submit.Success"),
                        Notification.Position.BOTTOM_END);
                    snackBar.setDuration(3000);
                    snackBar.open();
                }
                else
                {
                    NotificationDialog errorDialog = NotificationDialog.createError(
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"),
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.NoContainerAvailable.Error"));
                    errorDialog.open();
                }
            }
            catch (Exception exception)
            {
                handleException(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submitButton);

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.add(formLayout, gridLayout, actionLayout);
        return mainLayout;
    }

    private VerticalLayout createGridLayout(Grid<TiLotWaferRing> current)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.add(current);
        return layout;
    }

    private void addWaferRingToGrid(TiContainer container, Grid<TiLotWaferRing> grid, TextField itemNumberField, TextField waferRingField)
    {
        try
        {
            String itemNumber = itemNumberField.getValue();
            String waferRing = waferRingField.getValue().toUpperCase().trim();

            if (itemNumber == null || itemNumber.isEmpty() || waferRing == null || waferRing.isEmpty())
            {
                NotificationDialog errorDialog = NotificationDialog.createError(
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"),
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.AllFieldsValidate.Error"));
                errorDialog.open();
                return;
            }

            triggerQueryCarrierSlotMap(waferRing);

            if (container == null)
            {
                NotificationDialog errorDialog = NotificationDialog.createError(
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"),
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.NoContainerAvailable.Error"));
                errorDialog.open();
                return;
            }

            Item matchedItem = null;
            try
            {
                int inputItemNumber = Integer.parseInt(itemNumber);
                for (Item item : container.getItems())
                {
                    int containerItemNumber = Integer.parseInt(item.getItemNumber());
                    if (inputItemNumber == containerItemNumber)
                    {
                        matchedItem = item;
                        break;
                    }
                }
            }
            catch (NumberFormatException e)
            {
                for (Item item : container.getItems())
                {
                    if (itemNumber.equals(item.getItemNumber()))
                    {
                        matchedItem = item;
                        break;
                    }
                }
            }

            if (matchedItem == null)
            {
                NotificationDialog errorDialog = NotificationDialog.createError(
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"),
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "TiLotRingWaferRegistrationPage.ItemNumber.NotFound", itemNumber));
                errorDialog.open();
                return;
            }

            ListDataProvider<TiLotWaferRing> gridDataProvider = (ListDataProvider<TiLotWaferRing>) grid.getDataProvider();
            for (TiLotWaferRing existingRing : gridDataProvider.getItems())
            {
                if (itemNumber.equals(existingRing.getItemNumber()))
                {
                    NotificationDialog errorDialog = NotificationDialog.createError(
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"),
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "TiLotRingWaferRegistrationPage.ItemNumber.Duplicate", itemNumber));
                    errorDialog.open();
                    return;
                }
                if (waferRing.equalsIgnoreCase(existingRing.getWaferRing()))
                {
                    NotificationDialog errorDialog = NotificationDialog.createError(
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"),
                        PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "TiLotRingWaferRegistrationPage.WaferRing.Duplicate", waferRing));
                    errorDialog.open();
                    return;
                }
            }

            String itemScribeId = matchedItem.getScribeId();
            String matchedItemNumber = matchedItem.getItemNumber();
            String lotWaferRingId = itemScribeId + "-" + waferRing;
            TiLotWaferRing lotWaferRing = new TiLotWaferRing(lotWaferRingId);

            DomainObjects.access(() -> {
                lotWaferRing.setItemNumber(matchedItemNumber);
                lotWaferRing.setWaferRing(waferRing);
                lotWaferRing.setItemId(itemScribeId);

                if (container != null)
                {
                    try
                    {
                        container.addLotWaferRing(lotWaferRing);
                        container.setLotWaferRingSetupCompleted(false);
                    }
                    catch (DuplicateItemException e)
                    {
                        throw new RuntimeException(e);
                    }
                }

                ListDataProvider<TiLotWaferRing> dataProvider = (ListDataProvider<TiLotWaferRing>) grid.getDataProvider();
                List<TiLotWaferRing> dataList = new ArrayList<>(dataProvider.getItems());
                dataList.add(lotWaferRing);
                dataList.sort((a, b) -> a.getItemNumber().compareTo(b.getItemNumber()));
                dataProvider.getItems().clear();
                dataProvider.getItems().addAll(dataList);
                grid.getDataProvider().refreshAll();

                SnackBar snackBar = SnackBar.createSuccess(
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.Success.Title"),
                    PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "TiLotRingWaferRegistrationPage.Add.Success", lotWaferRingId),
                    Notification.Position.BOTTOM_END);
                snackBar.setDuration(3000);
                snackBar.open();

                itemNumberField.clear();
                waferRingField.clear();
            });
        }
        catch (Exception exception)
        {
            ErrorManager.handleError(exception, this);
            handleException(PacAllI18n.localize(TiLotRingWaferRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
        }
    }

    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);
        Throwable rootCause = TiUtils.getExceptionRootCause(th);
        String message = rootCause.getMessage();
        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
    }

    public Grid<TiLotWaferRing> getWaferRingGrid()
    {
        return waferRingGrid;
    }

    public static TiLotRingWaferRegistrationPage createTiRingWaferRegistrationPage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = container;
        if (useMainContainer)
        {
            localContainer = null;
        }
        return new TiLotRingWaferRegistrationPage(job, localContainer);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_QUERY_CARRIER_SLOT_MAP, sortSequence = 0,
        input = @DeoParameter(id = DEO_PARAMETER_CARRIER_ID, type = String.class))
    public void triggerQueryCarrierSlotMap(String carrierId)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CARRIER_ID, carrierId);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_QUERY_CARRIER_SLOT_MAP, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT, sortSequence = 0,
            input = {@DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = DEO_PARAMETER_WAFERRING_LIST, type = ArrayList.class)})
    public void triggerSubmitWaferRing()
            throws DeoExecutionException
    {
        submitWaferRing(getContainer(), waferRingGrid);
    }

    private void submitWaferRing(TiContainer container, Grid<TiLotWaferRing> grid)
        throws DeoExecutionException
    {
        ListDataProvider<TiLotWaferRing> dataProviderWaferRing = (ListDataProvider<TiLotWaferRing>) grid.getDataProvider();
        ArrayList<TiLotWaferRing> waferRingArrayList = new ArrayList<>(dataProviderWaferRing.getItems());

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, container);
        bindingMap.put(DEO_PARAMETER_WAFERRING_LIST, waferRingArrayList);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT, bindingMap);
    }

    public TiContainer getContainer()
    {
        if (_container != null)
        {
            return _container;
        }
        else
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
    }

    @Override
    public String getTabLabelText() {
        return PacAllI18n.localize(TiDocumentSetPage.class, "TiLotRingWaferRegistrationPage.RingWaferRegistration.Label");
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
