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
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.*;

@DeoProvider(id = TiLossTemplateDataCollectionPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiLossTemplateDataCollectionPage.DEO_TRIGGER_CATEGORY, sortSequence = 4)
    })
public class TiLossTemplateDataCollectionPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_PROVIDER       = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY       = "LossDataSetup";
    private static final String DEO_TRIGGER_SUBMIT         = "SubmitLossData";

    private static final String DEO_PARAMETER_CONTAINER            = "TiContainer";
    private static final String DEO_PARAMETER_DATA_COLLECTION_PLAN = "DataCollectionPlan";
    public static final  String WIP_DATA_VALUE                     = "WipDataValue";

    private final String        CLASS_NAME = "loss-template-data-collection";
    private       FlexBoxLayout mainLayout;

    private final TiProcessJob _job;
    private final TiContainer  _container;

    private TiLossTemplateDataCollectionPage(TiProcessJob job, TiContainer container)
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

            Component detailLayout = createContent(localContainer);

            mainLayout = new FlexBoxLayout();
            mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
            TiUtils.applyMainLayoutMargin(mainLayout);
            mainLayout.add(detailLayout);

            setViewContent(mainLayout);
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
        Button submit = UIUtils.createPrimaryButton(PacAllI18n.localize(TiLossTemplateDataCollectionPage.class, "TiLossTemplateDataCollectionPage.SubmitLossData.Label"));

        List<DataCollectionItem> items = getDataCollectionItems(container);
        int columnCount = TiConfig.getLossDataGridColumnCount();
        String colWidth  = (100 / columnCount) + "%";

        FlexLayout gridsLayout = new FlexLayout();
        gridsLayout.setWidth("100%");
        for (int col = 0; col < columnCount; col++)
        {
            int start = (col * items.size()) / columnCount;
            int end   = ((col + 1) * items.size()) / columnCount;
            Grid<DataCollectionItem> grid = createDataGrid();
            grid.setItems(items.subList(start, end));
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
                triggerSubmitLossTemplateData(container);
            }
            catch (DeoExecutionException exception)
            {
                handleException(PacAllI18n.localize(TiWipDataCollectionPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        VerticalLayout lotLayout = createVerticalLayout(PacAllI18n.localize(TiLossTemplateDataCollectionPage.class, "TiLossTemplateDataCollectionPage.LotLossData.Title"), gridsLayout);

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
        }).setHeader(PacAllI18n.localize(TiLossTemplateDataCollectionPage.class, "TiLossTemplateDataCollectionPage.LossDataName.Label"));
        grid.addComponentColumn(this::createValueEditor)
            .setHeader(PacAllI18n.localize(TiLossTemplateDataCollectionPage.class, "TiLossTemplateDataCollectionPage.LossDataValue.Label"));
        return grid;
    }

    private List<DataCollectionItem> getDataCollectionItems(TiContainer container)
    {
        String dataCollectionPlanId = container.getId() + "_" + container.getLossDataCollectionPlan();
        DataCollectionPlan dataCollectionPlan = dataCollectionPlanId != null
            ? getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId)
            : null;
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

        if (source.getFieldType().equalsIgnoreCase(DataCollectionItem.FieldType.BOOLEAN.toString()))
        {
            Checkbox wipDataValue = new Checkbox();
            wipDataValue.setWidth("100%");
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
            return wipDataValue;
        }
        else
        {
            TextField wipDataValueTextField = new TextField();
            wipDataValueTextField.setWidth("100%");
            wipDataValueTextField.setPattern("-?[0-9]*(\\.[0-9]*)?");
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
            wipDataValueTextField.setValue(wipDataCurrentValue);
            DomainObjects.access(() -> source.getPropertyContainer().setString(valueKey, wipDataCurrentValue));
            wipDataValueTextField.setValueChangeMode(ValueChangeMode.EAGER);
            wipDataValueTextField.addValueChangeListener(event -> {
                String newVal = event.getValue().replaceAll("[^0-9.\\-]", "");
                if (!newVal.equals(event.getValue()))
                {
                    wipDataValueTextField.setValue(newVal);
                    return;
                }
                DomainObjects.access(() -> source.getPropertyContainer().setString(valueKey, newVal));
            });
            return wipDataValueTextField;
        }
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

    public static TiLossTemplateDataCollectionPage createTiLossTemplateDataCollectionPage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = useMainContainer ? null : container;
        return new TiLossTemplateDataCollectionPage(job, localContainer);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiLossTemplateDataCollectionPage.class, "TiLossTemplateDataCollectionPage.LossTemplate.Label");
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT, sortSequence = 1,
        input = {@DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
                 @DeoParameter(id = DEO_PARAMETER_DATA_COLLECTION_PLAN, type = DataCollectionPlan.class),})
    public void triggerSubmitLossTemplateData(TiContainer container)
        throws DeoExecutionException
    {
        String dataCollectionPlanId = container.getId() + "_" + container.getLossDataCollectionPlan();
        if (dataCollectionPlanId == null)
        {
            return;
        }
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

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
