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

import de.znt.services.base.ServiceException;
import de.znt.services.kafka.operation.ProduceMessageRequest;
import de.znt.services.kafka.operation.ProduceMessageResponse;

import java.util.concurrent.ExecutionException;

public interface KafkaService
{
    ProduceMessageResponse produce(String topic, ProduceMessageRequest request)
        throws ExecutionException, InterruptedException;

    public ProduceMessageResponse produceWithKey(String key, String topic, ProduceMessageRequest request)
            throws ExecutionException, InterruptedException;

    public Object produceWithResponse(String topic, String responseTopic, long pollDurationMs, ProduceMessageRequest request, long responseTimeoutMs)
        throws ExecutionException, ServiceException;

    public KafkaSetting getKafkaSetting();
    public  boolean topicExists(String topicName);

    public void createTopic(String topicName);

    public void initialize()
        throws ServiceException;

    public void testConnection()
        throws ServiceException;

    public void terminate()
        throws ServiceException;

    public boolean isConnected();

}
