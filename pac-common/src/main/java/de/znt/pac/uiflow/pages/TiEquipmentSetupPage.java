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
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.opcenter.OpcenterContainer;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.material.TiTool;
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.binding.DomainObjectBinder;
import de.znt.pac.uiflow.component.MessageGridComponent;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@NavigationItem(icon = VaadinIcon.SLIDERS, title = "Equipment Setup")
@Route(value = "equipmentSetup", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiEquipmentSetupPage.DEO_TRIGGER_CATEGORY, sortSequence = 2)
    })
public class TiEquipmentSetupPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{

    public static final  String DEO_TRIGGER_CATEGORY                        = "EquipmentSetup";
    private static final String DEO_TRIGGER_REFRESH_EQUIPMENT_SETUP_DETAILS = "RefreshEquipmentSetupDetail";
    private static final String DEO_TRIGGER_SUBMIT_EQUIPMENT_SETUP          = "Submit";
    private static final String DEO_PARAMETER_CONTAINER                     = "TiContainer";
    private static final String DEO_PARAMETER_TOOL_LIST                     = "ToolList";

    private final String        CLASS_NAME = "equipment-setup";
    private       TiUIModel     _model;
    private       FlexBoxLayout mainLayout;
    private       TextField     recipe;
    private       TextField     revision;
    private       TextField     input;
    private       Grid<TiTool>  required;
    private       Grid<TiTool>  current;
    private       Button        add;
    private       Button        submit;

    public TiEquipmentSetupPage()
    {
        this(VaadinUserInterfaceRegistration.getUserInterfaceModel(TiUIModel.class));
    }

    private TiProcessJob _job;

    private Equipment                     _equipment;
    private DomainObjectBinder<Equipment> _binder;
    List<TiTool> _toolInUseList;

    /**
     * Constructor with model as argument. Can be used in other components with a different model or tests with a mocked model.
     * Creates the content and sets it as the page's view content.
     *
     * @param model the UImodel
     */
    public TiEquipmentSetupPage(TiUIModel model)
    {
        this._model = model;
        _equipment = getUIModel().getDeoManager().getGlobalBindingParameter(Equipment.class);

        setId(CLASS_NAME);
        setViewContent(createContent(true));
    }

    public TiEquipmentSetupPage(TiProcessJob job)
    {
        _job = job;
        _equipment = getUIModel().getDeoManager().getGlobalBindingParameter(Equipment.class);

        setId(CLASS_NAME);
        setViewContent(createContent(false));
    }

    public static TiEquipmentSetupPage createTiEquipmentSetupPage(TiProcessJob job)
    {
        return new TiEquipmentSetupPage(job);
    }

