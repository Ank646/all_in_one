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

package de.znt.pac.domainobject.wrapper;

import de.znt.discretemfg.domainobject.resource.Resource;
import de.znt.oistarter.logging.Log;
import de.znt.oistarter.logging.LogFactory;

public class TiEquipmentResourceWrapper
{
    private static Log      _logger = LogFactory.getLog(TiEquipmentResourceWrapper.class);
    private        Resource _equipmentResource;

    public static final String SYSTEM_ID                        = "SystemId";
    public static final String EQUIPMENT_PORT_TRANSFER_STATE    = "PortTransferState";
    public static final String EQUIPMENT_PORT_ASSOCIATION_STATE = "PortAssociationState";
    public static final String EQUIPMENT_PORT_RESERVATION_STATE = "PortReservationState";
    public static final String ACCESS_MODE                      = "AccessMode";
    public static final String AVAILABILITY                     = "Availability";
    public static final String EQP_AVAILABILITY                 = "EqpAvailability";

    public TiEquipmentResourceWrapper(Resource equipmentPortResource)
    {
        _equipmentResource = equipmentPortResource;
    }

    private void setStringProperty(String key, String value)
    {
        if (value == null)
        {
            _logger.warn("WARNING: [" + _equipmentResource.getId() + "]: Set string property key '" + key + "' value is null");
            value = "";
        }
        else
        {
            _logger.info("[" + _equipmentResource.getId() + "]: Set string property key '" + key + "' value to '" + value + "'");
        }
        _equipmentResource.getPropertyContainer().setString(key, value);
    }

    private String getStringProperty(String key, String defaultValue)
    {
        return _equipmentResource.getPropertyContainer().getString(key, defaultValue);
    }

    private void setStringArrayProperty(String key, String[] value)
    {
        _logger.info("[" + _equipmentResource.getId() + "]: Set string array property key '" + key + "' value to '" + value + "'");
        _equipmentResource.getPropertyContainer().setStringArray(key, value);
    }

    private String[] getStringArrayProperty(String key, String[] defaultValue)
    {
        return _equipmentResource.getPropertyContainer().getStringArray(key, defaultValue);
    }

    private void setIntegerProperty(String key, int value)
    {
        _logger.info("[" + _equipmentResource.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipmentResource.getPropertyContainer().setInteger(key, value);
    }

    private int getIntegerProperty(String key, int defaultValue)
    {
        return _equipmentResource.getPropertyContainer().getInteger(key, defaultValue);
    }

    private void setLongProperty(String key, long value)
    {
        _logger.info("[" + _equipmentResource.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipmentResource.getPropertyContainer().setLong(key, value);
    }

    private Long getLongProperty(String key, Long defaultValue)
    {
        return _equipmentResource.getPropertyContainer().getLong(key, defaultValue);
    }

    private void setBooleanProperty(String key, boolean value)
    {
        _logger.info("[" + _equipmentResource.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipmentResource.getPropertyContainer().setBoolean(key, value);
    }

    private boolean getBooleanProperty(String key, boolean defaultValue)
    {
        return _equipmentResource.getPropertyContainer().getBoolean(key, defaultValue);
    }

    /**
     * Retrieves the port transfer state.
     *
     * @return The port transfer state as a string. Returns an empty string if not set.
     */
    public String getPortTransferState()
    {
        return getStringProperty(EQUIPMENT_PORT_TRANSFER_STATE, "");
    }

    /**
     * Sets the port transfer state.
     *
     * @param portTransferState The new port transfer state to set.
     */
    public void setPortTransferState(String portTransferState)
    {
        setStringProperty(EQUIPMENT_PORT_TRANSFER_STATE, portTransferState);
    }

    /**
     * Retrieves the port association state.
     *
     * @return The port association state as a string. Returns an empty string if not set.
     */
    public String getPortAssociationState()
    {
        return getStringProperty(EQUIPMENT_PORT_ASSOCIATION_STATE, "");
    }

    /**
     * Sets the port association state.
     *
     * @param portAssociationState The new port association state to set.
     */
    public void setPortAssociationState(String portAssociationState)
    {
        setStringProperty(EQUIPMENT_PORT_ASSOCIATION_STATE, portAssociationState);
    }

    /**
     * Retrieves the port reservation state.
     *
     * @return The port reservation state as a string. Returns an empty string if not set.
     */
    public String getPortReservationState()
    {
        return getStringProperty(EQUIPMENT_PORT_RESERVATION_STATE, "");
    }

    /**
     * Sets the port reservation state.
     *
     * @param portReservationState The new port reservation state to set.
     */
    public void setPortReservationState(String portReservationState)
    {
        setStringProperty(EQUIPMENT_PORT_RESERVATION_STATE, portReservationState);
    }

    /**
     * Retrieves the access mode.
     *
     * @return The access mode as a string. Returns an empty string if not set.
     */
    public String getAccessMode()
    {
        return getStringProperty(ACCESS_MODE, "");
    }

    /**
     * Sets the access mode.
     *
     * @param accessMode The new access mode to set.
     */
    public void setAccessMode(String accessMode)
    {
        setStringProperty(ACCESS_MODE, accessMode);
    }

    /**
     * Sets the availability status.
     *
     * @param availability {@code true} if available, {@code false} otherwise.
     */
    public void setAvailability(boolean availability)
    {
        setBooleanProperty(AVAILABILITY, availability);
    }

    /**
     * Checks whether the system is available.
     *
     * @return {@code true} if available, {@code false} otherwise.
     */
    public boolean isAvailable()
    {
        return getBooleanProperty(AVAILABILITY, false);
    }

    /**
     * Sets the system ID.
     *
     * @param systemId The system ID to set.
     */
    public void setSystemId(String systemId)
    {
        setStringProperty(SYSTEM_ID, systemId);
    }

    /**
     * Retrieves the system ID.
     *
     * @return The system ID as a string. Returns an empty string if not set.
     */
    public String getSystemId()
    {
        return getStringProperty(SYSTEM_ID, "");
    }

    /**
     * Sets the equipment availability status.
     *
     * @param eqpAvailability {@code true} if the equipment is available, {@code false} otherwise.
     */
    public void setEqpAvailability(boolean eqpAvailability)
    {
        setBooleanProperty(EQP_AVAILABILITY, eqpAvailability);
    }

    /**
     * Checks whether the equipment is available.
     *
     * @return {@code true} if the equipment is available, {@code false} otherwise.
     */
    public boolean isEqpAvailability()
    {
        return getBooleanProperty(EQP_AVAILABILITY, isAvailable());
    }
}


