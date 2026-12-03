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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.ComboBoxVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.dialog.DialogVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.HeaderRow;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.grid.editor.Editor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.textfield.TextFieldVariant;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.selection.MultiSelect;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.filter.FilterAllDomainObjects;
import de.znt.pac.domainobject.recipematrix.TiRecipeMatrixEntry;
import de.znt.pac.domainobject.recipematrix.TiRecipeMatrixManager;
import de.znt.pac.mapping.data.MappingConfiguration;
import de.znt.pac.mapping.data.SchemaComponent;
import de.znt.pac.mapping.data.SchemaItem;
import de.znt.pac.mapping.data.SchemaItemType;
import de.znt.pac.mapping.exception.InvalidMappingConfigurationException;
import de.znt.pac.uiflow.components.TiViewUtils;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.components.navigation.bar.TitleBar;
import de.znt.pac.uiflow.model.UiRecipeMatrixObject;
import de.znt.pac.uiflow.model.UiRecipeMatrixObjectFilter;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.util.UIUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@NavigationItem(icon = VaadinIcon.TABLE, title = "Recipe Matrix")
@Route(value = "recipeMatrix", layout = TiNavigationLayout.class, registerAtStartup = false)
public class TiWaferExchangerRecipeMatrixPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{

    public static final String MAPPING_SCHEMA_WAFER_EXCHANGER_UI         = "WaferExchangerUI";
    public static final String MAPPING_SCHEMA_COMPONENT_JOB_TYPE         = "JobType";
    public static final String MAPPING_SCHEMA_COMPONENT_CANISTER_TYPE    = "CanisterType";
    public static final String MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE    = "CassetteType";
    public static final String MAPPING_SCHEMA_COMPONENT_WAFER_SEPARATOR  = "WaferSeparator";
    public static final String MAPPING_SCHEMA_COMPONENT_WAFER_SIZE       = "WaferSize";
    public static final String MAPPING_SCHEMA_COMPONENT_WAFER_THICKNESS  = "WaferThickness";
    public static final String MAPPING_SCHEMA_COMPONENT_ORIGINAL_FACTORY = "OriginalFactory";

    private FlexBoxLayout              mainLayout;
    private Grid<UiRecipeMatrixObject> recipeMatrixEntryGrid;
    private List<UiRecipeMatrixObject> list = new ArrayList<>();
    private TiRecipeMatrixManager      recipeMatrixManager;
    private TextField                  recipeTextField;
    private ComboBox<String>           foup1CassetteTypeComboBox;
    private ComboBox<String>           foup2CassetteTypeComboBox;
    private ComboBox<String>           canisterTypeComboBox;
    private ComboBox<String>           waferSeparatorComboBox;
    private ComboBox<String>           waferThicknessComboBox;
    private ComboBox<String>           waferSizeComboBox;
    private ComboBox<String>           originalFactoryComboBox;
    private ComboBox<String>           jobTypeComboBox;

    Grid.Column<UiRecipeMatrixObject> jobTypeColumn;
    Grid.Column<UiRecipeMatrixObject> originalFactoryColumn;
    Grid.Column<UiRecipeMatrixObject> waferSizeColumn;
    Grid.Column<UiRecipeMatrixObject> waferThicknessColumn;
    Grid.Column<UiRecipeMatrixObject> waferSeparatorColumn;
    Grid.Column<UiRecipeMatrixObject> canisterTypeColumn;
    Grid.Column<UiRecipeMatrixObject> foup1CassetteTypeColumn;
    Grid.Column<UiRecipeMatrixObject> foup2CassetteTypeColumn;
    Grid.Column<UiRecipeMatrixObject> recipeColumn;

    private String jsonFilePath = "config/recipe-matrix/matrix.json";

    public TiWaferExchangerRecipeMatrixPage()
    {
        recipeMatrixManager = getUIModel().getDeoManager().getGlobalBindingParameter(TiRecipeMatrixManager.class);

        setViewContent(createContent());
        bindDataToGrid();

        createFooterLayout(null);
    }

