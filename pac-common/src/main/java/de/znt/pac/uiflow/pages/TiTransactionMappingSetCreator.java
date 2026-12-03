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

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ItemLabelGenerator;
import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.HeaderRow;
import com.vaadin.flow.component.grid.dnd.GridDropMode;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H5;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.FlexLayout.FlexDirection;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.textfield.TextFieldVariant;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.provider.DataProvider;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.data.provider.SortDirection;
import com.vaadin.flow.data.provider.hierarchy.HierarchicalDataProvider;
import com.vaadin.flow.data.provider.hierarchy.TreeData;
import com.vaadin.flow.data.provider.hierarchy.TreeDataProvider;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.router.Route;
import de.znt.pac.mapping.data.*;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.UIModelProvider;
import de.znt.pac.uiflow.components.TiViewUtils;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.model.MappingWrapper;
import de.znt.pac.uiflow.model.TiTransactionMappingSetCreatorUIModel;
import de.znt.pac.uiflow.model.TiUIModel;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.registration.VaadinUserInterfaceRegistration;
import de.znt.pac.uiflow.util.FontSize;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.css.Display;
import de.znt.pac.uiflow.util.size.*;
import de.znt.util.error.ErrorManager;

import java.util.*;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

@NavigationItem(icon = VaadinIcon.CONNECT_O, title = "Transaction Mapping Set Creator")
@Route(value = TiTransactionMappingSetCreator.PAGE_URL, layout = TiNavigationLayout.class, registerAtStartup = false)
/**
 * IMPORTANT!
 *
 * reference: https://vaadin.com/docs/latest/flow/advanced/loading-resources, where should we place the css file
 **/
