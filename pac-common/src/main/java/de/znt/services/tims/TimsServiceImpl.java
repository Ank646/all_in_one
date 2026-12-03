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

package de.znt.services.tims;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.kafka.KafkaService;
import de.znt.services.kafka.operation.ProduceMessageResponse;
import de.znt.services.tims.eventrequest.*;

import java.util.concurrent.ExecutionException;

public class TimsServiceImpl
    implements TimsService, ExternalService
{
    String                   _name;
    KafkaService             _kafkaService;
    TimsServiceConfiguration _timsServiceConfiguration;

    public TimsServiceImpl(String name, KafkaService kafkaService, TimsServiceConfiguration timsServiceConfiguration)
    {
        _name = name;
        _kafkaService = kafkaService;
        _timsServiceConfiguration = timsServiceConfiguration;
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
    public TimsSendEventResponse sendEvent(String topic, TimsSendEventRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produceMessageResponse = _kafkaService.produce(topic, request);
        String result = produceMessageResponse.toString();
        TimsSendEventResponse timsSendEventResponse = new TimsSendEventResponse();
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            timsSendEventResponse = objectMapper.readValue(result, TimsSendEventResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            timsSendEventResponse.setSuccess(false);
        }
        return timsSendEventResponse;
    }

    @Override
    public TimsSendEventResponse sendBatchLoadEvent(String topic, TimsBatchLoadEventRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produceMessageResponse = _kafkaService.produce(topic, request);
        String result = produceMessageResponse.toString();
        TimsSendEventResponse timsSendEventResponse = new TimsSendEventResponse();
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            timsSendEventResponse = objectMapper.readValue(result, TimsSendEventResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            timsSendEventResponse.setSuccess(false);
        }
        return timsSendEventResponse;
    }

    @Override
    public TimsSendEventResponse sendRunStartEvent(String topic, TimsRunStartEventRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produceMessageResponse = _kafkaService.produce(topic, request);
        String result = produceMessageResponse.toString();
        TimsSendEventResponse timsSendEventResponse = new TimsSendEventResponse();
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            timsSendEventResponse = objectMapper.readValue(result, TimsSendEventResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            timsSendEventResponse.setSuccess(false);
        }
        return timsSendEventResponse;
    }

    @Override
    public TimsSendEventResponse sendTraceDataEvent(String topic, TimsTraceDataEventRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produceMessageResponse = _kafkaService.produce(topic, request);
        String result = produceMessageResponse.toString();
        TimsSendEventResponse timsSendEventResponse = new TimsSendEventResponse();
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            timsSendEventResponse = objectMapper.readValue(result, TimsSendEventResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            timsSendEventResponse.setSuccess(false);
        }
        return timsSendEventResponse;
    }

    @Override
    public TimsSendEventResponse sendRunEndEvent(String topic, TimsRunEndEventRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produceMessageResponse = _kafkaService.produce(topic, request);
        String result = produceMessageResponse.toString();
        TimsSendEventResponse timsSendEventResponse = new TimsSendEventResponse();
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            timsSendEventResponse = objectMapper.readValue(result, TimsSendEventResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            timsSendEventResponse.setSuccess(false);
        }
        return timsSendEventResponse;
    }

    @Override
    public TimsSendEventResponse sendUnloadBatchEvent(String topic, TimsBatchUnloadEventRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produceMessageResponse = _kafkaService.produce(topic, request);
        String result = produceMessageResponse.toString();
        TimsSendEventResponse timsSendEventResponse = new TimsSendEventResponse();
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            timsSendEventResponse = objectMapper.readValue(result, TimsSendEventResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            timsSendEventResponse.setSuccess(false);
        }
        return timsSendEventResponse;
    }

    @Override
    public TimsSendAlarmResponse sendAlarm(String topic, TimsMachineAlarmRequest request)
        throws ExecutionException, InterruptedException
    {
        ProduceMessageResponse produceMessageResponse = _kafkaService.produce(topic, request);
        String result = produceMessageResponse.toString();
        TimsSendAlarmResponse timsSendAlarmResponse = new TimsSendAlarmResponse();
        ObjectMapper objectMapper = new ObjectMapper();
        try
        {
            timsSendAlarmResponse = objectMapper.readValue(result, TimsSendAlarmResponse.class);
        }
        catch (JsonProcessingException e)
        {
            e.printStackTrace();
            timsSendAlarmResponse.setSuccess(false);
        }
        return timsSendAlarmResponse;
    }
}
