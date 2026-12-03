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

package de.znt.discretemfg.domainobject.TIMSCommand;

import de.znt.discretemfg.domainobject.material.ProcessingData;
import de.znt.discretemfg.domainobject.material.ProcessingDataState;
import de.znt.pac.domainobject.DomainObjectType;
import de.znt.pac.mapping.annotation.Schema;
import de.znt.pac.mapping.annotation.SchemaComponent;

@Schema(id = "DomainObject", component = @SchemaComponent(id = "TIMSCommand", description = "TIMSCommand to store TI command info."))
public class TIMSCommand
    extends ProcessingData
{
    private static final long serialVersionUID = 1L;

    public static final DomainObjectType TYPE = new DomainObjectType("TIMSCommand");

    private static String ATTR_COMMAND = "Command";

    private static String ATTR_IS_COMPLETE = "IsComplete";

    private static String ATTR_START_EPOCH = "StartEpoch";

    private static String ATTR_LOT_ID = "LotId";

    private static String ATTR_EVENT_NAME = "EventName";

    public TIMSCommand(String id)
    {
        super(id, TYPE);
    }

    public TIMSCommand()
    {
        super();
    }

    public void setState(ProcessingDataState state)
    {
        setDOState(state);
    }

    public boolean isState(ProcessingDataState... state)
    {
        return isDOState(state);
    }

    public void setCommand(String command)
    {
        logInfo("setCommand: '" + command);
        getPropertyContainer().setString(ATTR_COMMAND, command);
    }

    public String getCommand()
    {
        return getPropertyContainer().getString(ATTR_COMMAND, "");
    }

    public void setIsCompleteFlag(boolean isComplete)
    {
        logInfo("setIsCommand: '" + isComplete);
        getPropertyContainer().setBoolean(ATTR_IS_COMPLETE, isComplete);
    }

    public boolean getIsCompleteFlag()
    {
        return getPropertyContainer().getBoolean(ATTR_IS_COMPLETE, false);
    }

    public void setStartEpoch(long startEpoch)
    {
        logInfo("setStartEpoch: '" + startEpoch);
        getPropertyContainer().setLong(ATTR_START_EPOCH, startEpoch);
    }

    public Long getStartEpoch()
    {
        return getPropertyContainer().getLong(ATTR_START_EPOCH, null);
    }

    public void setLotId(String lotId)
    {
        logInfo("setLotId: '" + lotId);
        getPropertyContainer().setString(ATTR_LOT_ID, lotId);
    }

    public String getLotId()
    {
        return getPropertyContainer().getString(ATTR_LOT_ID, null);
    }

    public void setEventName(String eventName)
    {
        logInfo("setEventName: '" + eventName);
        getPropertyContainer().setString(ATTR_EVENT_NAME, eventName);
    }

    public String getEventName()
    {
        return getPropertyContainer().getString(ATTR_EVENT_NAME, "");
    }

}
