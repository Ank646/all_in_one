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
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.material.TiMaterial;
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.component.MessageGridComponent;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.job.TiJobDetailComponent;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.model.TiUIModel;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.registration.VaadinUserInterfaceRegistration;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Bottom;
import de.znt.pac.uiflow.util.size.Left;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.*;

@NavigationItem(icon = VaadinIcon.STOCK, title = "Material Setup")
@Route(value = "materialSetup", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiMaterialSetupPage.DEO_TRIGGER_CATEGORY, sortSequence = 3)
    })
public class TiMaterialSetupPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_CATEGORY                       = "MaterialSetup";
    private static final String DEO_TRIGGER_REFRESH_MATERIAL_SETUP_DETAILS = "RefreshMaterialSetupDetail";
    private static final String DEO_TRIGGER_SUBMIT_MATERIAL_SETUP          = "Submit";
    private static final String DEO_TRIGGER_ADD_MATERIAL_SETUP             = "Add";
    private static final String DEO_PARAMETER_CONTAINER                    = "Container";
    private static final String DEO_PARAMETER_MATERIAL_LIST                = "MaterialList";
    private static final String DEO_PARAMETER_MATERIAL_LOT_ID              = "MaterialLotId";

    private final String           CLASS_NAME = "material-setup";
    private       TiUIModel        _model;
    private       FlexBoxLayout    mainLayout;
    private       TextField        materialLot;
    private       TextField        materialPart;
    private       TextField        materialPartRev;
    private       Checkbox         useRor;
    private       Grid<TiMaterial> required;
    private       Grid<TiMaterial> current;
    private       Button           add;
    private       Button           reset;
    private       Button           submit;
    private       boolean          isMaterialPartGroupEnable;

    public TiMaterialSetupPage()
    {
        this(VaadinUserInterfaceRegistration.getUserInterfaceModel(TiUIModel.class));
    }

    private TiProcessJob _job;

    private Equipment _equipment;
    List<TiMaterial> _materialInUseList;

    /**
     * Constructor with model as argument. Can be used in other components with a different model or tests with a mocked model.
     * Creates the content and sets it as the page's view content.
     *
     * @param model the UImodel
     */
    public TiMaterialSetupPage(TiUIModel model)
    {
        this._model = model;
        _equipment = getUIModel().getDeoManager().getGlobalBindingParameter(Equipment.class);

        setId(CLASS_NAME);
        setViewContent(createContent(true));
    }

    public TiMaterialSetupPage(TiProcessJob job)
    {
        _job = job;
        _equipment = getUIModel().getDeoManager().getGlobalBindingParameter(Equipment.class);

        setId(CLASS_NAME);
        setViewContent(createContent(false));
    }

    public static TiMaterialSetupPage createTiMaterialSetupPage(TiProcessJob job)
    {
        return new TiMaterialSetupPage(job);
    }

    private Component createContent(boolean withMessageListComponent)
    {
        initComponents();
        initUIDataBinding();
        registerActionListener();

        VerticalLayout requiredMaterialLayout = createGridLayout(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.RequiredMaterial.Label"), required);//TI_DEV: convert to I18N
        VerticalLayout currentMaterialLayout = createGridLayout(null, current);

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submit);

        FormLayout materialPartLayout = new FormLayout(materialPart, materialPartRev, useRor);
        materialPartLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0px", 2));
        materialPartLayout.setColspan(materialPart, 2);
        materialPartLayout.setWidth("20%");

        FlexBoxLayout addButtonLayout = new FlexBoxLayout(add, reset);
        addButtonLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        addButtonLayout.getStyle().set("align-self", "end");
        addButtonLayout.getStyle().set("padding-bottom", "var(--lumo-space-xs)");

        FlexBoxLayout inputLayout = new FlexBoxLayout();
        inputLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        inputLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        inputLayout.setSpacing(Right.M, Top.M, Bottom.XS);
        inputLayout.setAlignItems(FlexComponent.Alignment.BASELINE);
        inputLayout.add(materialLot, materialPartLayout, addButtonLayout);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.add(requiredMaterialLayout, inputLayout, currentMaterialLayout, actionLayout);

        if (withMessageListComponent)
        {
            required.setMinHeight("100px");
            required.setMaxHeight("200px");
            current.setMinHeight("100px");
            current.setMaxHeight("200px");

            detailLayout.setMargin(Top.L, Left.L, Right.L, Bottom.L);
            detailLayout.setHeight("80%");

            MessageGridComponent messageGridComponent = new MessageGridComponent(getDomainObjectManager());
            messageGridComponent.getGrid().addThemeVariants(GridVariant.LUMO_COMPACT);
            messageGridComponent.setHeight("20%");

            NativeLabel h3Label = UIUtils.createH3NativeLabel(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.MaterialSetup.Label")); //TI_DEV: convert to I18N
            h3Label.getStyle().set("padding-top", "var(--lumo-space-l)");
            h3Label.getStyle().set("padding-left", "var(--lumo-space-l)");
            mainLayout = new FlexBoxLayout();
            mainLayout.add(h3Label); //TI_DEV: convert to I18N
            mainLayout.add(detailLayout, messageGridComponent);
            mainLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.EVENLY);

            try
            {
                autoRefresh();
            }
            catch (DeoExecutionException e)
            {
                throw new RuntimeException(e);
            }
        }
        else
        {
            detailLayout.setHeightFull();

            mainLayout = new FlexBoxLayout();
            TiUtils.applyMainLayoutMargin(mainLayout);
            mainLayout.add(detailLayout);
        }
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        mainLayout.setSizeFull();
        return mainLayout;
    }

    private void registerActionListener()
    {
        //        materialLot.addValueChangeListener(valueChangeEvent -> {
        //            if (valueChangeEvent.isFromClient())
        //            {
        //                addMaterialToGrid();
        //            }
        //        });

        add.addClickListener(buttonClickEvent -> {
            addMaterialToGrid();
        });

        reset.addClickListener(buttonClickEvent -> {
            isMaterialPartGroupEnable = false;
            enableDisableMaterialPartGroup();
        });

        submit.addClickListener(buttonClickEvent -> {
            try
            {
                submitMaterialSetup();
                determineRequiredLabel();
            }
            catch (DeoExecutionException e)
            {
                Throwable rootCause = TiUtils.getExceptionRootCause(e);

                String message = rootCause.getMessage();
                NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.ErrorOnAction.Title"), message); //TI_DEV: convert to I18N
                errorOnAction.open();
            }
        });
    }

    private void determineRequiredLabel()
    {

        TiEquipmentWrapper equipmentWrapper = new TiEquipmentWrapper(_equipment);
        boolean isMaterialSetupRequired = equipmentWrapper.isMaterialSetupRequired();

        Tab tab = getMaterialSetupTab();
        Optional<Component> componentOpt = tab.getChildren().findFirst();
        if (isMaterialSetupRequired)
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

    private Tab getMaterialSetupTab()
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

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_REFRESH_MATERIAL_SETUP_DETAILS, sortSequence = 0, input = {})
    public void autoRefresh()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_REFRESH_MATERIAL_SETUP_DETAILS, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT_MATERIAL_SETUP, sortSequence = 1,
        input = {
            //            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = Container.class),
            @DeoParameter(id = DEO_PARAMETER_MATERIAL_LIST, type = ArrayList.class)
        })
    public void submitMaterialSetup()
        throws DeoExecutionException
    {
        List<TiMaterial> finalMaterialList = new ArrayList<>();
        for (int i = 0; i < _materialInUseList.size(); i++)
        {
            TiMaterial tiMaterial = _materialInUseList.get(i);
            finalMaterialList.add(tiMaterial);
        }

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_MATERIAL_LIST, finalMaterialList);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT_MATERIAL_SETUP, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ADD_MATERIAL_SETUP, sortSequence = 1,
        input = {
            //            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = Container.class),
            @DeoParameter(id = DEO_PARAMETER_MATERIAL_LOT_ID, type = String.class)
        }, result = @DeoParameter(id = DEO_PARAMETER_MATERIAL_LIST, type = List.class))
    public List<TiMaterial> addMaterialSetup(String materialLotId)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_MATERIAL_LOT_ID, materialLotId);
        return (List<TiMaterial>) getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ADD_MATERIAL_SETUP, bindingMap);
    }

    private void addMaterialToGrid()
    {
        if (materialLot.getValue().trim().length() > 0)
        {
            if (isMaterialPartGroupEnable == false)
            {
                try
                {
                    List<TiMaterial> addMaterialList = addMaterialSetup(materialLot.getValue());
                    if (addMaterialList.size() == 0)
                    {
                        isMaterialPartGroupEnable = true;
                        enableDisableMaterialPartGroup();
                    }
                    else
                    {
                        for (TiMaterial material : addMaterialList)
                        {
                            _materialInUseList.add(material);
                        }
                        current.setItems(_materialInUseList);
                        isMaterialPartGroupEnable = false;
                        enableDisableMaterialPartGroup();
                    }
                }
                catch (DeoExecutionException e)
                {
                    handleException(PacAllI18n.localize(TiDefectTrackingPage.class, "CommonUiPage.ErrorOnAction.Title"), e);
                }
            }
            else
            {
                boolean isUseRor = useRor.getValue();
                String materialPartRevValue = materialPartRev.getValue().trim();
                String materialPartValue = materialPart.getValue().trim();
                if ((isUseRor == true || isUseRor == false && materialPartRevValue != "") && materialPartValue != "")
                {
                    TiMaterial tiMaterial;
                    if (isUseRor == false)
                    {
                        tiMaterial = new TiMaterial(materialPartValue, materialPartRevValue);
                    }
                    else
                    {
                        tiMaterial = new TiMaterial(materialPartValue, null);
                        tiMaterial.setUseRor("true");
                    }
                    tiMaterial.setMaterialName(materialLot.getValue());
                    tiMaterial.setQty("0");
                    tiMaterial.setQty2("0");
                    _materialInUseList.add(tiMaterial);
                    current.setItems(_materialInUseList);
                    isMaterialPartGroupEnable = false;
                    enableDisableMaterialPartGroup();
                }
                else
                {
                    NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.ErrorOnAction.Title"),
                                                                                      "Please make sure to fill out all material part text field!");
                    errorOnAction.open();
                }
            }
        }
        else
        {
            NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.ErrorOnAction.Title"),
                                                                              "Please key in material lot id!");
            errorOnAction.open();
        }
    }

    private void enableDisableMaterialPartGroup()
    {
        materialPart.clear();
        materialPartRev.clear();
        useRor.clear();

        if (isMaterialPartGroupEnable)
        {
            materialLot.setEnabled(false);
            materialPart.setEnabled(true);
            materialPartRev.setEnabled(true);
            useRor.setEnabled(true);
        }
        else
        {
            materialLot.clear();
            materialLot.setEnabled(true);
            materialPart.setEnabled(false);
            materialPartRev.setEnabled(false);
            useRor.setEnabled(false);
        }
    }

    private void initUIDataBinding()
    {
        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(_equipment);
        String[] requiredMaterial = tiEquipmentWrapper.getRequiredMaterial();
        String[] materialInUse = tiEquipmentWrapper.getMaterialInUse();

        List<TiMaterial> requiredMaterialList = TiUtils.parseRequiredMaterial(requiredMaterial);
        _materialInUseList = TiUtils.parseMaterialInUse(materialInUse);
        required.setItems(requiredMaterialList);
        current.setItems(_materialInUseList);
    }

    private VerticalLayout createGridLayout(String title, Grid grid)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        if (title != null)
        {
            NativeLabel h4Label = UIUtils.createH4NativeLabel(title);
            //            h4Label.getStyle().set("padding-top", "var(--lumo-space-m)");
            layout.add(h4Label);
        }
        layout.add(grid);

        return layout;
    }

    private void initComponents()
    {
        materialLot = new TextField(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.MaterialLot.Label")); //TI_DEV: convert to I18N
        materialLot.setPlaceholder(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.InputMaterialLot.PlaceHolder")); //TI_DEV: convert to I18N
        materialLot.setWidth("20%");

        materialPart = new TextField(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.MaterialPart.Label")); //TI_DEV: convert to I18N
        materialPart.setPlaceholder(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.InputMaterialPartId.Label")); //TI_DEV: convert to I18N
        materialPart.setWidth("100%");

        materialPartRev = new TextField();
        materialPartRev.setPlaceholder(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.Revision.Grid.Header")); //TI_DEV: convert to I18N

        useRor = new Checkbox(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.UseROR.Label")); //TI_DEV: convert to I18N

        required = new Grid();
        required.addThemeVariants(GridVariant.LUMO_COMPACT);
        required.setMinHeight("80px");
        required.setMaxHeight("160px");
        required.addColumn(source -> {
            return source.getMaterialPart() + ":" + source.getMaterialPartRevision(); //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.MaterialPart.Label")); //TI_DEV: convert to I18N
        required.addColumn(source -> {
            return source.getConsumeFactor(); //TI_DEV: make sure the data source is coming from Opcenter;
        }).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.ConsumeFactor.Label")); //TI_DEV: convert to I18N
        required.addColumn(source -> {
            return source.getAlternateConsumeFactor(); //TI_DEV: make sure the data source is coming from Opcenter;
        }).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.AlternateMaterialCount.Label")); //TI_DEV: convert to I18N

        current = new Grid();
        current.addThemeVariants(GridVariant.LUMO_COMPACT);
        current.setMinHeight("80px");
        current.setMaxHeight("160px");
        current.addColumn(source -> {
            return source.getMaterialName(); //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.MaterialLot.Label")); //TI_DEV: convert to I18N
        current.addColumn(source -> {
            String materailPartText = source.getMaterialPart() + ":" + source.getMaterialPartRevision();
            String isUseRor = source.isUseRor();
            if (isUseRor.equalsIgnoreCase("true"))
            {
                materailPartText = source.getMaterialPart();
            }
            return materailPartText; //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.MaterialPart.Label")); //TI_DEV: convert to I18N
        current.addColumn(source -> {
            return source.getQty(); //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.Qty.Label")).setWidth("10%"); //TI_DEV: convert to I18N
        current.addColumn(source -> {
            return source.getQty2(); //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.Qty2.Label")).setWidth("10%"); //TI_DEV: convert to I18N
        current.addColumn(new ComponentRenderer<>(Button::new, (button, material) -> {
            button.addClickListener(e -> {
                _materialInUseList.remove(material);
                current.setItems(_materialInUseList);
            });
            button.setIcon(new Icon(VaadinIcon.TRASH));
        })).setHeader(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.Manage.Label")).setWidth("10%");

        useRor.addValueChangeListener(event -> {
            if (useRor.getValue())
            {
                materialPartRev.clear();
                materialPartRev.setEnabled(false);
            }
            else
            {
                materialPartRev.clear();
                materialPartRev.setEnabled(true);
            }
        });
        
        reset = UIUtils.createPrimaryButton(PacAllI18n.localize(TiMaterialSetupPage.class, "Reset")); //TI_DEV: convert to I18N
        reset.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        add = UIUtils.createPrimaryButton(PacAllI18n.localize(TiMaterialSetupPage.class, "CommonUiPage.Add.Button")); //TI_DEV: convert to I18N
        submit = UIUtils.createPrimaryButton(PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.SubmitMaterialSetuo.Button")); //TI_DEV: convert to I18N
        isMaterialPartGroupEnable = false;
        enableDisableMaterialPartGroup();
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
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiMaterialSetupPage.class, "TiMaterialSetupPage.MaterialSetup.Label"); //TI_DEV: convert to I18N
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