//@CssImport(value = "./styles/components/transaction-mapping-set-creator-grid.css", themeFor = "vaadin-grid")
//@CssImport(value = "./styles/components/transaction-mapping-set-creator-combo-box.css", themeFor = "vaadin-combo-box")
public class TiTransactionMappingSetCreator
    extends TiViewFrame
    implements UIModelProvider, TiPageSessionCleanupMixin
{
    /**
     *
     */
    private static final long serialVersionUID = 1L;

    public static final String I18N_TITLE                = "TransactionMappingSetCreator.Title";
    public static final String I18N_COMBOBOX_MAPPING_SET = "TransactionMappingSetCreator.ComboBox.MappingSet";
    public static final String PAGE_URL                  = "TransactionMappingSetCreator";
    public static final String PAGE_ID                   = "transaction-mapping-set-creator";

    private TiTransactionMappingSetCreatorUIModel _uiModel;

    Select<SchemaComponent>  _mappingSetSelect;
    TreeGrid<MappingWrapper> _mappingGrid;

    ComboBox<Schema>          _sourceSchemaCbo;
    ComboBox<SchemaComponent> _sourceSchemaComponentCbo;
    Grid<SchemaItem>          _sourceGrid;

    Grid<SchemaItem>         _targetGrid;
    RadioButtonGroup<String> _radioButtonGroup;
    RadioButtonGroup<String> _sourceRadioButtonGroup;
    RadioButtonGroup<String> _targetRadioButtonGroup;

    TextField _srcSearchInput;

    Button _addSourceBtn;

    Button _delSourceBtn;

    TextField       _targetSchemaComponentTextField;
    SchemaComponent _targetSchemaComponent;
    Button          _addTargetBtn;

    Button _delTargetBtn;

    TextField _filterInput;

    List<Long> _tempIdList = new ArrayList<>();

    public TiTransactionMappingSetCreator()
    {
        this.setId(PAGE_ID);

        addAttachListener(event -> {
            if (event.isInitialAttach())
            {
                registerSessionCleanup(event, this);
                TiUIModel projectUiModel = (TiUIModel) this.getUIModel();
                _uiModel = (TiTransactionMappingSetCreatorUIModel) projectUiModel.getUiModel(this.getClass());
                _uiModel.loadMappingConfiguration();
                _uiModel.getMappingSet();//pre-load mapping configuration into tempMappingSets object to speed up loading when user select mapping set for the first time

                setViewContent(createMainView());
            }
        });
    }

    @Override
    public TiUIModel getUIModel()
    {
        return VaadinUserInterfaceRegistration.getUserInterfaceModel(TiUIModel.class);
    }

    private SplitLayout createMainView()
    {
        /* Mapping set selection */
        Button editMappingSetBtn = UIUtils.createPrimaryButton(VaadinIcon.EDIT);
        Button deleteMappingSetBtn = new Button();

        _mappingSetSelect = createMappingSetSelection(editMappingSetBtn, deleteMappingSetBtn);
        _mappingSetSelect.setId("mapping-set-combobox");
        _mappingSetSelect.setWidth("90%");
        UIUtils.setFontSize(FontSize.S, _mappingSetSelect);

        FormLayout formLayout = new FormLayout();
        formLayout.setId("form-mapping-set-combobox");
        formLayout.getStyle().set("display", "contents");

        TextField newMappingSetNameTxt = new TextField();
        newMappingSetNameTxt.setHelperText(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.NewMappingSetName.Message"));
        newMappingSetNameTxt.addValueChangeListener(event -> {
            if (event.isFromClient())
            {
                if (event.getValue().isEmpty())
                {
                    newMappingSetNameTxt.setErrorMessage(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.MappingSetConnotEmpty.Message"));
                    newMappingSetNameTxt.setInvalid(true);
                }
                else
                {
                    //                    createMappingSetEntryPopup("New Mapping Set", event.getSource(), false);
                    TiViewUtils.createMappingSetEntryPopup(_uiModel, "New Mapping Set", event.getSource(), false, _mappingSetSelect, false, null);
                }
            }
        });
        newMappingSetNameTxt.setVisible(false);
        UIUtils.setFontSize(FontSize.S, newMappingSetNameTxt);

        Button addMappingSetBtn = new Button();
        addMappingSetBtn.setId("add-mapping-set-button");
        addMappingSetBtn.setIcon(VaadinIcon.PLUS.create());
        addMappingSetBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addMappingSetBtn.getElement().setAttribute("title", "New Mapping Set Name");
        addMappingSetBtn.getStyle().set("margin-left", "10px");
        addMappingSetBtn.addClickListener(event -> {
            if (event.isFromClient())
            {
                //                createMappingSetEntryPopup("New Mapping Set", newMappingSetNameTxt, false);
                TiViewUtils.createMappingSetEntryPopup(_uiModel, "New Mapping Set", newMappingSetNameTxt, false, _mappingSetSelect, false, null);
            }
        });

        editMappingSetBtn.setEnabled(false);
        editMappingSetBtn.setId("edit-mapping-set-button");
        editMappingSetBtn.getElement().setAttribute("title", "Edit Mapping Set");
        editMappingSetBtn.addClickListener(event -> {
            if (event.isFromClient())
            {
                //                createMappingSetEntryPopup("Edit Mapping Set", newMappingSetNameTxt, true);
                TiViewUtils.createMappingSetEntryPopup(_uiModel, "Edit Mapping Set", newMappingSetNameTxt, true, _mappingSetSelect, false, null);
            }
        });

        deleteMappingSetBtn.setIcon(VaadinIcon.TRASH.create());
        deleteMappingSetBtn.setEnabled(false);
        deleteMappingSetBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        deleteMappingSetBtn.getElement().setAttribute("title", "Delete Mapping Set");
        deleteMappingSetBtn.addClickListener(event -> {
            if (event.isFromClient())
            {
                SchemaComponent value = _mappingSetSelect.getValue();
                if (value != null)
                {
                    String title = "Delete Mapping Set: " + value.getName();
                    Button confirmButton = new Button("Yes");
                    Button cancelButton = new Button("Cancel");
                    Dialog dialog = TiViewUtils.showConfirmationDialog(title, PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.AreYouSureRemoveItem.Message"), confirmButton, cancelButton);
                    dialog.open();
                    confirmButton.addClickListener(e -> {
                        if (e.isFromClient())
                        {
                            _uiModel.deleteMappingSet(value.getName());
                            _mappingSetSelect.setItems(_uiModel.getTiMappingSet());
                            _mappingSetSelect.getDataProvider().refreshAll();

                            dialog.close();
                        }
                    });
                    cancelButton.addClickListener(e -> {
                        if (e.isFromClient())
                        {
                            dialog.close();
                        }
                    });
                }
            }
        });

        //NOTE: add new component to the same row using the following layout
        FlexBoxLayout mappingSetComponentLayout = new FlexBoxLayout(_mappingSetSelect, newMappingSetNameTxt, addMappingSetBtn, editMappingSetBtn, deleteMappingSetBtn);
        mappingSetComponentLayout.setId("flexbox-mapping-set-component-layout");
        mappingSetComponentLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        mappingSetComponentLayout.setSpacing(Right.S);
        mappingSetComponentLayout.getStyle().set("align-items", "center");

        FormLayout.FormItem formItem = formLayout.addFormItem(mappingSetComponentLayout, PacAllI18n.localize(TiTransactionMappingSetCreator.class, I18N_COMBOBOX_MAPPING_SET));
        formItem.setId("flexbox-mapping-set-layout-form-item");
        formItem.getStyle().set("display", "contents");

        FlexBoxLayout comboBoxLayout = new FlexBoxLayout(formLayout);
        comboBoxLayout.setId("flexbox-mapping-set-combobox");
        comboBoxLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        comboBoxLayout.setDisplay(Display.BLOCK);
        comboBoxLayout.setWidth("90%"); //NOTE: do not set height full, otherwise it will be huge empty space on screen

        /* Mapping selection */
        _mappingGrid = createMappingGrid();
        _mappingGrid.setId("mapping-grid");
        UIUtils.setFontSize(FontSize.XXS, _mappingGrid);

        _filterInput = this.createFilterInput();
        _filterInput.setValueChangeMode(ValueChangeMode.EAGER);
        _filterInput.setMaxWidth(20f, Unit.PERCENTAGE);
        _filterInput.addValueChangeListener(event -> {
            String filterString = _filterInput.getValue();
            if (filterString.trim().length() > 0)
            {
                applyMappingGridFilter(filterString);
                _radioButtonGroup.clear();
            }
            else
            {
                clearMappingGridFilter();
            }
        });

        _radioButtonGroup = new RadioButtonGroup<>();
        _radioButtonGroup.setItems("All", "Complete", "Incomplete");
        _radioButtonGroup.setHelperComponent(_filterInput);
        _radioButtonGroup.addValueChangeListener(event -> {
            _filterInput.clear();
            applyMappingGridFilter();
        });
        addContextMenu(_radioButtonGroup, _mappingGrid);

        UIUtils.setFontSize(FontSize.XXS, _radioButtonGroup);

        //        FlexBoxLayout filterLayout = new FlexBoxLayout(_radioButtonGroup, _filterInput);
        //        filterLayout.setFlexDirection(FlexDirection.ROW);
        //        filterLayout.setAlignItems(FlexComponent.Alignment.CENTER);

        FlexBoxLayout mappingComponentLayout = new FlexBoxLayout(_radioButtonGroup, _mappingGrid);
        mappingComponentLayout.setId("flexbox-mapping-component-layout");
        mappingComponentLayout.setFlexDirection(FlexDirection.COLUMN);
        mappingComponentLayout.setSizeFull();

        /* SchemaItem selection */
        FlexBoxLayout selectionLayout = createSelectionLayout();
        selectionLayout.setId("flexbox-schema-item-layouts");
        selectionLayout.setSizeFull();

        /* Functions */
        Button validateMappingButton = new Button("Validate Mappings");
        validateMappingButton.setId("validate-all-mappings-button");

        Button reloadMappingButton = new Button("Reload");
        reloadMappingButton.setId("reload-mapping-button");
        reloadMappingButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        reloadMappingButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        reloadMappingButton.addClickListener(event -> {
            _uiModel.loadMappingConfiguration();
            _mappingSetSelect.clear();
            _mappingSetSelect.getDataProvider().refreshAll();
            TiViewUtils.showSuccess(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.MapingConfigurationReloaded.Message"));

            reloadMappingButton.getUI().ifPresent(ui -> ui.getPage().reload());
        });

        Button saveMappingButton = new Button("Save");
        saveMappingButton.setId("save-mapping-button");
        saveMappingButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        saveMappingButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveMappingButton.addClickListener(event -> {
            try
            {
                _uiModel.saveMapping();
                _mappingGrid.deselectAll();
                _sourceGrid.deselectAll();
                _targetGrid.deselectAll();

                TiViewUtils.showSuccess(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.MappingConfigurationSaved.Message"));
            }
            catch (Exception e)
            {
                TiViewUtils.popUpError(e.getMessage());
                ErrorManager.handleError(e, this);
            }

        });

        FlexBoxLayout buttonLayout = new FlexBoxLayout(saveMappingButton, reloadMappingButton);
        buttonLayout.setId("flexbox-button-layout");
        buttonLayout.setFlexDirection(FlexLayout.FlexDirection.ROW_REVERSE);
        buttonLayout.setSpacing(Horizontal.S);
        buttonLayout.setWidthFull();
        buttonLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        buttonLayout.setAlignSelf(FlexComponent.Alignment.CENTER);

        /* Master layout */
        FlexBoxLayout masterLayout = new FlexBoxLayout(comboBoxLayout, mappingComponentLayout);
        masterLayout.setId("flexbox-master");
        masterLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        masterLayout.setMargin(Left.M, Right.M, Top.S, Bottom.S);

        /* Detail layout */
        FlexBoxLayout detailLayout = new FlexBoxLayout(selectionLayout, buttonLayout);
        detailLayout.setId("flexbox-detail");
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.setMargin(Left.M, Right.M, Top.S, Bottom.S);

        /* Main layout */
        SplitLayout splitLayout = new SplitLayout(masterLayout, detailLayout);
        splitLayout.setSplitterPosition(60f);
        splitLayout.setOrientation(SplitLayout.Orientation.VERTICAL);
        splitLayout.setSizeFull();

        return splitLayout;
    }

    private void applyMappingGridFilter(String filterString)
    {
        TreeDataProvider<MappingWrapper> dataProvider = (TreeDataProvider<MappingWrapper>) _mappingGrid.getDataProvider();
        dataProvider.setFilter(new SerializablePredicate<MappingWrapper>()
        {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean test(MappingWrapper obj)
            {
                try
                {
                    boolean sourceContains = false;

                    List<SchemaItemRef> sources = obj.getSources();
                    for (SchemaItemRef schemaItemRef : sources)
                    {
                        SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);
                        if (schemaItem != null && schemaItem.getName().toLowerCase().matches(filterString.toLowerCase()))
                        {
                            sourceContains = true;
                            break;
                        }
                    }

                    SchemaItemRef target = obj.getTarget();
                    boolean targetContains = false;
                    SchemaItem targetSchemaItem = _uiModel.getSchemaItem(target);
                    if (targetSchemaItem != null)
                    {
                        targetContains = targetSchemaItem.getName().toLowerCase().matches(filterString.toLowerCase());
                    }

                    String conversionId = obj.getConversionId();
                    Conversion conversion = _uiModel.getConversion(conversionId);
                    boolean converterContains = false;
                    if (conversion != null)
                    {
                        converterContains = conversion.getName().toLowerCase().matches(filterString.toLowerCase());
                    }

                    return sourceContains || targetContains || converterContains;
                }
                catch (PatternSyntaxException e)
                {
                    ErrorManager.handleError(e, this);
                }

                return false;
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addContextMenu(RadioButtonGroup<String> radioButtonGroup, Component grid)
    {
        ContextMenu contextMenu = new ContextMenu(radioButtonGroup);
        Button clearFilter = new Button("Clear filter");
        clearFilter.addClickListener(event -> {
            radioButtonGroup.clear();

            if (grid instanceof TreeGrid)
            {
                TreeDataProvider<MappingWrapper> dataProvider = (TreeDataProvider<MappingWrapper>) ((TreeGrid) grid).getDataProvider();
                dataProvider.clearFilters();
            }
            else if (grid instanceof Grid)
            {
                ListDataProvider<SchemaItem> dataProvider = (ListDataProvider<SchemaItem>) ((Grid) grid).getDataProvider();
                dataProvider.clearFilters();
            }
        });
        contextMenu.add(clearFilter);
    }

    @SuppressWarnings("unchecked")
    private Select<SchemaComponent> createMappingSetSelection(Button editMappingSetBtn, Button deleteMappingSetBtn)
    {
        ComponentRenderer<HorizontalLayout, SchemaComponent> mappingSetComponentRenderer = new ComponentRenderer<>(schemaComponent -> {
            HorizontalLayout wrapper = new HorizontalLayout();
            wrapper.setSizeFull();

            Div mappingSetName = new Div();
            mappingSetName.setSizeFull();
            mappingSetName.getStyle().set("border-right", "1px solid black");
            mappingSetName.setText(schemaComponent.getName());
            mappingSetName.getElement().setAttribute("title", "Mapping Set");
            mappingSetName.getStyle().set("font-size", "var(--lumo-font-size-s)");

            SchemaItem schemaItem = _uiModel.getSourceSchemaItem(schemaComponent);
            String value = (schemaItem != null) ? schemaItem.getUnit() : "";
            Div sourceSchema = new Div();
            sourceSchema.setSizeFull();
            sourceSchema.getStyle().set("border-right", "1px solid black");
            sourceSchema.setText(value.replace(";", "\n"));
            sourceSchema.getElement().setAttribute("title", "Source");
            sourceSchema.getStyle().set("font-size", "var(--lumo-font-size-s)");

            SchemaItem targetSchemaItem = _uiModel.getTargetSchemaItem(schemaComponent);
            String targetValue = (targetSchemaItem != null) ? targetSchemaItem.getUnit() : "";
            Div targetSchema = new Div();
            targetSchema.setSizeFull();
            targetSchema.setText(targetValue.replace(";", "\n"));
            targetSchema.getElement().setAttribute("title", "Target");
            targetSchema.getStyle().set("font-size", "var(--lumo-font-size-s)");

            wrapper.add(mappingSetName, sourceSchema, targetSchema);
            return wrapper;
        });

        Select<SchemaComponent> mappingSetSelect = new Select<>();
        mappingSetSelect.setRenderer(mappingSetComponentRenderer);
        mappingSetSelect.setItems(_uiModel.getTiMappingSet());
        mappingSetSelect.addValueChangeListener(event -> {
            SchemaComponent value = event.getValue();
            if (value != null)
            {
                DataProvider<MappingWrapper, ?> mappings = _uiModel.getMappings(value.getName());
                _mappingGrid.setDataProvider(mappings);
                _mappingGrid.getDataProvider().refreshAll();

                Schema defaultMapping = _uiModel.getDefaultMapping();
                List<Schema> schemaList = new ArrayList<>();
                schemaList.add(defaultMapping);

                List<SchemaComponent> schemaComponentList = new ArrayList<>();
                addSourceSchemaComponentData(schemaComponentList, defaultMapping, TiTransactionMappingSetCreatorUIModel.SCHEMA_COMPONENT_DEFAULT_MAPPING);

                SchemaItem schemaItem = _uiModel.getSourceSchemaItem(value);
                String[] schemaAndSchemaComponentNames = schemaItem.getUnit().split(";");

                for (String schemaAndSchemaComponentName : schemaAndSchemaComponentNames)
                {
                    String[] split = schemaAndSchemaComponentName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR);
                    String schemaName = split[0];
                    String schemaComponentName = split[1];
                    Schema schema = _uiModel.getSchema(schemaName);
                    schemaList.add(schema);
                    addSourceSchemaComponentData(schemaComponentList, schema, schemaComponentName);

                }

                _sourceSchemaCbo.setItems(schemaList);
                _sourceSchemaCbo.getDataProvider().refreshAll();
                //                _sourceSchemaCbo.setValue(schema);

                _sourceSchemaComponentCbo.setItems(schemaComponentList);
                _sourceSchemaComponentCbo.getDataProvider().refreshAll();
                _sourceSchemaComponentCbo.setValue(schemaComponentList.get(1));

                SchemaItem targetSchemaItem = _uiModel.getTargetSchemaItem(value);
                String targetSchemaAndSchemaComponentName = targetSchemaItem.getUnit();
                String[] split1 = targetSchemaAndSchemaComponentName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR);
                String targetSchemaName = split1[0];
                String targetSchemaComponentName = split1[1];

                Schema targetSchema = _uiModel.getSchema(targetSchemaName);
                _targetSchemaComponent = _uiModel.getSchemaComponent(targetSchema, targetSchemaComponentName);
                _targetSchemaComponentTextField.setValue(targetSchemaComponentName);
                _targetGrid.setItems(_targetSchemaComponent.getSchemaItems());
                editMappingSetBtn.setEnabled(true);
                deleteMappingSetBtn.setEnabled(true);
                _addSourceBtn.setEnabled(true);
                _delSourceBtn.setEnabled(true);
                _addTargetBtn.setEnabled(true);
                _delTargetBtn.setEnabled(true);
            }
            else
            {
                _mappingGrid.setDataProvider(new TreeDataProvider<>(new TreeData<>()));
                _sourceSchemaCbo.setItems(new ArrayList<>());
                _sourceSchemaComponentCbo.setItems(new ArrayList<>());
                _sourceGrid.setDataProvider(new ListDataProvider<>(new ArrayList<>()));
                _targetGrid.setDataProvider(new ListDataProvider<>(new ArrayList<>()));
                editMappingSetBtn.setEnabled(false);
                deleteMappingSetBtn.setEnabled(false);
                _addSourceBtn.setEnabled(false);
                _delSourceBtn.setEnabled(false);
                _addTargetBtn.setEnabled(false);
                _delTargetBtn.setEnabled(false);
            }
        });
        mappingSetSelect.getStyle().set("display", "contents");

        ListDataProvider<SchemaComponent> dataProvider = (ListDataProvider<SchemaComponent>) mappingSetSelect.getDataProvider();
        dataProvider.addSortOrder(SchemaComponent::getName, SortDirection.ASCENDING);
        dataProvider.refreshAll();

        return mappingSetSelect;
    }

    private void addSourceSchemaComponentData(List<SchemaComponent> schemaComponentList, Schema schema, String schemaComponentName)
    {
        SchemaComponent schemaComponent = _uiModel.getSchemaComponent(schema, schemaComponentName);
        schemaComponentList.add(schemaComponent);
    }

    private TreeGrid<MappingWrapper> createMappingGrid()
    {
        TreeGrid<MappingWrapper> mappingGrid = new TreeGrid<>();
        mappingGrid.setSelectionMode(Grid.SelectionMode.SINGLE);
        mappingGrid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        mappingGrid.addThemeVariants(GridVariant.LUMO_COLUMN_BORDERS);
        mappingGrid.addThemeVariants(GridVariant.LUMO_WRAP_CELL_CONTENT);
        mappingGrid.setDropMode(GridDropMode.ON_GRID);
        mappingGrid.setSizeFull();
        mappingGrid.setClassName("mapping-grid");

        mappingGrid.addHierarchyColumn(mappingWrapper -> {
            try
            {
                List<SchemaItemRef> sources = mappingWrapper.getSources();
                if (sources.size() > 0)
                {
                    if (sources.size() == 1)
                    {
                        SchemaItemRef schemaItemRef = sources.get(0);
                        Schema schema = _uiModel.getSchema(schemaItemRef);
                        if (schema != null)
                        {
                            SchemaComponent schemaComponent = _uiModel.getSchemaComponent(schema, schemaItemRef);
                            SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);

                            return /*"(" + mappingWrapper.getTempId() + ") " +*/ schema.getName() + "/" + schemaComponent.getName() + "/" + schemaItem.getName();
                        }
                    }
                    else if (sources.size() > 1)
                    {
                        return /*"(" + mappingWrapper.getTempId() + ") " +*/ "Multiple sources";
                    }
                }
            }
            catch (Exception e)
            {
                ErrorManager.handleError(e, this);
            }

            return "";
        }).setHeader("Source")/*.setEditorComponent(sourceField)*/.setFlexGrow(3).setResizable(true).setAutoWidth(true);

        mappingGrid.setClassNameGenerator(new ItemLabelGenerator<MappingWrapper>()
        {
            /**
             *
             */
            private static final long serialVersionUID = 1L;

            @Override
            public String apply(MappingWrapper item)
            {
                List<SchemaItemRef> sources = item.getSources();
                if (sources.size() > 1)
                {
                    return "multiple-source-bold";
                }
                return null;
            }
        });

        Column<MappingWrapper> sourceTypeColumn = mappingGrid.addColumn(mappingWrapper -> {
            List<SchemaItemRef> sources = mappingWrapper.getSources();
            if (sources.size() > 0)
            {
                if (sources.size() == 1)
                {
                    SchemaItemRef schemaItemRef = mappingWrapper.getSources().get(0);
                    SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);
                    if (schemaItem != null)
                    {
                        return schemaItem.getType();
                    }
                }
            }

            return "";
        }).setHeader("Source Type").setResizable(true).setWidth("80px");

        mappingGrid.addColumn(mappingWrapper -> {
            try
            {
                List<MappingWrapper> children = mappingGrid.getTreeData().getChildren(mappingWrapper);
                if (children.isEmpty())
                {
                    SchemaItemRef schemaItemRef = mappingWrapper.getTarget();
                    if (schemaItemRef != null)
                    {
                        Schema schema = _uiModel.getSchema(schemaItemRef);
                        if (schema != null)
                        {
                            if (schemaItemRef.getSchemaComponentId() != null)
                            {
                                SchemaComponent schemaComponent = _uiModel.getSchemaComponent(schema, schemaItemRef);
                                SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);

                                String value = schema.getName();
                                if (schemaComponent != null)
                                {
                                    value += "/" + schemaComponent.getName();
                                }
                                if (schemaItem != null)
                                {
                                    value += "/" + schemaItem.getName();
                                }

                                return value;
                            }
                        }
                    }
                }
            }
            catch (Exception e)
            {
                ErrorManager.handleError(e, this);
            }
            return "";
        }).setHeader("Target")/*.setEditorComponent(targetField)*/.setFlexGrow(3).setResizable(true).setAutoWidth(true);

        Column<MappingWrapper> targetTypeColumn = mappingGrid.addColumn(mappingWrapper -> {
            List<MappingWrapper> children = mappingGrid.getTreeData().getChildren(mappingWrapper);
            if (children.isEmpty())
            {
                SchemaItemRef schemaItemRef = mappingWrapper.getTarget();
                if (schemaItemRef != null)
                {
                    if (schemaItemRef.getSchemaComponentId() != null)
                    {
                        SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);
                        if (schemaItem != null)
                        {
                            return schemaItem.getType();
                        }
                    }
                }
            }

            return "";
        }).setHeader("Target Type").setResizable(true).setWidth("80px");

        ComboBox<Conversion> converterForAllCbo = new ComboBox<Conversion>();
        converterForAllCbo.setClearButtonVisible(true);
        converterForAllCbo.setSizeFull();
        converterForAllCbo.setItems(_uiModel.getConversions());
        converterForAllCbo.setItemLabelGenerator(Conversion::getName);

        Button saveConversionBtn = new Button();
        saveConversionBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        saveConversionBtn.setIcon(VaadinIcon.FILE.create());
        saveConversionBtn.addClickListener(event -> {
            Conversion value = converterForAllCbo.getValue();
            if (value != null)
            {
                if (!mappingGrid.getTreeData().getRootItems().isEmpty())
                {
                    String title = "Apply conversion: " + value.getName();
                    Button confirmButton = new Button("Yes");
                    Button cancelButton = new Button("Cancel");

                    Dialog dialog = TiViewUtils.showConfirmationDialog(title, PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.ConfirmApplyConversion.Message", value.getName()), confirmButton, cancelButton);
                    dialog.open();
                    confirmButton.addClickListener(e -> {
                        if (e.isFromClient())
                        {
                            applyConversionToAll(value); //apply conversion to all item in tempIdList;
                            dialog.close();
                            mappingGrid.getDataProvider().refreshAll();
                        }
                    });
                    cancelButton.addClickListener(e -> {
                        if (e.isFromClient())
                        {
                            dialog.close();
                            mappingGrid.getDataProvider().refreshAll();
                        }
                    });
                }
                else
                {
                    mappingGrid.getDataProvider().refreshAll();
                }
            }
            else
            {
                mappingGrid.getDataProvider().refreshAll();
            }
        });

        //        FlexBoxLayout converterForAllColumnLayout = new FlexBoxLayout(converterForAllCbo, saveConversionBtn);
        //        converterForAllColumnLayout.setSizeFull();
        //        converterForAllColumnLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        //        converterForAllColumnLayout.setAlignSelf(FlexComponent.Alignment.CENTER, saveConversionBtn);
        //        converterForAllColumnLayout.setSpacing(Horizontal.S);
        //
        //        HeaderRow.HeaderCell converterForAllHeaderCell = mappingGrid.getHeaderRows().get(0).getCell(converterSelectColumn);
        //        converterForAllHeaderCell.setComponent(converterForAllColumnLayout);

        //        Label converterCellHeader = new Label("Converter");
        //        converterCellHeader.getStyle().set("margin", "0 auto 0 0");

        //        Button applyConverterBtn = new Button();
        //        applyConverterBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        //        applyConverterBtn.setIcon(VaadinIcon.COPY.create());
        //        applyConverterBtn.addClickListener(event -> {
        //            _tempIdList = new ArrayList<Long>(); //reset selection list
        //        });

        //        HorizontalLayout converterColumnLayout = new HorizontalLayout(converterCellHeader, applyConverterBtn);
        //        converterColumnLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        //        converterColumnLayout.setAlignSelf(FlexComponent.Alignment.CENTER, applyConverterBtn);
        //        converterColumnLayout.setSpacing(false);

        //        HeaderRow.HeaderCell converterHeaderCell = mappingGrid.getHeaderRows().get(0).getCell(converterColumn);
        //        converterHeaderCell.setComponent(converterColumnLayout);

        Column<MappingWrapper> manageCol = mappingGrid.addComponentColumn(mappingWrapper -> {
            Button removeButton = new Button();
            removeButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
            removeButton.setIcon(VaadinIcon.CLOSE_SMALL.create());
            removeButton.addClickListener(buttonClickEvent -> {
                String schemaName = "";
                String schemaComponentName = "";
                String schemaItemName = "";
                if (mappingWrapper.getSources().size() > 0)
                {
                    SchemaItemRef schemaItemRef = mappingWrapper.getSources().get(0);
                    Schema schema = _uiModel.getSchema(schemaItemRef);
                    SchemaComponent schemaComponent = _uiModel.getSchemaComponent(schema, schemaItemRef);
                    SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);
                    if (schema != null)
                    {
                        schemaName = schema.getName();
                        schemaComponentName = schemaComponent.getName();
                        schemaItemName = schemaItem.getName();
                    }
                }

                String title = PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.DeleteMapping.Title", schemaName, schemaComponentName, schemaItemName, mappingWrapper.getTempId());
                Button confirmButton = new Button("Yes");
                Button cancelButton = new Button("Cancel");

                Dialog dialog = TiViewUtils.showConfirmationDialog(title, PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.AreYouSureDeleteItem.Message"), confirmButton, cancelButton);
                dialog.open();
                confirmButton.addClickListener(e -> {
                    if (e.isFromClient())
                    {
                        SchemaComponent mappingSetSelectValue = _mappingSetSelect.getValue();
                        if (mappingSetSelectValue != null)
                        {
                            MappingWrapper rootItem = mappingGrid.getTreeData().getParent(mappingWrapper);
                            if (rootItem != null)
                            {
                                mappingGrid.getTreeData().removeItem(mappingWrapper);
                                rootItem.getSources().removeAll(rootItem.getSources());
                                for (MappingWrapper child : mappingGrid.getTreeData().getChildren(rootItem))
                                {
                                    for (SchemaItemRef source : child.getSources())
                                    {
                                        rootItem.withSources(source);
                                    }
                                }

                                long previousSelection = rootItem.getTempId();
                                _uiModel.updateSourceMapping(mappingSetSelectValue, rootItem);
                                DataProvider<MappingWrapper, ?> mappings = _uiModel.getMappings(mappingSetSelectValue.getName());
                                mappingGrid.setDataProvider(mappings);

                                //upon updating data provider, grid selection will be clear, reselect the item to show user that the record has been changed
                                for (MappingWrapper item : _mappingGrid.getTreeData().getRootItems())
                                {
                                    if (item.getTempId() == previousSelection)
                                    {
                                        _mappingGrid.select(item);
                                        _mappingGrid.expand(item);
                                    }
                                }
                            }
                            else
                            {
                                _uiModel.deleteMapping(mappingSetSelectValue, mappingWrapper, 1);
                                DataProvider<MappingWrapper, ?> mappings = _uiModel.getMappings(mappingSetSelectValue.getName());
                                mappingGrid.setDataProvider(mappings);
                            }
                        }

                        dialog.close();
                    }
                });
                cancelButton.addClickListener(e -> {
                    if (e.isFromClient())
                    {
                        dialog.close();
                    }
                });
            });

            try
            {
                List<MappingWrapper> children = mappingGrid.getTreeData().getChildren(mappingWrapper);
                //do not show remove button for tree root item
                removeButton.setVisible(children.size() <= 0);
            }
            catch (Exception e)
            {

            }

            return removeButton;
        }).setHeader("Manage").setResizable(true).setWidth("7%");

        Button addBtn = new Button();
        addBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_TERTIARY);
        addBtn.setIcon(VaadinIcon.PLUS.create());
        addBtn.addClickListener(event -> {
            SchemaComponent mappingSetSelectValue = _mappingSetSelect.getValue();
            if (mappingSetSelectValue != null)
            {
                String mappingSetName = mappingSetSelectValue.getName();
                MappingWrapper newMapping = _uiModel.addMapping(mappingSetName);

                HierarchicalDataProvider<MappingWrapper, SerializablePredicate<MappingWrapper>> dataProvider = _mappingGrid.getDataProvider();
                if (dataProvider == null)
                {
                    mappingGrid.setDataProvider(new TreeDataProvider<MappingWrapper>(new TreeData<>()));
                    dataProvider = mappingGrid.getDataProvider();
                }
                mappingGrid.getTreeData().addItem(null, newMapping);
                dataProvider.refreshAll();

                mappingGrid.select(newMapping);
                _sourceGrid.deselectAll();
                _targetGrid.deselectAll();

                //                int newIndex = mappingGrid.getTreeData().getRootItems().indexOf(newMapping);
                //                System.out.println("LY CHECK >>> " + newIndex);
                //                    
                //                mappingGrid.scrollToIndex(newIndex); //scroll to index don't work on TreeGrid, still not sure why
                mappingGrid.scrollToEnd(); //Temporary use scroll to end first
            }
        });

        Button removeAllEmptySourceBtn = new Button("Remove Empty Source");
        removeAllEmptySourceBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        //        removeAllEmptySourceBtn.setIcon(VaadinIcon.MINUS.create());
        removeAllEmptySourceBtn.addClickListener(event -> {
            SchemaComponent mappingSetSelectValue = _mappingSetSelect.getValue();
            if (mappingSetSelectValue != null)
            {
                String title = PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.RemoveAllMappingWithoutSource.Message");
                Button confirmButton = new Button("Yes");
                Button cancelButton = new Button("Cancel");
                Dialog dialog = TiViewUtils.showConfirmationDialog(title, PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.AreYouSureRemoveAllMappingWithoutSource.Message"), confirmButton, cancelButton);
                dialog.open();
                confirmButton.addClickListener(e -> {
                    if (e.isFromClient())
                    {
                        if (mappingSetSelectValue != null)
                        {
                            List<MappingWrapper> toBeRemove = new ArrayList<>();
                            for (MappingWrapper item : _mappingGrid.getTreeData().getRootItems())
                            {
                                List<SchemaItemRef> sources = item.getSources();
                                if (sources.size() == 0 || (sources.size() == 1 && (sources.get(0).getSchemaId() == null || sources.get(0).getSchemaId().length() == 0)))
                                {
                                    toBeRemove.add(item);
                                }
                            }
                            for (MappingWrapper item : toBeRemove)
                            {
                                _mappingGrid.getTreeData().removeItem(item);
                                _uiModel.deleteMapping(mappingSetSelectValue, item, toBeRemove.size());
                            }
                            if (toBeRemove.size() > 1)
                            {
                                TiViewUtils.showSuccess(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.MultipleMappingWithoutSourceRemoved.Message"));
                            }

                            DataProvider<MappingWrapper, ?> mappings = _uiModel.getMappings(mappingSetSelectValue.getName());
                            mappingGrid.setDataProvider(mappings);
                        }

                        dialog.close();
                    }
                });
                cancelButton.addClickListener(e -> {
                    if (e.isFromClient())
                    {
                        dialog.close();
                    }
                });
            }
        });

        Button removeAllMappingBtn = new Button("Remove All");
        removeAllMappingBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        //        removeAllMappingBtn.setIcon(VaadinIcon.DEL.create());
        removeAllMappingBtn.addClickListener(event -> {
            SchemaComponent mappingSetSelectValue = _mappingSetSelect.getValue();
            if (mappingSetSelectValue != null)
            {
                String title = PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.RemoveAllMapping.Message");
                Button confirmButton = new Button("Yes");
                Button cancelButton = new Button("Cancel");
                Dialog dialog = TiViewUtils.showConfirmationDialog(title, PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.AreYouSureRemoveAllMapping.Message"), confirmButton, cancelButton);
                dialog.open();
                confirmButton.addClickListener(e -> {
                    if (e.isFromClient())
                    {
                        if (mappingSetSelectValue != null)
                        {
                            List<MappingWrapper> toBeRemove = new ArrayList<>();
                            for (MappingWrapper item : _mappingGrid.getTreeData().getRootItems())
                            {
                                toBeRemove.add(item);
                            }
                            for (MappingWrapper item : toBeRemove)
                            {
                                _mappingGrid.getTreeData().removeItem(item);
                                _uiModel.deleteMapping(mappingSetSelectValue, item, toBeRemove.size());
                            }
                            if (toBeRemove.size() > 1)
                            {
                                TiViewUtils.showSuccess(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.MultipleMappingWithoutSourceRemoved.Message"));
                            }

                            DataProvider<MappingWrapper, ?> mappings = _uiModel.getMappings(mappingSetSelectValue.getName());
                            mappingGrid.setDataProvider(mappings);
                        }

                        dialog.close();
                    }
                });
                cancelButton.addClickListener(e -> {
                    if (e.isFromClient())
                    {
                        dialog.close();
                    }
                });
            }
        });

        MenuBar deleteMappingMenu = new MenuBar();
        deleteMappingMenu.addThemeVariants(MenuBarVariant.LUMO_SMALL, MenuBarVariant.LUMO_TERTIARY_INLINE);
        MenuItem delMenuItem = deleteMappingMenu.addItem(VaadinIcon.MINUS.create());
        SubMenu delSubMenu = delMenuItem.getSubMenu();
        delSubMenu.addItem(removeAllEmptySourceBtn);
        delSubMenu.addItem(removeAllMappingBtn);

        MenuBar showColumnMenu = new MenuBar();
        showColumnMenu.addThemeVariants(MenuBarVariant.LUMO_SMALL, MenuBarVariant.LUMO_TERTIARY_INLINE);
        MenuItem menuItem = showColumnMenu.addItem(VaadinIcon.MENU.create());
        SubMenu subMenu = menuItem.getSubMenu();
        Checkbox sourceChkBox = new Checkbox("Source");
        sourceChkBox.setEnabled(false);
        subMenu.addItem(sourceChkBox);

        Checkbox sourceTypeChkBox = new Checkbox("Source Type");
        sourceTypeChkBox.setValue(sourceTypeColumn.isVisible());
        sourceTypeChkBox.addValueChangeListener(event -> {
            sourceTypeColumn.setVisible(event.getValue());
        });
        subMenu.addItem(sourceTypeChkBox);

        Checkbox targetChkBox = new Checkbox("Target");
        targetChkBox.setEnabled(false);
        subMenu.addItem(targetChkBox);

        Checkbox targetTypeChkBox = new Checkbox("Target Type");
        targetTypeChkBox.setValue(targetTypeColumn.isVisible());
        targetTypeChkBox.addValueChangeListener(event -> {
            targetTypeColumn.setVisible(event.getValue());
        });
        subMenu.addItem(targetTypeChkBox);

        //        Checkbox converterChkBox = new Checkbox("Converter");
        //        converterChkBox.setValue(converterColumn.isVisible());
        //        converterChkBox.addValueChangeListener(event -> {
        //            converterColumn.setVisible(event.getValue());
        //        });
        //        subMenu.addItem(converterChkBox);

        Checkbox manageChkBox = new Checkbox("Manage");
        manageChkBox.setEnabled(false);
        subMenu.addItem(manageChkBox);

        NativeLabel header = new NativeLabel("Manage");
        header.getStyle().set("margin", "0 auto 0 0");
        HorizontalLayout columnLayout = new HorizontalLayout(/*header,*/ addBtn, deleteMappingMenu/*removeAllEmptySourceBtn*/, showColumnMenu);
        columnLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        columnLayout.setAlignSelf(FlexComponent.Alignment.CENTER, addBtn);
        columnLayout.setAlignSelf(FlexComponent.Alignment.CENTER, removeAllEmptySourceBtn);
        columnLayout.setSpacing(false);

        mappingGrid.getHeaderRows().get(0).getCell(manageCol).setComponent(columnLayout);

        mappingGrid.addSelectionListener(selectionEvent -> {
            if (!selectionEvent.isFromClient())
            {
                return;
            }

            _sourceRadioButtonGroup.clear(); //clear filter since the filter will no valid when PAC display the selected item in source grid
            _targetRadioButtonGroup.clear(); //clear filter since the filter will no valid when PAC display the selected item in target grid
            _sourceGrid.deselectAll(); //clear source grid selection once mapping selection changed

            Optional<MappingWrapper> firstSelectedItem = selectionEvent.getFirstSelectedItem();
            MappingWrapper mappingWrapper = null;
            if (firstSelectedItem.isPresent())
            {
                mappingWrapper = firstSelectedItem.get();
                if (mappingWrapper != null)
                {
                    //always based on root item
                    MappingWrapper parent = mappingGrid.getTreeData().getParent(mappingWrapper);
                    if (parent != null)
                    {
                        mappingWrapper = parent;
                    }

                    //show source
                    List<MappingWrapper> children = mappingGrid.getTreeData().getChildren(mappingWrapper);
                    if (children.size() > 0)
                    {
                        //multi sources
                        for (MappingWrapper child : children)
                        {
                            List<SchemaItemRef> sources = child.getSources();
                            if (sources.size() > 0)
                            {
                                SchemaItemRef schemaItemRef = sources.get(0);
                                Schema schema = _uiModel.getSchema(schemaItemRef);
                                if (schema != null)
                                {
                                    _sourceSchemaCbo.setValue(schema);

                                    SchemaComponent schemaComponent = _uiModel.getSchemaComponent(schema, schemaItemRef);
                                    if (schemaComponent != null)
                                    {
                                        _sourceSchemaComponentCbo.setValue(schemaComponent);
                                    }

                                    int size = _sourceGrid.getDataProvider().size(new Query<>());
                                    if (size > 0)
                                    {
                                        SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);
                                        if (schemaItem != null)
                                        {
                                            _sourceGrid.select(schemaItem);
                                            scrollToIndex(_sourceGrid, schemaItem, _sourceSchemaComponentCbo.getValue().getSchemaItems());
                                        }
                                        else
                                        {
                                            _sourceGrid.deselectAll();
                                        }
                                    }
                                }
                            }
                            else
                            {
                                _sourceGrid.deselectAll();
                            }
                        }
                    }
                    else
                    {
                        //single sources
                        List<SchemaItemRef> sources = mappingWrapper.getSources();
                        if (sources.size() > 0)
                        {
                            SchemaItemRef schemaItemRef = sources.get(0);
                            Schema schema = _uiModel.getSchema(schemaItemRef);
                            if (schema != null)
                            {
                                _sourceSchemaCbo.setValue(schema);

                                SchemaComponent schemaComponent = _uiModel.getSchemaComponent(schema, schemaItemRef);
                                if (schemaComponent != null)
                                {
                                    _sourceSchemaComponentCbo.setValue(schemaComponent);
                                }

                                int size = _sourceGrid.getDataProvider().size(new Query<>());
                                if (size > 0)
                                {
                                    SchemaItem schemaItem = _uiModel.getSchemaItem(schemaItemRef);
                                    if (schemaItem != null)
                                    {
                                        _sourceGrid.select(schemaItem);
                                        scrollToIndex(_sourceGrid, schemaItem, _sourceSchemaComponentCbo.getValue().getSchemaItems());
                                    }
                                    else
                                    {
                                        _sourceGrid.deselectAll();
                                    }
                                }
                            }
                        }
                        else
                        {
                            _sourceGrid.deselectAll();
                        }
                    }

                    //show target
                    SchemaItemRef tgtSchemaItemRef = mappingWrapper.getTarget();
                    if (tgtSchemaItemRef != null)
                    {
                        Schema tgtSchema = _uiModel.getSchema(tgtSchemaItemRef);
                        if (tgtSchema != null)
                        {
                            SchemaComponent tgtSchemaComponent = _uiModel.getSchemaComponent(tgtSchema, tgtSchemaItemRef);
                            if (tgtSchemaComponent != null)
                            {
                                _targetGrid.setItems(tgtSchemaComponent.getSchemaItems());

                                SchemaItem schemaItem = _uiModel.getSchemaItem(tgtSchemaItemRef);
                                if (_targetGrid != null)
                                {
                                    _targetGrid.select(schemaItem);
                                    scrollToIndex(_targetGrid, schemaItem, tgtSchemaComponent.getSchemaItems());
                                }
                                else
                                {
                                    _targetGrid.deselectAll();
                                }
                            }
                        }
                    }
                    else
                    {
                        _targetGrid.deselectAll();
                    }
                }
            }
            else
            {
                _sourceGrid.deselectAll();
                _targetGrid.deselectAll();
            }

            String filterString = _filterInput.getValue();
            if (filterString.trim().length() > 0)
            {
                TreeDataProvider<MappingWrapper> dataProvider = (TreeDataProvider<MappingWrapper>) _mappingGrid.getDataProvider();
                if (dataProvider.getFilter() != null)
                {
                    return;
                }
                applyMappingGridFilter(filterString);
            }
            else
            {
                clearMappingGridFilter();
            }
            //applyMappingGridFilter(); //NOTE: apply filter will cause table redraw
        });

        return mappingGrid;
    }

    private void clearMappingGridFilter()
    {
        SerializablePredicate<MappingWrapper> filter = ((TreeDataProvider<MappingWrapper>) _mappingGrid.getDataProvider()).getFilter();
        if (filter != null)
        {
            ((TreeDataProvider<MappingWrapper>) _mappingGrid.getDataProvider()).clearFilters();
        }
    }

    private void scrollToIndex(Grid<SchemaItem> grid, SchemaItem schemaItem, List<SchemaItem> schemaItems)
    {
        grid.scrollToIndex(findIndex(schemaItem, schemaItems));
    }

    private int findIndex(SchemaItem rowItem, List<SchemaItem> list)
    {
        int index = list.indexOf(rowItem);

        if (index == -1)
        {
            return list.size() - 1;
        }

        return index;
    }

    private void applyConversionToAll(Conversion conversion)
    {
        SchemaComponent mappingSetSelectValue = _mappingSetSelect.getValue();
        for (Long tempId : _tempIdList)
        {
            MappingWrapper mappingWrapper = _uiModel.getMapping(mappingSetSelectValue, tempId);
            mappingWrapper.setConversionId(conversion.getId());
            _uiModel.updateConversion(mappingSetSelectValue, mappingWrapper);
        }

        if (_tempIdList.size() > 0)
        {
            DataProvider<MappingWrapper, ?> mappings = _uiModel.getMappings(mappingSetSelectValue.getName());
            _mappingGrid.setDataProvider(mappings);
        }
    }

    private void createSchemaPopup(String title, String schema, String schemaComponent, Grid<?> grid)
    {
        Button okBtn = UIUtils.createPrimaryButton("OK");
        Button cancelBtn = UIUtils.createPrimaryButton("Cancel");

        FlexBoxLayout buttonLayout = new FlexBoxLayout(okBtn, cancelBtn);
        buttonLayout.setFlexDirection(FlexLayout.FlexDirection.ROW_REVERSE);
        buttonLayout.setMargin(Horizontal.S, Vertical.M);
        buttonLayout.setSpacing(Horizontal.S);

        TextField schemaTextField = new TextField("Schema");
        schemaTextField.setValue(schema);
        schemaTextField.setReadOnly(true);

        TextField schemaComponentTextField = new TextField("Schema Component");
        schemaComponentTextField.setValue(schemaComponent);
        schemaComponentTextField.setReadOnly(true);

        TextField schemaComponentItemTextField = new TextField("Schema Component Item");
        schemaComponentItemTextField.focus();

        Select<SchemaItemType> schemaItemTypeSelect = new Select<>();
        schemaItemTypeSelect.setLabel("Schema Component Item Type");
        schemaItemTypeSelect.setItems(SchemaItemType.values());

        if (schema.equals("OpcenterOutbound") || schema.equals("KafkaJson"))
        {
            schemaItemTypeSelect.setVisible(false);
        }

        TextField schemaItemDescription = new TextField("Schema Component Item Description");

        FlexBoxLayout layout = new FlexBoxLayout(schemaTextField, schemaComponentTextField, schemaComponentItemTextField, schemaItemTypeSelect, schemaItemDescription, buttonLayout);
        layout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        layout.setSpacing(Horizontal.M);
        layout.setWidth("400px");

        Dialog d = TiViewUtils.generateCommonPopupWindow(title, layout);
        d.setResizable(false);
        d.open();

        okBtn.addClickListener(event -> {
            SchemaItemType schemaType = schema.equals("OpcenterOutbound") || schema.equals("KafkaJson") ? SchemaItemType.STRING : schemaItemTypeSelect.getValue();
            String schemaDescription = schemaItemDescription.getValue();
            if (schemaType == null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.PleaseSelectSchemaComponentItemType.Message"));
                return;
            }
            SchemaItem shemaItem = _uiModel.getSchemaItem(schema, schemaComponent, schemaComponentItemTextField.getValue(), false);
            if (shemaItem != null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.SchemaItemExist.Message", schema, schemaComponent, schemaComponentItemTextField.getValue()));
                return;
            }
            _uiModel.addSchemaItem(schema, schemaComponent, schemaComponentItemTextField.getValue(), schemaType, schemaDescription);
            d.close();

            TiViewUtils.showSuccess(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.SchemaItemAdded.Message", schemaComponentItemTextField.getValue()));

            _targetGrid.getDataProvider().refreshAll();
            _sourceGrid.getDataProvider().refreshAll();
        });

        cancelBtn.addClickListener(event -> {
            d.close();
        });
    }

    @SuppressWarnings("unchecked")
    private FlexBoxLayout createSelectionLayout()
    {
        /* Source schema selection */
        _sourceSchemaCbo = new ComboBox<Schema>("Schema");
        _sourceSchemaCbo.setId("schema-combobox");
        _sourceSchemaCbo.setPlaceholder("Select Source");
        _sourceSchemaCbo.setSizeFull();
        _sourceSchemaCbo.setItemLabelGenerator(Schema::getName);
        _sourceSchemaCbo.addValueChangeListener(event -> {
            Schema selection = event.getValue();
            if (selection != null)
            {
                SchemaComponent value = _mappingSetSelect.getValue();
                if (value != null)
                {
                    SchemaItem schemaItem = _uiModel.getSourceSchemaItem(value);
                    String schemaAndSchemaComponentName = schemaItem.getUnit();
                    String[] split = schemaAndSchemaComponentName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR);
                    String schemaName = split[0];
                    String schemaComponentName = split[1];

                    Schema schema = _uiModel.getSchema(schemaName);
                    _sourceSchemaComponentCbo.setEnabled(true);
                    List<SchemaComponent> schemaComponentList = new ArrayList<>();
                    addSourceSchemaComponentData(schemaComponentList, schema, schemaComponentName);

                    SchemaComponent schemaComponent = _sourceSchemaComponentCbo.getValue();
                    List<Schema> schemas = _sourceSchemaCbo.getDataProvider().fetch(new Query<>()).collect(Collectors.toList());
                    Schema selectedSchema = schemas.stream().filter(s -> s.getSchemaComponents().stream().filter(sc -> sc == schemaComponent).findFirst().orElse(null) != null).findFirst().orElse(null);
                    if (selectedSchema == null)
                    {
                        _sourceSchemaCbo.clear();
                    }
                    else
                    {
                        _sourceSchemaCbo.setValue(selectedSchema);
                    }
                }
                else
                {
                    _sourceSchemaComponentCbo.setEnabled(true);
                    _sourceSchemaComponentCbo.setItems(event.getValue().getSchemaComponents());
                }
            }
            else
            {
                //                _sourceSchemaComponentCbo.setEnabled(false);
            }
        });
        UIUtils.setFontSize(FontSize.S, _sourceSchemaCbo);

        /* Source schema component selection */
        _sourceSchemaComponentCbo = new ComboBox<SchemaComponent>();//"Schema Component");
        _sourceSchemaComponentCbo.setId("schema-component-combobox");
        _sourceSchemaComponentCbo.setSizeFull();
        //        _sourceSchemaComponentCbo.setEnabled(false);
        _sourceSchemaComponentCbo.setItemLabelGenerator(SchemaComponent::getName);
        _sourceSchemaComponentCbo.addValueChangeListener(event -> {
            SchemaComponent selection = event.getValue();
            if (selection != null)
            {
                SchemaComponent schemaComponent = _sourceSchemaComponentCbo.getValue();
                List<Schema> schemas = _sourceSchemaCbo.getDataProvider().fetch(new Query<>()).collect(Collectors.toList());
                Schema schema = schemas.stream().filter(s -> s.getSchemaComponents().stream().filter(sc -> sc == schemaComponent).findFirst().orElse(null) != null).findFirst().orElse(null);
                _sourceSchemaCbo.setValue(schema);
                _sourceGrid.setDataProvider(new ListDataProvider<SchemaItem>(selection.getSchemaItems()));
            }
            else
            {
                _sourceGrid.setDataProvider(new ListDataProvider<SchemaItem>(new ArrayList<>()));
            }
        });
        UIUtils.setFontSize(FontSize.S, _sourceSchemaComponentCbo);

        H5 srcSearchLabel = new H5("Source");
        srcSearchLabel.getStyle().set("font-size", "var(--lumo-font-size-l").set("margin", "10px 10px 0 10px");
        srcSearchLabel.getStyle().set("color", "#197de1");

        _addSourceBtn = new Button();
        _addSourceBtn.setEnabled(false);
        _addSourceBtn.setId("add-source-button");
        _addSourceBtn.setIcon(VaadinIcon.PLUS.create());
        _addSourceBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        _addSourceBtn.getElement().setAttribute("title", "Add source");
        _addSourceBtn.addClickListener(event -> {
            if (event.isFromClient())
            {
                String sourceSchema = _sourceSchemaCbo.getValue() == null ? "" : _sourceSchemaCbo.getValue().getName();
                String sourceSchemaComponent = _sourceSchemaComponentCbo.getValue() == null ? "" : _sourceSchemaComponentCbo.getValue().getName();

                createSchemaPopup("Create source schema", sourceSchema, sourceSchemaComponent, _sourceGrid);
            }
        });

        _delSourceBtn = new Button();
        _delSourceBtn.setEnabled(false);
        _delSourceBtn.setId("delete-source-button");
        _delSourceBtn.setIcon(VaadinIcon.MINUS.create());
        _delSourceBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        _delSourceBtn.getElement().setAttribute("title", "Delete source");
        _delSourceBtn.addClickListener(event -> {
            if (event.isFromClient())
            {
                Set<SchemaItem> selectedMapping = _sourceGrid.getSelectedItems();

                if (selectedMapping.size() == 0)
                {
                    TiViewUtils.popUpError(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.PleaseSelectSourceItemToDelete.Message"));
                    return;
                }

                SchemaComponent schemaComponent = _sourceSchemaComponentCbo.getValue();
                String selectSchemaComponentId = schemaComponent.getId();
                try
                {
                    removeSchemaComponentItem(selectedMapping, selectSchemaComponentId, schemaComponent);
                }
                catch (Exception e)
                {
                    throw new RuntimeException(e);
                }
            }
        });

        FlexBoxLayout sourceCboLayout = new FlexBoxLayout(_addSourceBtn, _delSourceBtn, srcSearchLabel, /*_sourceSchemaCbo,*/ _sourceSchemaComponentCbo/*, addSourceBtn*/);
        sourceCboLayout.setId("flexbox-source-schema-layout-top");
        sourceCboLayout.setSpacing(Horizontal.S);
        sourceCboLayout.setWidthFull();

        /* Source schema item selection */
        _sourceGrid = new Grid<SchemaItem>();
        _sourceGrid.setId("schema-grid");
        _sourceGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        _sourceGrid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        _sourceGrid.addThemeVariants(GridVariant.LUMO_COLUMN_BORDERS);
        _sourceGrid.setSizeFull();
        _sourceGrid.setDataProvider(new ListDataProvider<SchemaItem>(new ArrayList<>()));

        _sourceGrid.addSelectionListener(selectionEvent -> {
            if (!selectionEvent.isFromClient())
            {
                return;
            }

            Set<MappingWrapper> selectedMapping = _mappingGrid.getSelectedItems();
            if (selectedMapping.size() > 0)
            {
                Iterator<MappingWrapper> iterator = selectedMapping.iterator();
                MappingWrapper rootItem = iterator.next();
                List<MappingWrapper> children = _mappingGrid.getTreeData().getChildren(rootItem);
                if (children.isEmpty()) //selected mapping does not contain child, it is a child node, change selection to root node
                {
                    MappingWrapper tempParent = _mappingGrid.getTreeData().getParent(rootItem);
                    if (tempParent != null)
                    {
                        rootItem = tempParent;
                    }
                }

                rootItem.getSources().removeAll(rootItem.getSources()); //clear all

                if (_sourceGrid.getSelectedItems().size() > 2)
                {
                    _sourceGrid.deselectAll();
                }
                else if (_sourceGrid.getSelectedItems().size() >= 2)
                {
                    Optional<SchemaItem> firstSelectedItemOpt = selectionEvent.getFirstSelectedItem();
                    if (firstSelectedItemOpt.isPresent())
                    {
                        _sourceGrid.deselect(firstSelectedItemOpt.get());
                    }
                }

                for (SchemaItem allSelectedItem : _sourceGrid.getSelectedItems())
                {
                    Schema schema = _sourceSchemaCbo.getValue();
                    SchemaComponent schemaComponent = _sourceSchemaComponentCbo.getValue();

                    SchemaItemRef newSchemaItemRef = new SchemaItemRef();
                    newSchemaItemRef.withSchemaId(schema.getId());
                    newSchemaItemRef.withSchemaComponentId(schemaComponent.getId());
                    newSchemaItemRef.withSchemaItemId(allSelectedItem.getId());

                    rootItem.withSources(newSchemaItemRef);
                }
                long previousSelection = rootItem.getTempId();
                SchemaComponent mappingSetSelectValue = _mappingSetSelect.getValue();
                _uiModel.updateSourceMapping(mappingSetSelectValue, rootItem);

                //                DataProvider<MappingWrapper, ? > mappings = _uiModel.getMappings(mappingSetSelectValue.getName());
                //                _mappingGrid.setDataProvider(mappings);
                //                applyMappingGridFilter();
                _mappingGrid.getDataProvider().refreshItem(rootItem);

                //upon updating data provider, grid selection will be clear, reselect the item to show user that the record has been changed
                for (MappingWrapper item : _mappingGrid.getTreeData().getRootItems())
                {
                    if (item.getTempId() == previousSelection)
                    {
                        _mappingGrid.select(item);
                        _mappingGrid.expand(item);
                    }
                }
            }

            String filterString = _filterInput.getValue();
            if (filterString.trim().length() > 0)
            {
                TreeDataProvider<MappingWrapper> dataProvider = (TreeDataProvider<MappingWrapper>) _mappingGrid.getDataProvider();
                if (dataProvider.getFilter() != null)
                {
                    return;
                }
                applyMappingGridFilter(filterString);
            }
            else
            {
                if (_radioButtonGroup.getValue() == null || _radioButtonGroup.getValue().length() == 0)
                {
                    clearMappingGridFilter();
                }
            }
            //applyMappingGridFilter(); //NOTE: apply filter will cause table redraw
            //  applySourceFilter(); //NOTE: apply filter will cause table redraw
        });
        UIUtils.setFontSize(FontSize.XXS, _sourceGrid);

        Column<SchemaItem> srcNameCell = _sourceGrid.addComponentColumn(SchemaItem -> {
            NativeLabel label = new NativeLabel(SchemaItem.getName());

            return label;
        }).setHeader("Name").setSortable(true).setResizable(true).setAutoWidth(true);
        Column<SchemaItem> srcTypeCell = _sourceGrid.addColumn(SchemaItem::getType).setHeader("Type").setWidth("100px").setFlexGrow(0).setResizable(true).setAutoWidth(true);

        HeaderRow srcSearchInputRow = _sourceGrid.prependHeaderRow();
        HeaderRow.HeaderCell srcSearchInputCell = srcSearchInputRow.join(srcNameCell, /*srcIdCell,*/ srcTypeCell);//, srcHideShowColumnCell);
        _srcSearchInput = this.createFilterInput();
        _srcSearchInput.setValueChangeMode(ValueChangeMode.EAGER);
        _srcSearchInput.addValueChangeListener(event -> {
            String filterString = _srcSearchInput.getValue();
            ((ListDataProvider<SchemaItem>) _sourceGrid.getDataProvider()).setFilter(new SerializablePredicate<SchemaItem>()
            {
                private static final long serialVersionUID = 1L;

                @Override
                public boolean test(SchemaItem obj)
                {
                    try
                    {
                        String filter = (_sourceRadioButtonGroup.getValue() == null) ? "" : _sourceRadioButtonGroup.getValue();
                        switch (filter)
                        {
                            case "All":
                                boolean allNameContains = obj.getName().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                boolean allIdContains = obj.getId().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                return allNameContains || allIdContains;
                            case "Complete":
                            {
                                SchemaComponent value = _mappingSetSelect.getValue();
                                if (value != null)
                                {
                                    String mappingSetName = value.getName();
                                    MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                                    for (Mapping mapping : mappingSet.getMappings())
                                    {
                                        if (mapping.getSources().size() > 0)
                                        {
                                            SchemaItemRef schemaItemRef = mapping.getSources().get(0);
                                            if (obj.getId().equals(schemaItemRef.getSchemaItemId()))
                                            {
                                                boolean completeNameContains = obj.getName().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                                boolean completeIdContains = obj.getId().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                                return completeNameContains || completeIdContains;
                                            }
                                        }
                                    }
                                }
                                return false;
                            }
                            case "Incomplete":
                            {
                                SchemaComponent value = _mappingSetSelect.getValue();
                                if (value != null)
                                {
                                    String mappingSetName = value.getName();
                                    MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                                    boolean found = false;
                                    for (Mapping mapping : mappingSet.getMappings())
                                    {
                                        if (mapping.getSources().size() > 0)
                                        {
                                            SchemaItemRef schemaItemRef = mapping.getSources().get(0);
                                            if (obj.getId().equals(schemaItemRef.getSchemaItemId()))
                                            {
                                                found = true;
                                            }
                                        }
                                    }
                                    boolean incompleteNameContains = obj.getName().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                    boolean incompleteIdContains = obj.getId().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                    return !found && (incompleteNameContains || incompleteIdContains);
                                }
                                return false;
                            }
                            default:
                                return true;
                        }

                    }
                    catch (PatternSyntaxException e)
                    {
                        ErrorManager.handleError(e, this);
                    }

                    return false;
                }
            });
        });
        UIUtils.setFontSize(FontSize.S, _srcSearchInput);

        _sourceRadioButtonGroup = new RadioButtonGroup<>();
        _sourceRadioButtonGroup.setItems("All", "Complete", "Incomplete");
        _sourceRadioButtonGroup.addValueChangeListener(event -> {
            applySourceFilter();
        });
        addContextMenu(_sourceRadioButtonGroup, _sourceGrid);
        UIUtils.setFontSize(FontSize.S, _sourceRadioButtonGroup);

        FlexBoxLayout srcFilterLayout = new FlexBoxLayout(_srcSearchInput, _sourceRadioButtonGroup);
        srcFilterLayout.setFlexDirection(FlexDirection.ROW);
        srcFilterLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        srcFilterLayout.setSpacing(Horizontal.S);
        srcSearchInputCell.setComponent(srcFilterLayout);

        FlexBoxLayout sourceGridLayout = new FlexBoxLayout(sourceCboLayout, _sourceGrid);
        sourceGridLayout.setId("flexbox-source-schema-layout-bottom");
        sourceGridLayout.setFlexDirection(FlexDirection.COLUMN);
        sourceGridLayout.setWidthFull();
        sourceGridLayout.setMargin(Right.S);
        sourceGridLayout.setMargin(Top.S);

        /* Target schema item selection */
        _addTargetBtn = new Button();
        _addTargetBtn.setEnabled(false);
        _addTargetBtn.setId("add-target-button");
        _addTargetBtn.setIcon(VaadinIcon.PLUS.create());
        _addTargetBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        _addTargetBtn.getElement().setAttribute("title", "Add target");
        _addTargetBtn.addClickListener(event -> {
            if (event.isFromClient())
            {
                SchemaComponent value = _mappingSetSelect.getValue() == null ? null : _mappingSetSelect.getValue();
                String targetSchemaName = "";
                String targetSchemaComponentName = "";
                if (value != null)
                {
                    SchemaItem targetSchemaItem = _uiModel.getTargetSchemaItem(_mappingSetSelect.getValue());
                    String targetSchemaAndSchemaComponentName = targetSchemaItem.getUnit();
                    String[] split1 = targetSchemaAndSchemaComponentName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR);
                    targetSchemaName = split1[0];
                    targetSchemaComponentName = split1[1];
                }

                createSchemaPopup("Create target schema", targetSchemaName, targetSchemaComponentName, _targetGrid);
                _targetGrid.getDataProvider().refreshAll();
            }
        });

        _delTargetBtn = new Button();
        _delTargetBtn.setEnabled(false);
        _delTargetBtn.setId("delete-source-button");
        _delTargetBtn.setIcon(VaadinIcon.MINUS.create());
        _delTargetBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        _delTargetBtn.getElement().setAttribute("title", "Delete source");
        _delTargetBtn.addClickListener(event -> {
            if (event.isFromClient())
            {
                Set<SchemaItem> selectedMapping = _targetGrid.getSelectedItems();

                if (selectedMapping.size() == 0)
                {
                    TiViewUtils.popUpError(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.PleaseSelectTargetItemToDelete.Message"));
                    return;
                }

                String selectSchemaComponentId = _targetSchemaComponent.getId();
                try
                {
                    removeSchemaComponentItem(selectedMapping, selectSchemaComponentId, _targetSchemaComponent);
                }
                catch (Exception e)
                {
                    throw new RuntimeException(e);
                }
            }
        });

        _targetGrid = new Grid<SchemaItem>();
        _targetGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        _targetGrid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        _targetGrid.addThemeVariants(GridVariant.LUMO_COLUMN_BORDERS);
        _targetGrid.setSizeFull();
        _targetGrid.addSelectionListener(selectionEvent -> {
            if (!selectionEvent.isFromClient())
            {
                return;
            }

            Set<MappingWrapper> selectedMapping = _mappingGrid.getSelectedItems();
            if (selectedMapping.size() > 0)
            {
                Iterator<MappingWrapper> iterator = selectedMapping.iterator();
                MappingWrapper rootItem = iterator.next();
                List<MappingWrapper> children = _mappingGrid.getTreeData().getChildren(rootItem);
                if (children.isEmpty()) //selected mapping does not contain child, it is a child node, change selection to root node
                {
                    MappingWrapper tempParent = _mappingGrid.getTreeData().getParent(rootItem);
                    if (tempParent != null)
                    {
                        rootItem = tempParent;
                    }
                }

                rootItem.setTarget(null); //clear target

                if (_targetGrid.getSelectedItems().size() > 2)
                {
                    _targetGrid.deselectAll();
                }
                else if (_targetGrid.getSelectedItems().size() >= 2)
                {
                    Optional<SchemaItem> firstSelectedItemOpt = selectionEvent.getFirstSelectedItem();
                    if (firstSelectedItemOpt.isPresent())
                    {
                        _targetGrid.deselect(firstSelectedItemOpt.get());
                    }
                }

                long previousSelection = rootItem.getTempId();
                Iterator<SchemaItem> allSelectedItemsIterator = _targetGrid.getSelectedItems().iterator();
                if (allSelectedItemsIterator.hasNext())
                {
                    SchemaComponent value = _mappingSetSelect.getValue();
                    SchemaItem targetSchemaItem = _uiModel.getTargetSchemaItem(value);
                    String targetSchemaAndSchemaComponentName = targetSchemaItem.getUnit();
                    String[] split1 = targetSchemaAndSchemaComponentName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR);
                    String targetSchemaName = split1[0];
                    String targetSchemaComponentName = split1[1];
                    Schema targetSchema = _uiModel.getSchema(targetSchemaName);
                    SchemaComponent schemaComponent = _uiModel.getSchemaComponent(targetSchema, targetSchemaComponentName);
                    SchemaItem schemaItem = allSelectedItemsIterator.next();

                    SchemaItemRef newSchemaItemRef = new SchemaItemRef();
                    newSchemaItemRef.withSchemaId(targetSchema.getId());
                    newSchemaItemRef.withSchemaComponentId(schemaComponent.getId());
                    newSchemaItemRef.withSchemaItemId(schemaItem.getId());

                    rootItem.withTarget(newSchemaItemRef);
                    //                    _uiModel.updateTargetMapping(mappingSetSelectValue, rootItem);
                }
                else
                {
                    SchemaItemRef newSchemaItemRef = new SchemaItemRef();

                    rootItem.withTarget(newSchemaItemRef);
                    //                    _uiModel.updateTargetMapping(mappingSetSelectValue, rootItem);
                }

                //                DataProvider<MappingWrapper, ? > mappings = _uiModel.getMappings(mappingSetSelectValue.getName());
                //                _mappingGrid.setDataProvider(mappings);
                //                applyMappingGridFilter();
                _mappingGrid.getDataProvider().refreshItem(rootItem);

                //upon updating data provider, grid selection will be clear, reselect the item to show user that the record has been changed
                for (MappingWrapper item : _mappingGrid.getTreeData().getRootItems())
                {
                    if (item.getTempId() == previousSelection)
                    {
                        _mappingGrid.select(item);
                        _mappingGrid.expand(item);
                    }
                }
            }

            String filterString = _filterInput.getValue();
            if (filterString.trim().length() > 0)
            {
                TreeDataProvider<MappingWrapper> dataProvider = (TreeDataProvider<MappingWrapper>) _mappingGrid.getDataProvider();
                if (dataProvider.getFilter() != null)
                {
                    return;
                }
                applyMappingGridFilter(filterString);
            }
            else
            {
                if (_radioButtonGroup.getValue() == null || _radioButtonGroup.getValue().length() == 0)
                {
                    clearMappingGridFilter();
                }
            }
            //applyMappingGridFilter(); //NOTE: apply filter will cause table redraw
            // applyTargetFilter(); //NOTE: apply filter will cause table redraw
        });
        UIUtils.setFontSize(FontSize.XXS, _targetGrid);

        Column<SchemaItem> tgtNameCell = _targetGrid.addComponentColumn(SchemaItem -> {
            /*Checkbox selected = new Checkbox();
            selected.setHeight("30px");
            selected.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    if (event.getValue())
                    {
                        _targetGrid.select(SchemaItem);
                    }
                    else
                    {
                        _targetGrid.deselectAll();
                    }
                }
            });
            
            Iterator<SchemaItem> iterator = _targetGrid.getSelectedItems().iterator();
            if (iterator.hasNext())
            {
                SchemaItem next = iterator.next();
                if (next.getId().equals(SchemaItem.getId()))
                {
                    selected.setValue(true);
                }
                else
                {
                    selected.setValue(false);
                }
            }*/

            NativeLabel label = new NativeLabel(SchemaItem.getName());
            FlexBoxLayout layout = new FlexBoxLayout(/*selected,*/ label);
            layout.setSpacing(Horizontal.S);
            layout.setMargin(Top.S);
            layout.setSizeFull();

            return layout;
        }).setHeader("Name").setSortable(true).setResizable(true).setAutoWidth(true);
        /*Column<SchemaItem> tgtIdCell = _targetGrid.addColumn(SchemaItem::getId).setHeader("ID").setSortable(true).setResizable(true).setAutoWidth(true);*/
        Column<SchemaItem> tgtTypeCell = _targetGrid.addColumn(SchemaItem::getType).setHeader("Type").setWidth("100px").setFlexGrow(0).setResizable(true).setAutoWidth(true);

        HeaderRow tgtSearchInputRow = _targetGrid.prependHeaderRow();
        HeaderRow.HeaderCell tgtSearchInputCell = tgtSearchInputRow.join(tgtNameCell, /*tgtIdCell,*/ tgtTypeCell/*, tgtConversionCell*/);
        H5 targetLabel = new H5("Target");
        targetLabel.getStyle().set("font-size", "var(--lumo-font-size-l").set("margin", "10px 10px 0 10px");
        targetLabel.getStyle().set("color", "rgb(233, 179, 25");

        TextField targetSearchInput = this.createFilterInput();
        targetSearchInput.setValueChangeMode(ValueChangeMode.EAGER);
        targetSearchInput.addValueChangeListener(event -> {
            String filterString = targetSearchInput.getValue();
            ((ListDataProvider<SchemaItem>) _targetGrid.getDataProvider()).setFilter(new SerializablePredicate<SchemaItem>()
            {
                private static final long serialVersionUID = 1L;

                @Override
                public boolean test(SchemaItem obj)
                {
                    try
                    {
                        String filter = (_targetRadioButtonGroup.getValue() == null) ? "" : _targetRadioButtonGroup.getValue();
                        switch (filter)
                        {
                            case "All":
                                boolean allNameContains = ((SchemaItem) obj).getName().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                boolean addIdContains = ((SchemaItem) obj).getId().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                return allNameContains || addIdContains;
                            case "Complete":
                            {
                                SchemaComponent value = _mappingSetSelect.getValue();
                                if (value != null)
                                {
                                    String mappingSetName = value.getName();
                                    MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                                    for (Mapping mapping : mappingSet.getMappings())
                                    {
                                        if (mapping.getTarget() != null)
                                        {
                                            SchemaItemRef schemaItemRef = mapping.getTarget();
                                            if (obj.getId().equals(schemaItemRef.getSchemaItemId()))
                                            {
                                                boolean completeNameContains = ((SchemaItem) obj).getName().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                                boolean completeIdContains = ((SchemaItem) obj).getId().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                                return completeNameContains || completeIdContains;
                                            }
                                        }
                                    }
                                }
                                return false;
                            }
                            case "Incomplete":
                            {
                                SchemaComponent value = _mappingSetSelect.getValue();
                                if (value != null)
                                {
                                    String mappingSetName = value.getName();
                                    MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                                    boolean found = false;
                                    for (Mapping mapping : mappingSet.getMappings())
                                    {
                                        if (mapping.getTarget() != null)
                                        {
                                            SchemaItemRef schemaItemRef = mapping.getTarget();
                                            if (obj.getId().equals(schemaItemRef.getSchemaItemId()))
                                            {
                                                found = true;
                                            }
                                        }
                                    }

                                    boolean incompleteNameContains = ((SchemaItem) obj).getName().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                    boolean incompleteIdContains = ((SchemaItem) obj).getId().toLowerCase().matches(filterString.toLowerCase() + ".*");
                                    return !found && (incompleteNameContains || incompleteIdContains);
                                }
                                return false;
                            }
                            default:
                                return true;
                        }
                    }
                    catch (PatternSyntaxException e)
                    {
                        ErrorManager.handleError(e, this);
                    }

                    return false;
                }
            });
        });
        UIUtils.setFontSize(FontSize.S, targetSearchInput);

        _targetRadioButtonGroup = new RadioButtonGroup<>();
        _targetRadioButtonGroup.setItems("All", "Complete", "Incomplete");
        _targetRadioButtonGroup.addValueChangeListener(event -> {
            applyTargetFilter();
        });
        addContextMenu(_targetRadioButtonGroup, _targetGrid);
        UIUtils.setFontSize(FontSize.S, _targetRadioButtonGroup);

        //source filter
        /*String sourceFilter = _sourceRadioButtonGroup.getValue();
        ListDataProvider<SchemaItem> sourceDataProvider = (ListDataProvider<SchemaItem>) _sourceGrid.getDataProvider();
        sourceDataProvider.setFilter(schemaItem -> {
            if (sourceFilter == null)
            {
                return true;
            }
            else if (sourceFilter.equals("All"))
            {
                return true;
            }
            else if (sourceFilter.equals("Complete"))
            {
                SchemaComponent value = _mappingSetSelect.getValue();
                String mappingSetName = value.getName();
                MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                for (Mapping mapping : mappingSet.getMappings())
                {
                    if (mapping.getSources().size() > 0)
                    {
                        SchemaItemRef schemaItemRef = mapping.getSources().get(0);
                        if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                        {
                            return true;
                        }
                    }
                }
            }
            else if (sourceFilter.equals("Incomplete"))
            {
                SchemaComponent value = _mappingSetSelect.getValue();
                String mappingSetName = value.getName();
                MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                boolean notFound = true;
                for (Mapping mapping : mappingSet.getMappings())
                {
                    if (mapping.getSources().size() > 0)
                    {
                        SchemaItemRef schemaItemRef = mapping.getSources().get(0);
                        if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                        {
                            notFound = false;
                        }
                    }
                }
        
                return notFound;
            }
        
            return false;
        });*/

        //target filter
        /* String targetFilter = _targetRadioButtonGroup.getValue();
        ListDataProvider<SchemaItem> targetDataProvider = (ListDataProvider<SchemaItem>) _targetGrid.getDataProvider();
        targetDataProvider.setFilter(schemaItem -> {
            if (targetFilter == null)
            {
                return true;
            }
            else if (targetFilter.equals("All"))
            {
                return true;
            }
            else if (targetFilter.equals("Complete"))
            {
                SchemaComponent value = _mappingSetSelect.getValue();
                String mappingSetName = value.getName();
                MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                for (Mapping mapping : mappingSet.getMappings())
                {
                    if (mapping.getTarget() != null)
                    {
                        SchemaItemRef schemaItemRef = mapping.getTarget();
                        if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                        {
                            return true;
                        }
                    }
                }
            }
            else if (targetFilter.equals("Incomplete"))
            {
                SchemaComponent value = _mappingSetSelect.getValue();
                String mappingSetName = value.getName();
                MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                boolean found = false;
                for (Mapping mapping : mappingSet.getMappings())
                {
                    if (mapping.getTarget() != null)
                    {
                        SchemaItemRef schemaItemRef = mapping.getTarget();
                        System.out.println(schemaItem.getId() + " exist in mapping " + schemaItemRef.getSchemaItemId() + " ::: " + (schemaItem.getId().equals(schemaItemRef.getSchemaItemId())));
                        if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                        {
                            found = true;
                        }
                    }
                }
        
                return !found;
            }
        
            return false;
        });*/

        _targetSchemaComponentTextField = new TextField();
        _targetSchemaComponentTextField.setId("target-schema-component-textfield");
        _targetSchemaComponentTextField.setSizeFull();
        _targetSchemaComponentTextField.setReadOnly(true);

        FlexBoxLayout targetCboLayout = new FlexBoxLayout(_addTargetBtn, _delTargetBtn, targetLabel, _targetSchemaComponentTextField);
        targetCboLayout.setId("flexbox-target-schema-layout-top");
        targetCboLayout.setSpacing(Horizontal.S);
        targetCboLayout.setWidthFull();

        FlexBoxLayout tgtFilterLayout = new FlexBoxLayout(targetSearchInput, _targetRadioButtonGroup);
        tgtFilterLayout.setFlexDirection(FlexDirection.ROW);
        tgtFilterLayout.setAlignItems(FlexComponent.Alignment.CENTER);
        tgtFilterLayout.setSpacing(Horizontal.S);
        tgtSearchInputCell.setComponent(tgtFilterLayout);

        FlexBoxLayout targetGridLayout = new FlexBoxLayout(targetCboLayout, _targetGrid);
        targetGridLayout.setId("flexbox-target-schema-layout-bottom");
        targetGridLayout.setFlexDirection(FlexDirection.COLUMN);
        targetGridLayout.setMargin(Top.S);
        targetGridLayout.setWidthFull();

        FlexBoxLayout selectionGridLayout = new FlexBoxLayout(sourceGridLayout, targetGridLayout);

        return selectionGridLayout;
    }

    private void removeSchemaComponentItem(Set<SchemaItem> selectedMapping, String selectSchemaComponentId, SchemaComponent schemaComponent)
        throws Exception
    {
        Iterator<SchemaItem> iterator = selectedMapping.iterator();
        while (iterator.hasNext())
        {
            try
            {
                SchemaItem schemaItem = iterator.next();
                String selectSchemaItemId = schemaItem.getId();
                List<MappingSet> mappingSetList = _uiModel.getMappingSet();
                for (MappingSet mappingSet : mappingSetList)
                {
                    for (Mapping mapping : mappingSet.getMappings())
                    {
                        for (SchemaItemRef source : mapping.getSources())
                        {
                            String componentId = source.getSchemaComponentId();
                            String sourceItemId = source.getSchemaItemId();

                            if (selectSchemaComponentId.equals(componentId) && selectSchemaItemId.equals(sourceItemId))
                            {
                                throw new Exception(
                                    PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.UnableDeleteSchemaComponentItem.Message", schemaComponent.getName(), schemaItem.getName(), mappingSet.getName()));
                            }
                        }

                        SchemaItemRef targetItemRef = mapping.getTarget();
                        String targetComponentId = targetItemRef.getSchemaComponentId();
                        String targetItemId = targetItemRef.getSchemaItemId();

                        if (selectSchemaComponentId.equals(targetComponentId) && selectSchemaItemId.equals(targetItemId))
                        {
                            throw new Exception(
                                PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.UnableDeleteSchemaComponentItem.Message", schemaComponent.getName(), schemaItem.getName(), mappingSet.getName()));
                        }
                    }
                }
                _uiModel.removeSchemaItem(schemaComponent, schemaItem);
                TiViewUtils.showSuccess(PacAllI18n.localize(TiTransactionMappingSetCreator.class, "TransactionMappingSetCreator.SuccessfulRemoveSchemaComponentItem.Message", schemaComponent.getName(), schemaItem.getName()));
            }
            catch (Exception e)
            {
                TiViewUtils.popUpError(e.getMessage());
            }
        }
        _targetGrid.getDataProvider().refreshAll();
        _sourceGrid.getDataProvider().refreshAll();
    }

    private void applyMappingGridFilter()
    {
        TreeDataProvider<MappingWrapper> mappings = (TreeDataProvider<MappingWrapper>) _mappingGrid.getDataProvider();
        mappings.setFilter(mappingWrapper -> {
            String filter = (_radioButtonGroup.getValue() == null) ? "" : _radioButtonGroup.getValue();
            switch (filter)
            {
                case "All":
                    return true;
                case "Complete":
                {
                    boolean sourceDone = false;
                    if (mappingWrapper.getSources().size() > 0)
                    {
                        sourceDone = mappingWrapper.getSources().get(0).getSchemaId() != null;
                    }
                    boolean targetDone = mappingWrapper.getTarget() != null;

                    return sourceDone && targetDone;
                }
                case "Incomplete":
                {
                    boolean sourceDone = false;
                    if (mappingWrapper.getSources().size() > 0)
                    {
                        sourceDone = mappingWrapper.getSources().get(0).getSchemaId() != null;
                    }
                    boolean targetDone = mappingWrapper.getTarget() != null;

                    return !sourceDone || !targetDone;
                }
                default:
                    return true;
            }
        });
    }

    private void applyTargetFilter()
    {
        @SuppressWarnings("unchecked")
        ListDataProvider<SchemaItem> dataProvider = (ListDataProvider<SchemaItem>) _targetGrid.getDataProvider();
        if (dataProvider.getFilter() != null)
        {
            dataProvider.refreshAll();
            return;
        }

        dataProvider.setFilter(schemaItem -> {
            String filter = (_targetRadioButtonGroup.getValue() == null) ? "" : _targetRadioButtonGroup.getValue();
            switch (filter)
            {
                case "All":
                    return true;
                case "Complete":
                {
                    SchemaComponent value = _mappingSetSelect.getValue();
                    if (value != null)
                    {
                        String mappingSetName = value.getName();
                        MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                        for (Mapping mapping : mappingSet.getMappings())
                        {
                            if (mapping.getTarget() != null)
                            {
                                SchemaItemRef schemaItemRef = mapping.getTarget();
                                if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                                {
                                    return true;
                                }
                            }
                        }
                    }
                    return false;
                }
                case "Incomplete":
                {
                    SchemaComponent value = _mappingSetSelect.getValue();
                    if (value != null)
                    {
                        String mappingSetName = value.getName();
                        MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                        boolean found = false;
                        for (Mapping mapping : mappingSet.getMappings())
                        {
                            if (mapping.getTarget() != null)
                            {
                                SchemaItemRef schemaItemRef = mapping.getTarget();
                                if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                                {
                                    found = true;
                                }
                            }
                        }

                        return !found;
                    }
                    return false;
                }
                default:
                    return true;
            }
        });
    }

    private void applySourceFilter()
    {
        @SuppressWarnings("unchecked")
        ListDataProvider<SchemaItem> dataProvider = (ListDataProvider<SchemaItem>) _sourceGrid.getDataProvider();
        if (dataProvider.getFilter() != null)
        {
            dataProvider.refreshAll();
            return;
        }

        dataProvider.setFilter(schemaItem -> {
            String filter = (_sourceRadioButtonGroup.getValue() == null) ? "" : _sourceRadioButtonGroup.getValue();
            switch (filter)
            {
                case "All":
                    return true;
                case "Complete":
                {
                    SchemaComponent value = _mappingSetSelect.getValue();
                    if (value != null)
                    {
                        String mappingSetName = value.getName();
                        MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                        for (Mapping mapping : mappingSet.getMappings())
                        {
                            if (mapping.getSources().size() > 0)
                            {
                                SchemaItemRef schemaItemRef = mapping.getSources().get(0);
                                if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                                {
                                    return true;
                                }
                            }
                        }
                    }
                    return false;
                }
                case "Incomplete":
                {
                    SchemaComponent value = _mappingSetSelect.getValue();
                    if (value != null)
                    {
                        String mappingSetName = value.getName();
                        MappingSet mappingSet = _uiModel.getMappingSet(mappingSetName);
                        boolean found = false;
                        for (Mapping mapping : mappingSet.getMappings())
                        {
                            if (mapping.getSources().size() > 0)
                            {
                                SchemaItemRef schemaItemRef = mapping.getSources().get(0);
                                if (schemaItem.getId().equals(schemaItemRef.getSchemaItemId()))
                                {
                                    found = true;
                                }
                            }
                        }
                        return !found;
                    }
                    return false;
                }
                default:
                    return true;
            }
        });
    }

    public TextField createFilterInput()
    {
        TextField searchInput = new TextField();
        searchInput.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchInput.addThemeVariants(TextFieldVariant.LUMO_SMALL);
        searchInput.setPlaceholder("Search");
        searchInput.setSizeFull();
        searchInput.setValueChangeMode(ValueChangeMode.EAGER);
        searchInput.setClearButtonVisible(true);
        UIUtils.setFontSize(FontSize.S, searchInput);

        return searchInput;
    }

    @Override
    public String getTabLabelText()
    {
        return "Mapping Manager";
    }

    @Override
    public void cleanupPageResources() {
        try {
            if (_mappingGrid != null) {
                _mappingGrid.setDataProvider(new ListDataProvider<>(List.of()));
            }
            if (_sourceGrid != null) {
                _sourceGrid.setDataProvider(new ListDataProvider<>(List.of()));
            }
            if (_targetGrid != null) {
                _targetGrid.setDataProvider(new ListDataProvider<>(List.of()));
            }
            _tempIdList.clear();
        } catch (Exception ex) {
            // Log but don't fail on cleanup
        }
    }
}
