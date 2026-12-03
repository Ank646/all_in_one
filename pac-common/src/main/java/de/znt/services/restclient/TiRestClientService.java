/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.services.restclient;

import de.znt.services.base.ServiceException;

import java.io.File;
import java.nio.charset.Charset;

public interface TiRestClientService
    extends RestClientService
{
    String sendPutMultipartFormData(String resourcePath, Charset contentEncoding, File file)
        throws ServiceException;

    String sendPostMultipartFormData(String resourcePath, Charset contentEncoding, File file)
        throws ServiceException;

    String sendPostMultipartFormData_deployment(String resourcePath, Charset contentEncoding, File file)
        throws ServiceException;
}
