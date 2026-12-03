/*
 * Copyright (c) 2026, Texas Instruments Incorporated
 * All Rights Reserved.
 *
 * Texas Instruments Incorporated ("TI")
 * 12500 TI Blvd
 * Dallas, TX 75243
 * USA
 *
 * This software is the property of Texas Instruments Incorporated and is
 * furnished under a license. It may only be used, copied, modified, or
 * distributed in accordance with the terms of such license or as otherwise
 * permitted by Texas Instruments Incorporated or an authorized third party.
 *
 * TI's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.observer.DomainObjectChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectEventListener;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;
import de.znt.zutil.container.PropertyContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

@DeoProvider(id = TiSmsWipDataCollectionPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiSmsWipDataCollectionPage.DEO_TRIGGER_CATEGORY, sortSequence = 4)
    })
public class TiSmsWipDataCollectionPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final Logger logger = LoggerFactory.getLogger(TiSmsWipDataCollectionPage.class);

    public static final  String DEO_TRIGGER_PROVIDER = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY = "WIPDataSetup";
    private static final String DEO_TRIGGER_SUBMIT   = "Submit";

    private static final String DEO_PARAMETER_CONTAINER            = "TiContainer";
    private static final String DEO_PARAMETER_DATA_COLLECTION_PLAN = "DataCollectionPlan";
    public static final  String WIP_DATA_VALUE                     = "WipDataValue";

    private final String        CLASS_NAME = "sms-wip-data-collection";
    private       FlexBoxLayout mainLayout;

    private final TiProcessJob _job;
    private final TiContainer  _container;

    //private final Map<DataCollectionItem, Grid<DataCollectionItem>> itemToGridMap = new HashMap<>();
    // Map to store TextField/Checkbox components for each item and occurrence index
    // Key: DataCollectionItem, Value: Map<occurrence index, Component>
    private final Map<DataCollectionItem, Map<Integer, Component>> itemComponentsMap = new HashMap<>();

    // Allow to auto update the UI field if the dataCollectionItem get modified in the backend.
    // Rely on dataCollectionItem.notifyListeners() to be called by the backend code.
    private final DomainObjectEventListener dataCollectionItemEventListener = event ->
            {
                logger.debug("Received {}", event);
                if (event.getEventType() == DomainObjectChangedEvent.EVENT_UPDATED
                        && event.getSource() instanceof DataCollectionItem source
                        && getUI().isPresent()) {
                            UI ui = getUI().get();
                            ui.access(() -> {
                                refreshDataCollectionItem(source);
                            });
                }
            };

    // Keep track of the dataCollectionItems (accumulated across all containers in batch mode)
    List<DataCollectionItem> items = new ArrayList<>();

    private TiSmsWipDataCollectionPage(TiProcessJob job, TiContainer container)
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
            if (localContainer == null && _job.getMainContainer().isPresent())
            {
                localContainer = _job.getMainContainer().get();
            }

            if (localContainer != null) {
                Component detailLayout = createContent(localContainer);

                mainLayout = new FlexBoxLayout();
                mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
                TiUtils.applyMainLayoutMargin(mainLayout);
                mainLayout.add(detailLayout);

                setViewContent(mainLayout);

            } else {

                logger.warn("Container not found");

            }
        }
    }



    private Component createBatchContent()
    {
        Div content;
        Map<String, Component> tabContentMap;

        ComboBox<String> containerComboBox = new ComboBox<>("Select Container");
        String[] containerNameList = TiUtils.getContainerNameList(_job);
        containerComboBox.setItems(containerNameList);
        String longestString = _job.getContainers().stream()
                                   .map(TiContainer::getId)
                                   .max(Comparator.comparingInt(String::length))
                                   .orElse("Default");
        int estimatedWidth = longestString.length() * 25;
        containerComboBox.setWidth(estimatedWidth + "px");

        content = new Div();
        content.setWidthFull();
        content.getStyle().set("padding-top", "var(--lumo-space-r-m)");

        tabContentMap = new HashMap<>();
        _job.getContainers().forEach(container -> {
            String containerId = container.getId();
            tabContentMap.put(containerId, createContent(container));
        });

        containerComboBox.addValueChangeListener(event -> {
            String selectedContainerId = event.getValue();
            Component selectedContent = tabContentMap.get(selectedContainerId);
            content.removeAll();
            if (selectedContent != null)
            {
                content.add(selectedContent);
            }
        });

        if (!tabContentMap.isEmpty())
        {
            String firstContainerId = _job.getContainers().get(0).getId();
            containerComboBox.setValue(firstContainerId);
            Component firstContent = tabContentMap.get(firstContainerId);
            if (firstContent != null)
            {
                content.add(firstContent);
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
        Button submit = UIUtils.createPrimaryButton(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.SubmitWipData.Label"));

        List<DataCollectionItem> containerItems = getDataCollectionItems(container);
        items.addAll(containerItems);
        int columnCount = TiConfig.getSmsWipDataGridColumnCount();
        String colWidth  = (100 / columnCount) + "%";

        FlexLayout gridsLayout = new FlexLayout();
        gridsLayout.setWidth("100%");
        for (int col = 0; col < columnCount; col++)
        {
            int start = (col * containerItems.size()) / columnCount;
            int end   = ((col + 1) * containerItems.size()) / columnCount;
            Grid<DataCollectionItem> grid = createDataGrid();
            List<DataCollectionItem> itemList = containerItems.subList(start, end);
            grid.setItems(itemList);

            Div div = new Div(grid);
            div.getStyle().set("width", colWidth).set("box-sizing", "border-box");
            if (col > 0)
            {
                div.getStyle().set("padding-left", "4px");
            }
            if (col < columnCount - 1)
            {
                div.getStyle().set("padding-right", "4px");
            }
            gridsLayout.add(div);
        }

        submit.addClickListener((event) -> {
            try
            {
                triggerSubmitWIPData(container);
            }
            catch (DeoExecutionException exception)
            {
                handleException(PacAllI18n.localize(TiWipDataCollectionPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        VerticalLayout lotLayout = createVerticalLayout(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.LotWipData.Title"), gridsLayout);

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submit);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.add(lotLayout, actionLayout);

        return detailLayout;
    }

    private Grid<DataCollectionItem> createDataGrid()
    {
        Grid<DataCollectionItem> grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_COMPACT);
        grid.setWidthFull();
        grid.setAllRowsVisible(true);
        grid.addComponentColumn(source -> {
            boolean isRequired = source.getPropertyContainer().getBoolean("IsRequired", false);
            Span span = new Span();
            String html = source.getId();
            if (isRequired)
            {
                html += "<br><div style='color:red'>(REQUIRED)</div>";
            }
            span.getElement().setProperty("innerHTML", html);
            return span;
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.WipDataName.Label"));
        grid.addComponentColumn(this::createValueEditor)
            .setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.WipDataValue.Label"));
        return grid;
    }

    private List<DataCollectionItem> getDataCollectionItems(TiContainer container)
    {
        String dataCollectionPlanId = container.getId() + "_" + container.getDataCollectionPlan();
        DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
        List<DataCollectionItem> items = new ArrayList<>();
        if (dataCollectionPlan != null)
        {
            dataCollectionPlan.getDataCollectionItems().forEach(item -> {
                if (item.isItemData())
                {
                    return;
                }
                boolean isSecurityLevelE = "E".equalsIgnoreCase(item.getPropertyContainer().getString("SecurityLevel", ""));
                boolean isCalculation = item.getPropertyContainer().getBoolean("isCalculation", false);
                if (!isSecurityLevelE && !isCalculation)
                {
                    items.add(item);
                    // Add event listener
                    item.addListener(dataCollectionItemEventListener);
                }
            });
        }
        return items;
    }

    private Component createValueEditor(DataCollectionItem source)
    {
        int occurrence = source.getPropertyContainer().getNumber("Occurrence", 1).intValue();
        if (occurrence <= 1)
        {
            return createSingleValueEditor(source, 1);
        }

        FlexLayout layout = new FlexLayout();
        layout.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        layout.setWidth("100%");
        for (int i = 1; i <= occurrence; i++)
        {
            Component field = createSingleValueEditor(source, i);
            field.getElement().getStyle().set("width", "50%").set("box-sizing", "border-box").set("padding", "2px");
            layout.add(field);
        }
        return layout;
    }

    private Component createSingleValueEditor(DataCollectionItem source, int index)
    {
        String valueKey        = index == 1 ? WIP_DATA_VALUE : WIP_DATA_VALUE + "_" + index;
        String currentValueKey = index == 1 ? "CurrentValue" : "CurrentValue_" + index;
        PropertyContainer propertyContainer = source.getPropertyContainer();
        boolean isReadOnly     = source.getPropertyContainer().getBoolean("isReadOnly", false);

        // Check if this item should have carrierId fields
        // Use PropertyContainer to get the internal KPARM identifier (ParmId) instead of getId() which returns the display label
        String parmId = source.getPropertyContainer().getString("ParmId", "");
        boolean isSupercarrierItem = propertyContainer.getBoolean("isSuperCarrierKparm", false);
        boolean isTrackOutParm = propertyContainer.getBoolean("isTrackOutQtyParm", false);

        if (source.getFieldType().equalsIgnoreCase(DataCollectionItem.FieldType.BOOLEAN.toString()))
        {
            Checkbox wipDataValue = new Checkbox();
            wipDataValue.setWidth("100%");
            wipDataValue.setReadOnly(isReadOnly);
            String wipDataCurrentValue;
            if (TiConfig.isPersistentWipDataValue())
            {
                String existing = source.getPropertyContainer().getString(valueKey, null);
                wipDataCurrentValue = (existing != null) ? existing : source.getPropertyContainer().getString(currentValueKey, "false");
            }
            else
            {
                wipDataCurrentValue = source.getPropertyContainer().getString(currentValueKey, "false");
            }
            wipDataValue.setValue(Boolean.valueOf(wipDataCurrentValue));
            DomainObjects.access(() -> source.getPropertyContainer().setString(valueKey, wipDataCurrentValue));
            wipDataValue.addValueChangeListener(event -> {
                Boolean newVal = event.getValue();
                DomainObjects.access(() -> source.getPropertyContainer().setString(valueKey, newVal.toString()));
            });

            // Store component reference for later updates
            storeComponentReference(source, index, wipDataValue);

            if (isSupercarrierItem)
            {
                return createSupercarrierWrapper(wipDataValue, source, index, isReadOnly);
            }
            return wipDataValue;
        }
        else
        {
            TextField wipDataValueTextField = new TextField();
            wipDataValueTextField.setWidth("100%");
            wipDataValueTextField.setReadOnly(isReadOnly);
            String wipDataCurrentValue;
            if (TiConfig.isPersistentWipDataValue())
            {
                String existing = source.getPropertyContainer().getString(valueKey, null);
                wipDataCurrentValue = (existing != null) ? existing : source.getPropertyContainer().getString(currentValueKey, "");
            }
            else
            {
                wipDataCurrentValue = source.getPropertyContainer().getString(currentValueKey, "");
            }
            // Blank out TrackOutQty parm if ForceKeyInQty is true since we set to -1
            if (TiConfig.isForceKeyInTrackOutQty() && isTrackOutParm && "-1".equals(wipDataCurrentValue)) {
                wipDataValueTextField.setValue("");
            } else {
                wipDataValueTextField.setValue(wipDataCurrentValue);
            }

            DomainObjects.access(() -> source.getPropertyContainer().setString(valueKey, wipDataCurrentValue));
            wipDataValueTextField.setValueChangeMode(ValueChangeMode.EAGER);
            wipDataValueTextField.addValueChangeListener(event -> {
                String newVal = event.getValue();
                DomainObjects.access(() -> {
                    source.getPropertyContainer().setString(valueKey, newVal);
                    // Allow the field to adjust TrackOut qty if not readonly.
                    if (isTrackOutParm && !isReadOnly) {
                        _job.getMainContainer().ifPresent(container -> {
                                    if (newVal == null || newVal.isBlank()) {
                                        container.setTrackOutQty(-1);
                                    } else {
                                        container.setTrackOutQty(Integer.parseInt(newVal));
                                    }
                                });
                    }
                    source.notifyListeners();
                });
            });

            // Store component reference for later updates
            storeComponentReference(source, index, wipDataValueTextField);

            if (isSupercarrierItem)
            {
                return createSupercarrierWrapper(wipDataValueTextField, source, index, isReadOnly);
            }
            return wipDataValueTextField;
        }
    }

    /**
     * Store a reference to the UI component for later updates.
     */
    private void storeComponentReference(DataCollectionItem item, int index, Component component)
    {
        itemComponentsMap.computeIfAbsent(item, k -> new HashMap<>()).put(index, component);
    }

    /**
     * Creates a wrapper layout containing the value editor and two carrierId fields.
     * This is used for supercarrier items that require additional carrier ID inputs.
     *
     * @param valueComponent The main WIP data value component (TextField or Checkbox)
     * @param source The DataCollectionItem containing the data
     * @param index The occurrence index (1-based)
     * @param isReadOnly Whether the fields should be read-only
     * @return VerticalLayout containing value component and carrierId fields
     */
    private Component createSupercarrierWrapper(Component valueComponent,
                                                DataCollectionItem source,
                                                int index,
                                                boolean isReadOnly)
    {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(false);
        wrapper.setWidth("100%");

        // Get configured labels and count
        PropertyContainer propertyContainer = source.getPropertyContainer();
        String supercarrierLabel = propertyContainer.getString("superCarrierLabel", "Super Carrier");
        String carrierLabel = propertyContainer.getString("carrierLabel", "Carrier");
        int carrierCount = propertyContainer.getInteger("carrierCount", 1);

        // Add label for the main value component (SuperCarrier)
        NativeLabel mainLabel = new NativeLabel(supercarrierLabel);
        mainLabel.getElement().getStyle()
            .set("font-size", "0.75rem")
            .set("color", "var(--lumo-secondary-text-color)")
            .set("margin-bottom", "2px");

        wrapper.add(mainLabel, valueComponent);

        // Dynamically create carrier fields based on configured count
        for (int i = 1; i <= carrierCount; i++)
        {
            String carrierIdKey = "CarrierId" + index + "_" + i;

            // Only show label for the first carrier field
            if (i == 1)
            {
                NativeLabel label = new NativeLabel(carrierLabel);
                label.getElement().getStyle()
                    .set("font-size", "0.75rem")
                    .set("color", "var(--lumo-secondary-text-color)")
                    .set("margin-top", "4px")
                    .set("margin-bottom", "2px");
                wrapper.add(label);
            }

            // Create text field
            TextField carrierIdField = new TextField();
            carrierIdField.setWidth("100%");
            carrierIdField.setReadOnly(isReadOnly);
            if (i > 1)
            {
                carrierIdField.getElement().getStyle().set("margin-top", "4px");
            }
            String currentCarrierId = source.getPropertyContainer().getString(carrierIdKey, "");
            carrierIdField.setValue(currentCarrierId);
            carrierIdField.setValueChangeMode(ValueChangeMode.EAGER);
            carrierIdField.addValueChangeListener(event -> {
                String newVal = event.getValue();
                DomainObjects.access(() -> source.getPropertyContainer().setString(carrierIdKey, newVal));
            });

            wrapper.add(carrierIdField);
        }

        return wrapper;
    }

    private VerticalLayout createVerticalLayout(String title, Component component)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        if (title != null)
        {
            NativeLabel h4Label = UIUtils.createH4NativeLabel(title);
            layout.add(h4Label);
        }
        layout.add(component);
        return layout;
    }

    public static TiSmsWipDataCollectionPage createTiSmsWipDataCollectionPage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = useMainContainer ? null : container;
        return new TiSmsWipDataCollectionPage(job, localContainer);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.WipData.Label");
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT, sortSequence = 0,
        input = {@DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
                 @DeoParameter(id = DEO_PARAMETER_DATA_COLLECTION_PLAN, type = DataCollectionPlan.class),})
    public void triggerSubmitWIPData(TiContainer container)
        throws DeoExecutionException
    {
        String dataCollectionPlanId = container.getId() + "_" + container.getDataCollectionPlan();
        DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, container);
        bindingMap.put(DEO_PARAMETER_DATA_COLLECTION_PLAN, dataCollectionPlan);
        getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT, bindingMap);
    }

    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);
        Throwable rootCause = TiUtils.getExceptionRootCause(th);
        NotificationDialog errorOnAction = NotificationDialog.createError(title, rootCause.getMessage());
        errorOnAction.open();
    }

    /**
     * Refreshes UI components for a specific DataCollectionItem by directly updating
     * the TextField/Checkbox values from PropertyContainer.
     */
    private void refreshDataCollectionItem(DataCollectionItem item)
    {
        logger.debug("Refreshing UI for DataCollectionItem: {}", item.getId());

        // Get all components for this item
        Map<Integer, Component> components = itemComponentsMap.get(item);
        if (components != null && !components.isEmpty())
        {
            PropertyContainer pc = item.getPropertyContainer();
            boolean isTrackOutParm = pc.getBoolean("isTrackOutQtyParm", false);

            // Update each component
            components.forEach((index, component) -> {
                String valueKey = index == 1 ? WIP_DATA_VALUE : WIP_DATA_VALUE + "_" + index;
                String currentValueKey = index == 1 ? "CurrentValue" : "CurrentValue_" + index;

                String newValue;
                if (TiConfig.isPersistentWipDataValue())
                {
                    String existing = pc.getString(valueKey, null);
                    newValue = (existing != null) ? existing : pc.getString(currentValueKey, "");
                }
                else
                {
                    newValue = pc.getString(currentValueKey, "");
                }

                // Update TextField
                if (component instanceof TextField textField)
                {
                    // Handle TrackOutQty special case
                    if (TiConfig.isForceKeyInTrackOutQty() && isTrackOutParm && "-1".equals(newValue))
                    {
                        newValue = "";
                    }
                    if (!textField.getValue().equals(newValue))
                    {
                        textField.setValue(newValue);
                        logger.debug("Updated TextField for {} index {} with value: {}", item.getId(), index, newValue);
                    }
                }
                // Update Checkbox
                else if (component instanceof Checkbox checkbox)
                {
                    boolean boolValue = Boolean.parseBoolean(newValue);
                    if (checkbox.getValue() != boolValue)
                    {
                        checkbox.setValue(boolValue);
                        logger.debug("Updated Checkbox for {} index {} with value: {}", item.getId(), index, boolValue);
                    }
                }
            });
            logger.debug("Refreshed {} components for DataCollectionItem: {}", components.size(), item.getId());
        }
        else
        {
            logger.warn("No components found for DataCollectionItem: {}", item.getId());
        }
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        super.onDetach(detachEvent);
        // Remove listeners
        Optional.ofNullable(items)
                .ifPresent(items ->
                        items.forEach(item ->
                                item.removeListener(dataCollectionItemEventListener)));
        // Clean up component references
        itemComponentsMap.clear();
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
