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
import de.znt.services.base.ServiceException;

import java.util.Properties;

public class ProducerSetting
{
    private String _bootstrapServers;
    private String _keySerializer;
    private String _valueSerializer;
    private String _securityProtocol;
    private String _saslMechanism;
    private String _saslJaasConfig;
    private String _sslcaLocation;
    private String _clientId;
    private String _retryBackOffMs;
    private Integer _defaultPartition;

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

    public void setClientId(String clientId)
    {
        _clientId = clientId;
    }

    public Properties getProperties()
        throws ServiceException
    {
        Properties config = new Properties();
        config.put(KafkaConstant.CLIENT_ID, _clientId);
        config.put(KafkaConstant.BOOTSTRAP_SERVERS, _bootstrapServers);
        config.put(KafkaConstant.KEY_SERIALIZER, _keySerializer);
        config.put(KafkaConstant.VALUE_SERIALIZER, _valueSerializer);
        config.put(KafkaConstant.SECURITY_PROTOCOL, _securityProtocol);
        config.put(KafkaConstant.SASL_MECHANISM, _saslMechanism);
        config.put(KafkaConstant.SASL_JAAS_CONFIG, _saslJaasConfig);
        config.put(KafkaConstant.SSL_CA_LOCATION, _sslcaLocation);
        config.put(KafkaConstant.RETRY_BACKOFF_MS, _retryBackOffMs);
        config.put(KafkaConstant.ACKS, "all");
        return config;
    }

    public String getRetryBackOffMs()
    {
        return _retryBackOffMs;
    }

    public void setRetryBackOffMs(String retryBackOffMs)
    {
        this._retryBackOffMs = retryBackOffMs;
    }

    public Integer getDefaultPartition()
    {
        return _defaultPartition;
    }

    public void setDefaultPartition(Integer defaultPartition)
    {
        _defaultPartition = defaultPartition;
    }
}
