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

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.dialog.DialogVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import de.znt.ZModels.Event.ModelChangedEvent;
import de.znt.ZModels.Event.ModelChangedListener;
import de.znt.ZModels.ZModel;
import de.znt.ZTypes.ZString;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.navigation.bar.TitleBar;
import de.znt.pac.uiflow.components.popup.ClosePacUIPopup;
import de.znt.pac.uiflow.components.popup.WaferExchangerPacUIAction;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.util.TiUtils;
import de.znt.pac.util.WaferExchangerUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class TiWaferExchangerInstructionPage
    extends TiCustomPage
    implements ModelChangedListener
{
    public static final  String DEO_TRIGGER_CATEGORY                 = "WaferExchanger";
    private static final String DEO_TRIGGER_ID_START_SORTING_PROCESS = "StartSortingProcess";
    public static final  String DEO_PARAMETER_PROCESS_JOB            = "ProcessJob";
    public static final  String DEO_PARAMETER_CONTAINER              = "Container";

    Grid<PortInfo> grid;
    Dialog         dialog;
    String         action;

    ClosePacUIPopup closePacUIPopup;

    TiProcessJob   processJob;
    TiContainer    container;
    List<PortInfo> messageList;

    public TiWaferExchangerInstructionPage(List<PortInfo> messageList, TiProcessJob processJob, TiContainer container, String action)
    {
        super("wafexch-instruction");
        this.processJob = processJob;
        this.container = container;
        this.action = action;
        this.messageList = messageList;

        setViewContent(createContent(messageList));

        closePacUIPopup = getUIModel().getDeoManager().getGlobalBindingParameter("ClosePacUIPopup", ClosePacUIPopup.class);
        closePacUIPopup.getPopupModel().addModelChangedListener(this);
    }

    public Component createContent(List<PortInfo> messageList)
    {
        grid = new Grid<>();
        grid.setColumnReorderingAllowed(true);
        grid.setAllRowsVisible(true);
        grid.setWidthFull();

        grid.setItems(messageList);

        grid.addColumn(item -> item.getNo()).setHeader("No").setAutoWidth(true);
        grid.addColumn(item -> item.getSequence()).setHeader("Sequence").setAutoWidth(true);
        grid.addColumn(new ComponentRenderer<>(portInfo -> {
            Div cell = new Div();
            cell.setText(portInfo.getPortStatus());

            if ("Loaded".equals(portInfo.getPortStatus()))
            {
                cell.getStyle().set("color", "green");
                cell.getStyle().set("font-weight", "bold");
            }
            else if ("Unloaded".equals(portInfo.getPortStatus()))
            {
                cell.getStyle().set("color", "green");
                cell.getStyle().set("font-weight", "bold");
            }
            else if ("Waiting".equals(portInfo.getPortStatus()))
            {
                cell.getStyle().set("color", "red");
            }

            return cell;
        })).setHeader("Port Status");

        VerticalLayout layout = new VerticalLayout(grid);
        layout.setPadding(false);
        layout.setSizeFull();

        return layout;
    }

    public void checkAllPortStatus(boolean closeImmediately)
    {
        ListDataProvider<PortInfo> dataProvider = (ListDataProvider<PortInfo>) grid.getDataProvider();

        boolean allLoaded = dataProvider.getItems().stream()
                                        .allMatch(item -> "Loaded".equals(item.getPortStatus()) || "Unloaded".equals(item.getPortStatus()) || "Information".equals(item.getPortStatus()));

        if (allLoaded)
        {
            if (closeImmediately)
            {
                dialog.close();
            }
            else
            {
                dialog.addAttachListener(event -> {
                    dialog.getUI().ifPresent(ui -> {
                        ui.beforeClientResponse(dialog, context -> dialog.close());
                    });
                });
            }
            if (action.equals("load"))
            {
                startSorting();
            }
            else
            {
                String nextSortingJob = WaferExchangerUtils.getNextSortingJob(container);
                if (nextSortingJob != null && nextSortingJob.length() > 0)
                {
                    WaferExchangerPacUIAction waferExchangerPacUIAction = getUIModel().getDeoManager().getGlobalBindingParameter("WaferExchangerPacUIAction", WaferExchangerPacUIAction.class);
                    waferExchangerPacUIAction.setAction("StartNextJob");
                }
            }
        }
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_START_SORTING_PROCESS, sortSequence = 5,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void startSorting()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, processJob);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, container);

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_START_SORTING_PROCESS, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    @Override
    public void modelChanged(ModelChangedEvent modelChangedEvent)
    {
        ZModel zModel = modelChangedEvent.getSource();
        getUI().ifPresent(ui -> ui.access(() -> {
            String text = ((ZString) zModel).getStringValue();
            Optional<PortInfo> sequence = findRowByColumnValue("Sequence", text);

            String[] split = text.split(":");
            String modelAction = "";
            if (split.length > 1)
            {
                modelAction = split[1];
            }
            if (modelAction.length() > 0)
            {
                PortInfo portInfo = sequence.get();
                if (portInfo.getPortStatus().equals("Waiting") && portInfo.getSequence().contains(" unload "))
                {
                    portInfo.setPortStatus("Unloaded");
                }
                else if (portInfo.getPortStatus().equals("Waiting") && portInfo.getSequence().contains(" load "))
                {
                    portInfo.setPortStatus("Loaded");
                }

                grid.getDataProvider().refreshItem(portInfo);

                checkAllPortStatus(true);
            }
            else
            {
                if (sequence.isPresent())
                {
                    PortInfo portInfo = sequence.get();
                    if (this.action.equalsIgnoreCase("Load"))
                    {
                        portInfo.setPortStatus("Loaded");
                    }
                    else if (this.action.equalsIgnoreCase("Unload"))
                    {
                        portInfo.setPortStatus("Unloaded");
                    }

                    grid.getDataProvider().refreshItem(portInfo);

                    checkAllPortStatus(true);
                }
            }
        }));
    }

    public Optional<PortInfo> findRowByColumnValue(String columnName, String value)
    {
        ListDataProvider<PortInfo> dataProvider = (ListDataProvider<PortInfo>) grid.getDataProvider();
        Stream<PortInfo> portInfoStream = dataProvider.getItems().stream().filter(item -> {
            String[] split = value.split(":");
            String modelAction = "";
            if (split.length > 1)
            {
                modelAction = split[1];
            }
            if (modelAction.length() > 0)
            {
                String sequence = item.getSequence();
                if (sequence.contains(split[0]))
                {
                    if (sequence.contains(" unload ") && modelAction.equalsIgnoreCase("unload"))
                    {
                        return !item.getPortStatus().equals("Unloaded");
                    }
                    else if (sequence.contains(" load ") && modelAction.equalsIgnoreCase("load"))
                    {
                        return !item.getPortStatus().equals("Loaded");
                    }
                }
            }
            else
            {
                if (item.getSequence().contains(value))
                {
                    if (this.action.equalsIgnoreCase("Load"))
                    {
                        return !item.getPortStatus().equals("Loaded");
                    }
                    else if (this.action.equalsIgnoreCase("Unload"))
                    {
                        return !item.getPortStatus().equals("Unloaded");
                    }
                }

            }

            return false;
        });

        return portInfoStream.findFirst();
    }

    private <T> Object getColumnValue(T item, String columnName)
    {
        try
        {
            return item.getClass().getDeclaredField(columnName).get(item);
        }
        catch (NoSuchFieldException | IllegalAccessException e)
        {
            e.printStackTrace();
            return null;
        }
    }

    private static Component findComponentByType(Component root, Class<?> componentClass)
    {
        if (componentClass.isInstance(root))
        {
            return root;
        }

        if (root instanceof HasComponents)
        {
            for (Component child : root.getChildren().collect(Collectors.toList()))
            {
                Component found = findComponentByType(child, componentClass);
                if (found != null)
                {
                    return found;
                }
            }
        }

        return null;
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        cleanupModelChangedListeners();
    }

    private void cleanupModelChangedListeners()
    {
        // Idempotent: cleanup can be called from both onDetach() and the
        // session-destroy fallback. Null the field so the second call is a
        // no-op and the global singleton listener is only removed once.
        if (closePacUIPopup != null)
        {
            closePacUIPopup.getPopupModel().removeModelChangedListener(this);
            closePacUIPopup = null;
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent)
    {
        super.onAttach(attachEvent);

        VaadinSession mySession = attachEvent.getUI().getSession();
        final Registration[] holder = new Registration[1];
        holder[0] = mySession.addSessionDestroyListener(e -> {
            if (e.getSession() == mySession) {
                cleanupModelChangedListeners();
                holder[0].remove();
                holder[0] = null;
            }
        });
        addDetachListener(e -> {
            if (holder[0] != null) {
                holder[0].remove();
                holder[0] = null;
            }
        });

        //        checkAllPortStatus(grid);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_ID_START_SORTING_PROCESS, sortSequence = 3,
        input = {
            @DeoParameter(id = DEO_PARAMETER_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void startSortingProcess()
    {
        Map<String, Object> bindingParameters = new HashMap<>();
        bindingParameters.put(DEO_PARAMETER_PROCESS_JOB, processJob);
        bindingParameters.put(DEO_PARAMETER_CONTAINER, container);

        try
        {
            getUIModel().getDeoManager().getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_ID_START_SORTING_PROCESS, bindingParameters);
        }
        catch (DeoExecutionException e)
        {
            Throwable rootCause = TiUtils.getExceptionRootCause(e);
            NotificationDialog.createError(PacAllI18n.localize(TiOperatorMainPage.class, "CommonUiPage.ErrorOnAction.Title"), rootCause.getMessage()).open();
        }
    }

    public void open()
    {
        dialog = new Dialog();
        //        dialog.setId(message);

        dialog.setModal(true);
        dialog.setDraggable(false);
        dialog.setResizable(false);

        /*dialog.setWidth("60%");
        dialog.setHeight("60%");*/

        Button cancelButton = new Button("Cancel", event -> {
            dialog.close();
        });

        VerticalLayout dialogLayout = new VerticalLayout(getContent());
        dialogLayout.setDefaultHorizontalComponentAlignment(FlexComponent.Alignment.CENTER);

        TitleBar titleBar = new TitleBar("Please Load Carrier and Materials");
        titleBar.setWidthFull();
        titleBar.getStyle().set("flex-shrink", "0");
        UIUtils.setTheme("zTheme", titleBar);

        Div mainLayout = new Div(titleBar, dialogLayout);
        mainLayout.setSizeFull();
        mainLayout.getStyle().set("display", "flex");
        mainLayout.getStyle().set("flex-direction", "column");

        dialog.add(mainLayout);
        dialog.getFooter().add(cancelButton);
        dialog.addThemeVariants(DialogVariant.LUMO_NO_PADDING);
        dialog.setCloseOnEsc(false);
        dialog.setCloseOnOutsideClick(false);
        dialog.open();
    }

    public static class PortInfo
    {
        private String no;
        private String sequence;
        private String portStatus;
        private int    ptn;

        public PortInfo(String no, String sequence, String portStatus)
        {
            this.no = no;
            this.sequence = sequence;
            this.portStatus = portStatus;
            this.ptn = -1;
        }

        public PortInfo(String no, String sequence, String portStatus, int ptn)
        {
            this.no = no;
            this.sequence = sequence;
            this.portStatus = portStatus;
            this.ptn = ptn;
        }

        public String getNo()
        {
            return no;
        }

        public String getSequence()
        {
            return sequence;
        }

        public String getPortStatus()
        {
            return portStatus;
        }

        public void setPortStatus(String portStatus)
        {
            this.portStatus = portStatus;
        }

        public int getPtn()
        {
            return ptn;
        }
    }
}
