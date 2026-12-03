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

package de.znt.services.kafka.archive;

import de.znt.pac.KafkaConstant;
import de.znt.pac.util.TiUtils;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.kafka.operation.ProduceMessageRequest;
import de.znt.services.kafka.operation.ProduceMessageResponse;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.json.JSONObject;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

public class KafkaDataStreamServiceImpl
    implements KafkaDataStreamService, ExternalService
{
    private static final Log _logger = LogFactory.getLog(KafkaDataStreamServiceImpl.class);
    private final String _name;
    private final String _clientId;
    private String _bootstrapServers;
    KafkaProducer<String, String> _kafkaProducer = null;
    private String _keySerializer;
    private String _valueSerializer;
    private boolean _connected = false;

    public KafkaDataStreamServiceImpl(String name)
    {
        _name = name;
        try
        {
            _clientId = InetAddress.getLocalHost().getHostName();
        }
        catch (UnknownHostException e)
        {
            throw new RuntimeException(e);
        }
    }

    public void setBootstrapServers(String bootstrapServers)
    {
        _bootstrapServers = bootstrapServers;
    }

    public void setKeySerializer(String keySerializer)
    {
        _keySerializer = keySerializer;
    }

    public void setValueSerializer(String valueSerializer)
    {
        _valueSerializer = valueSerializer;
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
        Properties config = new Properties();
        config.put(KafkaConstant.CLIENT_ID, _clientId);
        config.put(KafkaConstant.BOOTSTRAP_SERVERS, _bootstrapServers);
        config.put(KafkaConstant.KEY_SERIALIZER, _keySerializer);
        config.put(KafkaConstant.VALUE_SERIALIZER, _valueSerializer);
        config.put(KafkaConstant.ACKS, "all");

        _kafkaProducer = new KafkaProducer<>(config);

        sendPingTest();
    }

    private void sendPingTest()
    {
        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put(KafkaConstant.COMMAND, "pingTest");
        send("testConnection", _clientId, getJsonContent(hashMap));
    }

    private String getJsonContent(HashMap<String, Object> map)
    {
        JSONObject jsonObject = new JSONObject();
        long currentTimeMillis = System.currentTimeMillis();
        jsonObject.put(KafkaConstant.EXECUTION_TIME_IN_LONG, currentTimeMillis);
        jsonObject.put(KafkaConstant.FORMATTED_EXECUTION_TIME, TiUtils.getFormattedDate(currentTimeMillis));
        jsonObject.put(KafkaConstant.CLIENT_ID, _clientId);

        for (Map.Entry<String, Object> entry : map.entrySet())
        {
            String key = entry.getKey();
            Object value = entry.getValue();
            jsonObject.put(key, value);
        }

        return jsonObject.toString();
    }

    public Future<RecordMetadata> send(String topic, String key, String value)
    {
        final ProducerRecord<String, String> record = new ProducerRecord<>(topic, key, value);
        Future<RecordMetadata> recordMetadataFuture = _kafkaProducer.send(record, (recordMetadata, e) -> {
            if (e != null)
            {
                try
                {
                    terminate();
                }
                catch (ServiceException ex)
                {
                    throw new RuntimeException(ex);
                }
            }
            else
            {
                _connected = true;
            }
        });

        return recordMetadataFuture;
    }

    @Override
    public void terminate()
        throws ServiceException
    {
        _connected = false;
        _kafkaProducer.close();
        _kafkaProducer = null;
    }

    @Override
    public void testConnection()
        throws ServiceException
    {
        if (isConnected())
        {
            sendPingTest();
        }
        else
        {
            terminate();
            initialize();
        }
    }

    @Override
    public boolean isConnected()
    {
        return _connected;
    }

    @Override
    public ProduceMessageResponse stream(ProduceMessageRequest request)
    {
        return null;
    }

    @Override
    public void consume(boolean isResponseRequired)
    {

    }

    @Override
    public ProduceMessageResponse produce(String topic, ProduceMessageRequest request)
        throws ExecutionException, InterruptedException
    {
        HashMap<String, Object> content = request.getContent();
        String jsonContent = getJsonContent(content);
        logDebug("topic:" + topic + " - " + jsonContent);
        Future<RecordMetadata> recordMetadataFuture = send(topic, _clientId, jsonContent);
        RecordMetadata recordMetadata = recordMetadataFuture.get();
        ProduceMessageResponse produceMessageResponse = new ProduceMessageResponse();
        if (recordMetadata.hasTimestamp())
        {
            produceMessageResponse.setSuccess(true);
        }
        else
        {
            produceMessageResponse.setSuccess(false);
        }
        return produceMessageResponse;
    }

    private void logInfo(String logMessage)
    {
        _logger.info(logMessage);
    }

    private void logDebug(String logMessage)
    {
        _logger.debug(logMessage);
    }

    private void logWarn(String logMessage)
    {
        _logger.warn(logMessage);
    }

    private void logError(String logMessage)
    {
        _logger.error(logMessage);
    }

    private void logFatal(String logMessage)
    {
        _logger.fatal(logMessage);
    }

    private void logTrace(String logMessage)
    {
        _logger.trace(logMessage);
    }
}
