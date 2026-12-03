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

package de.znt.services.secs.subject;

public class TiSecsMessageSubject
    extends SecsMessageSubject
{
    private boolean enableAllTrigger;

    /**
     * @param stream
     * @param function
     */
    public TiSecsMessageSubject(byte stream, byte function)
    {
        super(stream, function);
    }

    public TiSecsMessageSubject(boolean enableAllTrigger)
    {
        super((byte) 99, (byte) 99);
        this.enableAllTrigger = enableAllTrigger;
    }

    public boolean isEnableAllTrigger()
    {
        return enableAllTrigger;
    }

    public void setEnableAllTrigger(boolean enableAllTrigger)
    {
        this.enableAllTrigger = enableAllTrigger;
    }
}
