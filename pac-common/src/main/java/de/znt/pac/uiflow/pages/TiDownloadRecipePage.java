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
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridSelectionModel;
import com.vaadin.flow.component.grid.GridSingleSelectionModel;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.pac.dataobject.EquipmentRecipe;
import de.znt.pac.dataobject.RMSRecipe;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.dialog.SnackBar;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@DeoProvider(id = TiDownloadRecipePage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE, categories = {@DeoCategory(id = TiDownloadRecipePage.DEO_TRIGGER_CATEGORY, sortSequence = 4)})
public class TiDownloadRecipePage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final String DEO_TRIGGER_PROVIDER = "GUI";

    public static final  String                DEO_TRIGGER_CATEGORY                      = "DownloadRecipe";
    private static final String                DEO_TRIGGER_RMS_GET_RECIPE_LIST           = "RMSGetRecipeList";
    private static final String                DEO_TRIGGER_SECS_GET_RECIPE_LIST          = "SecsGetRecipeList";
    private static final String                DEO_TRIGGER_RMS_GET_RECIPE_BODY           = "RMSGetRecipeBody";
    private static final String                DEO_TRIGGER_SECS_DOWNLOAD_PROCESS_PROGRAM = "SecsDownloadProcessProgram";
    private static final String                DEO_TRIGGER_DELETE_ALL                    = "DeleteAllRecipe";
    private static final String                DEO_PARAMETER_RMS_RECIPE_LIST             = "RMSRecipeList";
    private static final String                DEO_PARAMETER_SECS_RECIPE_LIST            = "SecsRecipeList";
    private static final String                DEO_PARAMETER_RECIPE_ID                   = "RecipeId";
    private static final String                DEO_PARAMETER_RECIPE_BODY                 = "RecipeBody";
    private final        String                CLASS_NAME                                = "download-recipe";
    private              FlexBoxLayout         mainLayout;
    private              Button                refresh;
    private              Button                deleteAll;
    private              Button                transfer;
    private              Grid<RMSRecipe>       rms;
    private              Grid<EquipmentRecipe> equipment;

    private RMSRecipe _selectedRmsRecipe;

    private final TiProcessJob _job;

    private TiDownloadRecipePage(TiProcessJob job)
    {
        _job = job;
        setId(CLASS_NAME);
        setViewContent(createContent());
    }

    private Component createContent()
    {
        initComponents();

        VerticalLayout rms = createGridLayout(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.RMS.Grid.Header"), this.rms, refresh);//TI_DEV: convert to I18N;
        VerticalLayout equipment = createGridLayout(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.Equipment.Grid.Header"), this.equipment, deleteAll);//TI_DEV: convert to I18N;
        VerticalLayout transferLayout = new VerticalLayout(transfer);
        transferLayout.getStyle().remove("width");

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        detailLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        detailLayout.add(rms, transferLayout, equipment);
        detailLayout.setAlignItems(FlexComponent.Alignment.CENTER);

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.add(detailLayout);
        return mainLayout;
    }

    private VerticalLayout createGridLayout(String title, Grid grid, Button groupButton)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.add(UIUtils.createH3NativeLabel(title));
        layout.add(grid);
        layout.add(groupButton);
        layout.setHorizontalComponentAlignment(FlexComponent.Alignment.END, groupButton);

        return layout;
    }

    private void initComponents()
    {
        rms = new Grid();
        AtomicReference<List<RMSRecipe>> rmsRecipeList = new AtomicReference<>(new ArrayList<>());
        transfer = UIUtils.createPrimaryButton(VaadinIcon.CARET_RIGHT);
        refresh = UIUtils.createPrimaryButton(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.Refresh.Button")); //TI_DEV: convert to I18N
        deleteAll = UIUtils.createPrimaryButton(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.DeleteAll.Button")); //TI_DEV: convert to I18N

        refresh.addClickListener(event -> {
            try
            {
                rmsRecipeList.set(triggerRMSGetRecipeList());
                rms.setItems(rmsRecipeList.get());
            }
            catch (DeoExecutionException e)
            {
                rms.setItems(new ArrayList());
                throw new RuntimeException(e);
            }
        });

        transfer.addClickListener(event -> {
            try
            {
                if (_selectedRmsRecipe != null)
                {
                    byte[] recipeBody = triggerRmsGetRecipeBody(_selectedRmsRecipe.getId());
                    triggerSecsDownloadProcessProgram(_selectedRmsRecipe.getId(), recipeBody);
                    List<EquipmentRecipe> equipmentRecipeList = triggerSecsGetRecipeList();
                    equipment.setItems(equipmentRecipeList);
                    // NotificationDialog successOnAction = NotificationDialog.createSuccess(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.Success.Title"),
                    //                                                                     PacAllI18n.localize(TiDownloadRecipePage.class, "TiDownloadRecipePage.DownloadProcessProgram.Success", _selectedRmsRecipe.getId()));
                    // successOnAction.open();
                }
                else
                {
                    NotificationDialog errorOnAction = NotificationDialog.createError(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.ErrorOnAction.Title"),
                                                                                      PacAllI18n.localize(TiDownloadRecipePage.class, "TiDownloadRecipePage.SelectRMSRecipe.Error"));
                    errorOnAction.open();
                }
            }
            catch (Exception exception)
            {
                handleException(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        try
        {
            rmsRecipeList.set(triggerRMSGetRecipeList());
        }
        catch (DeoExecutionException e)
        {
            SnackBar.createError(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.ErrorOnAction.Title"),
                                 PacAllI18n.localize(TiDownloadRecipePage.class, "TiDownloadRecipePage.RMS.FailGetRecipeList.Error"), Notification.Position.BOTTOM_END).open();
        }

        GridSelectionModel<RMSRecipe> selectionModel = rms.getSelectionModel();
        if (selectionModel instanceof GridSingleSelectionModel)
        {
            ((GridSingleSelectionModel<RMSRecipe>) selectionModel).addSingleSelectionListener(event -> {
                RMSRecipe selectedValue = event.getFirstSelectedItem().orElse(null);
                if (selectedValue != null)
                {
                    _selectedRmsRecipe = selectedValue;
                }
                else
                {
                    _selectedRmsRecipe = null;
                }
            });
        }

        deleteAll.addClickListener(event -> {

        });

        rms.setItems(rmsRecipeList.get());
        rms.addThemeVariants(GridVariant.LUMO_COMPACT);
        rms.setWidthFull();
        rms.addColumn(source -> {
            return source.getId();
        }).setHeader(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.Recipe.Grid.Header")); //TI_DEV: convert to I18N
        rms.addColumn(source -> {
            return source.getRevision();
        }).setHeader(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.Revision.Grid.Header")); //TI_DEV: convert to I18N
        rms.addColumn(source -> {
            return source.getStatus(); //TI_DEV: make sure the property is filled in when query recipe list from RMS
        }).setHeader(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.Status.Grid.Header")); //TI_DEV: convert to I18N

        List<EquipmentRecipe> equipmentRecipeList = new ArrayList<>();
        try
        {
            equipmentRecipeList = triggerSecsGetRecipeList();
        }
        catch (DeoExecutionException e)
        {
            SnackBar.createError(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.ErrorOnAction.Title"),
                                 PacAllI18n.localize(TiDownloadRecipePage.class, "TiDownloadRecipePage.Equipment.FailGetRecipeList.Error"),
                                 Notification.Position.BOTTOM_END).open();
        }

        equipment = new Grid();
        equipment.setItems(equipmentRecipeList);
        equipment.addThemeVariants(GridVariant.LUMO_COMPACT);
        equipment.setWidthFull();
        equipment.addColumn(source -> {
            return source.getId();
        }).setHeader(PacAllI18n.localize(TiDownloadRecipePage.class, "CommonUiPage.Recipe.Grid.Header")); //TI_DEV: convert to I18N
    }

    public static TiDownloadRecipePage createTiDownloadRecipePage(TiProcessJob job)
    {
        return new TiDownloadRecipePage(job);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiDownloadRecipePage.class, "TiDownloadRecipePage.Tab.Title"); //TI_DEV: convert to I18N
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_RMS_GET_RECIPE_LIST, sortSequence = 0, result = @DeoParameter(id = DEO_PARAMETER_RMS_RECIPE_LIST, type = List.class))
    public List<RMSRecipe> triggerRMSGetRecipeList()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        return (List<RMSRecipe>) getDeoEventDispatcher().notifyEvent(TiDownloadRecipePage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_RMS_GET_RECIPE_LIST, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SECS_GET_RECIPE_LIST, sortSequence = 0, result = @DeoParameter(id = DEO_PARAMETER_SECS_RECIPE_LIST, type = List.class))
    public List<EquipmentRecipe> triggerSecsGetRecipeList()
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        return (List<EquipmentRecipe>) getDeoEventDispatcher().notifyEvent(TiDownloadRecipePage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SECS_GET_RECIPE_LIST, bindingMap);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_RMS_GET_RECIPE_BODY, sortSequence = 0, input = @DeoParameter(id = DEO_PARAMETER_RECIPE_ID, type = String.class), result = @DeoParameter(id = DEO_PARAMETER_RECIPE_BODY, type = Map.class))
    public byte[] triggerRmsGetRecipeBody(String recipeId)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_RECIPE_ID, recipeId);
        Map<String, Object> result = (Map<String, Object>) getDeoEventDispatcher().notifyEvent(TiDownloadRecipePage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_RMS_GET_RECIPE_BODY, bindingMap);
        Object recipeBody = result.get("RecipeBody");
        if (recipeBody != null)
        {
            return (byte[]) recipeBody;
        }

        throw new DeoExecutionException("Recipe body not found");
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SECS_DOWNLOAD_PROCESS_PROGRAM, sortSequence = 0,
        input = {
            @DeoParameter(id = DEO_PARAMETER_RECIPE_ID, type = String.class),
            @DeoParameter(id = DEO_PARAMETER_RECIPE_BODY, type = Object.class)
        })
    public void triggerSecsDownloadProcessProgram(String recipeID, Object recipeBody)
        throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_RECIPE_ID, recipeID);
        bindingMap.put(DEO_PARAMETER_RECIPE_BODY, recipeBody);
        getDeoEventDispatcher().notifyEvent(TiDownloadRecipePage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SECS_DOWNLOAD_PROCESS_PROGRAM, bindingMap);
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
