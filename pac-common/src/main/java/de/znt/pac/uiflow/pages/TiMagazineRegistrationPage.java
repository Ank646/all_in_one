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

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.value.ValueChangeMode;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.Carrier;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Bottom;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;
import elemental.json.JsonString;
import elemental.json.JsonType;
import elemental.json.JsonValue;

import java.util.*;
import java.util.stream.Collectors;

//@NavigationItem(icon = VaadinIcon.STOCK, title = "Magazine Setup")
//@Route(value = "MagazineSetup", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiMagazineRegistrationPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiMagazineRegistrationPage.DEO_TRIGGER_CATEGORY, sortSequence = 4)
    })
public class TiMagazineRegistrationPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_PROVIDER               = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY               = "MagazineSetup";
    private static final String DEO_TRIGGER_SUBMIT                 = "Submit";
    private static final String DEO_TRIGGER_QUERY_CARRIER_SLOT_MAP = "QueryCarrierSlotMap";

    private static final String DEO_PARAMETER_CONTAINER      = "TiContainer";
    private static final String DEO_PARAMETER_CARRIER_ID     = "CarrierId";
    private static final String DEO_PARAMETER_MAGAZINE_LIST  = "MagazineList";
    private static final String DEO_PARAMETER_WAFERRING_LIST = "WaferRingList";

    private final String        CLASS_NAME = "magazine-registration";
    private       FlexBoxLayout mainLayout;

    // Class-level grid references retained for getCarrierGrid()/getWaferRingGrid() accessors
    // and the no-arg triggerSubmitMagazineId() DEO trigger (used by TiCarrierValidationPage)
    private       Grid<Carrier> carrierGrid;
    private       Grid<Carrier> waferRingGrid;

    private final TiProcessJob  _job;
    private final TiContainer   _container;

    public TiMagazineRegistrationPage(TiProcessJob job, TiContainer container)
    {
        _job = job;
        _container = container;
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
        containerComboBox.setItems(TiUtils.getContainerNameList(_job));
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
        // Input fields
        TextField input = new TextField();
        input.setWidth("100%");
        input.setPlaceholder(PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.InputMagazineId.PlaceHolder"));

        TextField inputWaferRing = new TextField();
        inputWaferRing.setWidth("100%");
        inputWaferRing.setPlaceholder(PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.InputWaferRingId.PlaceHolder"));

        // Carrier grid
        Grid<Carrier> localCarrierGrid = new Grid<>();
        localCarrierGrid.addThemeVariants(GridVariant.LUMO_COMPACT);
        localCarrierGrid.setWidthFull();
        localCarrierGrid.addColumn(source -> source.getId())
                        .setHeader(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.Magazine.Label"));
        localCarrierGrid.addComponentColumn(source -> {
            Button deleteButton = new Button();
            deleteButton.addClickListener(event -> {
                ListDataProvider<Carrier> dataProvider = (ListDataProvider<Carrier>) localCarrierGrid.getDataProvider();
                dataProvider.getItems().remove(source);
                dataProvider.refreshAll();
            });
            deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            deleteButton.setIcon(new Icon(VaadinIcon.TRASH));
            return deleteButton;
        }).setHeader(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.Actions.Grid.Header"));

        // Wafer ring grid
        Grid<Carrier> localWaferRingGrid = new Grid<>();
        localWaferRingGrid.addThemeVariants(GridVariant.LUMO_COMPACT);
        localWaferRingGrid.setWidthFull();
        localWaferRingGrid.addColumn(source -> source.getId())
                          .setHeader(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.WaferRing.Label"));
        localWaferRingGrid.addComponentColumn(source -> {
            Button deleteButton = new Button();
            deleteButton.addClickListener(event -> {
                ListDataProvider<Carrier> dataProvider = (ListDataProvider<Carrier>) localWaferRingGrid.getDataProvider();
                dataProvider.getItems().remove(source);
                dataProvider.refreshAll();
            });
            deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            deleteButton.setIcon(new Icon(VaadinIcon.TRASH));
            return deleteButton;
        }).setHeader(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.Actions.Grid.Header"));

        // Retain class-level references for accessor/DEO-trigger compatibility
        this.carrierGrid = localCarrierGrid;
        this.waferRingGrid = localWaferRingGrid;

        // Buttons
        Button add = UIUtils.createPrimaryButton(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.Add.Button"));
        Button addWaferRing = UIUtils.createPrimaryButton(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.Add.Button"));
        Button submit = UIUtils.createPrimaryButton(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.Submit.Label"));
        submit.addClickListener(event -> {
            try
            {
                submitMagazine(container, localCarrierGrid, localWaferRingGrid);
            }
            catch (DeoExecutionException exception)
            {
                handleException(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        // Wire action listeners
        registerActionListener(input, inputWaferRing, add, addWaferRing, localCarrierGrid, localWaferRingGrid);

        FormLayout.FormItem input1 = createFormItem(input, PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.MagazineId.label"));
        FormLayout.FormItem input2 = createFormItem(inputWaferRing, PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.WaferRingId.label"));

        FlexBoxLayout inputLayout = new FlexBoxLayout();
        inputLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        inputLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        inputLayout.setSpacing(Right.M, Bottom.XS);
        inputLayout.setAlignItems(FlexComponent.Alignment.BASELINE);
        inputLayout.add(input1, add);

        // Populate carrier list
        List<Carrier> carriersList = new ArrayList<>();
        List<Carrier> waferRingsList = new ArrayList<>();
        Boolean validateWaferRing = container.getPropertyContainer().getString("TI_IsWRValidateRequired", "false").equals("true");
        String className = getClass().getSimpleName();
        if (className.equals("TiCarrierValidationPage") && container.isAllowCarrierValidation())
        {
            carriersList = _job.getCarriers().stream()
                               .filter(carrier -> !carrier.getPropertyContainer().getBoolean("IsWaferRing", false))
                               .filter(carrier -> carrier.getPropertyContainer().getBoolean("IsValidated", false))
                               .collect(Collectors.toList());
            if (validateWaferRing)
            {
                waferRingsList = _job.getCarriers().stream()
                                     .filter(carrier -> carrier.getPropertyContainer().getBoolean("IsWaferRing", false))
                                     .filter(carrier -> carrier.getPropertyContainer().getBoolean("IsValidated", false))
                                     .collect(Collectors.toList());
            }
        }
        else if (!TiConfig.enforceCarrierAssociation(container.getWIPFlag()))
        {
            List<Carrier> finalCarrierList = new ArrayList<>();
            _job.getCarriers().forEach(carrier -> {
                String containerId = carrier.getPropertyContainer().getString("ContainerId", "");
                if (containerId.equals(container.getId()))
                {
                    finalCarrierList.add(carrier);
                }
            });
            carriersList = finalCarrierList;
        }
        localCarrierGrid.setItems(carriersList);

        VerticalLayout currentMagazineLayout = createGridLayout(localCarrierGrid);

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submit);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);

        if (validateWaferRing)
        {
            FlexBoxLayout inputLayoutWR = new FlexBoxLayout();
            inputLayoutWR.setFlexDirection(FlexLayout.FlexDirection.ROW);
            inputLayoutWR.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
            inputLayoutWR.setSpacing(Right.M, Bottom.XS);
            inputLayoutWR.setAlignItems(FlexComponent.Alignment.BASELINE);
            inputLayoutWR.add(input2, addWaferRing);

            localWaferRingGrid.setItems(waferRingsList);

            VerticalLayout currentWaferRingLayout = createGridLayout(localWaferRingGrid);
            detailLayout.add(inputLayout, currentMagazineLayout, inputLayoutWR, currentWaferRingLayout, actionLayout);
        }
        else
        {
            detailLayout.add(inputLayout, currentMagazineLayout, actionLayout);
        }

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.add(detailLayout);
        return mainLayout;
    }

    private void registerActionListener(TextField input, TextField inputWaferRing, Button add, Button addWaferRing, Grid<Carrier> localCarrierGrid, Grid<Carrier> localWaferRingGrid)
    {
        add.addClickListener(buttonClickEvent -> {
            if (buttonClickEvent.isFromClient())
            {
                input.blur();
                if ((input.getValue() != null && !input.getValue().isEmpty()))
                {
                    addCarrier(input.getValue(), input, localCarrierGrid);
                }
            }
        });

        input.setValueChangeMode(ValueChangeMode.ON_BLUR);
        input.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                addCarrier(event.getValue(), input, localCarrierGrid);
            }
        });

        input.getElement().addEventListener("keydown", e -> {
            JsonValue jsonValue = e.getEventData().get("element.value");
            String enteredValue;
            if (jsonValue != null && jsonValue.getType() == JsonType.STRING)
            {
                enteredValue = ((JsonString) jsonValue).getString();
            }
            else
            {
                enteredValue = null;
            }
            if (enteredValue != null && !enteredValue.isEmpty())
            {
                UI.getCurrent().access(() -> {
                    addCarrier(enteredValue, input, localCarrierGrid);
                });
            }
        }).addEventData("element.value").setFilter("event.key == 'Enter'");

        addWaferRing.addClickListener(buttonClickEvent -> {
            if (buttonClickEvent.isFromClient() && (inputWaferRing.getValue() != null && inputWaferRing.getValue().length() > 0))
            {
                addWaferRing(inputWaferRing, localWaferRingGrid);
            }
        });
        inputWaferRing.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                addWaferRing(inputWaferRing, localWaferRingGrid);
            }
        });
    }

    private void addCarrier(String magazineIdInputValue, TextField input, Grid<Carrier> localCarrierGrid)
    {
        try
        {
            ListDataProvider<Carrier> dataProvider = (ListDataProvider<Carrier>) localCarrierGrid.getDataProvider();

            validateAddMagazineValue(dataProvider, magazineIdInputValue);

            addGridMagazineValue(localCarrierGrid, dataProvider, magazineIdInputValue);

            TiUtils.clearInputValue(input);
        }
        catch (Exception exception)
        {
            TiUtils.clearInputValue(input);
            handleException(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
        }
    }

    private void addWaferRing(TextField inputWaferRing, Grid<Carrier> localWaferRingGrid)
    {
        try
        {
            String magazineIdInputValue = inputWaferRing.getValue().trim();

            ListDataProvider<Carrier> dataProvider = (ListDataProvider<Carrier>) localWaferRingGrid.getDataProvider();

            validateAddMagazineValue(dataProvider, magazineIdInputValue);

            addGridMagazineValue(localWaferRingGrid, dataProvider, magazineIdInputValue);

            inputWaferRing.clear();
        }
        catch (Exception exception)
        {
            handleException(PacAllI18n.localize(TiMagazineRegistrationPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
        }
    }

    private void validateAddMagazineValue(ListDataProvider<Carrier> dataProvider, String newMagazineValue)
        throws Exception
    {
        List<Carrier> dataList = new ArrayList<>(dataProvider.getItems());

        if (newMagazineValue.equals(""))
        {
            throw new Exception(PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.MagazineId.validate.Error"));
        }

        boolean isEqualMagazineId = dataList.stream().anyMatch(value -> {
            return value.toString().equalsIgnoreCase(newMagazineValue);
        });

        if (isEqualMagazineId)
        {
            throw new Exception(PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.Create.MagazineId.Success", newMagazineValue));
        }

        triggerQueryCarrierSlotMap(newMagazineValue);
    }

    private void addGridMagazineValue(Grid<Carrier> grid, ListDataProvider<Carrier> dataProvider, String newMagazineValue)
    {
        List<Carrier> dataList = new ArrayList<>(dataProvider.getItems());

        dataList.add(new Carrier(newMagazineValue));
        dataProvider.getItems().clear();
        dataProvider.getItems().addAll(dataList);
        grid.getDataProvider().refreshAll();
    }

    private VerticalLayout createGridLayout(Grid<Carrier> current)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.add(current);

        return layout;
    }

    private FormLayout.FormItem createFormItem(TextField field, String labelText)
    {
        FormLayout layout = new FormLayout();
        FormLayout.FormItem item = layout.addFormItem(field, labelText);
        item.getElement().getStyle().set("--vaadin-form-item-label-width", "7em");
        return item;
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

    public static TiMagazineRegistrationPage createTiScanMagazinePage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = container;
        if (useMainContainer)
        {
            localContainer = null;
        }
        return new TiMagazineRegistrationPage(job, localContainer);
    }

    @Override
    public String getTabLabelText()
    {
        if (getContainer().getDOState().equals(TiContainerState.COMPLETED))
        {
            return PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.OutputMagazine.label");
        }

        return PacAllI18n.localize(TiMagazineRegistrationPage.class, "TiMagazineRegistrationPage.InputMagazine.label");
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT, sortSequence = 0,
        input = {@DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
                 @DeoParameter(id = DEO_PARAMETER_MAGAZINE_LIST, type = ArrayList.class),
                 @DeoParameter(id = DEO_PARAMETER_WAFERRING_LIST, type = ArrayList.class)})
    public void triggerSubmitMagazineId()
        throws DeoExecutionException
    {
        submitMagazine(getContainer(), carrierGrid, waferRingGrid);
    }

    protected void submitMagazine(TiContainer container, Grid<Carrier> localCarrierGrid, Grid<Carrier> localWaferRingGrid)
        throws DeoExecutionException
    {
        ListDataProvider<Carrier> dataProviderCarrier = (ListDataProvider<Carrier>) localCarrierGrid.getDataProvider();
        ArrayList<Carrier> magazineArrayList = new ArrayList<>(dataProviderCarrier.getItems());

        ListDataProvider<Carrier> dataProviderWaferRing = (ListDataProvider<Carrier>) localWaferRingGrid.getDataProvider();
        ArrayList<Carrier> waferRingArrayList = new ArrayList<>(dataProviderWaferRing.getItems());

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, container);
        bindingMap.put(DEO_PARAMETER_MAGAZINE_LIST, magazineArrayList);
        bindingMap.put(DEO_PARAMETER_WAFERRING_LIST, waferRingArrayList);
        getDeoEventDispatcher().notifyEvent(TiMagazineRegistrationPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_QUERY_CARRIER_SLOT_MAP, sortSequence = 0,
        input = {@DeoParameter(id = DEO_PARAMETER_CARRIER_ID, type = String.class)
        })
    public void triggerQueryCarrierSlotMap(String carrierId)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CARRIER_ID, carrierId);
        getDeoEventDispatcher().notifyEvent(TiMagazineRegistrationPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_QUERY_CARRIER_SLOT_MAP, bindingMap);
    }

    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);

        Throwable rootCause = TiUtils.getExceptionRootCause(th);

        String message = rootCause.getMessage();
        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
    }

    public Grid<Carrier> getCarrierGrid()
    {
        return carrierGrid;
    }

    public Grid<Carrier> getWaferRingGrid()
    {
        return waferRingGrid;
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }

    @Override
    protected void onDetach(com.vaadin.flow.component.DetachEvent detachEvent) {
        // Break child->parent lambda-closure chains BEFORE super.onDetach() so
        // pending UI.beforeClientResponse entries from TabSheet.add(tab, this)
        // can release their reference to this page.
        try {
            getElement().removeAllChildren();
        } catch (Exception ignored) {
        }
        super.onDetach(detachEvent);
        cleanupPageResources();
        // Null large UI graph fields so the retained graph (two grids + their
        // ListDataProviders + listeners) becomes GC-eligible immediately.
        mainLayout = null;
        carrierGrid = null;
        waferRingGrid = null;
    }

    @Override
    public void cleanupPageResources() {
        try {
            if (carrierGrid != null) {
                clearProviderItems(carrierGrid.getDataProvider());
                carrierGrid.setDataProvider(new ListDataProvider<>(new ArrayList<>()));
            }
            if (waferRingGrid != null) {
                clearProviderItems(waferRingGrid.getDataProvider());
                waferRingGrid.setDataProvider(new ListDataProvider<>(new ArrayList<>()));
            }
        } catch (Exception ignored) {
            // Non-critical cleanup; must not block detach
        }
    }

    private void clearProviderItems(Object provider) {
        if (provider instanceof ListDataProvider) {
            try {
                ((ListDataProvider<?>) provider).getItems().clear();
            } catch (Exception ignored) {
            }
        }
    }
}
