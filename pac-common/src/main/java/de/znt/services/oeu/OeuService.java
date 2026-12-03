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

package de.znt.services.oeu;

import de.znt.services.oeu.operation.OeuSendAlarmRequest;
import de.znt.services.oeu.operation.OeuSendAlarmResponse;
import de.znt.services.oeu.operation.OeuSendEventRequest;
import de.znt.services.oeu.operation.OeuSendEventResponse;

import java.util.concurrent.ExecutionException;

public interface OeuService
{
    public OeuSendEventResponse sendEvent(String topic, OeuSendEventRequest request)
        throws ExecutionException, InterruptedException;

    public OeuSendAlarmResponse sendAlarm(String topic, OeuSendAlarmRequest request)
        throws ExecutionException, InterruptedException;
}
