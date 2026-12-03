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

import de.znt.pac.TimsConstant;
import de.znt.services.kafka.operation.ProduceMessageRequest;

public class TimsSendEventRequest
    extends ProduceMessageRequest
{
    public TimsSendEventRequest(String doType, String eqName, long baseTime)
    {
        setDoType(doType);
        setEqName(eqName);
        setBaseTime(baseTime);
    }

    public void setDoType(String doType)
    {
        getContent().put(TimsConstant.DO, doType);
    }

    public void setEqName(String eqName)
    {
        getContent().put(TimsConstant.EQ, eqName);
    }

    public void setBaseTime(long baseTime)
    {
        getContent().put(TimsConstant.BASETIME, baseTime);
    }

}