    private Component createContent(boolean withMessageListComponent)
    {
        initComponents();
        initUIDataBinding();
        registerActionListener();
        FormLayout.FormItem recipe1 = createFormItem(recipe, PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.Recipe.Grid.Header"));//TI_DEV: convert to I18N
        FormLayout.FormItem revision1 = createFormItem(revision, PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.Revision.Grid.Header"));//TI_DEV: convert to I18N

        FlexBoxLayout recipeLayout = new FlexBoxLayout();
        recipeLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        recipeLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        recipeLayout.setSpacing(Right.M, Bottom.XS);
        recipeLayout.add(recipe1, revision1);

        VerticalLayout requiredToolLayout = createGridLayout(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.RequiredToolOrPart.Label"), required);//TI_DEV: convert to I18N
        VerticalLayout currentToolLayout = createGridLayout(null, current);

        FormLayout.FormItem input1 = createFormItem(input, PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.ToolOrPart.Label"));//TI_DEV: convert to I18N

        FlexBoxLayout inputLayout = new FlexBoxLayout();
        inputLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        inputLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        inputLayout.setSpacing(Right.M, Top.M, Bottom.XS);
        inputLayout.setAlignItems(FlexComponent.Alignment.BASELINE);
        inputLayout.add(input1, add);

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submit);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.add(recipeLayout, requiredToolLayout, inputLayout, currentToolLayout, actionLayout);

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

            NativeLabel h3Label = UIUtils.createH3NativeLabel(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.EquipmentSetup.Label")); //TI_DEV: convert to I18N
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

    private void initUIDataBinding()
    {
        _binder = new DomainObjectBinder<>(_equipment, this);
        _binder.bindToPropertyContainer(recipe, OpcenterContainer.ATTR_RECIPE);
        _binder.bindToPropertyContainer(revision, OpcenterContainer.ATTR_RECIPE_REVISION);

        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(_equipment);
        String[] requiredTool = tiEquipmentWrapper.getRequiredTool();
        String[] toolInUse = tiEquipmentWrapper.getToolInUse();

        List<TiTool> requiredToolList = TiUtils.parseRequiredTool(requiredTool);
        _toolInUseList = TiUtils.parseToolInUse(toolInUse);
        required.setItems(requiredToolList);
        current.setItems(_toolInUseList);
    }

    private void registerActionListener()
    {
        input.addValueChangeListener(valueChangeEvent -> {
            if (valueChangeEvent.isFromClient())
            {
                addToolToGrid();
            }
        });

        add.addClickListener(buttonClickEvent -> {
            addToolToGrid();
        });

        submit.addClickListener(buttonClickEvent -> {
            try
            {
                submitEquipmentSetup();
                new TiEquipmentWrapper(_equipment).setEquipmentSetupRequired(false);
            }
            catch (DeoExecutionException e)
            {
                Throwable rootCause = TiUtils.getExceptionRootCause(e);
                String message = rootCause.getMessage();
                NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.ErrorOnAction.Title"), message); //TI_DEV: convert to I18N
                errorOnAction.open();
            }
        });
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_REFRESH_EQUIPMENT_SETUP_DETAILS, sortSequence = 0, input = {})
    public void autoRefresh()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_REFRESH_EQUIPMENT_SETUP_DETAILS, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT_EQUIPMENT_SETUP, sortSequence = 1,
        input = {
            //            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = Container.class),
            @DeoParameter(id = DEO_PARAMETER_TOOL_LIST, type = ArrayList.class)
        })
    public void submitEquipmentSetup()
        throws DeoExecutionException
    {
        List<String> finalToolInUseList = new ArrayList<>();
        for (int i = 0; i < _toolInUseList.size(); i++)
        {
            TiTool tiTool = _toolInUseList.get(i);
            finalToolInUseList.add(tiTool.getToolName());
        }

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_TOOL_LIST, finalToolInUseList);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT_EQUIPMENT_SETUP, bindingMap);
    }

    private void addToolToGrid()
    {
        String value = input.getValue();
        if (value.trim().length() > 0)
        {
            _toolInUseList.add(new TiTool(value));
            current.setItems(_toolInUseList);

            input.clear();
        }
    }

    private VerticalLayout createGridLayout(String title, Grid grid)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        if (title != null)
        {
            NativeLabel h4Label = UIUtils.createH4NativeLabel(title);
            h4Label.getStyle().set("padding-top", "var(--lumo-space-m)");
            layout.add(h4Label);
        }
        layout.add(grid);

        return layout;
    }

    private FormLayout.FormItem createFormItem(TextField field, String labelText)
    {
        FormLayout layout = new FormLayout();
        FormLayout.FormItem item = layout.addFormItem(field, labelText);
        item.getElement().getStyle().set("--vaadin-form-item-label-width", "7em");
        return item;
    }

    private void initComponents()
    {
        recipe = new TextField();
        recipe.setWidth("100%");
        recipe.setReadOnly(true);

        revision = new TextField();
        revision.setWidth("100%");
        revision.setReadOnly(true);

        input = new TextField();
        input.setPlaceholder(PacAllI18n.localize(TiEquipmentSetupPage.class, "TiEquipmentSetupPage.InputToolOrPartId.PlaceHolder")); //TI_DEV: convert to I18N
        input.setWidth("100%");

        required = new Grid();
        required.addThemeVariants(GridVariant.LUMO_COMPACT);
        required.setMinHeight("80px");
        required.setMaxHeight("160px");
        required.addColumn(source -> {
            return source.getToolPlan(); //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.ToolPlan.Label")); //TI_DEV: convert to I18N
        required.addColumn(source -> {
            return source.getToolPlanItem(); //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.ToolPlanItem.Label")); //TI_DEV: convert to I18N
        required.addColumn(source -> {
            return source.getToolFamily(); //TI_DEV: make sure the data source is coming from Opcenter;
        }).setHeader(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.ToolFamily.Label")); //TI_DEV: convert to I18N
        required.addColumn(source -> {
            return source.getToolFamilyQuantity(); //TI_DEV: make sure the data source is coming from Opcenter;
        }).setHeader(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.ToolFamilyQty.Label")); //TI_DEV: convert to I18N

        current = new Grid();
        current.addThemeVariants(GridVariant.LUMO_COMPACT);
        current.setMinHeight("80px");
        current.setMaxHeight("160px");
        current.addColumn(source -> {
            return source.getToolName(); //TI_DEV: make sure the data source is coming from Opcenter
        }).setHeader(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.Tool.Label")); //TI_DEV: convert to I18N
        current.addColumn(new ComponentRenderer<>(Button::new, (button, tool) -> {
            button.addClickListener(e -> {
                _toolInUseList.remove(tool);
                current.setItems(_toolInUseList);
            });
            button.setIcon(new Icon(VaadinIcon.TRASH));
        })).setHeader(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.Manage.Label"));

        add = UIUtils.createPrimaryButton(PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.Add.Button")); //TI_DEV: convert to I18N
        submit = UIUtils.createPrimaryButton(PacAllI18n.localize(TiEquipmentSetupPage.class, "TiEquipmentSetupPage.SubmitEquipmentSetup.Button")); //TI_DEV: convert to I18N
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiEquipmentSetupPage.class, "CommonUiPage.EquipmentSetup.Label"); //TI_DEV: convert to I18N
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        if (_binder != null)
        {
            _binder.setBean(null);
        }
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
