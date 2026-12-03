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

package de.znt.services.emap;

import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.emap.operation.*;
import de.znt.services.restclient.operation.RestClientResponseBase;

public interface EmapService
    extends ExternalService
{
    GetApiVersionResponse getApiVersion(GetApiVersionRequest request)
        throws ServiceException;

    GetStripMapInfoResponse getStripMapInfo(GetStripMapInfoRequest request)
        throws ServiceException;

    GetStripMapInfoResponse getStripMapInfoWithoutParms(GetStripMapInfoRequest request)
            throws ServiceException;

    GetLotStripMapInfoResponse getLotStripMapInfo(GetLotStripMapInfoRequest request)
        throws ServiceException;

    GetStripBinCodesResponse getStripBinCodes(GetStripBinCodesRequest request)
        throws ServiceException;

    GetLotStripBinCodesResponse getLotStripBinCodes(GetLotStripBinCodesRequest request)
        throws ServiceException;

    RestClientResponseBase getStripMap(GetStripMapRequest request)
        throws ServiceException;

    UploadStripMapResponse uploadStripMap(UploadStripMapRequest request)
        throws ServiceException;

    SplitStripResponse splitStrip(SplitStripRequest request)
        throws ServiceException;
}
