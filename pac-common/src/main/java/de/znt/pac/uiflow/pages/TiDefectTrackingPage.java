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
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.value.ValueChangeMode;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.Item;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.discretemfg.domainobject.material.TiLotRejects;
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
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.*;
import java.util.stream.Collectors;

@DeoProvider(id = TiDefectTrackingPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiDefectTrackingPage.DEO_TRIGGER_CATEGORY, sortSequence = 5)
    })
public class TiDefectTrackingPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_PROVIDER                       = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY                       = "DefectTracking";
    public static final  String DEO_TRIGGER_MOVE_OUT_CATEGORY              = "WIPOperation";
    private static final String DEO_TRIGGER_QUERY_ITEM_REJECTS_LOSS_REASON = "QueryItemRejectsLossReason";
    private static final String DEO_TRIGGER_QUERY_ITEM_REJECTS_CATEGORY    = "QueryItemRejectsCategory";
    private static final String DEO_TRIGGER_QUERY_ITEM_REJECTS_TYPE        = "QueryItemRejectsType";
    private static final String DEO_TRIGGER_SUBMIT                         = "Submit";
    private static final String DEO_PARAMETER_LOT_ID                       = "LotId";
    public static final  String DEO_TRIGGER_MOVE_OUT_QUERY                 = "MoveOutQuery";
    public static final  String BINDING_PARAMETER_CONTAINER                = "Container";
    public static final  String BINDING_LOSS_REASON_LIST                   = "LossReasonList";
    public static final  String BINDING_REJECT_CATEGORY_LIST               = "RejectCategoryList";
    public static final  String DEO_PARAMETER_PROCESSJOB                   = "ProcessJob";
    public static final  String DEO_PARAMETER_CONTAINER                    = "Container";

    private final String        CLASS_NAME    = "defect-tracking";
    private       FlexBoxLayout mainLayout;
    private final TiProcessJob  _job;
    private final TiContainer   _container;
    private       Boolean       _defectByItem = TiConfig.isSubmitDefectByItem();

    List<String> lossReasonList;
    List<String> rejectCategoryList;
    List<String> rejectTypeList;

    public TiDefectTrackingPage(TiProcessJob job, TiContainer container)
    {
        _job = job;
        _container = container;
        setId(CLASS_NAME);

        moveOutQuery();

        loadRejectModellingData();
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
            Component content = createContent(localContainer);

            mainLayout = new FlexBoxLayout();
            mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
            TiUtils.applyMainLayoutMargin(mainLayout);
            mainLayout.add(content);

            setViewContent(mainLayout);
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_MOVE_OUT_CATEGORY, id = DEO_TRIGGER_MOVE_OUT_QUERY, sortSequence = 5,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class)
        })
    public void moveOutQuery()
    {
        TiContainer localContainer = _container;
        if (localContainer == null)
        {
            localContainer = getMainContainer();
        }
        if (localContainer.isState(TiContainerState.TRACKED_OUT))
        {
            //dispatch
            //query emap
            //calculate lot dummy qty vs ignored bin count
            //adjust lot attribute "LotDummyQty" if final lot dummy qty exceed original lot dummy qty
            //fill reject by reject bin count to domain object
            //fill good bin count to Qty
            //submit reject from UI action
            //move out from UI action
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
            bindingMap.put(DEO_PARAMETER_PROCESSJOB, _job);
            try
            {
                getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_MOVE_OUT_CATEGORY, DEO_TRIGGER_MOVE_OUT_QUERY, bindingMap);
            }
            catch (DeoExecutionException e)
            {
                throw new RuntimeException(e);
            }
        }
    }

    private void loadRejectModellingData()
    {
        try
        {
            lossReasonList = triggerQueryItemRejectsLossReason();
            rejectCategoryList = triggerQueryItemRejectsCategory();
            rejectTypeList = triggerQueryItemRejectsType();
        }
        catch (DeoExecutionException e)
        {
            throw new RuntimeException(e);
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
        ComboBox<String> itemId = new ComboBox<>();
        ComboBox<String> category = new ComboBox<>();
        ComboBox<String> type = new ComboBox<>();
        TextField qty = new TextField();
        qty.setPattern("[0-9]*");
        qty.setAllowedCharPattern("[0-9]");
        qty.setValueChangeMode(ValueChangeMode.LAZY);
        qty.setValue("0");

        TextField defectsXLocation = new TextField();
        defectsXLocation.setPattern("[0-9]*");
        defectsXLocation.setAllowedCharPattern("[0-9]");
        defectsXLocation.setValueChangeMode(ValueChangeMode.LAZY);
        defectsXLocation.setValue("0");

        TextField defectsYLocation = new TextField();
        defectsYLocation.setPattern("[0-9]*");
        defectsYLocation.setAllowedCharPattern("[0-9]");
        defectsYLocation.setValueChangeMode(ValueChangeMode.LAZY);
        defectsYLocation.setValue("0");

        TextField defectsZLocation = new TextField();
        defectsZLocation.setPattern("[0-9]*");
        defectsZLocation.setAllowedCharPattern("[0-9]");
        defectsZLocation.setValueChangeMode(ValueChangeMode.LAZY);
        defectsZLocation.setValue("0");

        ComboBox<String> reason = new ComboBox<>();

        Checkbox yieldOff = new Checkbox();

        Grid<TiLotRejects> current = new Grid();
        current.addThemeVariants(GridVariant.LUMO_COMPACT);
        current.setMinHeight("120px");
        current.setMaxHeight("220px");
        if (_defectByItem)
        {
            current.addColumn(source -> {
                return source.getId() == null ? "" : source.getId();
            }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ItemID.Label")).setResizable(true).setAutoWidth(true);
            current.addColumn(source -> {
                return source.getWaferRejectsType();
            }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectType.Label")).setResizable(true).setAutoWidth(true);
        }
        current.addColumn(source -> {
            return source.getLossReason();
        }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.Reason.Label")).setWidth("10%").setResizable(true).setAutoWidth(true);
        current.addColumn(source -> {
            return source.getDefectQty();
        }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectQty.Label")).setWidth("10%").setResizable(true).setAutoWidth(true);
        current.addColumn(source -> {
            return source.getDummyQty();
        }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DummyQty.Label")).setWidth("10%").setResizable(true).setAutoWidth(true);
        if (_defectByItem)
        {
            current.addColumn(source -> {
                return source.isYieldOffWafer();
            }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.YieldOff.Label")).setWidth("10%").setResizable(true).setAutoWidth(true);
            current.addColumn(source -> {
                return source.getWaferRejectsXLocation();
            }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectXLocation.Label")).setWidth("10%").setResizable(true).setAutoWidth(true);
            current.addColumn(source -> {
                return source.getWaferRejectsYLocation();
            }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectYLocation.Label")).setWidth("10%").setResizable(true).setAutoWidth(true);
            current.addColumn(source -> {
                return source.getWaferRejectsZLocation();
            }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectZLocation.Label")).setWidth("10%").setResizable(true).setAutoWidth(true);
        }
        current.addColumn(source -> {
            return source.getRejectCategory();
        }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectCategory.Label")).setResizable(true).setAutoWidth(true);
        current.addComponentColumn(source -> {
            Button deleteButton = new Button();
            deleteButton.addClickListener(event -> {
                try
                {
                    ListDataProvider<TiLotRejects> dataProvider = (ListDataProvider<TiLotRejects>) current.getDataProvider();
                    DomainObjects.access(() -> {
                        container.removeLotRejects(source);
                    });
                    dataProvider.getItems().remove(source);
                    dataProvider.refreshAll();
                    SnackBar.createSuccess(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.Success.Title"),
                                           PacAllI18n.localize(TiDefectTrackingPage.class, "TiDefectTrackingPage.ItemDefect.Delete.Success", source.getId())
                        , Notification.Position.BOTTOM_END).open();
                }
                catch (Exception exception)
                {
                    handleException(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
                }
            });
            deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            deleteButton.setIcon(new Icon(VaadinIcon.TRASH));

            //            deleteButton.setEnabled(!(source.getDummyQty() > 0));
            return deleteButton;
        }).setHeader(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.Actions.Grid.Header")).setResizable(true).setAutoWidth(true);

        Button add = UIUtils.createPrimaryButton(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.Add.Button"));
        add.addClickListener((event) -> {

            try
            {
                String itemRejectId = itemId.getValue() + "-" + reason.getValue();
                String waferScribeId = itemId.getValue();
                String rejectCategory = category.getValue();
                String rejectType = type.getValue();
                String rejectQty = qty.getValue();
                String rejectReason = reason.getValue();
                String isYieldOff = String.valueOf(yieldOff.getValue());
                String rejectXLocation = defectsXLocation.getValue();
                String rejectYLocation = defectsYLocation.getValue();
                String rejectZLocation = defectsZLocation.getValue();

                if (((itemRejectId == null || rejectCategory == null || rejectType == null || rejectQty.equals("") || Integer.valueOf(rejectQty) <= 0 || rejectReason == null) || (rejectType.equals("LOCATION") && (rejectXLocation.equals("")
                                                                                                                                                                                                                     || rejectYLocation.equals("")
                                                                                                                                                                                                                     || rejectZLocation.equals("")))))
                {
                    if (!_defectByItem)
                    {
                        if (rejectCategory == null || rejectQty.equals("") || Integer.valueOf(rejectQty) <= 0 || rejectReason == null)
                        {
                            NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ErrorOnAction.Title"),
                                                                                              PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.AllFieldsValidate.Error"));
                            errorOnAction.open();
                            return;
                        }
                    }
                    else
                    {
                        NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ErrorOnAction.Title"),
                                                                                          PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.AllFieldsValidate.Error"));
                        errorOnAction.open();
                        return;
                    }

                }

                if (!_defectByItem)
                {
                    itemRejectId = rejectReason;
                }
                TiLotRejects lotRejects = new TiLotRejects(itemRejectId);
                String finalItemRejectId = itemRejectId;
                DomainObjects.access(() -> {
                    if (_defectByItem)
                    {
                        lotRejects.setWaferScribeNumber(waferScribeId);

                        lotRejects.setWaferRejectsType(rejectType);
                        lotRejects.setYieldOffWafer(isYieldOff);
                        if (rejectType.equals("LOCATION"))
                        {
                            lotRejects.setWaferRejectsXLocation(rejectXLocation);
                            lotRejects.setWaferRejectsYLocation(rejectYLocation);
                            lotRejects.setWaferRejectsZLocation(rejectZLocation);
                        }
                    }
                    lotRejects.setRejectCategory(rejectCategory);
                    lotRejects.setDefectQty(rejectQty);
                    lotRejects.setLossReason(rejectReason);
                    lotRejects.setDummyQty("0");
                    try
                    {
                        container.addLotRejects(lotRejects);
                    }
                    catch (DuplicateItemException e)
                    {
                        throw new RuntimeException(e);
                    }

                    ListDataProvider<TiLotRejects> dataProvider = (ListDataProvider<TiLotRejects>) current.getDataProvider();
                    List<TiLotRejects> dataList = new ArrayList<>(dataProvider.getItems());
                    dataList.add(lotRejects);
                    dataProvider.getItems().clear();
                    dataProvider.getItems().addAll(dataList);
                    current.getDataProvider().refreshAll();
                    SnackBar.createSuccess(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.Success.Title"),
                                           PacAllI18n.localize(TiDefectTrackingPage.class, "TiDefectTrackingPage.ItemDefect.Add.Success", finalItemRejectId),
                                           Notification.Position.BOTTOM_END).open();
                });
            }
            catch (Exception exception)
            {
                handleException(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });
        Button submit = UIUtils.createPrimaryButton(PacAllI18n.localize(TiDefectTrackingPage.class, "TiDefectTrackingPage.SubmitDefects.Button"));
        submit.addClickListener((event) -> {
            try
            {
                triggerSubmitItemDefect(container);
            }
            catch (DeoExecutionException exception)
            {
                handleException(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        current.setItems(container.getLotRejects());

        FormLayout inputLayout = new FormLayout();
        FormLayout defectLocationLayout = new FormLayout();
        defectLocationLayout.setVisible(false);
        defectLocationLayout.getStyle().set("border", "3px solid #ccc");
        try
        {
            List<String> itemIdList = container.getItems().stream().map(Item::getId).collect(Collectors.toList());
            itemId.setItems(itemIdList);
            String sizeVal = "";
            String paddingVal = "";
            if (_defectByItem)
            {
                sizeVal = "9em";
                paddingVal = "0px";
            }
            else
            {
                sizeVal = "0em";
                paddingVal = "0px";
            }
            FormLayout.FormItem itemId1 = createFormItem(itemId, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ItemID.Label"), sizeVal, paddingVal);//TI_DEV: convert to I18N
            itemId1.setVisible(_defectByItem);

            category.setItems(rejectCategoryList);
            if (_defectByItem)
            {
                sizeVal = "21em";
                paddingVal = "124px";
            }
            else
            {
                sizeVal = "9em";
                paddingVal = "0px";
            }
            FormLayout.FormItem category1 = createFormItem(category, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectCategory.Label"), sizeVal, paddingVal);//TI_DEV: convert to I18N

            type.setItems(rejectTypeList);
            type.addValueChangeListener(event -> {
                String selectedValue = event.getValue();
                if (selectedValue.equalsIgnoreCase("LOCATION"))
                {
                    defectLocationLayout.setVisible(true);
                }
                else
                {
                    defectsXLocation.setValue("0");
                    defectsYLocation.setValue("0");
                    defectsZLocation.setValue("0");
                    defectLocationLayout.setVisible(false);
                }
            });

            if (_defectByItem)
            {
                sizeVal = "9em";
                paddingVal = "0px";
            }
            else
            {
                sizeVal = "0em";
                paddingVal = "0px";
            }
            FormLayout.FormItem type1 = createFormItem(type, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectType.Label"), sizeVal, paddingVal);//TI_DEV: convert to I18N
            type1.setVisible(_defectByItem);

            TextField numericTextField = new TextField("Numeric Input");
            numericTextField.setPattern("[0-9]*"); // Allow only digits
            numericTextField.setAllowedCharPattern("[0-9]"); // Prevent non-numeric input
            numericTextField.setValueChangeMode(ValueChangeMode.LAZY); // Optional: Set value change mode

            if (_defectByItem)
            {
                sizeVal = "21em";
                paddingVal = "124px";
            }
            else
            {
                sizeVal = "21em";
                paddingVal = "124px";
            }
            FormLayout.FormItem qty1 = createFormItem(qty, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectQty.Label"), sizeVal, paddingVal);//TI_DEV: convert to I18N

            reason.setItems(lossReasonList);
            FormLayout.FormItem reason1 = createFormItem(reason, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.Reason.Label"), "9em", "0px");//TI_DEV: convert to I18N

            if (_defectByItem)
            {
                sizeVal = "21em";
                paddingVal = "124px";
            }
            else
            {
                sizeVal = "0em";
                paddingVal = "0px";
            }
            FormLayout.FormItem yieldOff1 = createFormItem(yieldOff, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.YieldOff.Label"), sizeVal, paddingVal);
            yieldOff1.setVisible(_defectByItem);

            if (_defectByItem)
            {
                sizeVal = "9em";
                paddingVal = "0px";
            }
            else
            {
                sizeVal = "0em";
                paddingVal = "0px";
            }
            FormLayout.FormItem defectsXLocation1 = createFormItem(defectsXLocation, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectXLocation.Label"), sizeVal, paddingVal);
            defectsXLocation1.setVisible(_defectByItem);
            if (_defectByItem)
            {
                sizeVal = "12em";
                paddingVal = "0px";
            }
            else
            {
                sizeVal = "0em";
                paddingVal = "0px";
            }
            FormLayout.FormItem defectsYLocation1 = createFormItem(defectsYLocation, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectYLocation.Label"), sizeVal, paddingVal);
            defectsYLocation1.setVisible(_defectByItem);
            if (_defectByItem)
            {
                sizeVal = "9em";
                paddingVal = "0px";
            }
            else
            {
                sizeVal = "0em";
                paddingVal = "0px";
            }
            FormLayout.FormItem defectsZLocation1 = createFormItem(defectsZLocation, PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectZLocation.Label"), sizeVal, paddingVal);
            defectsZLocation1.setVisible(_defectByItem);

            inputLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0px", 2));
            inputLayout.add(itemId1);
            inputLayout.add(category1);
            inputLayout.add(type1);
            inputLayout.add(qty1);
            inputLayout.add(reason1);
            inputLayout.add(yieldOff1);

            defectLocationLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0px", 2));
            defectLocationLayout.add(defectsXLocation1);
            defectLocationLayout.add(defectsYLocation1);
            defectLocationLayout.add(defectsZLocation1);
        }
        catch (Exception exception)
        {
            handleException(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
        }

        VerticalLayout addButtonLayout = new VerticalLayout();
        addButtonLayout.setWidth("100%");
        addButtonLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        addButtonLayout.setAlignItems(FlexComponent.Alignment.END);
        addButtonLayout.setPadding(false);
        addButtonLayout.add(add);

        FlexBoxLayout spacer = new FlexBoxLayout(inputLayout, addButtonLayout);
        spacer.setFlexDirection(FlexLayout.FlexDirection.ROW);

        FlexBoxLayout spacer2 = new FlexBoxLayout(defectLocationLayout);
        spacer2.setFlexDirection(FlexLayout.FlexDirection.ROW);

        VerticalLayout defectDetails = createGridLayout(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.DefectDetails.Title"), current);//TI_DEV: convert to I18N

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submit);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.add(spacer, spacer2, defectDetails, actionLayout);

        return detailLayout;
    }

    private VerticalLayout createGridLayout(String title, Grid grid)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        NativeLabel h4Label = UIUtils.createH4NativeLabel(title);
        h4Label.getStyle().set("padding-top", "var(--lumo-space-m)");
        layout.add(h4Label);
        layout.add(grid);

        return layout;
    }

    private FormLayout.FormItem createFormItem(Component component, String labelText, String sizeVal, String paddingVal)
    {
        Div labelDiv = new Div();
        labelDiv.getElement().getStyle().set("padding-left", paddingVal);
        labelDiv.add(labelText);
        FormLayout layout = new FormLayout();
        FormLayout.FormItem item = layout.addFormItem(component, labelDiv);
        item.getElement().getStyle().set("--vaadin-form-item-label-width", sizeVal);
        return item;
    }

    public static TiDefectTrackingPage createTiDefectTrackingPage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = container;
        if (useMainContainer)
        {
            localContainer = null;
        }
        return new TiDefectTrackingPage(job, localContainer);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiDefectTrackingPage.class, "TiDefectTrackingPage.Defects.Label");
    }

    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);

        Throwable rootCause = TiUtils.getExceptionRootCause(th);

        String message = rootCause.getMessage();
        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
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

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_QUERY_ITEM_REJECTS_LOSS_REASON, sortSequence = 0,
        input = @DeoParameter(id = DEO_PARAMETER_LOT_ID, type = String.class)
        , result = @DeoParameter(id = BINDING_LOSS_REASON_LIST, type = List.class))
    public List<String> triggerQueryItemRejectsLossReason()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_LOT_ID, _job.getId());
        return (List<String>) getDeoEventDispatcher().notifyEvent(TiDefectTrackingPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_QUERY_ITEM_REJECTS_LOSS_REASON, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_QUERY_ITEM_REJECTS_CATEGORY, sortSequence = 0,
        result = @DeoParameter(id = BINDING_REJECT_CATEGORY_LIST, type = List.class))
    public List<String> triggerQueryItemRejectsCategory()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        return (List<String>) getDeoEventDispatcher().notifyEvent(TiDefectTrackingPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_QUERY_ITEM_REJECTS_CATEGORY, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_QUERY_ITEM_REJECTS_TYPE, sortSequence = 0,
        result = @DeoParameter(id = BINDING_REJECT_CATEGORY_LIST, type = List.class))
    public List<String> triggerQueryItemRejectsType()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        return (List<String>) getDeoEventDispatcher().notifyEvent(TiDefectTrackingPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_QUERY_ITEM_REJECTS_TYPE, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT, sortSequence = 0,
        input = @DeoParameter(id = BINDING_PARAMETER_CONTAINER, type = TiContainer.class))
    public void triggerSubmitItemDefect(TiContainer container)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(BINDING_PARAMETER_CONTAINER, container);
        getDeoEventDispatcher().notifyEvent(TiDefectTrackingPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT, bindingMap);
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
