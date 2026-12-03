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

package de.znt.pac.uiflow.components.navigation.bar;

import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H6;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextField;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.domainobject.resource.EquipmentSubResource;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.DeoManager;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper;
import de.znt.pac.machine.state.ConnectionState;
import de.znt.pac.machine.state.ControlState;
import de.znt.pac.machine.state.ProcessState;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.binding.DomainObjectBinder;
import de.znt.pac.uiflow.component.BindableLabel;
import de.znt.pac.uiflow.components.TiStatusBlock;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.util.size.Vertical;

import static de.znt.pac.TiCommonI18n.TITITLEBAR_TISTATUSBLOCK_CAPTION_E10STATE;

@CssImport(value = "./styles/ti-title-bar.css")
public class TiTitleBar
        extends TitleBar
{
    public static final String I18N_CONNECTION_STATE_CAPTION = "TiTitleBar.TiStatusBlock.ConnectionState.Caption";
    public static final String I18N_CONTROL_STATE_CAPTION    = "TiTitleBar.TiStatusBlock.ControlState.Caption";
    public static final String I18N_SUB_STATE_1_CAPTION    = "TiTitleBar.TiStatusBlock.SubState1.Caption";
    public static final String I18N_SUB_STATE_2_CAPTION    = "TiTitleBar.TiStatusBlock.SubState2.Caption";
    public static final String I18N_PROCESS_STATE_CAPTION    = "TiTitleBar.TiStatusBlock.ProcessState.Caption";
    public static final String I18N_ACCESS_MODE_CAPTION      = "TiTitleBar.TiStatusBlock.AccessMode.Caption";

    public Equipment _equipment;

    private TiStatusBlock tiStatusBlock_e10State;
    private TiStatusBlock tiStatusBlock_commState;
    private TiStatusBlock tiStatusBlock_controlState;
    private TiStatusBlock tiStatusBlock_subcontrolState1;
    private TiStatusBlock tiStatusBlock_subcontrolState2;
    private TiStatusBlock tiStatusBlock_processState;
    private TiStatusBlock tiStatusBlock_accessMode;

    private DomainObjectBinder<Equipment> binder;

    public TiTitleBar(String title, DeoManager deoManager)
    {
        super(title);

        _equipment = deoManager.getGlobalBindingParameter(Equipment.class);

        initEquipmentStatus();
    }

    private void initEquipmentStatus()
    {
        if (_equipment == null)
        {
            return;
        }

        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(_equipment);
        binder = new DomainObjectBinder<>(_equipment, this);
        FlexBoxLayout container = (FlexBoxLayout) getComponentAt(0); //the main container is a flex box layout in pac-web-20.1.1 lib
        if (TiConfig.isStatusBlockEnabled(String.valueOf(TiStatusBlock.State.E10_STATE))) //bind communication state
        {
            String localize = PacAllI18n.localize(getClass(), TITITLEBAR_TISTATUSBLOCK_CAPTION_E10STATE);

            boolean supportChamber = _equipment.getSubResources().size() > 0;
            if (tiStatusBlock_e10State == null)
            {
                tiStatusBlock_e10State = new TiStatusBlock(localize, supportChamber);
                container.add(tiStatusBlock_e10State);
            }

            if (supportChamber)
            {
                Icon icon = VaadinIcon.EXTERNAL_LINK.create(); // Choose an icon
                icon.getStyle().set("width", "14px").set("height", "14px").set("margin-left", "5px");

                TextField dummyField = new TextField();
                binder.forField(dummyField).bind(source -> {
                    String e10State = source.getResourceState();
                    Span spanObject = tiStatusBlock_e10State.getSpanObject();

                    spanObject.setText(e10State);
                    spanObject.add(icon);

                    String cssStyle = TiConfig.getTiStatusBlockCssStyle(String.valueOf(TiStatusBlock.State.E10_STATE), e10State);
                    tiStatusBlock_e10State.setClassName(spanObject, cssStyle.toLowerCase());
                    return e10State;
                }, null);

                dummyField.addValueChangeListener(source -> {
                    String e10State = source.getValue();
                    Span spanObject = tiStatusBlock_e10State.getSpanObject();
                    spanObject.setText(e10State);
                    spanObject.add(icon);

                    String cssStyle = TiConfig.getTiStatusBlockCssStyle(String.valueOf(TiStatusBlock.State.E10_STATE), e10State);
                    tiStatusBlock_e10State.setClassName(spanObject, cssStyle.toLowerCase());
                });

                tiStatusBlock_e10State.getSpanObject().addClickListener(event -> {
                    Dialog dialog = new Dialog();
                    dialog.add(new H6("Chamber State"));
                    dialog.add(createChamberStatusBlock());
                    dialog.setModal(true);
                    dialog.open();
                });

            }
            else
            {
                BindableLabel state = tiStatusBlock_e10State.getState();
                binder.forField(state).bind(source -> {
                    String e10State = source.getResourceState();
                    String cssStyle = TiConfig.getTiStatusBlockCssStyle(String.valueOf(TiStatusBlock.State.E10_STATE), e10State);
                    tiStatusBlock_e10State.setClassName(tiStatusBlock_e10State.getState(), cssStyle.toLowerCase());
                    return e10State;
                }, null);
            }
        }
        if (TiConfig.isStatusBlockEnabled(String.valueOf(TiStatusBlock.State.COMM_STATE))) //bind communication state
        {
            String localize = PacAllI18n.localize(getClass(), I18N_CONNECTION_STATE_CAPTION);

            if (tiStatusBlock_commState == null)
            {
                tiStatusBlock_commState = new TiStatusBlock(localize);
                container.add(tiStatusBlock_commState);
            }

            //reset UI data
            ConnectionState persistedConnectionState = tiEquipmentWrapper.getConnectionState();
            boolean connected = persistedConnectionState.isConnected();
            DomainObjects.access(() -> {
                _equipment.setOnline(connected);

                if (connected)
                {
                    tiStatusBlock_commState.setClassName(tiStatusBlock_commState.getState(), "online");
                }
                else
                {
                    tiStatusBlock_commState.setClassName(tiStatusBlock_commState.getState(), "offline");
                }
            });

            binder.forField(tiStatusBlock_commState.getState()).bind(source -> {
                boolean online = source.isOnline();
                if (online)
                {
                    tiStatusBlock_commState.setClassName(tiStatusBlock_commState.getState(), "online");
                    return "Connected";
                }
                else
                {
                    tiStatusBlock_commState.setClassName(tiStatusBlock_commState.getState(), "offline");
                    return "Disconnected";
                }
            }, null);
        }
        if (TiConfig.isStatusBlockEnabled(String.valueOf(TiStatusBlock.State.CONTROL_STATE))) //bind control state
        {
            String localize = PacAllI18n.localize(getClass(), I18N_CONTROL_STATE_CAPTION);

            if (tiStatusBlock_controlState == null)
            {
                tiStatusBlock_controlState = new TiStatusBlock(localize);
                container.add(tiStatusBlock_controlState);
            }

            ControlState persistedControlState = tiEquipmentWrapper.getControlState();
            String cStateName = persistedControlState.getStateName();
            DomainObjects.access(() -> {
                _equipment.setControlStateName(cStateName);
                tiEquipmentWrapper.refreshControlStateCategory();

                String controlStateCategory = tiEquipmentWrapper.getControlStateCategory();
                tiStatusBlock_controlState.setClassName(tiStatusBlock_controlState.getState(), controlStateCategory.toLowerCase());
            });

            binder.forField(tiStatusBlock_controlState.getState()).bind(source -> {
                String controlStateCategory = tiEquipmentWrapper.getControlStateCategory();
                tiStatusBlock_controlState.setClassName(tiStatusBlock_controlState.getState(), controlStateCategory.toLowerCase());

                String controlStateName = source.getControlStateName();

                if (controlStateName.isEmpty())
                {
                    controlStateName = "-";
                }

                return controlStateName;
            }, null);
        }
        if (TiConfig.isStatusBlockEnabled(String.valueOf(TiStatusBlock.State.SUB_STATE_1))) //bind sub control state 1
        {
            String localize = PacAllI18n.localize(getClass(), I18N_SUB_STATE_1_CAPTION);

            if (tiStatusBlock_subcontrolState1 == null)
            {
                tiStatusBlock_subcontrolState1 = new TiStatusBlock(localize);
                container.add(tiStatusBlock_subcontrolState1);
            }

            binder.forField(tiStatusBlock_subcontrolState1.getState()).bind(source -> {
                String subState1 = tiEquipmentWrapper.getSubState1();
                tiStatusBlock_subcontrolState1.setClassName(tiStatusBlock_subcontrolState1.getState(), subState1.toLowerCase());
                return subState1;
            }, null);
        }
        if (TiConfig.isStatusBlockEnabled(String.valueOf(TiStatusBlock.State.SUB_STATE_2))) //bind sub control state 1
        {
            String localize = PacAllI18n.localize(getClass(), I18N_SUB_STATE_2_CAPTION);

            if (tiStatusBlock_subcontrolState2 == null)
            {
                tiStatusBlock_subcontrolState2 = new TiStatusBlock(localize);
                container.add(tiStatusBlock_subcontrolState2);
            }

            binder.forField(tiStatusBlock_subcontrolState2.getState()).bind(source -> {
                String subState2 = tiEquipmentWrapper.getSubState2();
                tiStatusBlock_subcontrolState2.setClassName(tiStatusBlock_subcontrolState2.getState(), subState2.toLowerCase());
                return subState2;
            }, null);
        }
        if (TiConfig.isStatusBlockEnabled(String.valueOf(TiStatusBlock.State.PROCESS_STATE))) //bind process state
        {
            String localize = PacAllI18n.localize(getClass(), I18N_PROCESS_STATE_CAPTION);

            if (tiStatusBlock_processState == null)
            {
                tiStatusBlock_processState = new TiStatusBlock(localize);
                container.add(tiStatusBlock_processState);
            }

            ProcessState persistedProcessState = tiEquipmentWrapper.getProcessState();
            String pStateName = persistedProcessState.getStateName();
            DomainObjects.access(() -> {
                _equipment.setProcessStateName(pStateName);
                tiEquipmentWrapper.refreshProcessStateCategory();

                String processStateCategory = tiEquipmentWrapper.getProcessStateCategory();
                tiStatusBlock_processState.setClassName(tiStatusBlock_processState.getState(), processStateCategory.toLowerCase());
            });

            binder.forField(tiStatusBlock_processState.getState()).bind(source -> {
                String processStateCategory = tiEquipmentWrapper.getProcessStateCategory();
                tiStatusBlock_processState.setClassName(tiStatusBlock_processState.getState(), processStateCategory.toLowerCase());

                String processStateName = source.getProcessStateName();

                if (processStateName.isEmpty())
                {
                    processStateName = "-";
                }

                return processStateName;
            }, null);
        }
        if (TiConfig.isStatusBlockEnabled(String.valueOf(TiStatusBlock.State.ACCESS_MODE))) //bind access mode
        {
            String localize = PacAllI18n.localize(getClass(), I18N_ACCESS_MODE_CAPTION);

            if (tiStatusBlock_accessMode == null)
            {
                tiStatusBlock_accessMode = new TiStatusBlock(localize);
                container.add(tiStatusBlock_accessMode);
            }

            binder.forField(tiStatusBlock_accessMode.getState()).bind(source -> {
                String accessMode = tiEquipmentWrapper.getAccessMode();
                tiStatusBlock_accessMode.setClassName(tiStatusBlock_accessMode.getState(), accessMode.toLowerCase());
                return accessMode;
            }, null);
        }
    }

    private FlexBoxLayout createChamberStatusBlock()
    {
        FlexBoxLayout chamberStatusLayout = new FlexBoxLayout();
        chamberStatusLayout.setSpacing(Vertical.XS);
        chamberStatusLayout.setFlexDirection(FlexDirection.COLUMN);
        for (EquipmentSubResource subResource : _equipment.getSubResources())
        {
            TiStatusBlock chamberStatusBlock = new TiStatusBlock(subResource.getId());
            chamberStatusBlock.getElement().setAttribute("theme", "no-padding");
            String resourceState = subResource.getResourceState();
            chamberStatusBlock.getState().setText(resourceState);

            String cssStyle = TiConfig.getTiStatusBlockCssStyle(String.valueOf(TiStatusBlock.State.E10_STATE), resourceState);
            chamberStatusBlock.setClassName(chamberStatusBlock.getState(), cssStyle.toLowerCase());

            chamberStatusLayout.add(chamberStatusBlock);
        }

        return chamberStatusLayout;
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        binder.setBean(null);
        _equipment = null;
    }

    @Override
    public void reset()
    {
        setTitle(TiConfig.getPacService());
    }
}
