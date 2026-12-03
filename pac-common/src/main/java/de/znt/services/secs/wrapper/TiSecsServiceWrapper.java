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

package de.znt.services.secs.wrapper;

import de.znt.services.base.ServiceException;
import de.znt.services.secs.SecsService;
import de.znt.services.secs.dto.S16F3ProcessJobCreateRequest;
import de.znt.services.secs.dto.S16F4ProcessJobCreateAcknowledge;
import de.znt.services.secs.operation.GenericSecsOperation;

public class TiSecsServiceWrapper
{
    private SecsService _secsService;

    public TiSecsServiceWrapper(SecsService secsService)
    {
        _secsService = secsService;
    }

    public S16F4ProcessJobCreateAcknowledge sendS16F3ProcessJobCreateRequest(S16F3ProcessJobCreateRequest request)
        throws ServiceException
    {
        return ((GenericSecsOperation) _secsService.getOperation(GenericSecsOperation.getOperationNameFromSecsPrimary(request))).executeCall(request);
    }
}
