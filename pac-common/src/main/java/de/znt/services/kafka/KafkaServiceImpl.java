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
import de.znt.pac.deo.RequiresDeoEventDispatcher;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.pac.util.TiUtils;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.kafka.operation.ProduceMessageRequest;
import de.znt.services.kafka.operation.ProduceMessageResponse;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.json.JSONException;
import org.json.JSONObject;
import tools.jackson.core.json.JsonWriteFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import jakarta.annotation.PostConstruct;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public class KafkaServiceImpl
        implements KafkaService, ExternalService, RequiresDeoEventDispatcher
{
    private static final Log _logger = LogFactory.getLog(KafkaServiceImpl.class);
    private static final JsonMapper jsonMapper =
            JsonMapper.builder()
                    .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, false)
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, false)
                .build();

    private        DeoEventDispatcher         _eventDispatcher;
    private        List<KafkaConsumerSubject> _subjectList = new ArrayList<>();
    private        String                     _name;
    private        String                     _clientId;
    private static KafkaSetting               _kafkaSetting;
    private        boolean                    _connected   = false;

    private static KafkaProducer<String, String> _kafkaProducer;
    private static KafkaConsumer<String, String> _kafkaConsumer; // Changed to static for singleton usage

    private ExecutorService executor;

    public KafkaServiceImpl(String name, KafkaSetting kafkaSetting)
    {
        try
        {
            _name = name;
            _clientId = InetAddress.getLocalHost().getHostName();
            if (_kafkaSetting != null)
            {
                _logger.warn("Static KafkaSetting is being re-initialized by instance '" + name + "'. Previous setting will be overwritten.");
            }
            _kafkaSetting = kafkaSetting;
            _kafkaSetting.getProducerSetting().setClientId(_clientId);
            //            _subjectList.add(new KafkaConsumerSubject(this));
        }
        catch (UnknownHostException e)
        {
            throw new RuntimeException(e);
        }
    }

    public KafkaProducer<String, String> getProducer()
            throws ServiceException
    {
        if (_kafkaProducer == null)
        {
            Properties producerProperties = _kafkaSetting.getProducerSetting().getProperties();
            _kafkaProducer = new KafkaProducer<>(producerProperties);
        }

        return _kafkaProducer;
    }

    public KafkaConsumer<String, String> getConsumer()
            throws ServiceException
    {
        if (_kafkaConsumer == null)
        {
            Properties consumerProperties = _kafkaSetting.getConsumerSetting().getProperties();
            _kafkaConsumer = new KafkaConsumer<>(consumerProperties);
        }
        return _kafkaConsumer;
    }

    public boolean topicExists(String topicName) {
        Properties adminProperties = _kafkaSetting.getAdminClientSetting().getProperties();
        try (AdminClient client = AdminClient.create(adminProperties)) {
            return client.listTopics().names().get().contains(topicName);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void createTopic(String topicName) {
        Properties adminProperties = _kafkaSetting.getAdminClientSetting().getProperties();
        try (AdminClient client = AdminClient.create(adminProperties)) {
            int partition = Integer.parseInt(TiConfig.getStringProperty("Kafka.Partition", "1"));
            short replication = Short.parseShort(TiConfig.getStringProperty("Kafka.Replication","3"));
            NewTopic newTopic = new NewTopic(topicName, partition, replication);
            client.createTopics(Collections.singletonList(newTopic)).all().get();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @PostConstruct
    public void init()
    {
        String[] topics = TiConfig.getStringProperty("Kafka.Subject.Topic","").split(",");
        if (topics.length > 0)
        {
            executor = Executors.newFixedThreadPool(topics.length);
            for (String topic : topics) {
                if (!topic.isEmpty())
                {
                    KafkaConsumerSubject _consumerSubject = new KafkaConsumerSubject(topic);
                    _subjectList.add(_consumerSubject);
                }
            }
        }

        _subjectList.forEach(subject -> {
            subject.setService(this);
            subject.init();
        });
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
        _kafkaProducer = getProducer();
        _kafkaConsumer = getConsumer();
        sendPingTest();

        _subjectList.forEach(subject -> {
            try
            {
                subject.initialize();
                executor.submit(subject);
            }
            catch (ServiceException e)
            {
                throw new RuntimeException(e);
            }
        });

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            for (KafkaConsumerSubject subject : _subjectList)
            {
                subject.shutdown();
            }
            executor.shutdown();
            try
            {
                if (!executor.awaitTermination(30, TimeUnit.SECONDS))
                {
                    executor.shutdownNow();
                }
            }
            catch (InterruptedException e)
            {
                executor.shutdownNow();
            }
        }
        ));
    }

    @Override
    public void terminate()
            throws ServiceException
    {
        _connected = false;
        if (_kafkaConsumer != null)
        {
            try
            {
                _kafkaConsumer.unsubscribe();  // Unsubscribe from all topics
                _kafkaConsumer.close();  // Close the consumer
            }
            catch (Exception e)
            {
                _logger.error("Error closing Kafka consumer for topic", e);
            }
            _kafkaConsumer = null;
        }
        if (_kafkaProducer != null)
        {
            _kafkaProducer.close();
            _kafkaProducer = null;
        }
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

    private void sendPingTest()
    {
        try
        {
            LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
            hashMap.put(KafkaConstant.COMMAND, "pingTest");
            String pingTestTopic = TiConfig.getStringProperty("Kafka.PingTest.Topic", "MES_PAC");
            Future<RecordMetadata> recordMetadataFuture = send(pingTestTopic, _clientId, getJsonContent(hashMap));
            RecordMetadata recordMetadata = recordMetadataFuture.get();
            if (recordMetadata.hasTimestamp())
            {
                _connected = true;
            }
        }
        catch (Exception e)
        {
            _connected = false;
        }
    }

    private String getJsonContent(LinkedHashMap<String, Object> map)
    {
        try
        {
            long currentTimeMillis = System.currentTimeMillis();
            map.put(KafkaConstant.EXECUTION_TIME_IN_LONG, currentTimeMillis);
            map.put(KafkaConstant.FORMATTED_EXECUTION_TIME, TiUtils.getFormattedDate(currentTimeMillis));
            map.put(KafkaConstant.CLIENT_ID, _clientId);

            return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(map);

        }
        catch (Exception e)
        {
            throw new RuntimeException("Error converting map to JSON string", e);
        }
    }

    public Future<RecordMetadata> send(String topic, String key, String value)
    {
        return send(topic, null, key, value, null);
    }

    public Future<RecordMetadata> send(String topic, Integer partition, String key, String value, Map<String, String> headers)
    {
        final ProducerRecord<String, String> record = new ProducerRecord<>(topic, partition, key, value);
        if (headers != null && !headers.isEmpty())
        {
            for (Map.Entry<String, String> entry : headers.entrySet())
            {
                record.headers().add(entry.getKey(), entry.getValue().getBytes(StandardCharsets.UTF_8));
            }
        }
        Future<RecordMetadata> recordMetadataFuture = _kafkaProducer.send(record, (recordMetadata, e) -> {
            _connected = (e == null);
        });

        return recordMetadataFuture;
    }

    public void getSubscribeData(long pollDurationMs)
    {
        try
        {
            while (isConnected())
            {
                ConsumerRecords<String, String> records = _kafkaConsumer.poll(Duration.ofMillis(pollDurationMs));
                for (ConsumerRecord<String, String> record : records)
                {
                    try
                    {
                        subscribeDataTrigger(record);
                    }
                    catch (Exception e)
                    {
                        // Handle processing exception (e.g., log it, retry, etc.)
                        logError("Error processing record: " + e.getMessage());
                    }
                }

                //                _kafkaConsumer.commitSync();
            }
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
        finally
        {
            _kafkaConsumer.close();
        }
    }

    @Override
    public ProduceMessageResponse produce(String topic, ProduceMessageRequest request)
            throws ExecutionException, InterruptedException
    {
        LinkedHashMap<String, Object> content = request.getContent();
        String jsonContent = getJsonContent(content);
        logDebug("topic:" + topic + " - " + jsonContent);
        Integer partition = request.getPartition() != null ? request.getPartition() : _kafkaSetting.getProducerSetting().getDefaultPartition();
        Map<String, String> headers = request.getHeaders();
        Future<RecordMetadata> recordMetadataFuture = send(topic, partition, _clientId, jsonContent, headers);
        RecordMetadata recordMetadata = recordMetadataFuture.get();
        ProduceMessageResponse produceMessageResponse = new ProduceMessageResponse();
        produceMessageResponse.setSuccess(recordMetadata.hasTimestamp());
        produceMessageResponse.setPartition(recordMetadata.partition());
        produceMessageResponse.setOffset(recordMetadata.offset());
        return produceMessageResponse;
    }

    @Override
    public ProduceMessageResponse produceWithKey(String key, String topic, ProduceMessageRequest request)
            throws ExecutionException, InterruptedException
    {
        LinkedHashMap<String, Object> content = request.getContent();
        String jsonContent = getJsonContent(content);
        logDebug("topic:" + topic + " - " + jsonContent);
        Integer partition = request.getPartition() != null ? request.getPartition() : _kafkaSetting.getProducerSetting().getDefaultPartition();
        Map<String, String> headers = request.getHeaders();
        Future<RecordMetadata> recordMetadataFuture = send(topic, partition, key, jsonContent, headers);
        RecordMetadata recordMetadata = recordMetadataFuture.get();
        ProduceMessageResponse produceMessageResponse = new ProduceMessageResponse();
        produceMessageResponse.setSuccess(recordMetadata.hasTimestamp());
        produceMessageResponse.setPartition(recordMetadata.partition());
        produceMessageResponse.setOffset(recordMetadata.offset());
        return produceMessageResponse;
    }

    @Override
    public Object produceWithResponse(String topic, String responseTopic, long pollDurationMs, ProduceMessageRequest request, long responseTimeoutMs)
            throws ExecutionException, ServiceException
    {
        Object responseToRequestMsg = null;
        KafkaConsumer<String, String> kafkaConsumer = getConsumer();  // Reuse the singleton consumer

        kafkaConsumer.subscribe(Collections.singletonList(responseTopic));

        try
        {
            String requestId = UUID.randomUUID().toString();
            request.addContent(KafkaConstant.REQUEST_ID, requestId);
            ProduceMessageResponse messageResponse = produce(topic, request);
            if (!messageResponse.isSuccess())
            {
                throw new RuntimeException("Producer failed to send message to topic '" + topic + "'.");
            }

            //            Integer partitionSend = messageResponse.getPartition();
            //            Long offsetSend = messageResponse.getOffset();

            long startTime = System.currentTimeMillis();

            outerloop:
            while (isConnected())
            {
                if (System.currentTimeMillis() - startTime >= responseTimeoutMs)
                {
                    _logger.error("Waiting for response message with request Id '" + requestId + "' timed out.");
                    throw new RuntimeException("Waiting for response message with request Id '" + requestId + "' timed out.");
                }
                ConsumerRecords<String, String> records = kafkaConsumer.poll(Duration.ofMillis(pollDurationMs));
                for (ConsumerRecord<String, String> record : records)
                {
                    String recordContent = record.value();
                    try
                    {
                        JSONObject recordJsonObject = new JSONObject(recordContent);
                        String responseRequestId = recordJsonObject.getString(KafkaConstant.REQUEST_ID);
                        if (requestId.equals(responseRequestId))
                        {
                            responseToRequestMsg = record;
                            break outerloop;
                        }
                    }
                    catch (JSONException e)
                    {
                        kafkaConsumer.commitSync(Collections.singletonMap(new TopicPartition(record.topic(), record.partition()), new OffsetAndMetadata(record.offset() + 1)));
                        _logger.error("Invalid JSON parsing for " + recordContent + ", the message must be committed to avoid offset being held up in Kafka");
                    }
                }
            }
        }
        catch (Exception e)
        {
            _logger.error("Produce with response error:", e);
            throw new RuntimeException(e);
        }
        finally
        {
            kafkaConsumer.unsubscribe();
        }
        return responseToRequestMsg;
    }

    @Override
    public KafkaSetting getKafkaSetting()
    {
        return _kafkaSetting;
    }

    @Override
    public void setDeoEventDispatcher(DeoEventDispatcher dispatcher)
    {
        _eventDispatcher = dispatcher;
    }

    public List<KafkaConsumerSubject> getSubjectList()
    {
        return _subjectList;
    }

    public void setSubjectList(List<KafkaConsumerSubject> subjectList)
    {
        _subjectList = subjectList;
    }

    @DeoTrigger(id = KafkaConsumerSubject.DEO_TRIGGER_SUBSCRIBE_DATA, category = KafkaConsumerSubject.DEO_TRIGGER_CATEGORY, input = {@DeoParameter(id = KafkaConsumerSubject.BINDING_PARAMETER_CONSUMER_RECORD, type = ConsumerRecord.class)})
    public void subscribeDataTrigger(ConsumerRecord<String, String> record)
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