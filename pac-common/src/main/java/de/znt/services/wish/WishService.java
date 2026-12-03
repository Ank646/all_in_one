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

package de.znt.services.wish;

import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.wish.operation.*;

public interface WishService
    extends ExternalService
{
    public GetWaferMapResponse getWaferMapRequest(GetWaferMapRequest request)
        throws ServiceException;

    public UploadWaferMapResponse uploadWaferMapRequest(UploadWaferMapRequest request)
        throws ServiceException;

    public GetG85WaferMapResponse getG85WaferMapRequest(GetG85WaferMapRequest request)
            throws ServiceException;

    public UploadG85WaferMapResponse uploadG85WaferMapRequest(UploadG85WaferMapRequest request)
            throws ServiceException;
}
