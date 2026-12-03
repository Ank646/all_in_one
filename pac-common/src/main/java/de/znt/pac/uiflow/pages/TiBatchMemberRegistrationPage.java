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
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.ListDataProvider;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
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
import de.znt.pac.uiflow.util.size.Bottom;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@DeoProvider(id = TiBatchMemberRegistrationPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiBatchMemberRegistrationPage.DEO_TRIGGER_CATEGORY, sortSequence = 7)
    })
public class TiBatchMemberRegistrationPage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{

    public static final String DEO_TRIGGER_PROVIDER = "GUI";
    public static final String DEO_TRIGGER_CATEGORY = "BatchMemberRegistration";

    public static final String DEO_TRIGGER_CATEGORY_OPERATOR_MAIN_PAGE = "OperatorMainPage";

    public static final String DEO_TRIGGER_RESOLVE_LOT_ID   = "ResolveLotId";
    public static final String DEO_TRIGGER_ID_ADD_CONTAINER = "AddContainer";
    public static final String DEO_PARAMETER_LOT_ID         = "LotId";
    public static final String DEO_PARAMETER_TI_PROCESS_JOB = "ProcessJob";
    public static final String DEO_PARAMETER_USER_INPUT     = "UserInput";

    private final String CLASS_NAME = "batch-members-registration";

    private FlexBoxLayout        mainLayout;
    private TextField            input;
    private Button               add;
    private Grid<TiContainer>    grid;
    private ShortcutRegistration registration;

    private final TiProcessJob job;

    public TiBatchMemberRegistrationPage(TiProcessJob job)
    {
        this.job = job;
        setId(CLASS_NAME);
        setViewContent(createContent());
    }

    private Component createContent()
    {
        add = UIUtils.createPrimaryButton(PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.Add.Button"));
        add.addClickListener(event -> {
            String selectionId = input.getValue();
            String lotId = verifySelectionId(selectionId);
            if (lotId != null && lotId.length() > 0)
            {
                addContainerToParent(lotId);
            }
        });

        input = new TextField();
        input.setWidth("100%");
        input.setPlaceholder(PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.SelectionId.PlaceHolder"));
        input.addFocusListener(e -> {
            if (registration != null)
            {
                registration.remove();
            }

            registration = add.addClickShortcut(Key.ENTER);
        });
        input.addBlurListener(e -> {
            if (registration != null)
            {
                registration.remove();
            }
        });

        grid = new Grid();
        grid.addThemeVariants(GridVariant.LUMO_COMPACT);
        grid.setWidthFull();
        grid.addColumn(source -> {
            ListDataProvider<TiContainer> dataProvider = (ListDataProvider<TiContainer>) grid.getDataProvider();
            ArrayList<TiContainer> tiContainers = new ArrayList<>(dataProvider.getItems());
            return tiContainers.indexOf(source) + 1;
        });
        grid.addColumn(source -> {
            return source.getId();
        }).setHeader(PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.LotId.Label"));
        grid.addColumn(source -> {
            return source.getCarrierId();
        }).setHeader(PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.CarrierId.Label"));

        grid.addComponentColumn(source -> {
            Button deleteButton = new Button();
            deleteButton.addClickListener(event -> {
                ListDataProvider<TiContainer> dataProvider = (ListDataProvider<TiContainer>) grid.getDataProvider();
                dataProvider.getItems().remove(source);
                DomainObjects.access(() -> {
                    job.removeContainer(source);
                });
                dataProvider.refreshAll();
                SnackBar.createSuccess(PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.Success.Title"),
                                       PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.LotRemoved.Success", source),
                                       Notification.Position.BOTTOM_END).open();
            });
            TiContainer mainContainer = job.getMainContainer().get();
            deleteButton.setEnabled(!source.getId().equals(mainContainer.getId()));

            deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            deleteButton.setIcon(new Icon(VaadinIcon.TRASH));
            return deleteButton;
        }).setHeader(PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.Action.Header"));

        FormLayout.FormItem input1 = createFormItem(input, PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.SelectionId.Label"));

        FlexBoxLayout inputLayout = new FlexBoxLayout();
        inputLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        inputLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        inputLayout.setSpacing(Right.M, Bottom.XS);
        inputLayout.setAlignItems(FlexComponent.Alignment.BASELINE);
        inputLayout.add(input1, add);

        List<TiContainer> containers = job.getContainers();
        grid.setItems(containers);

        VerticalLayout layout = createGridLayout(grid);

        FlexBoxLayout detailLayout = new FlexBoxLayout();
        detailLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        detailLayout.add(inputLayout, layout);

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        TiUtils.applyMainLayoutMargin(mainLayout);
        mainLayout.add(detailLayout);
        return mainLayout;
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_ADD_CONTAINER, sortSequence = 0,
        input = {
            @DeoParameter(id = DEO_PARAMETER_LOT_ID, type = String.class),
            @DeoParameter(id = DEO_PARAMETER_TI_PROCESS_JOB, type = TiProcessJob.class)
        })
    public void addContainerToParent(String lotId)
    {
        try
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_LOT_ID, lotId);
            bindingMap.put(DEO_PARAMETER_TI_PROCESS_JOB, job);
            getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_ADD_CONTAINER, bindingMap);

            //            List<TiContainer> containers = job.getContainers();
            //            grid.setItems(containers);
            //
            //            this.input.clear();
        }
        catch (DeoExecutionException e)
        {
            handleException(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), e);
        }
    }

    public String verifySelectionId(String selectionId)
    {
        try
        {
            Map<String, Object> bindingMap = new HashMap<>();
            bindingMap.put(DEO_PARAMETER_USER_INPUT, selectionId);
            return (String) getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY_OPERATOR_MAIN_PAGE, DEO_TRIGGER_RESOLVE_LOT_ID, bindingMap);
        }
        catch (DeoExecutionException e)
        {
            handleException(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), e);
        }

        return "";
    }

    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);

        Throwable rootCause = TiUtils.getExceptionRootCause(th);

        String message = rootCause.getMessage();
        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
    }

    private VerticalLayout createGridLayout(Grid<TiContainer> grid)
    {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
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

    public static TiBatchMemberRegistrationPage createTiBatchMemberRegistrationPage(TiProcessJob job)
    {
        return new TiBatchMemberRegistrationPage(job);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiBatchMemberRegistrationPage.class, "TiBatchMemberRegistrationPage.TrackIn.label");
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