    private void bindDataToGrid()
    {
        loadDataFromJsonFile();

        GridListDataView<UiRecipeMatrixObject> dataView = recipeMatrixEntryGrid.setItems(list);
        recipeMatrixEntryGrid.getDataProvider().refreshAll();

        UiRecipeMatrixObjectFilter filter = new UiRecipeMatrixObjectFilter(dataView);
        HeaderRow filterRow = recipeMatrixEntryGrid.appendHeaderRow();
        if (jobTypeColumn != null)
        {
            filterRow.getCell(jobTypeColumn).setComponent(createFilterHeader(filter::setJobType));
        }
        if (originalFactoryColumn != null)
        {
            filterRow.getCell(originalFactoryColumn).setComponent(createFilterHeader(filter::setOriginalFactory));
        }
        if (waferSizeColumn != null)
        {
            filterRow.getCell(waferSizeColumn).setComponent(createFilterHeader(filter::setWaferSize));
        }
        if (waferThicknessColumn != null)
        {
            filterRow.getCell(waferThicknessColumn).setComponent(createFilterHeader(filter::setWaferThickness));
        }
        if (waferSeparatorColumn != null)
        {
            filterRow.getCell(waferSeparatorColumn).setComponent(createFilterHeader(filter::setWaferSeparator));
        }
        if (canisterTypeColumn != null)
        {
            filterRow.getCell(canisterTypeColumn).setComponent(createFilterHeader(filter::setCanisterType));
        }
        if (foup1CassetteTypeColumn != null)
        {
            filterRow.getCell(foup1CassetteTypeColumn).setComponent(createFilterHeader(filter::setFoup1CassetteType));
        }
        if (foup2CassetteTypeColumn != null)
        {
            filterRow.getCell(foup2CassetteTypeColumn).setComponent(createFilterHeader(filter::setFoup2CassetteType));
        }
        if (recipeColumn != null)
        {
            filterRow.getCell(recipeColumn).setComponent(createFilterHeader(filter::setRecipe));
        }
    }

