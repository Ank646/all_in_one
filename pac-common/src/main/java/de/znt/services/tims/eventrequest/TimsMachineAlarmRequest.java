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

package de.znt.services.tims.eventrequest;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import de.znt.services.kafka.operation.ProduceMessageRequest;

@JsonPropertyOrder({"@type", "machineId", "epoch", "id", "text", "code"})
public class TimsMachineAlarmRequest
    extends ProduceMessageRequest
{
    public static final String MACHINE_ALARM_EVENT = "MachineAlarm";
    public static final String TYPE             = "@type";

    public TimsMachineAlarmRequest()
    {
        setType(MACHINE_ALARM_EVENT);
    }

    public void setType(String type)
    {
        getContent().put(TYPE, type);
    }

    public void setMachineId(String machineId) {
        getContent().put("machineId", machineId);
    }

    public void setEpoch(Long epoch) {
        getContent().put("epoch", epoch);
    }

    public void setId(Long id) {
        getContent().put("id", id);
    }

    public void setText(String text) {
        getContent().put("text", text);
    }

    public void setCode(Long code) {
        getContent().put("code", code);
    }
}