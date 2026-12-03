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

package de.znt.services.nontw;

import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.kafka.KafkaServiceImpl;
import de.znt.services.nontw.operation.TIEMRemoting;
import de.znt.services.nontw.operation.TIEMRemotingSoap;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.net.MalformedURLException;
import java.net.URL;

public class NonTestWareSoapServiceImpl
    implements NonTestWareSoapService, ExternalService
{

    private static final Log _logger = LogFactory.getLog(KafkaServiceImpl.class);
    private TIEMRemoting _service;
    private              String             _name;
    private              String             _url;
    private boolean _connected = false;

    public NonTestWareSoapServiceImpl(String name, String url)
    {
            _name = name;
            _url = url;
    }

    @Override
    public String getName()
    {
        return _name;
    }

    @Override
    public void initialize()
        throws ServiceException
    {
        try
        {
            _service = new TIEMRemoting(new URL(_url));
            _connected = true;
        }
        catch (MalformedURLException e)
        {
            _logger.error("Non TestWare Service Error:", e);
            _connected = false;
            throw new ServiceException(e.getMessage());
        }
    }

    @Override
    public void terminate()
        throws ServiceException
    {
        _connected = false;
        _service = null;
    }

    @Override
    public void testConnection()
        throws ServiceException
    {
        terminate();
        initialize();
    }

    @Override
    public boolean isConnected()
    {
        return _connected;
    }

    @Override
    public TIEMRemotingSoap getTIEMRemotingSoap()
    {
        return _service.getTIEMRemotingSoap();
    }
}
