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

package de.znt.pac.uiflow.components.popup;

import de.znt.ZTypes.ZString;

public class PacUIPopup
{

    private ZString popup = new ZString("");

    public PacUIPopup()
    {
    }

    public ZString getPopupModel()
    {
        return popup;
    }

    public void setPopupMessage(String title, String message, MessageType messageType)
    {
        String jsonString = String.format("{\"title\":\"%s\", \"message\":\"%s\", \"messageType\":\"%s\"}", title, message, messageType);
        this.popup.setStringValue(jsonString);
    }

    public String getPopup()
    {
        return this.popup.getStringValue();
    }

    public enum MessageType
    {
        ERROR, WARNING, INFO, SUCCESS
    }
}
