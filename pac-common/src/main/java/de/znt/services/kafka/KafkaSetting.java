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
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Properties;

public class KafkaSetting
{
    private String _bootstrapServers;

    @Autowired(required = true)
    private ProducerSetting _producerSetting;
    @Autowired(required = true)
    private ConsumerSetting _consumerSetting;

    @Autowired(required = true)
    private AdminClientSetting _adminClientSetting;

    public KafkaSetting()
    {

    }

    public void setBootstrapServers(String bootstrapServers)
    {
        _bootstrapServers = bootstrapServers;
    }

    public void setProducerSetting(ProducerSetting producerSetting)
    {
        _producerSetting = producerSetting;
    }

    public ProducerSetting getProducerSetting()
    {
        return _producerSetting;
    }

    public void setConsumerSetting(ConsumerSetting consumerSetting)
    {
        _consumerSetting = consumerSetting;
    }

    public ConsumerSetting getConsumerSetting()
    {
        return _consumerSetting;
    }

    public void setAdminClientSetting(AdminClientSetting adminClientSetting) { _adminClientSetting = adminClientSetting;}

    public AdminClientSetting getAdminClientSetting() { return _adminClientSetting; }
}
