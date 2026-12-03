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
import de.znt.services.base.Subject;
import org.apache.kafka.clients.consumer.KafkaConsumer;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class ConsumerSetting
{
    private String _bootstrapServers;
    KafkaConsumer<String, String> _kafkaConsumer = null;
    private String[] _topics;
    private String _responseTopic;
    private String _keyDeserializer;
    private String _valueDeserializer;
    private String _securityProtocol;
    private String _saslMechanism;
    private String _saslJaasConfig;
    private String _sslcaLocation;
    private String _groupId;
    private boolean _connected = false;
    private String _autoCommitIntervalMs;
    private final List<Subject> _subjectList = new ArrayList<>();
    private long _pollDurationMs;
    private String _consumerWithResponseTopic;

    public void setBootstrapServers(String bootstrapServers)
    {
        _bootstrapServers = bootstrapServers;
    }
    public void setKeyDeserializer(String keyDeserializer) { _keyDeserializer = keyDeserializer; }
    public void setValueDeserializer(String valueDeserializer)
    {
        _valueDeserializer = valueDeserializer;
    }

    public void setTopics(String[] topics) { _topics = topics; }

    public String[] getTopics() { return _topics;  }
    public void setResponseTopic(String responseTopic) { _responseTopic = responseTopic; }
    public String getResponseTopic() { return _responseTopic;  }

    public void setGroupId(String groupId)
    {
        _groupId = groupId;
    }
    public void setSecurityProtocol(String securityProtocol)
    {
        //Valid values are: PLAINTEXT, SSL, SASL_PLAINTEXT, SASL_SSL.
        _securityProtocol = securityProtocol;
    }

    public void setSaslMechanism(String saslMechanism)
    {
        _saslMechanism = saslMechanism;
    }

    public void setSslcaLocation(String sslcaLocation)
    {
        _sslcaLocation = sslcaLocation;
    }

    public void setSaslJaasConfig(String saslJaasConfig)
    {
        //        org.apache.kafka.common.security.scram.ScramLoginModule required \
        //        username="alice" \
        //        password="alice-secret";
        _saslJaasConfig = saslJaasConfig;
    }
    public void setAutoCommitIntervalMs(String autoCommitIntervalMs) { _autoCommitIntervalMs = autoCommitIntervalMs; }
    public void setPollDurationMs(long pollDurationMs)
{
    _pollDurationMs = pollDurationMs;
}
    public long getPollDurationMs()
    {
        return _pollDurationMs;
    }

    public void setConsumerWithResponseTopic(String consumerWithResponseTopic)
    {
        _consumerWithResponseTopic = consumerWithResponseTopic;
    }
    public String getConsumerWithResponseTopic()
    {
        return _consumerWithResponseTopic;
    }

    public Properties getProperties()
    {
        Properties config = new Properties();
        config.put(KafkaConstant.BOOTSTRAP_SERVERS, _bootstrapServers);
        config.put(KafkaConstant.GROUP_ID, _groupId);
        config.put(KafkaConstant.ENABLE_AUTO_COMMIT, "true");
        config.put(KafkaConstant.AUTO_COMMIT_INTERVAL_MS, _autoCommitIntervalMs);
        config.put(KafkaConstant.KEY_DESERIALIZER, _keyDeserializer);
        config.put(KafkaConstant.VALUE_DESERIALIZER, _valueDeserializer);
        config.put(KafkaConstant.SECURITY_PROTOCOL, _securityProtocol);
        config.put(KafkaConstant.SASL_MECHANISM, _saslMechanism);
        config.put(KafkaConstant.SASL_JAAS_CONFIG, _saslJaasConfig);
        config.put(KafkaConstant.SSL_CA_LOCATION, _sslcaLocation);
        //config.put(KafkaConstant.ALLOW_AUTO_CREATE_TOPICS_CONFIG, "true");
        return config;
    }
}
