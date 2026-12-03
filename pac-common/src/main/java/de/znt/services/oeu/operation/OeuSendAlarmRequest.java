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

public class OeuSendAlarmRequest
    extends ProduceMessageRequest
{
    public OeuSendAlarmRequest()
    {

    }

    public OeuSendAlarmRequest(String msgType, String machine, String machineModel, String type, String alarmId, String alarmText, long prodStateDate, long datetime)
    {
        setMsgType(msgType);
        setMachine(machine);
        setMachineModel(machineModel);
        setType(type);
        setAlarmId(alarmId);
        setAlarmText(alarmText);
        setProdStateDate(prodStateDate);
        setDate(datetime);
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

    public void setType(String type)
    {
        getContent().put(OeuConstant.TYPE, type);
    }

    public void setAlarmId(String alarmId)
    {
        getContent().put(OeuConstant.ALARM_ID, alarmId);
    }

    public void setAlarmText(String alarmText)
    {
        getContent().put(OeuConstant.ALARM_TEXT, alarmText);
    }

    public void setProdStateDate(long prodStateDate)
    {
        getContent().put(OeuConstant.PROD_STATE_DATE, TiUtils.getFormattedDateOEU(prodStateDate));
    }

    public void setDate(long datetime)
    {
        getContent().put(OeuConstant.DATE, TiUtils.getFormattedDateOEU(datetime));
    }
}
