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

package de.znt.services.tims;

import de.znt.services.tims.eventrequest.*;

import java.util.concurrent.ExecutionException;

public interface TimsService
{
    public TimsSendEventResponse sendEvent(String topic, TimsSendEventRequest request)
        throws ExecutionException, InterruptedException;

    public TimsSendEventResponse sendBatchLoadEvent(String topic, TimsBatchLoadEventRequest request)
        throws ExecutionException, InterruptedException;

    public TimsSendEventResponse sendRunStartEvent(String topic, TimsRunStartEventRequest request)
        throws ExecutionException, InterruptedException;

    public TimsSendEventResponse sendTraceDataEvent(String topic, TimsTraceDataEventRequest request)
        throws ExecutionException, InterruptedException;

    public TimsSendEventResponse sendRunEndEvent(String topic, TimsRunEndEventRequest request)
        throws ExecutionException, InterruptedException;

    public TimsSendEventResponse sendUnloadBatchEvent(String topic, TimsBatchUnloadEventRequest request)
        throws ExecutionException, InterruptedException;

    public TimsSendAlarmResponse sendAlarm(String topic, TimsMachineAlarmRequest request)
        throws ExecutionException, InterruptedException;
}
