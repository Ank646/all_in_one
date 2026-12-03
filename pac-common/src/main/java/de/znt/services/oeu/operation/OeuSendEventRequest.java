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

package de.znt.services.oeu.operation;

import de.znt.pac.util.TiUtils;
import de.znt.services.kafka.operation.ProduceMessageRequest;
import de.znt.services.oeu.OeuConstant;

public class OeuSendEventRequest
    extends ProduceMessageRequest
{
    public OeuSendEventRequest()
    {

    }

    public OeuSendEventRequest(String msgType, String machineName, String machineModel, String processState, String prevProcessState, long dateTime)
    {
        setMsgType(msgType);
        setMachine(machineName);
        setMachineModel(machineModel);
        setProcessState(processState);
        setPreviousProcessState(prevProcessState);
        setDate(dateTime);
    }

    public void setMsgType(String msgType)
    {
        getContent().put(OeuConstant.MSG_TYPE, msgType);
    }

    public void setMachine(String machine)
    {
        getContent().put(OeuConstant.MACHINE, machine);
    }

    public void setMachineModel(String machineModel)
    {
        getContent().put(OeuConstant.MACHINE_MODEL, machineModel);
    }

    public void setProcessState(String processState)
    {
        getContent().put(OeuConstant.PROCESS_STATE, processState);
    }

    public void setPreviousProcessState(String prevProcessState)
    {
        getContent().put(OeuConstant.PREV_PROCESS_STATE, prevProcessState);
    }

    public void setDate(long dateTime)
    {
        getContent().put(OeuConstant.DATE, TiUtils.getFormattedDateOEU(dateTime));
    }
}