    private void loadDataFromJsonFile()
    {
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            File file = new File(jsonFilePath);
            List<UiRecipeMatrixObject> entries = new ArrayList<>();
            if (file.exists() && file.length() > 0)
            {
                entries = objectMapper.readValue(file, new TypeReference<List<UiRecipeMatrixObject>>()
                {
                });
            }

            entries.forEach(entry -> {
                list.add(entry);
            });

            List<TiRecipeMatrixEntry> tiRecipeMatrixEntries = recipeMatrixManager.getTiRecipeMatrixEntries(new FilterAllDomainObjects<>());
            tiRecipeMatrixEntries.forEach(entry -> {
                DomainObjects.access(() -> {
                    recipeMatrixManager.removeRecipeMatrixEntry(entry);
                });
            });
            storeInPersistent();

        }
        catch (IOException e)
        {
            e.printStackTrace();
            TiViewUtils.popUpError("Failed to load data from JSON file: " + e.getMessage());
        }
    }

    private void storeInPersistent()
    {
        list.forEach(entry -> {
            TiRecipeMatrixEntry persistentObject = new TiRecipeMatrixEntry();
            persistentObject.setJobType(entry.getJobType());
            persistentObject.setOriginalFactory(entry.getOriginalFactory());
            persistentObject.setWaferSize(entry.getWaferSize());
            persistentObject.setWaferThickness(entry.getWaferThickness());
            persistentObject.setWaferSeparator(entry.getWaferSeparator());
            persistentObject.setCanisterType(entry.getCanisterType());
            persistentObject.setFoup1CassetteType(entry.getFoup1CassetteType());
            persistentObject.setFoup2CassetteType(entry.getFoup2CassetteType());
            persistentObject.setRecipe(entry.getRecipe());

            DomainObjects.access(() -> {
                try
                {
                    recipeMatrixManager.addRecipeMatrixEntry(persistentObject);
                }
                catch (DuplicateItemException e)
                {
                    throw new RuntimeException(e);
                }
            });
        });
    }

    private Component createContent()
    {
        recipeMatrixEntryGrid = new Grid<>(UiRecipeMatrixObject.class, false);
        recipeMatrixEntryGrid.addThemeVariants(GridVariant.LUMO_COLUMN_BORDERS, GridVariant.LUMO_WRAP_CELL_CONTENT, GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        recipeMatrixEntryGrid.setAllRowsVisible(true);
        recipeMatrixEntryGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        recipeMatrixEntryGrid.setSizeFull();

        Binder<UiRecipeMatrixObject> binder = new Binder<>(UiRecipeMatrixObject.class);
        Editor<UiRecipeMatrixObject> editor = recipeMatrixEntryGrid.getEditor();
        editor.setBinder(binder);
        editor.setBuffered(true);

        HeaderRow headerRow = null;

        List<String> columnSelection = getColumnSelection(MAPPING_SCHEMA_COMPONENT_JOB_TYPE);
        if (columnSelection != null && columnSelection.size() > 0)
        {
            jobTypeColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getJobType)
                                                 .setHeader("Job Type")
                                                 .setSortable(true)
                                                 .setResizable(true)
                                                 .setAutoWidth(true);
            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(jobTypeColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_JOB_TYPE, jobTypeColumn.getHeaderText()));

            jobTypeComboBox = new ComboBox<>();
            jobTypeComboBox.setClearButtonVisible(true);
            formatComboBox(jobTypeComboBox);
            jobTypeComboBox.setItems(columnSelection);
            binder.bind(jobTypeComboBox, UiRecipeMatrixObject::getJobType, UiRecipeMatrixObject::setJobType);
            jobTypeColumn.setEditorComponent(jobTypeComboBox);

            jobTypeComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        List<String> columnSelection1 = getColumnSelection(MAPPING_SCHEMA_COMPONENT_ORIGINAL_FACTORY);
        if (columnSelection1 != null && columnSelection1.size() > 0)
        {
            originalFactoryColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getOriginalFactory)
                                                         .setHeader("Original Factory")
                                                         .setSortable(true)
                                                         .setResizable(true)
                                                         .setAutoWidth(true);

            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(originalFactoryColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_ORIGINAL_FACTORY, originalFactoryColumn.getHeaderText()));

            originalFactoryComboBox = new ComboBox<>();
            originalFactoryComboBox.setClearButtonVisible(true);
            formatComboBox(originalFactoryComboBox);
            originalFactoryComboBox.setItems(columnSelection1);
            binder.bind(originalFactoryComboBox, UiRecipeMatrixObject::getOriginalFactory, UiRecipeMatrixObject::setOriginalFactory);
            originalFactoryColumn.setEditorComponent(originalFactoryComboBox);

            originalFactoryComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        List<String> columnSelection2 = getColumnSelection(MAPPING_SCHEMA_COMPONENT_WAFER_SIZE);
        if (columnSelection2 != null && columnSelection2.size() > 0)
        {
            waferSizeColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getWaferSize)
                                                   .setHeader("Wafer Size (mm)")
                                                   .setSortable(true)
                                                   .setResizable(true)
                                                   .setAutoWidth(true);

            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(waferSizeColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_WAFER_SIZE, waferSizeColumn.getHeaderText()));

            waferSizeComboBox = new ComboBox<>();
            waferSizeComboBox.setClearButtonVisible(true);
            formatComboBox(waferSizeComboBox);
            waferSizeComboBox.setItems(columnSelection2);
            binder.bind(waferSizeComboBox, UiRecipeMatrixObject::getWaferSize, UiRecipeMatrixObject::setWaferSize);
            waferSizeColumn.setEditorComponent(waferSizeComboBox);

            waferSizeComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        List<String> columnSelection3 = getColumnSelection(MAPPING_SCHEMA_COMPONENT_WAFER_THICKNESS);
        if (columnSelection3 != null && columnSelection3.size() > 0)
        {
            waferThicknessColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getWaferThickness)
                                                        .setHeader("Wafer Thickness (mils)")
                                                        .setSortable(true)
                                                        .setResizable(true)
                                                        .setAutoWidth(true);

            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(waferThicknessColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_WAFER_THICKNESS, waferThicknessColumn.getHeaderText()));

            waferThicknessComboBox = new ComboBox<>();
            waferThicknessComboBox.setClearButtonVisible(true);
            formatComboBox(waferThicknessComboBox);
            waferThicknessComboBox.setItems(columnSelection3);
            binder.bind(waferThicknessComboBox, UiRecipeMatrixObject::getWaferThickness, UiRecipeMatrixObject::setWaferThickness);
            waferThicknessColumn.setEditorComponent(waferThicknessComboBox);

            waferThicknessComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        List<String> columnSelection4 = getColumnSelection(MAPPING_SCHEMA_COMPONENT_WAFER_SEPARATOR);
        if (columnSelection4 != null && columnSelection4.size() > 0)
        {
            waferSeparatorColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getWaferSeparator)
                                                        .setHeader("Wafer Separator")
                                                        .setSortable(true)
                                                        .setResizable(true)
                                                        .setAutoWidth(true);

            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(waferSeparatorColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_WAFER_SEPARATOR, waferSeparatorColumn.getHeaderText()));

            waferSeparatorComboBox = new ComboBox<>();
            waferSeparatorComboBox.setClearButtonVisible(true);
            formatComboBox(waferSeparatorComboBox);
            waferSeparatorComboBox.setItems(columnSelection4);
            binder.bind(waferSeparatorComboBox, UiRecipeMatrixObject::getWaferSeparator, UiRecipeMatrixObject::setWaferSeparator);
            waferSeparatorColumn.setEditorComponent(waferSeparatorComboBox);

            waferSeparatorComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        List<String> columnSelection5 = getColumnSelection(MAPPING_SCHEMA_COMPONENT_CANISTER_TYPE);
        if (columnSelection5 != null && columnSelection5.size() > 0)
        {
            canisterTypeColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getCanisterType)
                                                      .setHeader("Canister Type")
                                                      .setSortable(true)
                                                      .setResizable(true)
                                                      .setAutoWidth(true);

            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(canisterTypeColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_CANISTER_TYPE, canisterTypeColumn.getHeaderText()));

            canisterTypeComboBox = new ComboBox<>();
            canisterTypeComboBox.setClearButtonVisible(true);
            formatComboBox(canisterTypeComboBox);
            canisterTypeComboBox.setItems(columnSelection5);
            binder.bind(canisterTypeComboBox, UiRecipeMatrixObject::getCanisterType, UiRecipeMatrixObject::setCanisterType);
            canisterTypeColumn.setEditorComponent(canisterTypeComboBox);

            canisterTypeComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        List<String> columnSelection6 = getColumnSelection(MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE);
        if (columnSelection6 != null && columnSelection6.size() > 0)
        {
            foup1CassetteTypeColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getFoup1CassetteType)
                                                           .setHeader("Port1 Cassette Type")
                                                           .setSortable(true)
                                                           .setResizable(true)
                                                           .setAutoWidth(true);

            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(foup1CassetteTypeColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE, foup1CassetteTypeColumn.getHeaderText()));

            foup1CassetteTypeComboBox = new ComboBox<>();
            foup1CassetteTypeComboBox.setClearButtonVisible(true);
            formatComboBox(foup1CassetteTypeComboBox);
            foup1CassetteTypeComboBox.setItems(columnSelection6);
            binder.bind(foup1CassetteTypeComboBox, UiRecipeMatrixObject::getFoup1CassetteType, UiRecipeMatrixObject::setFoup1CassetteType);
            foup1CassetteTypeColumn.setEditorComponent(foup1CassetteTypeComboBox);

            foup1CassetteTypeComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        List<String> columnSelection7 = getColumnSelection(MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE);
        if (columnSelection7 != null && columnSelection7.size() > 0)
        {
            foup2CassetteTypeColumn = recipeMatrixEntryGrid.addColumn(UiRecipeMatrixObject::getFoup2CassetteType)
                                                           .setHeader("Port2 Cassette Type")
                                                           .setSortable(true)
                                                           .setResizable(true)
                                                           .setAutoWidth(true);

            if (headerRow == null)
            {
                headerRow = recipeMatrixEntryGrid.getHeaderRows().get(0);
            }
            headerRow.getCell(foup2CassetteTypeColumn).setComponent(createHeaderComponent(MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE, foup2CassetteTypeColumn.getHeaderText()));

            foup2CassetteTypeComboBox = new ComboBox<>();
            foup2CassetteTypeComboBox.setClearButtonVisible(true);
            formatComboBox(foup2CassetteTypeComboBox);
            foup2CassetteTypeComboBox.setItems(columnSelection7);
            binder.bind(foup2CassetteTypeComboBox, UiRecipeMatrixObject::getFoup2CassetteType, UiRecipeMatrixObject::setFoup2CassetteType);
            foup2CassetteTypeColumn.setEditorComponent(foup2CassetteTypeComboBox);

            foup2CassetteTypeComboBox.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    updateRecipeName(editor.getItem());
                }
            });
        }

        recipeColumn = recipeMatrixEntryGrid.addColumn(new ComponentRenderer<>(entry -> {
                                                Span recipeSpan = new Span(entry.getRecipe());
                                                recipeSpan.getStyle().set("font-weight", "bold");
                                                return recipeSpan;
                                            })).setHeader("Recipe")
                                            .setSortable(true)
                                            .setResizable(true)
                                            .setAutoWidth(true);
        Grid.Column<UiRecipeMatrixObject> editColumn = recipeMatrixEntryGrid.addComponentColumn(source -> {
            Button editButton = new Button(VaadinIcon.EDIT.create());
            editButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
            editButton.addClickListener(e -> {
                if (editor.isOpen())
                {
                    editor.cancel();
                }
                recipeMatrixEntryGrid.getEditor().editItem(source);
            });
            return editButton;
        }).setFrozenToEnd(true).setWidth("100px").setFlexGrow(0);

        Button saveButton = new Button(VaadinIcon.CHECK.create(), e -> editor.save());
        saveButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        Button cancelButton = new Button(VaadinIcon.CLOSE.create(), e -> editor.cancel());
        cancelButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        HorizontalLayout actions = new HorizontalLayout(saveButton, cancelButton);
        actions.setPadding(false);
        actions.setMargin(false);
        editColumn.setEditorComponent(actions);

        recipeTextField = new TextField();
        recipeTextField.setClearButtonVisible(true);
        recipeTextField.setSizeFull();
        binder.bind(recipeTextField, UiRecipeMatrixObject::getRecipe, UiRecipeMatrixObject::setRecipe);
        recipeColumn.setEditorComponent(recipeTextField);

        editor.addCloseListener(event -> {
            recipeMatrixEntryGrid.getDataProvider().refreshItem(event.getItem());
        });

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        mainLayout.add(recipeMatrixEntryGrid);
        mainLayout.setSizeFull();

        return mainLayout;
    }

    private static Component createFilterHeader(Consumer<String> filterChangeConsumer)
    {
        TextField textField = new TextField();
        textField.setValueChangeMode(ValueChangeMode.EAGER);
        textField.setClearButtonVisible(true);
        textField.addThemeVariants(TextFieldVariant.LUMO_SMALL);
        textField.setWidthFull();
        textField.getStyle().set("max-width", "100%");
        textField.addValueChangeListener(event -> {
            filterChangeConsumer.accept(event.getValue());
        });

        return textField;
    }

    private String getValue(String value)
    {
        if (value == null)
        {
            return "";
        }
        return value;
    }

    private void updateRecipeName(UiRecipeMatrixObject entry)
    {
        if (entry != null)
        {
            StringBuilder recipeBuilder = new StringBuilder();

            if (waferSizeComboBox != null)
            {
                String waferSizeTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_WAFER_SIZE, getValue(waferSizeComboBox.getValue()));
                appendTerm(recipeBuilder, waferSizeTerm);
            }
            if (canisterTypeComboBox != null)
            {
                String canisterTypeTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_CANISTER_TYPE, getValue(canisterTypeComboBox.getValue()));
                appendTerm(recipeBuilder, canisterTypeTerm);
            }
            if (jobTypeComboBox != null)
            {
                String jobTypeTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_JOB_TYPE, getValue(jobTypeComboBox.getValue()));
                appendTerm(recipeBuilder, jobTypeTerm);
            }
            if (waferThicknessComboBox != null)
            {
                String waferThicknessTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_WAFER_THICKNESS, getValue(waferThicknessComboBox.getValue()));
                appendTerm(recipeBuilder, waferThicknessTerm);
            }
            if (waferSeparatorComboBox != null)
            {
                String waferSeparatorTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_WAFER_SEPARATOR, getValue(waferSeparatorComboBox.getValue()));
                appendTerm(recipeBuilder, waferSeparatorTerm);
            }
            if (foup1CassetteTypeComboBox != null)
            {
                String foup1CassetteTypeTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE, getValue(foup1CassetteTypeComboBox.getValue()));
                appendTerm(recipeBuilder, foup1CassetteTypeTerm);
            }
            if (foup2CassetteTypeComboBox != null)
            {
                String foup2CassetteTypeTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_CASSETTE_TYPE, getValue(foup2CassetteTypeComboBox.getValue()));
                appendTerm(recipeBuilder, foup2CassetteTypeTerm);
            }
            if (originalFactoryComboBox != null)
            {
                String originalFactoryTerm = mapToWeRecipeTerm(MAPPING_SCHEMA_COMPONENT_ORIGINAL_FACTORY, getValue(originalFactoryComboBox.getValue()));
                appendTerm(recipeBuilder, originalFactoryTerm);
            }

            appendFileExtension(recipeBuilder);
            recipeTextField.setValue(recipeBuilder.toString());
        }
    }

    private void appendFileExtension(StringBuilder recipeBuilder)
    {
        if (recipeBuilder != null && recipeBuilder.length() > 0)
        {
            String recipe = recipeBuilder.toString().trim();
            String tempString = recipeBuilder.toString().toLowerCase().trim();
            if (tempString.contains("unpack"))
            {
                recipeBuilder.setLength(0);
                recipeBuilder.append(recipe + ".upk");
            }
            else if (tempString.contains("pack"))
            {
                recipeBuilder.setLength(0);
                recipeBuilder.append(recipe + ".pck");
            }
            else if (tempString.contains("sort"))
            {
                recipeBuilder.setLength(0);
                recipeBuilder.append(recipe + ".srt");
            }
        }
    }

    private String mapToWeRecipeTerm(String schemaComponentName, String schemaItemName)
    {
        SchemaItem schemaItemByName = getUIModel().getMappingManager().getSchemaItemByName(MAPPING_SCHEMA_WAFER_EXCHANGER_UI, schemaComponentName, schemaItemName);
        if (schemaItemByName != null)
        {
            return schemaItemByName.getUnit();
        }
        else
        {
            //            TiViewUtils.popUpError("Could not find mapping: " + MAPPING_SCHEMA_WAFER_EXCHANGER_UI + "/" + schemaComponentName + "/" + schemaItemName);
            return "";
        }
    }

    private void appendTerm(StringBuilder recipeBuilder, String term)
    {
        if (term != null && term.length() > 0 && !term.equals("NA"))
        {
            recipeBuilder.append(term + " ");
        }
    }

    protected List<String> getColumnSelection(String schemaComponentName)
    {
        SchemaComponent mapping = getUIModel().getMappingManager().getSchemaComponentByName(MAPPING_SCHEMA_WAFER_EXCHANGER_UI, schemaComponentName);
        List<String> selection = new ArrayList<>();
        if (mapping != null)
        {
            List<SchemaItem> items = mapping.getSchemaItems();
            items.forEach(i -> {
                selection.add(i.getName());
            });
        }

        return selection;
    }

    private void formatComboBox(ComboBox<String> comboBox)
    {
        comboBox.addThemeVariants(ComboBoxVariant.LUMO_SMALL);
        comboBox.setSizeFull();
    }

    private void createFooterLayout(Dialog dialog)
    {
        Button addButton = UIUtils.createSuccessButton("Add");
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        addButton.addClickListener(event -> {
            UiRecipeMatrixObject newEntry = new UiRecipeMatrixObject();
            list.add(newEntry);

            recipeMatrixEntryGrid.getDataProvider().refreshAll();
            recipeMatrixEntryGrid.getEditor().editItem(newEntry);
            recipeMatrixEntryGrid.scrollToEnd();
        });

        Button deleteButton = new Button("Delete");
        deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        deleteButton.getStyle().set("margin-right", "auto");
        deleteButton.addClickListener(event -> {
            MultiSelect<Grid<UiRecipeMatrixObject>, UiRecipeMatrixObject> selectedEntry = recipeMatrixEntryGrid.asMultiSelect();
            if (selectedEntry != null && selectedEntry.getSelectedItems().size() > 0)
            {
                selectedEntry.getSelectedItems().forEach(selected -> {
                    list.remove(selected);
                });
                recipeMatrixEntryGrid.getDataProvider().refreshAll();
            }
        });

        Button saveButton = UIUtils.createPrimaryButton("Save");
        saveButton.addClickListener(event -> {
            ObjectMapper objectMapper = new ObjectMapper();

            try
            {
                File file = new File(jsonFilePath);

                if (!file.exists())
                {
                    file.getParentFile().mkdirs();
                    file.createNewFile();
                }

                objectMapper.writeValue(file, list);

                List<TiRecipeMatrixEntry> tiRecipeMatrixEntries = recipeMatrixManager.getTiRecipeMatrixEntries(new FilterAllDomainObjects<>());
                tiRecipeMatrixEntries.forEach(entry -> {
                    DomainObjects.access(() -> {
                        recipeMatrixManager.removeRecipeMatrixEntry(entry);
                    });
                });

                storeInPersistent();

                TiViewUtils.showSuccess("Data successfully saved to " + jsonFilePath);
            }
            catch (IOException e)
            {
                TiViewUtils.popUpError("Failed to save data to JSON file: " + e.getMessage());
            }
        });

        if (dialog != null)
        {
            dialog.getFooter().add(addButton, deleteButton, saveButton);
        }
        else
        {
            HorizontalLayout horizontalLayout = new HorizontalLayout(addButton, deleteButton, saveButton);
            horizontalLayout.setWidthFull();
            horizontalLayout.setMargin(true);
            getContent().add(horizontalLayout);
        }
    }

    @Override
    public String getTabLabelText()
    {
        return "Recipe Matrix";
    }

    private void defineMappingSchema(String mappingSchemaComponent, String headerText)
    {
        SchemaComponent schemaComponent = getUIModel().getMappingManager().getSchemaComponentByName(MAPPING_SCHEMA_WAFER_EXCHANGER_UI, mappingSchemaComponent);
        List<SchemaItem> schemaItems = schemaComponent.getSchemaItems();

        Dialog dialog = new Dialog();
        dialog.setWidth("40%");
        dialog.setHeight("40%");
        dialog.addThemeVariants(DialogVariant.LUMO_NO_PADDING);
        dialog.setCloseOnOutsideClick(false);

        Button closeButton = new Button(VaadinIcon.CLOSE.create(), evt -> dialog.close());
        closeButton.getStyle().set("color", "white");
        closeButton.getStyle().set("margin-left", "auto");
        closeButton.getStyle().set("margin", "0").set("padding", "0");

        TitleBar titleBar = new TitleBar("Define " + headerText);
        titleBar.setWidthFull();
        titleBar.getStyle().set("flex-shrink", "0");
        UIUtils.setTheme("zTheme", titleBar);

        FlexBoxLayout container = (FlexBoxLayout) titleBar.getComponentAt(0);
        container.add(closeButton);

        Grid<SchemaItem> grid = new Grid<>(SchemaItem.class, false);
        grid.addThemeVariants(GridVariant.LUMO_WRAP_CELL_CONTENT, GridVariant.LUMO_COLUMN_BORDERS, GridVariant.LUMO_ROW_STRIPES);
        grid.setAllRowsVisible(true);
        grid.setSizeFull();
        grid.addColumn(SchemaItem::getName).setHeader(headerText).setSortable(true).setResizable(true);
        grid.addColumn(SchemaItem::getUnit).setHeader("Recipe Term").setSortable(true).setResizable(true);

        grid.setItems(schemaItems);

        TextField name = new TextField(headerText);
        name.setClearButtonVisible(true);

        TextField term = new TextField("Recipe Term");
        term.setClearButtonVisible(true);

        Button addButton = UIUtils.createSuccessButton("Add");
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        addButton.addClickListener(event -> {
            if (event.isFromClient())
            {
                if (name.getValue().length() > 0)
                {
                    SchemaItem newSchemaItem = new SchemaItem(UUID.randomUUID() + "", name.getValue(), "", SchemaItemType.STRING, term.getValue());
                    schemaItems.add(newSchemaItem);
                    grid.getDataProvider().refreshAll();
                }
            }
        });

        Button deleteButton = new Button("Delete");
        deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        deleteButton.getStyle().set("margin-right", "auto");
        deleteButton.addClickListener(event -> {
            SchemaItem selectedEntry = grid.asSingleSelect().getValue();
            if (selectedEntry != null)
            {
                schemaItems.remove(selectedEntry);
                grid.getDataProvider().refreshAll();
            }
        });

        Button saveButton = UIUtils.createPrimaryButton("Save");
        saveButton.addClickListener(event -> {
            MappingConfiguration mappingConfigurationCopy = getUIModel().getMappingManager().getMappingConfigurationCopy();
            try
            {
                getUIModel().getMappingManager().saveMappingConfiguration(mappingConfigurationCopy);

                TiViewUtils.showSuccess(headerText + " saved");
            }
            catch (IOException e)
            {
                throw new RuntimeException(e);
            }
            catch (InvalidMappingConfigurationException e)
            {
                throw new RuntimeException(e);
            }
        });

        grid.getStyle().set("overflow", "auto");

        HorizontalLayout inputLayout = new HorizontalLayout(name, term);
        inputLayout.getStyle().set("flex-shrink", "0");

        Div mainLayout = new Div(titleBar, grid, inputLayout);
        mainLayout.setSizeFull();
        mainLayout.getStyle().set("display", "flex");
        mainLayout.getStyle().set("flex-direction", "column");

        dialog.add(mainLayout);
        dialog.getFooter().add(addButton, deleteButton, saveButton);

        dialog.open();
    }

    private FormLayout.FormItem createFormItem(Component component, String labelText)
    {
        FormLayout layout = new FormLayout();
        FormLayout.FormItem item = layout.addFormItem(component, labelText);
        item.getElement().getStyle().set("--vaadin-form-item-label-width", "8.5em");
        return item;
    }

    private Component createHeaderComponent(String mappingSchemaComponent, String headerText)
    {
        Button mappingSchemaButton = new Button(headerText);
        mappingSchemaButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY_INLINE);
        mappingSchemaButton.addClickListener(event -> {
            defineMappingSchema(mappingSchemaComponent, headerText);
        });

        return mappingSchemaButton;
    }

    public void open()
    {
        Dialog dialog = new Dialog();
        Button closeButton = new Button(VaadinIcon.CLOSE.create(), evt -> dialog.close());
        closeButton.getStyle().set("color", "white");
        closeButton.getStyle().set("margin-left", "auto");
        closeButton.getStyle().set("margin", "0").set("padding", "0");

        TitleBar titleBar = new TitleBar("Recipe Matrix");
        titleBar.setWidthFull();
        titleBar.getStyle().set("flex-shrink", "0");
        UIUtils.setTheme("zTheme", titleBar);

        FlexBoxLayout container = (FlexBoxLayout) titleBar.getComponentAt(0);
        container.add(closeButton);

        createFooterLayout(dialog);

        this.getStyle().set("overflow", "auto");
        Div mainLayout = new Div(titleBar, this);
        mainLayout.setSizeFull();
        mainLayout.getStyle().set("display", "flex");
        mainLayout.getStyle().set("flex-direction", "column");

        dialog.add(mainLayout);
        dialog.setWidth("80%");
        dialog.setHeight("80%");
        dialog.setModal(true);
        dialog.setResizable(true);
        dialog.setDraggable(true);
        dialog.setCloseOnOutsideClick(false);
        dialog.addThemeVariants(DialogVariant.LUMO_NO_PADDING);
        dialog.open();
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
