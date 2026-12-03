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

package de.znt.pac.uiflow.components;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

import de.znt.pac.uiflow.components.dialog.NotificationDialog;

public class ViewUtils
{

    public static void popUpError(String message)
    {
        Notification notification = new Notification();
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
        notification.setText(message);
        notification.setPosition(Notification.Position.MIDDLE);
        notification.setDuration(5000);
        notification.open();
    }

    public static void showSuccess(String message)
    {
        Notification notification = new Notification();
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        notification.setText(message);
        notification.setPosition(Notification.Position.BOTTOM_STRETCH);
        notification.setDuration(2000);
        notification.open();
    }
    
    public static void popUpError(String title, String message)
    {
        NotificationDialog errorDialog = NotificationDialog.createError(title, message);
        errorDialog.open();
        
    }
    
    public static void showSuccess(String title, String message)
    {
        NotificationDialog sucessDialog = NotificationDialog.createSuccess(title, message);
        sucessDialog.open();        
    }
    
    public static void popUpInfo(String message)
    {
        Notification notification = new Notification();
        notification.addThemeVariants(NotificationVariant.LUMO_PRIMARY);
        notification.setText(message);
        notification.setPosition(Notification.Position.BOTTOM_STRETCH);
        notification.setDuration(2000);
        notification.open();
    }
    
    public static void popUpInfo(String title, String message)
    {
        NotificationDialog infoDialog = NotificationDialog.createInfo(title, message);
        infoDialog.open();
        
    }
}

