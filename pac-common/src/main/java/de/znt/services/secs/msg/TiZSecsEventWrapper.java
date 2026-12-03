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

package de.znt.services.secs.msg;

import de.znt.pac.util.TiUtils;
import de.znt.services.secs.operation.SecsOperation;
import de.znt.zutil.ZProperties;

public class TiZSecsEventWrapper
    extends ZSecsEventWrapper
{

    private ZSecsMsg _secsMsg;

    /**
     * Constructor
     *
     * @param msg Secs message
     */
    public TiZSecsEventWrapper(ZSecsMsg msg)
    {
        super(msg);
        _secsMsg = msg;
    }

    @Override
    public long getEventId()
    {
        ZProperties prop = new ZProperties(_secsMsg.convertToZListModel());
        String path = SecsOperation.S_DATA + ".#0.#1";
        Number ceidAsNumber = prop.getNumber(path, null);
        if (ceidAsNumber != null)
        {
            return ceidAsNumber.longValue();
        }
        String ceidAsString = prop.getString(path, null);
        if (ceidAsString != null)
        {
            try
            {
                return Long.parseLong(ceidAsString);
            }
            catch (NumberFormatException e)
            {
                long ceIdByCeName = TiUtils.getCeIdByCeName(ceidAsString);
                if (ceIdByCeName != -1)
                {
                    return ceIdByCeName;
                }

                throw e;
            }
        }
        throw new RuntimeException("No CEID found in event message");
    }
}
