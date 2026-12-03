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

import de.znt.pac.deo.RequiresDeoEventDispatcher;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.services.base.ExternalService;
import de.znt.services.base.HasSubjects;
import de.znt.services.base.ServiceException;
import de.znt.services.base.Subject;
import de.znt.services.kafka.KafkaConsumerSubject;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.*;

public class KafkaConsumerServiceImpl
        implements KafkaConsumerService, ExternalService, HasSubjects, RequiresDeoEventDispatcher
{

    private static final Log _logger = LogFactory.getLog(KafkaDataStreamServiceImpl.class);
    private final String _name;
    private final String _clientId;
    private DeoEventDispatcher _eventDispatcher;
    private String _bootstrapServers;
    KafkaConsumer<String, String> _kafkaConsumer = null;
    private String[] _topics;
    private String _keyDeserializer;
    private String _valueDeserializer;
    private String _groupId;
    private boolean _connected = false;
    private String _autoCommitIntervalMs;
    private final List<Subject> _subjectList = new ArrayList<>();
    private long _pollDurationMs;

    public KafkaConsumerServiceImpl(String name)
    {
        _name = name;
        try
        {
            _clientId = InetAddress.getLocalHost().getHostName();
            //_subjectList.add(new KafkaConsumerSubject(this));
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

    public void setKeyDeserializer(String keyDeserializer) { _keyDeserializer = keyDeserializer; }

    public void setValueDeserializer(String valueDeserializer)
    {
        _valueDeserializer = valueDeserializer;
    }

    public void setGroupId(String groupId)
    {
        _groupId = groupId;
    }

    public void setTopics(String[] topics) { _topics = topics; }
    public void setAutoCommitIntervalMs(String autoCommitIntervalMs) { _autoCommitIntervalMs = autoCommitIntervalMs; }
    public void setPollDurationMs(long pollDurationMs)
    {
        _pollDurationMs = pollDurationMs;
    }
    public long getPollDurationMs()
    {
        return _pollDurationMs;
    }
    public KafkaConsumer<String, String> getKafkaConsumer()
    {
        return _kafkaConsumer;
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
        config.setProperty("bootstrap.servers", _bootstrapServers);
        config.setProperty("group.id", _groupId);
        config.setProperty("enable.auto.commit", "true");
        config.setProperty("auto.commit.interval.ms", _autoCommitIntervalMs);
        config.setProperty("key.deserializer", _keyDeserializer);
        config.setProperty("value.deserializer", _valueDeserializer);
        _kafkaConsumer = new KafkaConsumer<>(config);
        subcribe();
    }

    public void subcribe()
    {
        try
        {
            _kafkaConsumer.subscribe(Arrays.asList(_topics));
            _connected = true;
        }
        catch(Exception e)
        {
            try
            {
                terminate();
            } catch (ServiceException ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    @Override
    public void terminate() throws ServiceException
    {
        _connected = false;
//        _kafkaConsumer.unsubscribe();
//        _kafkaConsumer.close();
        _kafkaConsumer = null;
    }

    @Override
    public void testConnection() throws ServiceException
    {
            terminate();
            initialize();
    }

    @Override
    public boolean isConnected()
    {
        return _connected;
    }

    @Override
    public List<Subject> getSubjectList()
    {
        return _subjectList;
    }

    @Override
    public void setDeoEventDispatcher(DeoEventDispatcher dispatcher)
    {
        _eventDispatcher = dispatcher;
    }

    @DeoTrigger(id = KafkaConsumerSubject.DEO_TRIGGER_SUBSCRIBE_DATA, category = KafkaConsumerSubject.DEO_TRIGGER_CATEGORY, input = {@DeoParameter(id = KafkaConsumerSubject.BINDING_PARAMETER_CONSUMER_RECORD, type = ConsumerRecord.class)})
    public void subcribeDataTrigger(ConsumerRecord<String, String> record)
    {
        try
        {
            Map<String, Object> parameters = new HashMap<>();
            parameters.put(KafkaConsumerSubject.BINDING_PARAMETER_CONSUMER_RECORD, record);
            _eventDispatcher.notifyEvent(_name, KafkaConsumerSubject.DEO_TRIGGER_CATEGORY, KafkaConsumerSubject.DEO_TRIGGER_SUBSCRIBE_DATA, parameters);
        }
        catch (DeoExecutionException e)
        {
            throw new RuntimeException(e);
        }
    }
}
