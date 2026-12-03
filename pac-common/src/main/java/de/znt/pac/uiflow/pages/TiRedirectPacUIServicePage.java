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
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import de.znt.discretemfg.domainobject.job.ProcessJobManager;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.uiflow.DiscreteMfgUIModel;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.binding.DomainObjectBinder;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.registration.VaadinUserInterfaceRegistration;
import de.znt.pac.uiflow.util.size.Left;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.util.error.ErrorManager;

import java.util.HashMap;
import java.util.Map;

/**
 * A page example including different components. Those components show various ways of data-binding,
 * how to fire a deo trigger via the UI, layout and style examples.
 * Navigation item is a custom annotation, defining an icon and a localized title.
 */
@NavigationItem(icon = VaadinIcon.PACKAGE, title = "Redirect PAC UI Service")
@Route(value = "redirectPacUIServicePage", layout = TiNavigationLayout.class, registerAtStartup = false)
@CssImport(value = "./styles/template.css")
public class TiRedirectPacUIServicePage
    extends TiViewFrame
    implements TiPageSessionCleanupMixin
{
    public static final String DEO_TRIGGER_PROVIDER = "GUI";

    public static final  String DEO_TRIGGER_CATEGORY        = "Utility";
    private static final String DEO_TRIGGER_REDIRECT_PAC_UI = "RedirectPacUI";
    private static final String DEO_PARAMETER_EQUIPMENT_ID  = "EquipmentId";

    private       TextField                   _equipmentIdField;
    private       DiscreteMfgUIModel          model;
    private       DomainObjectBinder<Equipment> binder;
    private final String                      CLASS_NAME = "redirectPacUIServicePage";

    private ProcessJobManager processJobManager;

    private long lastKeystrokeTime = 0;
    private String previousValue = "";
    private static final int SCAN_THRESHOLD_MS = 500;
    private static final int MIN_SCAN_LENGTH = 5;

    /**
     * Default constructor for Vaadin Spring initialization.
     */
    public TiRedirectPacUIServicePage()
    {
        this(VaadinUserInterfaceRegistration.getUserInterfaceModel(DiscreteMfgUIModel.class));
    }

    /**
     * Constructor with model as argument. Can be used in other components with a different model or tests with a mocked model.
     * Creates the content and sets it as the page's view content.
     *
     * @param model the UImodel
     */
    public TiRedirectPacUIServicePage(DiscreteMfgUIModel model)
    {
        this.model = model;
        processJobManager = model.getDeoManager().getGlobalBindingParameter(ProcessJobManager.class);
        setId(CLASS_NAME);
        setViewContent(createContent());
        //        setViewContent(createContent());
    }

    /**
     * Creates the initial FlexBoxLayout "content" and executes all methods that create the page's components.
     *
     * @return content
     */
    private Component createContent()
    {
        _equipmentIdField = new TextField("Scan Equipment-ID:");
        _equipmentIdField.setValueChangeMode(ValueChangeMode.EAGER);
        _equipmentIdField.setValueChangeTimeout(50);
        _equipmentIdField.setClearButtonVisible(true);
        _equipmentIdField.setAutoselect(true);
        _equipmentIdField.setAutofocus(true);
        _equipmentIdField.getElement().setAttribute("title", "Typing is not allowed");

        _equipmentIdField.addValueChangeListener(event -> {
            if (!event.isFromClient())
            {
                return;
            }

            String currentValue = event.getValue();
            long currentTime = System.currentTimeMillis();
            int charsAdded = currentValue.length() - previousValue.length();
            long timeSinceLastChange = lastKeystrokeTime == 0 ? 0 : currentTime - lastKeystrokeTime;

            // Check for paste on first input (empty field suddenly has 5+ chars) - process immediately
            if (lastKeystrokeTime == 0 && currentValue.length() >= MIN_SCAN_LENGTH)
            {
                lastKeystrokeTime = currentTime;
                previousValue = currentValue;
                processEquipmentId(currentValue);
                return;
            }

            if (lastKeystrokeTime == 0)
            {
                lastKeystrokeTime = currentTime;
                previousValue = currentValue;
                return;
            }

            InputMethod method = detectInputMethod(currentValue, charsAdded, timeSinceLastChange);

            switch (method)
            {
                case MANUAL_TYPING:
                    _equipmentIdField.setValue("");
                    lastKeystrokeTime = 0;
                    previousValue = "";
                    showBlockedMessage();
                    break;

                case PASTE:
                    lastKeystrokeTime = currentTime;
                    previousValue = currentValue;
                    processEquipmentId(currentValue);
                    break;

                case SCANNER:
                    lastKeystrokeTime = currentTime;
                    previousValue = currentValue;
                    break;

                default:
                    lastKeystrokeTime = currentTime;
                    previousValue = currentValue;
            }
        });

        _equipmentIdField.addKeyDownListener(Key.ENTER, event -> {
            String equipmentId = _equipmentIdField.getValue().trim();
            if (!equipmentId.isEmpty())
            {
                processEquipmentId(equipmentId);
            }
        });

        _equipmentIdField.addKeyDownListener(Key.TAB, event -> {
            String equipmentId = _equipmentIdField.getValue().trim();
            if (!equipmentId.isEmpty())
            {
                processEquipmentId(equipmentId);
            }
        });

        FlexBoxLayout content = new FlexBoxLayout();
        content.setFlexDirection(FlexLayout.FlexDirection.ROW);
        content.setPadding(Left.M, Right.M);
        content.add(_equipmentIdField);
        return content;
    }

    private InputMethod detectInputMethod(String currentValue, int charsAdded, long timeSinceLastChange)
    {
        if (charsAdded >= 4)
        {
            return InputMethod.PASTE;
        }

        if (charsAdded >= 2 && timeSinceLastChange < SCAN_THRESHOLD_MS)
        {
            return InputMethod.SCANNER;
        }

        if (charsAdded == 1 && timeSinceLastChange > 100)
        {
            return InputMethod.MANUAL_TYPING;
        }

        return InputMethod.UNKNOWN;
    }

    private void processEquipmentId(String equipmentId)
    {
        lastKeystrokeTime = 0;
        previousValue = "";
        _equipmentIdField.clear();
        redirectPacUi(equipmentId);
    }

    private void showBlockedMessage()
    {
        NotificationDialog.createError(
            "Manual Input Not Allowed",
            "Please use a scanner to enter equipment ID"
        ).open();
    }

    @DeoTrigger(provider = DEO_TRIGGER_PROVIDER, category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_REDIRECT_PAC_UI, input = {@DeoParameter(id = DEO_PARAMETER_EQUIPMENT_ID, type = String.class)})
    public void redirectPacUi(String equipmentId)
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_EQUIPMENT_ID, equipmentId);
        try
        {
            getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_REDIRECT_PAC_UI, bindingMap);
        }
        catch (DeoExecutionException e)
        {
            ErrorManager.handleError(e, this);
            NotificationDialog.createError("Redirect PAC UI unsuccessful", "PAC instance '" + equipmentId + "' not found in PAC-OM").open();
        }
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.TIREDIRECTPACUISERVICEPAGE_REDIRECTPACUI_LABEL);
    }

    private enum InputMethod
    {
        PASTE, SCANNER, MANUAL_TYPING, UNKNOWN
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
