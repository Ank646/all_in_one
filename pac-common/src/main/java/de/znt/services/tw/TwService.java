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

package de.znt.services.tw;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.tw.operation.*;

public interface TwService
    extends ExternalService
{
    public TwLoginResponse sendTwLoginRequest(TwLoginRequest request)
        throws ServiceException, JsonProcessingException;

    public TwBinSumResponse sendTwBinSumRequest(TwBinSumRequest request)
        throws ServiceException, JsonProcessingException;

    public TwRunScriptResponse sendTwRunScriptRequest(TwRunScriptRequest request)
        throws ServiceException, JsonProcessingException;

    public TwLogoutResponse sendTwLogoutRequest(TwLogoutRequest request)
        throws ServiceException, JsonProcessingException;

    public TwLotCloseResponse sendTwLotCloseRequest(TwLotCloseRequest request)
        throws ServiceException, JsonProcessingException;
}
