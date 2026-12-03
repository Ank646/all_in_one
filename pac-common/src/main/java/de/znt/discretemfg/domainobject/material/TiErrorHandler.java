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

package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;

public class TiErrorHandler
    extends DomainObjectImpl
{
    public static final DomainObjectType TYPE = new DomainObjectType("ErrorHandler");

    public static final String DESCRIPTION = "Description";

    public static final String EXCEPTION_ACTION_MES_TRACK_OUT_ZERO    = "TrackOutZero";
    public static final String EXCEPTION_ACTION_MES_LOT_HOLD          = "LotHold";
    public static final String EXCEPTION_ACTION_MES_EQUIPMENT_STATE   = "EquipmentState";
    public static final String EXCEPTION_ACTION_EQ_CARRIER_ACTION     = "CarrierAction";
    public static final String EXCEPTION_ACTION_EQ_PROCESS_JOB_ACTION = "ProcessJobAction";
    public static final String EXCEPTION_ACTION_EQ_STOP_EQUIPMENT     = "StopEquipment";
    public static final String EXCEPTION_ACTION_EQ_TERMINAL_MESSAGE   = "TerminalMessage";
    public static final String EXCEPTION_ACTION_SEND_EMAIL            = "SendEmail";

    /**
     * Default constructor.
     */
    public TiErrorHandler()
    {
    }

    /**
     * Constructs a new {@code TiErrorHandler} with the given ID.
     *
     * @param id The identifier for the error handler.
     */
    public TiErrorHandler(String id)
    {
        super(id, TYPE);
    }

    /**
     * Sets the description for the error handler.
     *
     * @param description The description text. If {@code null}, it will be stored as an empty string.
     */
    public void setDescription(String description)
    {
        setStringProperty(DESCRIPTION, description);
    }

    /**
     * Sets a string property with logging. Null values are replaced with an empty string.
     *
     * @param propertyKey   The property key.
     * @param propertyValue The property value.
     */
    private void setStringProperty(String propertyKey, String propertyValue)
    {
        if (propertyValue == null)
        {
            logWarn("WARNING: [" + getId() + "]: Set string property key '" + propertyKey + "' propertyValue is null");
            propertyValue = "";
        }
        else
        {
            logInfo("[" + getId() + "]: Set string property key '" + propertyKey + "' propertyValue to '" + propertyValue + "'");
        }
        getPropertyContainer().setString(propertyKey, propertyValue);
    }

    /**
     * Retrieves the description of the error handler.
     *
     * @return The description string, or an empty string if not set.
     */
    public String getDescription()
    {
        return getStringProperty(DESCRIPTION);
    }

    /**
     * Retrieves a string property from the internal property container.
     *
     * @param propertyKey The property key to look up.
     * @return The property value, or an empty string if not found.
     */
    private String getStringProperty(String propertyKey)
    {
        return getPropertyContainer().getString(propertyKey, "");
    }
}
