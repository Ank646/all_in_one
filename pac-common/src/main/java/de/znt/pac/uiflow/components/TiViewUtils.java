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

package de.znt.pac.uiflow.components;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.Grid.SelectionMode;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.listbox.ListBox;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.FlexComponent.JustifyContentMode;
import com.vaadin.flow.component.orderedlayout.FlexLayout.FlexDirection;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.shared.Registration;
import de.znt.pac.PacConfig;
import de.znt.pac.mapping.data.*;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.model.TiTransactionMappingSetCreatorUIModel;
import de.znt.pac.uiflow.model.TiUIModel;
import de.znt.pac.uiflow.util.FontSize;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Horizontal;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.uiflow.util.size.Vertical;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@CssImport(value = "./styles/components/gateway-view-utils.css", themeFor = "vaadin-dialog-overlay")
public class TiViewUtils
    extends ViewUtils
{

    static String SCHEMA_TI_MAPPING_SET = "TiMappingSet";
    static String SCHEMA_ITEM_TARGET    = "Target";

    public static Dialog createDialogLayout(Button btnCheck, String title, Component... content)
    {
        return createDialogLayout(btnCheck, title, new ArrayList<>(), content);
    }

    static Button btnAddSourceSchema;

    public static Dialog createDialogLayout(Button btnCheck, String title, List<Component> components, Component... content)
    {
        Button btnClose = UIUtils.createPrimaryButton("Cancel");

        FlexBoxLayout fblFooterLayout = new FlexBoxLayout();
        fblFooterLayout.setFlexDirection(FlexDirection.ROW);
        fblFooterLayout.add(btnClose, btnCheck);
        fblFooterLayout.setSpacing(Horizontal.S);
        fblFooterLayout.setJustifyContentMode(JustifyContentMode.END);
        fblFooterLayout.setMargin(Top.L);

        FlexBoxLayout fblDialogLayout = new FlexBoxLayout(content);
        fblDialogLayout.setFlexDirection(FlexDirection.COLUMN);
        fblDialogLayout.setMargin(Horizontal.M, Vertical.M);
        for (Component component : components)
        {
            fblDialogLayout.add(component);
        }
        fblDialogLayout.add(fblFooterLayout);

        Dialog dialog = generateCommonPopupWindow(title, fblDialogLayout);

        btnClose.addClickListener(event -> {
            if (event.isFromClient())
            {
                dialog.close();
            }
        });

        return dialog;
    }

    public static Dialog generateCommonPopupWindow(String title, Component component)
    {
        Dialog dialog = new Dialog();
        Div div = new Div();
        div.setClassName("title-bar", true);
        div.getStyle().set("display", "flex");
        div.getElement().getThemeList().add("zTheme");

        H4 h4 = new H4(title);
        h4.setClassName("title-bar__title");

        Div innerDiv = new Div();
        innerDiv.setClassName("title-bar__container");
        innerDiv.getStyle().set("display", "flex");
        innerDiv.getStyle().set("align-items", "center");
        innerDiv.add(h4);
        div.add(innerDiv);
        div.getElement().getClassList().add("draggable");

        dialog.add(div, component);
        dialog.getElement().getStyle().set("padding", "0");
        dialog.setModal(true);
        dialog.setDraggable(true);
        dialog.setResizable(true);
        dialog.getElement().getThemeList().add("gateway-dialog");

        Button btnClose = UIUtils.createPrimaryButton(VaadinIcon.CLOSE);
        btnClose.addClickListener(event -> {
            if (event.isFromClient())
            {
                dialog.close();
            }
        });

        return dialog;
    }

    public static Dialog showConfirmationDialog(String title, String message, Button confirmButton)
    {
        Button cancelButton = UIUtils.createPrimaryButton("Cancel");

        Dialog dialog = showConfirmationDialog(title, message, confirmButton, cancelButton);

        cancelButton.addClickListener(event -> {
            if (event.isFromClient())
            {
                dialog.close();
            }
        });

        return dialog;
    }

    public static Dialog showConfirmationDialog(String title, String message, Button confirmButton, Button cancelButton)
    {
        Dialog dialog = new Dialog();
        Div div = new Div();
        div.setClassName("title-bar", true);
        div.getStyle().set("display", "flex");
        div.getElement().getThemeList().add("zTheme");

        H4 h4 = new H4(title);
        h4.setClassName("title-bar__title");

        Div innerDiv = new Div();
        innerDiv.setClassName("title-bar__container");
        innerDiv.getStyle().set("display", "flex");
        innerDiv.getStyle().set("align-items", "center");
        innerDiv.add(h4);
        div.add(innerDiv);
        div.getElement().getClassList().add("draggable");

        VerticalLayout layout = new VerticalLayout();
        layout.add(new NativeLabel(message));

        HorizontalLayout buttonLayout = new HorizontalLayout(cancelButton, confirmButton);

        layout.add(buttonLayout);
        layout.setHorizontalComponentAlignment(Alignment.END, buttonLayout);
        layout.setAlignSelf(Alignment.END, buttonLayout);

        dialog.add(div, layout);
        dialog.getElement().getStyle().set("padding", "0");
        dialog.setModal(true);
        dialog.setDraggable(true);
        dialog.getElement().getThemeList().add("gateway-dialog");

        return dialog;
    }

    @SuppressWarnings({"unchecked"})
    public static void createMappingSetEntryPopup(TiUIModel uiModel, String title, TextField newMappingSetNameTxt, boolean isEditMappingSet, Component component, boolean isAddhoc, TreeGrid<SchemaItem> gridConfiguration)
    {
        Select<SchemaComponent> mappingSetSelect = (Select<SchemaComponent>) component;
        Grid<String> sourceGrid = new Grid<>();
        TextField targetSchemaSelect = new TextField();
        targetSchemaSelect.setEnabled(false);
        Select<String> _ddlScenario = new Select<>();
        _ddlScenario.setItems("Schema", "Transaction");
        _ddlScenario.setWidthFull();
        if (isEditMappingSet)
        {
            _ddlScenario.setEnabled(false);
        }

        NativeLabel _lblScenario = new NativeLabel("Scenario:");

        Button okBtn = UIUtils.createPrimaryButton("OK");
        Button cancelBtn = UIUtils.createPrimaryButton("Cancel");

        TextField mappingSetNameTxt = new TextField("New Mapping Set Name:");
        mappingSetNameTxt.setValue(newMappingSetNameTxt.getValue());
        UIUtils.setFontSize(FontSize.S, mappingSetNameTxt);
        mappingSetNameTxt.setValueChangeMode(ValueChangeMode.EAGER);
        mappingSetNameTxt.addValueChangeListener(listener -> {
            if (isValidInput(mappingSetNameTxt, sourceGrid, targetSchemaSelect, _ddlScenario))
            {
                okBtn.setEnabled(true);
            }
            else
            {
                okBtn.setEnabled(false);
            }
        });
        List<String> sourceSchemaData = isEditMappingSet ? uiModel.getSourceData(mappingSetSelect.getValue().getName()) : new ArrayList<>();

        Registration ddlScenarioListenerRegistration = _ddlScenario.addValueChangeListener(listener -> {
            sourceSchemaData.clear();
            sourceGrid.getDataProvider().refreshAll();
            targetSchemaSelect.setValue("");
            targetSchemaSelect.setSuffixComponent(null);
            btnAddSourceSchema.setEnabled(true);
            targetSchemaSelect.setEnabled(true);
            okBtn.setEnabled(false);
        });

        sourceGrid.setDataProvider(new ListDataProvider<String>(sourceSchemaData));
        sourceGrid.addColumn(String::trim);
        sourceGrid.setMaxHeight("200px");
        sourceGrid.setSelectionMode(SelectionMode.NONE);
        sourceGrid.addColumn(new ComponentRenderer<>(Button::new, (button, sourceSchema) -> {
            button.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
            button.addClickListener(e -> {
                if (sourceSchema == null)
                {
                    return;
                }
                TransactionMappingSetCreatorViewUtils.createDialogRemoveSourceSchema(uiModel, sourceSchemaData, sourceSchema, sourceGrid, mappingSetNameTxt, targetSchemaSelect, okBtn, _ddlScenario);
            });
            button.setIcon(new Icon(VaadinIcon.TRASH));
        })).setFlexGrow(0);

        targetSchemaSelect.setMinWidth("350px");
        targetSchemaSelect.addFocusListener(event -> {
            createSchemaSelectionPopup(uiModel, "Select Target", targetSchemaSelect, null, sourceGrid, okBtn, mappingSetNameTxt, targetSchemaSelect, _ddlScenario);
        });
        targetSchemaSelect.setLabel("Target Schema:");
        UIUtils.setFontSize(FontSize.S, targetSchemaSelect);

        btnAddSourceSchema = UIUtils.createPrimaryButton(VaadinIcon.PLUS);
        btnAddSourceSchema.setEnabled(false);
        btnAddSourceSchema.addClickListener(listener -> {
            createSchemaSelectionPopup(uiModel, "Select Source", targetSchemaSelect, sourceSchemaData, sourceGrid, okBtn, mappingSetNameTxt, targetSchemaSelect, _ddlScenario);
        });

        FlexBoxLayout fblSourceSchema = new FlexBoxLayout(new NativeLabel("Source Schema:"), btnAddSourceSchema);
        fblSourceSchema.setSpacing(Right.S);
        fblSourceSchema.setAlignItems(Alignment.CENTER);

        FlexBoxLayout buttonLayout = new FlexBoxLayout(okBtn, cancelBtn);
        buttonLayout.setFlexDirection(FlexDirection.ROW_REVERSE);
        buttonLayout.setMargin(Horizontal.S, Vertical.M);
        buttonLayout.setSpacing(Horizontal.S);

        FlexBoxLayout scenarioLay = new FlexBoxLayout(_lblScenario, _ddlScenario);
        scenarioLay.setFlexDirection(FlexDirection.COLUMN);
        scenarioLay.setSpacing(Right.S);
        scenarioLay.setAlignItems(Alignment.START);

        FlexBoxLayout layout = new FlexBoxLayout();
        layout.add(scenarioLay);
        layout.add(mappingSetNameTxt);
        layout.add(fblSourceSchema);
        layout.add(sourceGrid);
        layout.add(targetSchemaSelect);

        if (PacConfig.getBooleanProperty("TransactionMappingSet.AutoInsertTarget.Enable", false))
        {
            boolean defaultValue = PacConfig.getBooleanProperty("TransactionMappingSet.AutoInsertTarget.DefaultValue", false);
            uiModel.setAutoInsertTarget(defaultValue);

            Checkbox autoInsertTarget = new Checkbox(defaultValue);
            autoInsertTarget.setLabel("Auto-insert target schema");
            autoInsertTarget.addValueChangeListener(event -> {
                if (event.isFromClient())
                {
                    uiModel.setAutoInsertTarget(event.getValue());
                }
            });

            UIUtils.setFontSize(FontSize.S, autoInsertTarget);
            layout.add(autoInsertTarget);
        }
        else
        {
            uiModel.setAutoInsertTarget(true); //default
        }

        layout.add(buttonLayout);

        layout.setFlexDirection(FlexDirection.COLUMN);
        layout.setSpacing(Horizontal.M);
        layout.setWidth("400px");

        targetSchemaSelect.addValueChangeListener(event -> {
            if (isValidInput(mappingSetNameTxt, sourceGrid, targetSchemaSelect, _ddlScenario))
            {
                okBtn.setEnabled(true);
            }
            else
            {
                okBtn.setEnabled(false);
            }
        });

        Dialog d = TiViewUtils.generateCommonPopupWindow(title, layout);
        d.open();

        okBtn.setEnabled(false);
        okBtn.addClickListener(event1 -> {
            SchemaComponent schemaComponent;
            ListDataProvider<SchemaComponent> dataProvider = (ListDataProvider<SchemaComponent>) mappingSetSelect.getDataProvider();
            if (isEditMappingSet)
            {
                String originalMappingSetName = mappingSetSelect.getValue().getName();
                String editMappingSetName = mappingSetNameTxt.getValue();
                if (!originalMappingSetName.equals(editMappingSetName))
                {
                    List<MappingSet> mappingSetItemList = uiModel.getMappingSet();
                    List<MappingSet> mappingSetEqualItemList = mappingSetItemList.stream().filter(mapping -> mapping.getName().equals(editMappingSetName)).collect(Collectors.toList());
                    if (mappingSetEqualItemList.size() >= 1)
                    {
                        TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.MappingSetExist.Message", editMappingSetName));
                        return;
                    }
                }

                schemaComponent = uiModel.editMappingSet(mappingSetSelect.getValue().getName(), editMappingSetName, sourceSchemaData, targetSchemaSelect.getValue(), dataProvider, _ddlScenario.getValue());
            }
            else
            {
                MappingSet mappingSetItem = uiModel.getMappingSet(mappingSetNameTxt.getValue());
                if (mappingSetItem != null)
                {
                    TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.MappingSetExist.Message", mappingSetNameTxt.getValue()));
                    return;
                }

                if (!uiModel.isAutoInsertTargetRequired())
                {
                    schemaComponent = uiModel.storeMappingSetDoNotAutoInsert(mappingSetNameTxt.getValue(), sourceSchemaData, targetSchemaSelect.getValue(), _ddlScenario.getValue());
                }
                else
                {
                    schemaComponent = uiModel.storeMappingSet(mappingSetNameTxt.getValue(), sourceSchemaData, targetSchemaSelect.getValue(), isAddhoc, _ddlScenario.getValue());
                }
            }

            if (isAddhoc)
            {
                gridConfiguration.getDataProvider().refreshAll();
                mappingSetSelect.getDataProvider().refreshAll();
            }
            else
            {
                dataProvider.refreshAll();
                mappingSetSelect.setValue(schemaComponent);
            }

            d.close();

            newMappingSetNameTxt.clear();
            TiViewUtils.showSuccess(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.MappingSetCreated.Message"));
        });

        cancelBtn.addClickListener(event1 -> {
            d.close();
        });

        if (isEditMappingSet)
        {
            String schemaComponentName = mappingSetSelect.getValue().getName();
            SchemaItem targetSchema = uiModel.getSchemaItem(SCHEMA_TI_MAPPING_SET, schemaComponentName, SCHEMA_ITEM_TARGET, false);

            mappingSetNameTxt.setValue(schemaComponentName);
            String firstSource = sourceSchemaData.get(0).split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
            ddlScenarioListenerRegistration.remove();
            if (firstSource.equals("OpcenterOutbound") || firstSource.equals("KafkaJson"))
            {
                _ddlScenario.setValue("Transaction");
                btnAddSourceSchema.setEnabled(true);
                targetSchemaSelect.setEnabled(true);
            }
            else
            {
                _ddlScenario.setValue("Schema");
                btnAddSourceSchema.setEnabled(true);
                targetSchemaSelect.setEnabled(true);
            }

            ddlScenarioListenerRegistration = _ddlScenario.addValueChangeListener(listener -> {
                sourceSchemaData.clear();
                sourceGrid.getDataProvider().refreshAll();
                targetSchemaSelect.setValue("");
                targetSchemaSelect.setSuffixComponent(null);
                okBtn.setEnabled(false);
            });

            targetSchemaSelect.setValue(targetSchema.getUnit());

            if (isValidInput(mappingSetNameTxt, sourceGrid, targetSchemaSelect, _ddlScenario))
            {
                okBtn.setEnabled(true);
            }
            else
            {
                okBtn.setEnabled(false);
            }
        }
    }

    private static void createSchemaSelectionPopup(TiUIModel uiModel, String title, TextField selection, List<String> sourceSchemaData, Grid<String> sourceGrid, Button okBtn2, TextField mappingSetNameTxt, TextField targetSchemaSelect,
                                                   Select<String> ddlScenario)
    {
        Button okBtn = UIUtils.createPrimaryButton("OK");

        ListBox<Schema> schemaListBox = new ListBox<Schema>();

        Html schemaLbl = new Html("<font size='larger' style='font-weight:500;'>Schema</font>");
        Html schemaComponentLbl = new Html("<font size='larger' style='font-weight:500;'>Schema Component</font>");

        ListBox<SchemaComponent> schemaComponentListBox = new ListBox<SchemaComponent>();
        schemaComponentListBox.getElement().getStyle().set("background-color", "ghostwhite");
        schemaComponentListBox.setSizeFull();
        schemaComponentListBox.setRenderer(new ComponentRenderer<>(schemaComponent -> new Text(schemaComponent.getName())));
        schemaComponentListBox.addValueChangeListener(event1 -> {
            SchemaComponent value = event1.getValue();
            if (value != null)
            {
                okBtn.setEnabled(true);
            }
        });

        TextField addSchemaComponentTextField = new TextField("Schema Component");
        Button addSchemaComponentBtn = new Button();
        addSchemaComponentBtn.setId("add-schema-component-button");
        addSchemaComponentBtn.setIcon(VaadinIcon.PLUS.create());
        addSchemaComponentBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addSchemaComponentBtn.getElement().setAttribute("title", "Add schema component");
        addSchemaComponentBtn.addClickListener(event -> {
            Schema selectSchema = schemaListBox.getValue();
            String schemaComponentName = addSchemaComponentTextField.getValue();

            if (selectSchema == null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.PleaseSelectSchemaFromListBox.Message"));
                return;
            }

            if (schemaComponentName.trim().equals(""))
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.PleaseKeyInValidSchemaComponentName.Message"));
                return;
            }
            else if (schemaComponentName.contains(TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR))
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaComponentNameNotAllowDot.Message"));
                return;
            }

            SchemaComponent schemaComponent = uiModel.getSchemaComponent(selectSchema, schemaComponentName);
            if (schemaComponent != null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaComponentExistInSchema.Message", schemaComponentName, selectSchema.getName()));
                return;
            }

            SchemaComponent newSchemaComponent = new SchemaComponent();
            newSchemaComponent.withName(schemaComponentName);
            newSchemaComponent.withId(UUID.randomUUID().toString());
            uiModel.addSchemaComponent(selectSchema.getName(), newSchemaComponent);
            addSchemaComponentTextField.setValue("");
            TiViewUtils.popUpInfo(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaComponentAddedSuccessful.Message", schemaComponentName));
            schemaComponentListBox.setItems(uiModel.getSchema(selectSchema.getName()).getSchemaComponents());
        });

        Button deleteSchemaComponentButton = new Button();
        deleteSchemaComponentButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        deleteSchemaComponentButton.setIcon(new Icon(VaadinIcon.TRASH));
        deleteSchemaComponentButton.setWidthFull();
        deleteSchemaComponentButton.setHeight("10%");
        deleteSchemaComponentButton.addClickListener(event -> {
            Schema selectSchema = schemaListBox.getValue();
            SchemaComponent selectSchemaComponent = schemaComponentListBox.getValue();

            if (selectSchema == null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.PleaseSelectSchemaFromListBox.Message"));
                return;
            }

            if (selectSchemaComponent == null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.PleaseSelectSchemaComponentFromListBox.Message"));
                return;
            }

            String selectSchemaComponentId = schemaComponentListBox.getValue().getId();
            List<MappingSet> mappingSetList = uiModel.getMappingSet();
            for (MappingSet mappingSet : mappingSetList)
            {
                for (Mapping mapping : mappingSet.getMappings())
                {
                    for (SchemaItemRef sourceItemRef : mapping.getSources())
                    {
                        String sourceSchemaComponentItemId = sourceItemRef.getSchemaComponentId();
                        if (sourceSchemaComponentItemId.equals(selectSchemaComponentId))
                        {
                            TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailToDeleteSchemaComponent.Message", selectSchema.getName(), selectSchemaComponent.getName(), mappingSet.getName()));
                            return;
                        }
                    }

                    SchemaItemRef targetItemRef = mapping.getTarget();
                    String targetComponentId = targetItemRef.getSchemaComponentId();
                    if (targetComponentId.equals(selectSchemaComponentId))
                    {
                        TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailToDeleteSchemaComponent.Message", selectSchema.getName(), selectSchemaComponent.getName(), mappingSet.getName()));
                        return;
                    }
                }
            }

            Schema tiMappingSet = uiModel.getSchema("TiMappingSet");
            for (SchemaComponent tiSchemaComponent : tiMappingSet.getSchemaComponents())
            {
                for (SchemaItem tiSchemaItem : tiSchemaComponent.getSchemaItems())
                {
                    String tiUnit = tiSchemaItem.getUnit();
                    if (tiUnit.equals("") || tiUnit == null)
                    {
                        continue;
                    }

                    String tiTargetSchema = tiUnit.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                    String tiTargetSchemaComponent = tiUnit.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[1];

                    if (tiSchemaItem.getName().equals("Source"))
                    {
                        String[] tiSourceUnitArray = tiUnit.split("\\;");
                        for (String tiSourceUnit : tiSourceUnitArray)
                        {
                            String tiSourceSchema = tiSourceUnit.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                            String tiSourceSchemaComponent = tiSourceUnit.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[1];

                            if (tiSourceSchema.equals(selectSchema.getName()) && tiSourceSchemaComponent.equals(selectSchemaComponent.getName()))
                            {
                                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailToDeleteSchemaComponent2.Message", selectSchema.getName(), selectSchemaComponent.getName(), tiSchemaComponent.getName()));
                                return;
                            }
                        }
                    }
                    else if (tiSchemaItem.getName().equals("Target") && tiTargetSchema.equals(selectSchema.getName()) && tiTargetSchemaComponent.equals(selectSchemaComponent.getName()))
                    {
                        TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailToDeleteSchemaComponent2.Message", selectSchema.getName(), selectSchemaComponent.getName(), tiSchemaComponent.getName()));
                        return;
                    }
                }
            }

            uiModel.removeSchemaComponent(selectSchema.getName(), selectSchemaComponent.getName());
            ListDataProvider<String> sourceDataProvider = (ListDataProvider<String>) sourceGrid.getDataProvider();
            Collection<String> sourceDataCollection = sourceDataProvider.getItems();

            outerLoop:
            for (String sourceName : sourceDataCollection)
            {
                String sourceSchemaName = sourceName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                String sourceSchemaComponentName = sourceName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[1];
                if (sourceSchemaName.equals(selectSchema.getName()) && sourceSchemaComponentName.equals(selectSchemaComponent.getName()))
                {
                    sourceDataCollection.remove(sourceName);
                    break outerLoop;
                }
            }

            sourceGrid.getDataProvider().refreshAll();

            if (!targetSchemaSelect.getValue().equals(""))
            {
                String targetSchemaName = targetSchemaSelect.getValue().split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                String targetSchemaComponentName = targetSchemaSelect.getValue().split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[1];

                if (targetSchemaName.equals(selectSchema.getName()) && targetSchemaComponentName.equals(selectSchemaComponent.getName()))
                {
                    targetSchemaSelect.setValue("");
                }
            }

            if (isValidInput(mappingSetNameTxt, sourceGrid, targetSchemaSelect, ddlScenario))
            {
                okBtn2.setEnabled(true);
            }
            else
            {
                okBtn2.setEnabled(false);
            }

            okBtn.setEnabled(false);
            TiViewUtils.popUpInfo(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaComponentDeletedSuccessful.Message", selectSchemaComponent.getName()));
            schemaComponentListBox.setItems(uiModel.getSchema(selectSchema.getName()).getSchemaComponents());
        });

        HorizontalLayout addSchemaComponentLayout = new HorizontalLayout(addSchemaComponentTextField, addSchemaComponentBtn);
        addSchemaComponentLayout.setAlignItems(Alignment.END);
        VerticalLayout addSchemaComponentVerticalLayout = new VerticalLayout(schemaComponentListBox, deleteSchemaComponentButton, addSchemaComponentLayout);

        schemaListBox.getElement().getStyle().set("background-color", "ghostwhite");
        schemaListBox.setSizeFull();
        String scenarioValue = ddlScenario.getValue();
        if (scenarioValue == null)
        {
            schemaListBox.setItems(new ArrayList<Schema>());
        }
        else
        {
            boolean isTransactionSchema = ddlScenario.getValue().equals("Transaction") == true ? true : false;
            schemaListBox.setItems(uiModel.getSchemaDomains(isTransactionSchema));
        }
        schemaListBox.setRenderer(new ComponentRenderer<>(schema1 -> new Text(schema1.getName())));
        schemaListBox.addValueChangeListener(event1 -> {
            Schema value = event1.getValue();
            if (value == null)
            {
                schemaComponentListBox.setDataProvider(new ListDataProvider<SchemaComponent>(new ArrayList<SchemaComponent>()));
                return;
            }

            List<SchemaComponent> schemaComponents = value.getSchemaComponents();
            okBtn.setEnabled(false);
            if (schemaComponents.size() > 0)
            {
                schemaComponentListBox.setDataProvider(new ListDataProvider<SchemaComponent>(schemaComponents));
            }
            else
            {
                schemaComponentListBox.setDataProvider(new ListDataProvider<SchemaComponent>(new ArrayList<SchemaComponent>()));
            }
        });

        TextField addSchemaTextField = new TextField("Schema");
        Button addSchemaBtn = new Button();
        addSchemaBtn.setId("add-schema-component-button");
        addSchemaBtn.setIcon(VaadinIcon.PLUS.create());
        addSchemaBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addSchemaBtn.getElement().setAttribute("title", "Add schema");
        addSchemaBtn.addClickListener(event -> {
            String schemaName = addSchemaTextField.getValue();
            if (schemaName.trim().equals(""))
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.PleaseKeyInValidSchemaName.Message"));
                return;
            }
            else if (schemaName.contains(TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR))
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaNameNowAllowDot.Message"));
                return;
            }

            Schema schemaItem = uiModel.getSchema(schemaName);
            if (schemaItem != null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaNameExist.Message", schemaName));
                return;
            }

            boolean isSchemaAdd = uiModel.addSchema(schemaName);
            if (!isSchemaAdd)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailAddSchemaName.Message", schemaName));
                return;
            }
            addSchemaTextField.setValue("");
            TiViewUtils.popUpInfo(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaNameAddSuccessful.Message", schemaName));
            boolean isTransactionSchema = ddlScenario.getValue().equals("Transaction") == true ? true : false;
            schemaListBox.setItems(uiModel.getSchemaDomains(isTransactionSchema));
        });

        Button deleteSchemaButton = new Button();
        deleteSchemaButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        deleteSchemaButton.setIcon(new Icon(VaadinIcon.TRASH));
        deleteSchemaButton.setWidthFull();
        deleteSchemaButton.setHeight("10%");
        deleteSchemaButton.addClickListener(event -> {
            Schema selectSchema = schemaListBox.getValue();
            if (selectSchema == null)
            {
                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.PleaseSelectSchemaFromListBox.Message"));
                return;
            }

            String selectSchemaId = selectSchema.getId();
            List<MappingSet> mappingSetList = uiModel.getMappingSet();
            for (MappingSet mappingSet : mappingSetList)
            {
                for (Mapping mapping : mappingSet.getMappings())
                {
                    for (SchemaItemRef sourceItemRef : mapping.getSources())
                    {
                        String sourceSchemaItemId = sourceItemRef.getSchemaId();
                        if (sourceSchemaItemId.equals(selectSchemaId))
                        {
                            TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailDeleteSchema.Message", selectSchema.getName(), mappingSet.getName()));
                            return;
                        }
                    }

                    SchemaItemRef targetItemRef = mapping.getTarget();
                    String targetItemId = targetItemRef.getSchemaId();
                    if (targetItemId.equals(selectSchemaId))
                    {
                        TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailDeleteSchema.Message", selectSchema.getName(), mappingSet.getName()));
                        return;
                    }
                }
            }

            Schema tiMappingSet = uiModel.getSchema("TiMappingSet");
            for (SchemaComponent tiSchemaComponent : tiMappingSet.getSchemaComponents())
            {
                for (SchemaItem tiSchemaItem : tiSchemaComponent.getSchemaItems())
                {
                    String tiUnit = tiSchemaItem.getUnit();
                    if (tiUnit.equals("") || tiUnit == null)
                    {
                        continue;
                    }

                    String tiTargetSchema = tiUnit.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                    if (tiSchemaItem.getName().equals("Source"))
                    {
                        String[] tiSourceUnitArray = tiUnit.split("\\;");
                        for (String tiSourceUnit : tiSourceUnitArray)
                        {
                            String tiSourceSchema = tiSourceUnit.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                            if (tiSourceSchema.equals(selectSchema.getName()))
                            {
                                TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailDeleteSchemaRegister.Message", selectSchema.getName(), tiSchemaComponent.getName()));
                                return;
                            }
                        }
                    }
                    else if (tiSchemaItem.getName().equals("Target") && tiTargetSchema.equals(selectSchema.getName()))
                    {
                        TiViewUtils.popUpError(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.FailDeleteSchemaRegister.Message", selectSchema.getName(), tiSchemaComponent.getName()));
                        return;
                    }
                }
            }

            uiModel.removeSchema(selectSchema.getName());
            ListDataProvider<String> sourceDataProvider = (ListDataProvider<String>) sourceGrid.getDataProvider();
            Collection<String> sourceDataCollection = sourceDataProvider.getItems();

            outerLoop:
            for (String sourceName : sourceDataCollection)
            {
                String sourceSchemaName = sourceName.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                if (sourceSchemaName.equals(selectSchema.getName()))
                {
                    sourceDataCollection.remove(sourceName);
                    break outerLoop;
                }
            }

            sourceGrid.getDataProvider().refreshAll();

            if (!targetSchemaSelect.getValue().equals(""))
            {
                String targetSchemaName = targetSchemaSelect.getValue().split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR)[0];
                if (targetSchemaName.equals(selectSchema.getName()))
                {
                    targetSchemaSelect.setValue("");
                }
            }

            if (isValidInput(mappingSetNameTxt, sourceGrid, targetSchemaSelect, ddlScenario))
            {
                okBtn2.setEnabled(true);
            }
            else
            {
                okBtn2.setEnabled(false);
            }

            okBtn.setEnabled(false);
            TiViewUtils.popUpInfo(PacAllI18n.localize(TiViewUtils.class, "TransactionMappingSetCreator.SchemaDeleteSuccessful.Message", selectSchema.getName()));
            boolean isTransactionSchema = ddlScenario.getValue().equals("Transaction") == true ? true : false;
            schemaListBox.setItems(uiModel.getSchemaDomains(isTransactionSchema));
        });

        HorizontalLayout addSchemaLayout = new HorizontalLayout(addSchemaTextField, addSchemaBtn);
        addSchemaLayout.setAlignItems(Alignment.END);
        VerticalLayout addSchemaVerticalLayout = new VerticalLayout(schemaListBox, deleteSchemaButton, addSchemaLayout);
        if (scenarioValue.equals("Transaction"))
        {
            addSchemaLayout.setVisible(false);
            deleteSchemaButton.setVisible(false);
        }

        HorizontalLayout listBoxLayout = new HorizontalLayout(schemaLbl, addSchemaVerticalLayout, schemaComponentLbl, addSchemaComponentVerticalLayout);
        listBoxLayout.setSpacing(true);
        listBoxLayout.setSizeFull();

        FlexBoxLayout buttonLayout = new FlexBoxLayout(okBtn);
        buttonLayout.setFlexDirection(FlexDirection.ROW_REVERSE);
        buttonLayout.setMargin(Horizontal.M, Vertical.M);

        FlexBoxLayout layout = new FlexBoxLayout(listBoxLayout, buttonLayout);
        layout.setFlexDirection(FlexDirection.COLUMN);
        layout.setWidth("900px");
        layout.setHeight("500px");

        Dialog d = TiViewUtils.createDialogLayout(okBtn, title, layout);
        d.open();

        okBtn.setEnabled(false);
        okBtn.addClickListener(event1 -> {
            Schema value = schemaListBox.getValue();
            SchemaComponent value1 = schemaComponentListBox.getValue();
            String v = value.getName() + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR + value1.getName();

            if (sourceSchemaData == null)
            {
                selection.setValue(v);
                if (isValidSchema(uiModel, selection.getValue()))
                {
                    Div component = new Div(VaadinIcon.CHECK.create());
                    component.getStyle().set("color", "var(--lumo-success-text-color)");
                    selection.setSuffixComponent(component);
                    selection.setErrorMessage("");
                    selection.setInvalid(false);
                }
                //                else
                //                {
                //                    selection.setErrorMessage("Unable to find schema");
                //                    selection.setInvalid(true);
                //                }
            }
            else
            {
                if (sourceSchemaData.contains(v))
                {
                    TiViewUtils.popUpError("Source " + v + " is selected!");
                    return;
                }

                sourceSchemaData.add(v);
                sourceGrid.getDataProvider().refreshAll();
                if (isValidInput(mappingSetNameTxt, sourceGrid, targetSchemaSelect, ddlScenario))
                {
                    okBtn2.setEnabled(true);
                }
                else
                {
                    okBtn2.setEnabled(false);
                }
            }
            d.close();
        });
    }

    @SuppressWarnings("unchecked")
    protected static boolean isValidInput(TextField mappingSetNameTxt, Grid<String> sourceGrid, TextField targetSchemaSelect, Select<String> ddlScenario)
    {
        boolean isMappingFilled = mappingSetNameTxt.getValue().length() > 0;
        boolean isSourceValid = ((ListDataProvider<String>) sourceGrid.getDataProvider()).getItems().size() > 0;
        boolean isTargetValid = targetSchemaSelect.getValue().length() > 0 && !targetSchemaSelect.isInvalid();
        boolean isScenarioValid = ddlScenario.isEmpty() ? false : ddlScenario.getValue().toString().length() > 0;

        return isMappingFilled && isSourceValid && isTargetValid && isScenarioValid;
    }

    private static boolean isValidSchema(TiUIModel uiModel, String value)
    {
        String[] split = value.split("\\" + TiTransactionMappingSetCreatorUIModel.CONST_SCHEMA_AND_SCHEMA_COMPONENT_SPERATOR); //only add \\ when splitting
        if (split.length > 1)
        {
            String schemaName = split[0];
            String schemaComponentName = split[1];
            return uiModel.validateSchema(schemaName, schemaComponentName);
        }
        return false;
    }
}
