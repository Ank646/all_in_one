package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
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
import de.znt.pac.uiflow.components.navigation.bar.TitleBar;
import de.znt.pac.uiflow.components.popup.ClosePacUIPopup;
import de.znt.pac.uiflow.components.popup.WaferExchangerPacUIAction;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.util.WaferExchangerUtils;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class TiCommonInstructionPage
        extends TiCustomPage
        implements ModelChangedListener
{
    Grid<TiCommonInstructionPage.PortInfo> grid;
    Dialog dialog;
    String action;

    ClosePacUIPopup closePacUIPopup;

    TiProcessJob processJob;
    TiContainer container;
    List<TiCommonInstructionPage.PortInfo> messageList;

    public TiCommonInstructionPage(List<TiCommonInstructionPage.PortInfo> messageList, TiProcessJob processJob, TiContainer container, String action)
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

    public Component createContent(List<TiCommonInstructionPage.PortInfo> messageList)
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

    public void open()
    {
        dialog = new Dialog();

        dialog.setModal(true);
        dialog.setDraggable(false);
        dialog.setResizable(false);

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

    @Override
    public void modelChanged(ModelChangedEvent modelChangedEvent) {
        ZModel zModel = modelChangedEvent.getSource();

        getUI().ifPresent(ui -> ui.access(() -> {
            String text = ((ZString) zModel).getStringValue();
            Optional<TiCommonInstructionPage.PortInfo> sequence = findRowByColumnValue("Sequence", text);

            String[] split = text.split(":");
            String modelAction = "";
            if (split.length > 1)
            {
                modelAction = split[1];
            }
            if (modelAction.length() > 0)
            {
                TiCommonInstructionPage.PortInfo portInfo = sequence.get();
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
                    TiCommonInstructionPage.PortInfo portInfo = sequence.get();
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

    public Optional<TiCommonInstructionPage.PortInfo> findRowByColumnValue(String columnName, String value)
    {
        ListDataProvider<TiCommonInstructionPage.PortInfo> dataProvider = (ListDataProvider<TiCommonInstructionPage.PortInfo>) grid.getDataProvider();
        Stream<TiCommonInstructionPage.PortInfo> portInfoStream = dataProvider.getItems().stream().filter(item -> {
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
    public void checkAllPortStatus(boolean closeImmediately)
    {
        ListDataProvider<TiCommonInstructionPage.PortInfo> dataProvider = (ListDataProvider<TiCommonInstructionPage.PortInfo>) grid.getDataProvider();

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
        }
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
