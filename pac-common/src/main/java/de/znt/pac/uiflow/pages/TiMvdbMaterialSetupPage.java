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

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.pac.PacConfig;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Bottom;
import de.znt.pac.uiflow.util.size.Left;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.util.TiUtils;
import de.znt.services.restclient.RestException;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.*;

@NavigationItem(icon = VaadinIcon.TOOLBOX, title = "View / Change Material")
@Route(value = "mvdbMaterialSetup", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
        categories = {@DeoCategory(id = TiMvdbMaterialSetupPage.DEO_TRIGGER_CATEGORY, sortSequence = 3)
        })
public class TiMvdbMaterialSetupPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_CATEGORY              = "MvdbMaterialSetup";
    public static final  String DEO_TRIGGER_GET_MATERIAL_SETUP    = "GetMaterialSetup";
    public static final  String DEO_TRIGGER_UPDATE_MATERIAL_SETUP = "UpdateMaterialSetup";
    public static final  String DEO_PARAMETER_TOOL_ID             = "ToolId";
    public static final  String DEO_PARAMETER_AREA                = "Area";
    public static final  String DEO_PARAMETER_MATERIAL_SETUPS     = "MaterialSetups";
    private static final String CLASS_NAME                        = "mvdb-material-setup";
    private static final String PROPERTY_MATERIAL_DETAIL          = "Material.Setup.Properties";
    private static final String PROPERTY_MATERIAL_COMPONENT       = "Material.Setup.Component.";

    private FlexBoxLayout  mainLayout;
    private FlexBoxLayout  actionLayout;
    private Button         saveButton;
    private Button         cancelButton;
    private List<String>   displayItems;
    private Map<String, Object> itemData;
    private Map<String, TextField> fieldMap;
    private Map<String, Button> editButtonMap;
    private Map<String, Object> originalValues;
    private Map<String, String> originalValueStrings;
    private Map<String, String> labelToNameMapping;
    private String currentToolId;
    private String currentArea;

    private Equipment            _equipment;

    public TiMvdbMaterialSetupPage()
    {
        this(new ArrayList<>(), new HashMap<>());
    }


    /**
     * Constructor for TiMvdbMaterialSetupPage
     * @param displayItems list of property names to display
     * @param itemData map containing the item data to display and edit
     */
    public TiMvdbMaterialSetupPage(List<String> displayItems, Map<String, Object> itemData)
    {
        this.displayItems = displayItems != null ? displayItems : new ArrayList<>();
        this.itemData = itemData != null ? itemData : new LinkedHashMap<>();
        this.fieldMap = new LinkedHashMap<>();
        this.editButtonMap = new LinkedHashMap<>();
        this.originalValues = new LinkedHashMap<>();
        this.originalValueStrings = new LinkedHashMap<>();
        this.labelToNameMapping = new LinkedHashMap<>();

        setId(CLASS_NAME);
        setViewContent(createContent());
        registerActionListener();
        loadMaterialSetupData();
    }

    /**
     * Alternative constructor with property-based display items
     * @param itemData map containing the item data to display and edit
     */
    public TiMvdbMaterialSetupPage(Map<String, Object> itemData)
    {
        this(getDisplayItemsFromConfig(), itemData);
    }

    /**
     * Retrieves display items from configuration
     */
    private static List<String> getDisplayItemsFromConfig()
    {
        String[] displayItemArray = PacConfig.getStringArrayProperty(PROPERTY_MATERIAL_DETAIL, "", ",");
        return Arrays.asList(displayItemArray);
    }

    /**
     * Creates the main content layout following TiMaterialSetupPage pattern with FlexBoxLayout
     */
    private FlexBoxLayout createContent()
    {
        _equipment = getDeoManager().getGlobalBindingParameter(Equipment.class);
        mainLayout = new FlexBoxLayout();

        // Create a multi-column form container; column count is driven by GUI.MvdbMaterialSetup.ColumnCount
        int columnCount = TiConfig.getMvdbMaterialSetupColumnCount();
        String colWidth = columnCount == 1 ? "100%" : (90 / columnCount) + "%";

        FlexBoxLayout formContainer = new FlexBoxLayout();
        formContainer.setFlexDirection(FlexLayout.FlexDirection.ROW);
        formContainer.setAlignItems(FlexComponent.Alignment.START);
        formContainer.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        formContainer.setWidth("100%");
        formContainer.getStyle().set("gap", "var(--lumo-space-xl)");

        List<FlexBoxLayout> columnContainers = new ArrayList<>();
        for (int col = 0; col < columnCount; col++)
        {
            FlexBoxLayout columnContainer = new FlexBoxLayout();
            columnContainer.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
            columnContainer.setAlignItems(FlexComponent.Alignment.CENTER);
            columnContainer.setWidth(colWidth);
            columnContainer.getStyle()
                           .set("background", "white")
                           .set("border-radius", "var(--lumo-border-radius-m)")
                           .set("padding", "var(--lumo-space-m)");
            columnContainers.add(columnContainer);
            formContainer.add(columnContainer);
        }

        int size = displayItems.size();
        for (int col = 0; col < columnCount; col++)
        {
            int start = (col * size) / columnCount;
            int end   = ((col + 1) * size) / columnCount;
            for (int i = start; i < end; i++)
            {
                String trimmedProperty = displayItems.get(i).trim();
                Object value = itemData.getOrDefault(trimmedProperty, "");
                String valueStr = value != null ? value.toString() : "";
                createEditableFormItem(valueStr, trimmedProperty, columnContainers.get(col));
            }
        }

        // Create detailLayout using FlexBoxLayout - matching TiMaterialSetupPage pattern
        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.setMargin(Top.L, Left.L, Right.L, Bottom.L);
        detailLayout.add(formContainer);

        // Create action buttons
        createActionButtons();
        detailLayout.add(actionLayout);

        // Create and add header label - matching TiMaterialSetupPage
        NativeLabel h3Label = UIUtils.createH3NativeLabel(PacAllI18n.localize(TiMvdbMaterialSetupPage.class, "TiMvdbMaterialSetupPage.MaterialSetup.Label", "Material Setup"));
        h3Label.getStyle().set("padding-top", "var(--lumo-space-l)");
        h3Label.getStyle().set("padding-left", "var(--lumo-space-l)");

        // Apply margins and direction - matching TiMaterialSetupPage structure
        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        mainLayout.add(h3Label);
        mainLayout.add(detailLayout);

        return mainLayout;
    }


    /**
     * Creates editable form item with Edit button - locked for editing by default
     * @param value the initial value
     * @param label the form label
     * @param formContainer the flex layout to add the row to
     */
    private TextField createEditableFormItem(String value, String label, FlexBoxLayout formContainer)
    {
        if (value == null || value.startsWith("null"))
        {
            value = "";
        }

        TextField propertyValue = new TextField();
        propertyValue.setValue(value);
        propertyValue.setReadOnly(true);

        // Store original values for potential revert
        final String finalLabel = label;
        fieldMap.put(finalLabel, propertyValue);
        originalValues.put(finalLabel, itemData.getOrDefault(finalLabel, ""));
        originalValueStrings.put(finalLabel, value);

        // Create Edit button for this row
        Button editButton = UIUtils.createPrimaryButton("Edit");
        editButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        editButtonMap.put(finalLabel, editButton);

        // Wrap Edit button in a FlexLayout
        FlexBoxLayout buttonLayout = new FlexBoxLayout(editButton);
        buttonLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        buttonLayout.setWidth("auto");

        // Create right-aligned label
        NativeLabel labelComponent = new NativeLabel(label);
        labelComponent.setWidth("40%");
        labelComponent.getStyle().set("text-align", "right");
        labelComponent.getStyle().set("padding-right", "var(--lumo-space-s)");

        // Create horizontal layout for label, field and button
        HorizontalLayout rowLayout = new HorizontalLayout();
        rowLayout.setWidthFull();
        rowLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        rowLayout.add(labelComponent, propertyValue, buttonLayout);
        rowLayout.expand(propertyValue);
        rowLayout.getStyle().set("margin-bottom", "var(--lumo-space-m)");

        // Add listener to Edit button
        editButton.addClickListener(event -> {
            propertyValue.setReadOnly(false);
            propertyValue.setAutoselect(true);
            propertyValue.focus();
            editButton.setEnabled(false);
        });

        // Add listener to update item data when value changes
        propertyValue.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                String newValue = event.getValue();
                DomainObjects.access(() -> {
                    itemData.put(finalLabel, newValue);
                });
            }
        });

        // Add row to form container
        formContainer.add(rowLayout);

        return propertyValue;
    }

    /**
     * Creates action buttons (Cancel and Save) - centered with spacing
     */
    private void createActionButtons()
    {
        cancelButton = UIUtils.createPrimaryButton("Cancel");
        saveButton = UIUtils.createPrimaryButton("Save");

        actionLayout = new FlexBoxLayout(cancelButton, saveButton);
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setMargin(Top.L);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        actionLayout.getStyle().set("gap", "var(--lumo-space-m)");
    }

    /**
     * Registers action listeners for buttons
     */
    private void registerActionListener()
    {
        saveButton.addClickListener(buttonClickEvent -> {
            try
            {
                executeSave();
            }
            catch (Exception e)
            {
                e.printStackTrace();
                handleException("Save Error", e);
            }
        });

        cancelButton.addClickListener(buttonClickEvent -> {
            try
            {
                executeCancel();
            }
            catch (Exception e)
            {
                e.printStackTrace();
                handleException("Cancel Error", e);
            }
        });
    }

    /**
     * Execute save operation - sends update REST request, keeps new values, locks all fields, and re-enables Edit buttons
     */
    protected void executeSave()
    {
        _equipment = getDeoManager().getGlobalBindingParameter(Equipment.class);
        String toolId = _equipment.getSystemId();
        String area = PacConfig.getStringProperty("Mvdb.Area", "");

        try
        {
            // Retrieve updated information from the UI text fields
            Map<String, List<String>> nameToValuesMap = new LinkedHashMap<>();
            for (Map.Entry<String, TextField> entry : fieldMap.entrySet())
            {
                String label = entry.getKey();
                String name = labelToNameMapping.get(label);
                String value = entry.getValue().getValue();

                List<String> values = nameToValuesMap.computeIfAbsent(name, k -> new ArrayList<>());
                values.add(value);

                // Update itemData with the current UI value
                itemData.put(label, value);
            }

            // Call update material setup with fresh toolId and area
            updateMaterialSetup(toolId, area, nameToValuesMap);

            // Lock all fields and update original values to current values
            for (Map.Entry<String, TextField> entry : fieldMap.entrySet())
            {
                String fieldLabel = entry.getKey();
                TextField field = entry.getValue();

                // Lock the field (read-only)
                field.setReadOnly(true);

                // Update original values to current values for future reverts
                String currentValue = field.getValue();
                originalValueStrings.put(fieldLabel, currentValue);
                originalValues.put(fieldLabel, itemData.getOrDefault(fieldLabel, currentValue));

                // Re-enable Edit button
                Button editButton = editButtonMap.get(fieldLabel);
                if (editButton != null)
                {
                    editButton.setEnabled(true);
                }
            }
        }
        catch (DeoExecutionException e)
        {
            String message = buildSaveErrorMessage(toolId, area, e);
            handleException(PacAllI18n.localize(TiMvdbMaterialSetupPage.class, "CommonUiPage.ErrorOnAction.Title"),
                            new RuntimeException(message));
        }
    }

    private String buildSaveErrorMessage(String toolId, String area, Throwable th)
    {
        Throwable current = th;
        while (current != null)
        {
            if (current instanceof RestException)
            {
                RestException restEx = (RestException) current;
                int code = restEx.getHttpResponseCode();
                String body = restEx.getMessage();
                return String.format("Failed to save material setup for %s/%s: HTTP %d, %s", toolId, area, code, body);
            }
            current = current.getCause();
        }

        Throwable root = TiUtils.getExceptionRootCause(th);
        String detail = root.getMessage() != null ? root.getMessage() : th.getMessage();
        return String.format("Failed to save material setup for %s/%s: %s", toolId, area, detail);
    }

    /**
     * Execute cancel operation - reverts all changes, locks all fields, and re-enables Edit buttons
     */
    protected void executeCancel()
    {
        // Revert all field values to original and lock them
        for (Map.Entry<String, TextField> entry : fieldMap.entrySet())
        {
            String fieldLabel = entry.getKey();
            TextField field = entry.getValue();

            // Revert to original value
            String originalValue = originalValueStrings.getOrDefault(fieldLabel, "");
            field.setValue(originalValue);
            field.setReadOnly(true);

            // Re-enable Edit button
            Button editButton = editButtonMap.get(fieldLabel);
            if (editButton != null)
            {
                editButton.setEnabled(true);
            }

            // Revert itemData
            Object originalItemValue = originalValues.getOrDefault(fieldLabel, "");
            DomainObjects.access(() -> {
                itemData.put(fieldLabel, originalItemValue);
            });
        }
    }

    /**
     * Handle exceptions with error dialog
     */
    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);

        Throwable rootCause = TiUtils.getExceptionRootCause(th);
        String message = rootCause.getMessage();
        if (message == null || message.isEmpty())
        {
            message = "An unexpected error occurred";
        }

        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
    }

    /**
     * Gets the button for save action
     */
    public Button getSaveButton()
    {
        return saveButton;
    }

    /**
     * Gets the button for cancel action
     */
    public Button getCancelButton()
    {
        return cancelButton;
    }

    /**
     * Gets the current item data
     */
    public Map<String, Object> getItemData()
    {
        return itemData;
    }

    /**
     * Gets the display items list
     */
    public List<String> getDisplayItems()
    {
        return displayItems;
    }

    /**
     * Sets the display items list
     */
    public void setDisplayItems(List<String> displayItems)
    {
        this.displayItems = displayItems != null ? displayItems : new ArrayList<>();
    }

    /**
     * Adds a value change listener to all form fields
     */
    public void addValueChangeListener(ValueChangeCallback callback)
    {
        // Override if more sophisticated tracking is needed
    }

    /**
     * Callback interface for value changes
     */
    @FunctionalInterface
    public interface ValueChangeCallback
    {
        void onValueChange(String property, Object newValue);
    }

    /**
     * Loads material setup data from the REST request through DEO event
     */
    private void loadMaterialSetupData()
    {
        try
        {
            String toolId = _equipment.getSystemId();
            String area = PacConfig.getStringProperty("Mvdb.Area","");

            Map<String, Object> response = getMaterialSetup(toolId, area);

            if (response != null && !response.isEmpty())
            {
                Object setupsObj = response.get("materialsetups");
                List<Map<String, Object>> materialSetupsList = null;

                if (setupsObj instanceof List)
                {
                    materialSetupsList = (List<Map<String, Object>>) setupsObj;
                }

                if (materialSetupsList != null && !materialSetupsList.isEmpty())
                {
                    displayItems.clear();
                    itemData.clear();
                    fieldMap.clear();
                    editButtonMap.clear();
                    originalValues.clear();
                    originalValueStrings.clear();
                    labelToNameMapping.clear();

                    currentToolId = toolId;
                    currentArea = area;

                    // Process each material setup item
                    for (Map<String, Object> setup : materialSetupsList)
                    {
                        String displayName = (String) setup.getOrDefault("displayName", (String) setup.getOrDefault("name", ""));
                        String name = (String) setup.getOrDefault("name", "");

                        // Extract occurrence value
                        int occurrence = 1;
                        Object occurrenceObj = setup.get("occurrence");
                        if (occurrenceObj != null)
                        {
                            try
                            {
                                occurrence = Integer.parseInt(occurrenceObj.toString());
                            }
                            catch (NumberFormatException e)
                            {
                                occurrence = 1;
                            }
                        }

                        // Extract values from the value list
                        List<String> valuesList = new ArrayList<>();
                        Object valueObj = setup.get("value");
                        if (valueObj instanceof List)
                        {
                            List<?> valueList = (List<?>) valueObj;
                            for (Object val : valueList)
                            {
                                if (val != null)
                                {
                                    valuesList.add(val.toString());
                                }
                                else
                                {
                                    valuesList.add("");
                                }
                            }
                        }

                        // Create multiple rows based on occurrence
                        for (int i = 1; i <= occurrence; i++)
                        {
                            String fieldKey = name + "_" + i;
                            String fieldLabel = displayName + (occurrence > 1 ? " (" + i + ")" : "");
                            String fieldValue = (i - 1) < valuesList.size() ? valuesList.get(i - 1) : "";

                            displayItems.add(fieldLabel);
                            itemData.put(fieldLabel, fieldValue);
                            labelToNameMapping.put(fieldLabel, name);
                        }
                    }

                    mainLayout.removeAll();
                    setViewContent(createContent());
                    registerActionListener();
                }
            }
        }
        catch (DeoExecutionException e)
        {
            handleException(PacAllI18n.localize(TiMvdbMaterialSetupPage.class, "CommonUiPage.ErrorOnAction.Title"), e);
        }
    }

    /**
     * Retrieves material setup data from the REST request
     *
     * @param toolId the tool identifier
     * @param area the area identifier
     * @return map containing material setups data
     * @throws DeoExecutionException if the DEO event execution fails
     */
    @DeoTrigger(id = DEO_TRIGGER_GET_MATERIAL_SETUP, sortSequence = 10,
        input = {
            @DeoParameter(id = DEO_PARAMETER_TOOL_ID, type = String.class),
            @DeoParameter(id = DEO_PARAMETER_AREA, type = String.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_MATERIAL_SETUPS, type = Map.class))
    public Map<String, Object> getMaterialSetup(String toolId, String area)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_TOOL_ID, toolId);
        bindingMap.put(DEO_PARAMETER_AREA, area);
        return (Map<String, Object>) getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_GET_MATERIAL_SETUP, bindingMap);
    }

    /**
     * Updates material setup data through PUT REST request
     *
     * @param toolId the tool identifier
     * @param area the area identifier
     * @param nameToValuesMap map containing setup name to values list mapping
     * @throws DeoExecutionException if the DEO event execution fails
     */
    @DeoTrigger(id = DEO_TRIGGER_UPDATE_MATERIAL_SETUP, sortSequence = 11,
            input = {
                    @DeoParameter(id = DEO_PARAMETER_TOOL_ID, type = String.class),
                    @DeoParameter(id = DEO_PARAMETER_AREA, type = String.class),
                    @DeoParameter(id = DEO_PARAMETER_MATERIAL_SETUPS, type = List.class)
            })
    public void updateMaterialSetup(String toolId, String area, Map<String, List<String>> nameToValuesMap)
        throws DeoExecutionException
    {
        // Convert the name to values map to material setup update list
        List<Map<String, Object>> materialsetupsList = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : nameToValuesMap.entrySet())
        {
            Map<String, Object> setupUpdate = new HashMap<>();
            setupUpdate.put("name", entry.getKey());
            setupUpdate.put("value", entry.getValue());
            materialsetupsList.add(setupUpdate);
        }

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_TOOL_ID, toolId);
        bindingMap.put(DEO_PARAMETER_AREA, area);
        bindingMap.put(DEO_PARAMETER_MATERIAL_SETUPS, materialsetupsList);

        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_UPDATE_MATERIAL_SETUP, bindingMap);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiMvdbMaterialSetupPage.class, "TiMvdbMaterialSetupPage.MaterialSetup.Label"); //TI_DEV: convert to I18N
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
