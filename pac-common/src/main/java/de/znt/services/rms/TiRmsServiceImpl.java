package de.znt.services.rms;

import de.znt.rms.jmsparser.common.ParserEnum;
import de.znt.rms.jmsparser.parserclass.inbound.reply.BatchUpdateRecipeBodyListReply;
import de.znt.rms.jmsparser.parserclass.inbound.request.BatchUpdateRecipeBodyListRequest;
import de.znt.services.base.ServiceException;

import java.util.Map;

/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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
public class TiRmsServiceImpl
        extends RmsServiceImpl
        implements TiRmsService
{
    /**
     * Create an instance of {@link RmsServiceImpl}.
     *
     * @param name               Service name
     * @param connectedEquipment A list of mapping between equipment names and associated external service names
     * @param config             Connector configuration for communicating with RMS via JMS
     */
    public TiRmsServiceImpl(String name, Map<String, String> connectedEquipment, JmsConnectorConfig config)
    {
        super(name, connectedEquipment, config);
    }

    @Override
    public BatchUpdateRecipeBodyListReply requestBatchUpdateRecipeBodyList(BatchUpdateRecipeBodyListRequest request)
            throws Throwable
    {
        return sendRequest(ParserEnum.ServiceName.BatchUpdateRecipeBodyList, request, BatchUpdateRecipeBodyListReply.class);
    }
}