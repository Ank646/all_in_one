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
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.router.Route;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.job.TiJobDetailComponent;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Bottom;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@NavigationItem(icon = VaadinIcon.STOCK, title = "WIP Data Setup")
@Route(value = "WIPDataSetup", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiWipDataCollectionPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiWipDataCollectionPage.DEO_TRIGGER_CATEGORY, sortSequence = 4)
    })
public class TiWipDataCollectionPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_PROVIDER = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY = "WIPDataSetup";
    private static final String DEO_TRIGGER_SUBMIT   = "Submit";

    private static final String DEO_PARAMETER_CONTAINER            = "TiContainer";
    private static final String DEO_PARAMETER_DATA_COLLECTION_PLAN = "DataCollectionPlan";
    public static final  String WIP_DATA_VALUE                     = "WipDataValue";

    private final String        CLASS_NAME = "wip-data-collection";
    private       FlexBoxLayout mainLayout;

    private final TiProcessJob _job;
    private final TiContainer  _container;

    private TiWipDataCollectionPage(TiProcessJob job, TiContainer container)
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
        TextField filter = new TextField();
        filter.setWidth("100%");
        filter.setPlaceholder(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.FilerByItemId.PlaceHolder"));

        Button get = UIUtils.createPrimaryButton(PacAllI18n.localize(TiWipDataCollectionPage.class, "CommonUiPage.Get.Label"));
        Button showAll = UIUtils.createPrimaryButton(PacAllI18n.localize(TiWipDataCollectionPage.class, "CommonUiPage.ShowAll.Label"));
        Button submit = UIUtils.createPrimaryButton(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.SubmitWipData.Label"));

        TextField finalFilter = filter;
        Grid<DataCollectionItem> lot = new Grid();
        lot.addThemeVariants(GridVariant.LUMO_COMPACT);
        lot.setWidthFull();
        lot.addComponentColumn(source -> {
            boolean isRequired = source.getPropertyContainer().getBoolean("IsRequired", false);
            Span span = new Span();
            String html = source.getId(); // line break in text
            if (isRequired)
            {
                html += "<br><div style='color:red'>(REQUIRED)</div>";
            }
            span.getElement().setProperty("innerHTML", html);
            return span;
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.WipDataName.Label"));
        lot.addColumn(source -> {
            return source.getUom();
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.UOM.Label"));
        lot.addComponentColumn(source -> {
            if (source.getFieldType().equalsIgnoreCase(DataCollectionItem.FieldType.BOOLEAN.toString()))
            {
                Checkbox wipDataValue = new Checkbox();
                wipDataValue.setWidth("100%");
                String wipDataCurrentValue;
                if (TiConfig.isPersistentWipDataValue())
                {
                    String existing = source.getPropertyContainer().getString(WIP_DATA_VALUE, null);
                    wipDataCurrentValue = (existing != null) ? existing : source.getPropertyContainer().getString("CurrentValue", "false");
                }
                else
                {
                    wipDataCurrentValue = source.getPropertyContainer().getString("CurrentValue", "false");
                }
                wipDataValue.setValue(Boolean.valueOf(wipDataCurrentValue));
                DomainObjects.access(() -> {
                    source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataCurrentValue);
                });
                //                wipDataValue.setValueChangeMode(ValueChangeMode.EAGER);
                wipDataValue.addValueChangeListener(event -> {
                    Boolean wipDataValueChange = event.getValue();
                    DomainObjects.access(() -> {
                        source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataValueChange.toString());
                    });
                });
                return wipDataValue;
            }
            else
            {
                TextField wipDataValueTextField = new TextField();
                wipDataValueTextField.setWidth("100%");
                String wipDataCurrentValue;
                if (TiConfig.isPersistentWipDataValue())
                {
                    String existing = source.getPropertyContainer().getString(WIP_DATA_VALUE, null);
                    wipDataCurrentValue = (existing != null) ? existing : source.getPropertyContainer().getString("CurrentValue", "");
                }
                else
                {
                    wipDataCurrentValue = source.getPropertyContainer().getString("CurrentValue", "");
                }
                wipDataValueTextField.setValue(wipDataCurrentValue);
                DomainObjects.access(() -> {
                    source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataCurrentValue);
                });
                wipDataValueTextField.setValueChangeMode(ValueChangeMode.EAGER);
                wipDataValueTextField.addValueChangeListener(event -> {
                    String wipDataValueChange = event.getValue();
                    DomainObjects.access(() -> {
                        source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataValueChange);
                    });
                });
                return wipDataValueTextField;
            }
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.WipDataValue.Label"));

        Grid<DataCollectionItem> item = new Grid();
        item.addThemeVariants(GridVariant.LUMO_COMPACT);
        item.setWidthFull();
        item.addColumn(source -> {
            return source.getPropertyContainer().getString("WaferScribeNumber", "");
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "CommonUiPage.ItemID.Label"));
        item.addComponentColumn(source -> {
            boolean isRequired = source.getPropertyContainer().getBoolean("IsRequired", false);
            Span span = new Span();
            String html = source.getId(); // line break in text
            if (isRequired)
            {
                html += "<br><div style='color:red'>(REQUIRED)</div>";
            }
            span.getElement().setProperty("innerHTML", html);
            return span;
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.WipDataName.Label"));
        item.addColumn(source -> {
            return source.getUom();
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.UOM.Label")).setWidth("10%");
        item.addComponentColumn(source -> {
            if (source.getFieldType().equalsIgnoreCase(DataCollectionItem.FieldType.BOOLEAN.toString()))
            {
                Checkbox wipDataValue = new Checkbox();
                wipDataValue.setWidth("100%");
                String wipDataCurrentValue;
                if (TiConfig.isPersistentWipDataValue())
                {
                    String existing = source.getPropertyContainer().getString(WIP_DATA_VALUE, null);
                    wipDataCurrentValue = (existing != null) ? existing : source.getPropertyContainer().getString("CurrentValue", "false");
                }
                else
                {
                    wipDataCurrentValue = source.getPropertyContainer().getString("CurrentValue", "false");
                }
                wipDataValue.setValue(Boolean.valueOf(wipDataCurrentValue));
                DomainObjects.access(() -> {
                    source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataCurrentValue);
                });
                //                wipDataValue.setValueChangeMode(ValueChangeMode.EAGER);
                wipDataValue.addValueChangeListener(event -> {
                    Boolean wipDataValueChange = event.getValue();
                    DomainObjects.access(() -> {
                        source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataValueChange.toString());
                    });
                });
                return wipDataValue;
            }
            else
            {
                TextField wipDataValueTextField = new TextField();
                wipDataValueTextField.setWidth("100%");
                String wipDataCurrentValue;
                if (TiConfig.isPersistentWipDataValue())
                {
                    String existing = source.getPropertyContainer().getString(WIP_DATA_VALUE, null);
                    wipDataCurrentValue = (existing != null) ? existing : source.getPropertyContainer().getString("CurrentValue", "");
                }
                else
                {
                    wipDataCurrentValue = source.getPropertyContainer().getString("CurrentValue", "");
                }
                wipDataValueTextField.setValue(wipDataCurrentValue);
                DomainObjects.access(() -> {
                    source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataCurrentValue);
                });
                wipDataValueTextField.setValueChangeMode(ValueChangeMode.EAGER);
                wipDataValueTextField.addValueChangeListener(event -> {
                    String wipDataValueChange = event.getValue();
                    DomainObjects.access(() -> {
                        source.getPropertyContainer().setString(WIP_DATA_VALUE, wipDataValueChange);
                    });
                });
                return wipDataValueTextField;
            }
        }).setHeader(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.WipDataValue.Label"));

        Grid<DataCollectionItem> finalItem = item;
        get.addClickListener(event -> {
            String filterString = finalFilter.getValue();
            ((ListDataProvider<DataCollectionItem>) finalItem.getDataProvider()).setFilter(new SerializablePredicate<DataCollectionItem>()
            {

                @Override
                public boolean test(DataCollectionItem obj)
                {
                    try
                    {
                        String waferScribeNumber = obj.getPropertyContainer().getString("WaferScribeNumber", "");

                        String pattern = filterString + ".*"; // Search for "brown" followed by any characters and then "lazy"

                        Pattern regex = Pattern.compile(pattern);
                        Matcher matcher = regex.matcher(waferScribeNumber);

                        return matcher.find();
                    }
                    catch (Exception e)
                    {
                        ErrorManager.handleError(e, this);
                    }

                    return false;
                }
            });

        });

        Grid<DataCollectionItem> finalItem1 = item;
        showAll.addClickListener(event -> {
            ((ListDataProvider<DataCollectionItem>) finalItem1.getDataProvider()).clearFilters();
        });

        submit.addClickListener((event) -> {
            try
            {
                triggerSubmitWIPData(container);

                determineRequiredLabel(_job);
            }
            catch (DeoExecutionException exception)
            {
                handleException(PacAllI18n.localize(TiWipDataCollectionPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        initUIDataBinding(container, lot, item);

        VerticalLayout lotLayout = createVerticalLayout(PacAllI18n.localize(TiWipDataCollectionPage.class, "TiWipDataCollectionPage.LotWipData.Title"), lot);
        VerticalLayout itemLayout = createVerticalLayout(null, item);

        FormLayout.FormItem filter1 = createFormItem(filter, PacAllI18n.localize(TiWipDataCollectionPage.class, "CommonUiPage.ItemID.Label"));

        FlexBoxLayout filterLayout = new FlexBoxLayout();
        filterLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        filterLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        filterLayout.setSpacing(Right.M, Top.M, Bottom.XS);
        filterLayout.setAlignItems(FlexComponent.Alignment.BASELINE);
        filterLayout.add(filter1, get, showAll);
        showAll.getStyle().set("margin-left", "100px");

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submit);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);

        if (isItemDataCollection())
        {
            lot.setMinHeight("100px");
            lot.setMaxHeight("200px");
            item.setMinHeight("100px");
            item.setMaxHeight("200px");
            detailLayout.add(lotLayout, filterLayout, itemLayout, actionLayout);
        }
        else
        {
            detailLayout.add(lotLayout, actionLayout);
        }

        return detailLayout;
    }

    private TiContainer getMainContainer()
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

    private void initUIDataBinding(TiContainer container, Grid<DataCollectionItem> lot, Grid<DataCollectionItem> item)
    {
        String dataCollectionPlanId = container.getId() + "_" + container.getDataCollectionPlan();
        DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
        List<DataCollectionItem> wipDatas = new ArrayList<>();
        List<DataCollectionItem> itemWipDatas = new ArrayList<>();
        if (dataCollectionPlan != null)
        {
            for (DataCollectionItem dataCollectionItem : dataCollectionPlan.getDataCollectionItems())
            {
                Boolean itemData = dataCollectionItem.isItemData();
                if (itemData)
                {
                    itemWipDatas.add(dataCollectionItem);
                }
                else
                {
                    wipDatas.add(dataCollectionItem);
                }
            }
        }

        //        DomainObjectBinder<DataCollectionPlan> binder = new DomainObjectBinder<>(dataCollectionPlan, this);
        lot.setItems(wipDatas);
        item.setItems(itemWipDatas);
    }

    private boolean isItemDataCollection()
    {
        return true; //TI_DEV: need to implement logic to determine if lot has item data collection
    }

    private VerticalLayout createVerticalLayout(String title, Component component)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        if (title != null)
        {
            NativeLabel h4Label = UIUtils.createH4NativeLabel(title);
            //            h4Label.getStyle().set("padding-top", "var(--lumo-space-m)");
            layout.add(h4Label);
        }
        layout.add(component);

        return layout;
    }

    private FormLayout.FormItem createFormItem(TextField field, String labelText)
    {
        FormLayout layout = new FormLayout();
        FormLayout.FormItem item = layout.addFormItem(field, labelText);
        item.getElement().getStyle().set("--vaadin-form-item-label-width", "7em");
        return item;
    }

    public static TiWipDataCollectionPage createTiWipDataCollectionPage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = container;
        if (useMainContainer)
        {
            localContainer = null;
        }
        return new TiWipDataCollectionPage(job, localContainer);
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
        getDeoEventDispatcher().notifyEvent(TiWipDataCollectionPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT, bindingMap);
    }

    private Tab getWipDataCollectionTab()
    {
        List<Tab> tabList = TiJobDetailComponent.getPendingOperation();
        for (Tab tab : tabList)
        {
            if (tab.getLabel().equals(getTabLabelText()))
            {
                return tab;
            }
        }
        return null;
    }

    private void determineRequiredLabel(TiProcessJob tiProcessJob)
    {
        boolean showIsRequiredTabLabel = false;
        for (TiContainer container : tiProcessJob.getContainers())
        {
            String dataCollectionPlanId = container.getId() + "_" + container.getDataCollectionPlan();
            DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
            if (dataCollectionPlan != null)
            {
                outerloop:
                for (DataCollectionItem dataCollectionItem : dataCollectionPlan.getDataCollectionItems())
                {
                    boolean isRequired = dataCollectionItem.getPropertyContainer().getBoolean("IsRequired", false);
                    if (isRequired)
                    {
                        String currentValue = dataCollectionItem.getPropertyContainer().getString("CurrentValue", null);
                        if (currentValue == null || currentValue.equals(""))
                        {
                            showIsRequiredTabLabel = true;
                            break outerloop;
                        }
                    }
                }
            }
        }

        Equipment equipment = getUIModel().getDeoManager().getGlobalBindingParameter(Equipment.class);
        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment);
        boolean finalShowIsRequiredTabLabel = showIsRequiredTabLabel;
        DomainObjects.access(() -> {
            tiEquipmentWrapper.setWipDataRequired(finalShowIsRequiredTabLabel);
        });

        Tab tab = getWipDataCollectionTab();
        Optional<Component> componentOpt = tab.getChildren().findFirst();
        if (showIsRequiredTabLabel)
        {
            if (!componentOpt.isPresent())
            {
                tab.add(TiJobDetailComponent.createBadge("(REQUIRED)"));
            }
            else
            {
                Button component = (Button) componentOpt.get();
                component.setText("(REQUIRED)");
            }
        }
        else
        {
            if (componentOpt.isPresent())
            {
                tab.remove(componentOpt.get());
            }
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

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
