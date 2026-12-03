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

package de.znt.services.cms;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.services.ConnectionDeoRegistration;
import de.znt.services.base.ServiceException;
import de.znt.services.cms.operation.*;
import de.znt.services.cms.operation.schema.CmsError;
import de.znt.services.restclient.TiRestClientService;
import de.znt.services.restclient.TiRestClientServiceImpl;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashMap;

public class CmsServiceImpl
    implements CmsService, ConnectionDeoRegistration
{

    private static final Log _logger = LogFactory.getLog(CmsServiceImpl.class);

    @Autowired(required = true)
    DeoEventDispatcher deoEventDispatcher = null;

    TiRestClientServiceImpl _restClient;

    public CmsServiceImpl(TiRestClientServiceImpl restClient)
    {
        super();
        _restClient = restClient;
    }

    public TiRestClientService getService()
    {
        return _restClient;
    }

    public void setService(TiRestClientServiceImpl restClient)
    {
        _restClient = restClient;
    }

    @Override
    public String getName()
    {
        return _restClient.getName();
    }

    @Override
    public void initialize()
        throws ServiceException
    {
        _restClient.initialize();
    }

    @Override
    public void terminate()
        throws ServiceException
    {
        _restClient.terminate();
    }

    @Override
    public void testConnection()
        throws ServiceException
    {
        _restClient.testConnection();
    }

    @Override
    public boolean isConnected()
    {
        boolean connected = _restClient.isConnected();
        if (connected)
        {
            try
            {
                dispatchConnectedTrigger();
            }
            catch (DeoExecutionException e)
            {
                throw new RuntimeException(e);
            }
        }
        else
        {
            try
            {
                dispatchDisconnectedTrigger();
            }
            catch (DeoExecutionException e)
            {
                throw new RuntimeException(e);
            }
        }
        return connected;
    }

    @Override
    public CarrierCheckInResponse carrierCheckIn(CarrierCheckInRequest request)
        throws ServiceException
    {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        request.generateResourcePath();
        String result = _restClient.sendPostRequestBody(request.getResourcePath(), request.getCharset(), request.getMediaType(), request.getRequestBody());

        CarrierCheckInResponse response = new CarrierCheckInResponse();
        if (result == null || result.trim().isEmpty())
        {
            response.setSuccessful(true);
            return response;
        }

        try
        {
            CmsError error = mapper.readValue(result, CmsError.class);
            response.setSuccessful(false);
            response.setErrorMessage(error.getError());
        }
        catch (JsonProcessingException e)
        {
            response.setSuccessful(false);
            response.setErrorMessage(e.getOriginalMessage());
        }

        return response;
    }

    @Override
    public AssignOutgoingCarrierResponse assignOutgoingCarrier(AssignOutgoingCarrierRequest request)
        throws ServiceException
    {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        request.generateResourcePath();
        String result = _restClient.sendPostRequestBody(request.getResourcePath(), request.getCharset(), request.getMediaType(), request.getRequestBody());

        AssignOutgoingCarrierResponse response = new AssignOutgoingCarrierResponse();
        if (result == null || result.trim().isEmpty())
        {
            response.setSuccessful(false);
            response.setErrorMessage("Empty response from server");
            return response;
        }

        try
        {
            response = mapper.readValue(result, AssignOutgoingCarrierResponse.class);
            // Check if reply is 0 (success)
            if (response.getReply() != null && response.getReply() == 0)
            {
                response.setSuccessful(true);
            }
            else
            {
                response.setSuccessful(false);
                response.setErrorMessage(response.getComment());
            }
        }
        catch (JsonProcessingException e)
        {
            response.setSuccessful(false);
            response.setErrorMessage(e.getOriginalMessage());
        }

        return response;
    }

    @Override
    public void setDeoEventDispatcher(DeoEventDispatcher deoEventDispatcher)
    {
        this.deoEventDispatcher = deoEventDispatcher;
    }

    @DeoTrigger(id = DEO_TRIGGER_ID_CONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchConnectedTrigger()
        throws DeoExecutionException
    {
        deoEventDispatcher.notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_CONNECTED, new HashMap<>());
    }

    @DeoTrigger(id = DEO_TRIGGER_ID_DISCONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchDisconnectedTrigger()
        throws DeoExecutionException
    {
        deoEventDispatcher.notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_DISCONNECTED, new HashMap<>());
    }
}
