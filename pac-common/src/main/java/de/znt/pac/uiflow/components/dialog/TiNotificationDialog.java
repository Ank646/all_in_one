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

package de.znt.pac.uiflow.components.dialog;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import de.znt.pac.uiflow.util.LumoStyles;

public class TiNotificationDialog
    extends NotificationDialog
{

    private static       Button ok;
    private static final String CLASS_NAME = "confirm-dialog";

    public TiNotificationDialog(String title, String text, VaadinIcon icon)
    {
        super(title, text, icon);
        initButton();
        // Vaadin Dialog stays attached to the UI tree after close(); without
        // explicit removal each popup leaks (~22/UI observed). Detach from
        // the UI tree once the dialog closes so it becomes GC-eligible.
        addOpenedChangeListener(e -> {
            if (!e.isOpened())
            {
                try
                {
                    getElement().removeFromParent();
                }
                catch (Exception ignored)
                {
                }
            }
        });
    }

    public static TiNotificationDialog createErrorWithHtml(String title, String text)
    {
        TiNotificationDialog confirmationDialog = new TiNotificationDialog(title, "", VaadinIcon.CLOSE);
        confirmationDialog.getIconBox().addClassName(CLASS_NAME + "__error");
        confirmationDialog.getText().getElement().setProperty("innerHTML", text);
        ok.addClassName("confirm-dialog__button-error");
        return confirmationDialog;
    }

    /**
     * Creates a notification with an "success" style
     *
     * @param title of the notification
     * @param text  of the notification
     * @return the created dialog
     */
    public static TiNotificationDialog createSuccessWithHtml(String title, String text)
    {
        TiNotificationDialog confirmationDialog = new TiNotificationDialog(title, "", VaadinIcon.CHECK);
        confirmationDialog.getIconBox().addClassName(CLASS_NAME + "__success");
        confirmationDialog.getText().getElement().setProperty("innerHTML", text);
        ok.addClassName(CLASS_NAME + "__button-success");
        return confirmationDialog;
    }

    /**
     * Creates a notification with an "warn" style
     *
     * @param title of the notification
     * @param text  of the notification
     * @return the created dialog
     */
    public static TiNotificationDialog createWarnWithHtml(String title, String text)
    {
        TiNotificationDialog confirmationDialog = new TiNotificationDialog(title, "", VaadinIcon.EXCLAMATION);
        confirmationDialog.getIconBox().addClassName(CLASS_NAME + "__warn");
        confirmationDialog.getText().getElement().setProperty("innerHTML", text);
        ok.addClassName(CLASS_NAME + "__button-warn");
        return confirmationDialog;
    }

    /**
     * Creates a notification with an "info" style
     *
     * @param title of the notification
     * @param text  of the notification
     * @return the created dialog
     */
    public static TiNotificationDialog createInfoWithHtml(String title, String text)
    {
        TiNotificationDialog confirmationDialog = new TiNotificationDialog(title, "", VaadinIcon.INFO);
        confirmationDialog.getIconBox().addClassName(CLASS_NAME + "__info");
        confirmationDialog.getText().getElement().setProperty("innerHTML", text);
        ok.addClassName(CLASS_NAME + "__button-info");
        return confirmationDialog;
    }

    private void initButton()
    {
        getButtonLayout().removeAll();
        
        ok = new Button("Confirm", event -> close());
        ok.addClassName(CLASS_NAME + "__button-ok");
        ok.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        getButtonLayout().add(ok);
        getButtonLayout().getElement().getStyle().set("background-color", LumoStyles.Color.Shade._5);
    }

    /**
     * @return ok
     */
    public Button getOk()
    {
        return ok;
    }
}
