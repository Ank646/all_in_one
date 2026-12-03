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

package de.znt.pac;

public interface KafkaConstant
{
    public static final String EXECUTION_TIME_IN_LONG   = "executionTimeInLong";
    public static final String FORMATTED_EXECUTION_TIME = "formattedExecutionTime";
    public static final String CLIENT_ID                = "clientId";
    public static final String COMMAND                  = "command";
    public static final String GROUP_ID                 = "group.id";
    public static final String REQUEST_ID               = "requestId";

    public static final String BOOTSTRAP_SERVERS       = "bootstrap.servers";
    public static final String ENABLE_AUTO_COMMIT      = "enable.auto.commit";
    public static final String AUTO_COMMIT_INTERVAL_MS = "auto.commit.interval.ms";
    public static final String KEY_DESERIALIZER        = "key.deserializer";
    public static final String VALUE_DESERIALIZER      = "value.deserializer";
    public static final String RETRIES                 = "retries";
    public static final String RETRY_BACKOFF_MS        = "retry.backoff.ms";

    public static final String ALLOW_AUTO_CREATE_TOPICS_CONFIG = "ALLOW_AUTO_CREATE_TOPICS_CONFIG";
    public static final String KEY_SERIALIZER                  = "key.serializer";
    public static final String VALUE_SERIALIZER                = "value.serializer";
    public static final String SECURITY_PROTOCOL               = "security.protocol";
    public static final String SASL_MECHANISM                  = "sasl.mechanism";
    public static final String SASL_JAAS_CONFIG                = "sasl.jaas.config";
    public static final String SSL_CA_LOCATION                 = "ssl.cafile";
    public static final String ACKS                            = "acks";
}
