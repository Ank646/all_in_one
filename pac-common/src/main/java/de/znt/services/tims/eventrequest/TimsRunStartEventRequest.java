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
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.pac.TimsConstant;
import de.znt.services.kafka.operation.ProduceMessageRequest;
import de.znt.services.tims.schema.MachineRun;

import java.util.LinkedHashMap;

@JsonPropertyOrder({"@type", "machineRun"})
public class TimsRunStartEventRequest
    extends ProduceMessageRequest
{

    public static final String RUN_START_EVENT = "RunStartEvent";
    public static final String TYPE            = "@type";

    public TimsRunStartEventRequest(MachineRun machineRun)//, MachineBatch machineBatch)
    {
        super();
        try
        {
            setType(RUN_START_EVENT);

            ObjectMapper objectMapper = new ObjectMapper();
            String machineRunDataStringJson = objectMapper.writeValueAsString(machineRun);

            LinkedHashMap<String, Object> jsonMap = objectMapper.readValue(machineRunDataStringJson, new TypeReference<LinkedHashMap<String, Object>>()
            {
            });

            setMachineRun(jsonMap);
        }
        catch (JsonProcessingException e)
        {
            throw new RuntimeException(e);
        }
    }

    public void setMachineRun(LinkedHashMap machineRun)
    {
        getContent().put(TimsConstant.MACHINE_RUN, machineRun);
    }

    public void setType(String type)
    {
        getContent().put(TYPE, type);
    }
}
