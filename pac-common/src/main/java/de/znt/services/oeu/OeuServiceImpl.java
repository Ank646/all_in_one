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

package de.znt.services.oeu;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.kafka.KafkaService;
import de.znt.services.kafka.operation.ProduceMessageResponse;
import de.znt.services.oeu.operation.OeuSendAlarmRequest;
import de.znt.services.oeu.operation.OeuSendAlarmResponse;
import de.znt.services.oeu.operation.OeuSendEventRequest;
import de.znt.services.oeu.operation.OeuSendEventResponse;

import java.util.concurrent.ExecutionException;

public class OeuServiceImpl
    implements OeuService, ExternalService
{
    String       _name;
    KafkaService _kafkaService;

    OeuServiceConfiguration _oeuServiceConfiguration;

    public OeuServiceImpl(String name, KafkaService kafkaService, OeuServiceConfiguration oeuServiceConfiguration)
    {
        _name = name;
        _kafkaService = kafkaService;
        _oeuServiceConfiguration = oeuServiceConfiguration;
    }

    @Override
    public String getName()
    {
        return _name;
    }

    @Override
    public void initialize()
        throws ServiceException
    {
        //        _kafkaService.initialize();
    }

    @Override
    public void terminate()
        throws ServiceException
    {
        //        _kafkaService.terminate();
    }

    @Override
    public void testConnection()
        throws ServiceException
    {
        _kafkaService.testConnection();
    }

    @Override
    public boolean isConnected()
    {
        return _kafkaService.isConnected();
    }

    @Override
    public OeuSendEventResponse sendEvent(String topic, OeuSendEventRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produce = _kafkaService.produce(topic, request);
        String result = produce.toString();

        OeuSendEventResponse oeuSendEventResponse = new OeuSendEventResponse();
        try
        {
            ObjectMapper objectMapper = new ObjectMapper();
            oeuSendEventResponse = objectMapper.readValue(result, OeuSendEventResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            oeuSendEventResponse.setSuccess(false);
        }

        return oeuSendEventResponse;
    }

    @Override
    public OeuSendAlarmResponse sendAlarm(String topic, OeuSendAlarmRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produce = _kafkaService.produce(topic, request);
        String result = produce.toString();

        OeuSendAlarmResponse oeuSendAlarmResponse = new OeuSendAlarmResponse();
        try
        {
            ObjectMapper objectMapper = new ObjectMapper();
            oeuSendAlarmResponse = objectMapper.readValue(result, OeuSendAlarmResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            oeuSendAlarmResponse.setSuccess(false);
        }

        return oeuSendAlarmResponse;
    }
}
