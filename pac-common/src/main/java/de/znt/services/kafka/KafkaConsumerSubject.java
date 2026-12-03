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

package de.znt.services.kafka;

import de.znt.pac.KafkaConstant;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.BindingParameter;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.trigger.DeoTriggerDescriptor;
import de.znt.services.base.ServiceException;
import de.znt.services.base.Subject;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.apache.kafka.common.errors.WakeupException;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@DeoProvider(icon = "images/eclipse/16x16/loop_obj.gif", sortSequence = 1,
    categories = {@DeoCategory(id = KafkaConsumerSubject.DEO_TRIGGER_CATEGORY)})
public class KafkaConsumerSubject
    implements Subject, DeoTriggerDescriptor, Runnable
{
    public static final String DEO_TRIGGER_CATEGORY              = "Consumer";
    public static final String DEO_TRIGGER_SUBSCRIBE_DATA        = "SubscribeData";
    public static final String BINDING_PARAMETER_CONSUMER_RECORD = "ConsumerRecord";

    private KafkaServiceImpl _service;
    private String           _topic;

    protected final Log _logger = LogFactory.getLog(this.getClass());

    private volatile boolean running = true;

    private KafkaConsumer<String, String> kafkaConsumer;
    private final ExecutorService _workerPool;
    public KafkaConsumerSubject(String topic)
    {
        _topic = topic;
        //This created a single tread on data processing, more thread will concurrent data processing
        _workerPool = Executors.newFixedThreadPool(1);
    }

    public void init()
    {
        try
        {
            boolean isolateGroupFlag = false;
            String[] isolateGroupId = TiConfig.getStringProperty("Kafka.Subject.Topic.Isolate.GroupId","").split(",");
            if (isolateGroupId.length > 0)
            {
                for (String topic : isolateGroupId) {
                    if (topic.equals(_topic))
                    {
                        isolateGroupFlag = true;
                        break;
                    }
                }
            }
            if (isolateGroupFlag)
            {
                Properties prop = _service.getKafkaSetting().getConsumerSetting().getProperties();
                prop.replace(KafkaConstant.GROUP_ID,_topic + "-" + TiConfig.getPacService());
                kafkaConsumer = new KafkaConsumer<>(prop);
            }
            else
            {
                kafkaConsumer = new KafkaConsumer<>(_service.getKafkaSetting().getConsumerSetting().getProperties());
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    public void subscribe()
    {
        try
        {
            if (kafkaConsumer == null)
            {
                kafkaConsumer = new KafkaConsumer<>(_service.getKafkaSetting().getConsumerSetting().getProperties());
            }
            kafkaConsumer.subscribe(Arrays.asList(_topic));
            _logger.info("Subscribed to topic: " + _topic);

            running = true;
        }
        catch (ConcurrentModificationException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            _logger.error("Error subscribing to topic: " + _topic, e);
            try
            {
                terminate();
            }
            catch (ServiceException ex)
            {
                throw new RuntimeException(ex);
            }
        }
    }

    @Override
    public String getId()
    {
        return getName();
    }

    @Override
    public String getCategory()
    {
        return DEO_TRIGGER_CATEGORY;
    }

    @Override
    public String getProvider()
    {
        return _service.getName();
    }

    @Override
    public String getProviderIcon()
    {
        return null;
    }

    @Override
    public List<BindingParameter> getInput()
    {
        List<BindingParameter> inputList = new ArrayList<>();
        inputList.add(BindingParameter.createBindingInputParameter("ConsumerRecord", ConsumerRecord.class));
        return inputList;
    }

    @Override
    public BindingParameter getResult()
    {
        return null;
    }

    @Override
    public String getName()
    {
        return DEO_TRIGGER_SUBSCRIBE_DATA;
    }

    @Override
    public void initialize()
        throws ServiceException
    {
        running = true;
    }

    @Override
    public void terminate()
        throws ServiceException
    {
        _logger.info("Terminating Kafka consumer for topic: " + _topic);
        running = false;  // Set the control flag to stop the loop
    }

    private void processRecord(ConsumerRecord<String, String> record)
    {
        _service.subscribeDataTrigger(record);
    }

    public void setService(KafkaServiceImpl _service)
    {
        this._service = _service;
    }

    @Override
    public void run() {
        subscribe();
        try
        {
            while (running)
            {
                ConsumerRecords<String, String> records = kafkaConsumer.poll(Duration.ofMillis(1000));
                for (ConsumerRecord<String, String> record : records)
                {
                    _workerPool.submit(() ->{
                        processRecord(record); // Implement your record processing logic
                            }
                    );
                }
                kafkaConsumer.commitAsync();
            }
        } catch (WakeupException e)
        {
            if (running)
            {
                _logger.error("Unexpected WakeupException in " + _topic);
                throw e;
            }
        }
        finally {
            try {
                kafkaConsumer.commitSync();
            } finally {
                kafkaConsumer.close();
            }
            shutdownWorkers();
            _logger.error("Consumer closed for topic: " + _topic) ;
        }
    }
    public void shutdown()
    {
        running = false;
        kafkaConsumer.wakeup();
    }

    private void shutdownWorkers()
    {
        _workerPool.shutdown();
        try
        {
            if (!_workerPool.awaitTermination(20, TimeUnit.SECONDS))
            {
                _workerPool.shutdownNow();
            }
        }
        catch (InterruptedException e)
        {
            _workerPool.shutdownNow();
        }
    }
}
