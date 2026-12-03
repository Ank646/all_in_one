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

package de.znt.services.sapLabel;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.services.ConnectionDeoRegistration;
import de.znt.services.base.ServiceException;
import de.znt.services.sapLabel.operation.LotStcRequest;
import de.znt.services.sapLabel.operation.LotSuffixRequest;
import de.znt.services.sapLabel.operation.StcLabelRequest;
import de.znt.services.sapLabel.operation.schema.*;
import de.znt.services.restclient.TiRestClientService;
import de.znt.services.restclient.TiRestClientServiceImpl;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;

public class SapLabelServiceImpl
    implements SapLabelService, ConnectionDeoRegistration
{

    private static final Log _logger = LogFactory.getLog(SapLabelServiceImpl.class);

    @Autowired(required = true)
    DeoEventDispatcher deoEventDispatcher = null;

    TiRestClientServiceImpl _restClient;

    public SapLabelServiceImpl(TiRestClientServiceImpl restClient)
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

    @DeoTrigger(id = DEO_TRIGGER_ID_CONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchConnectedTrigger() throws DeoExecutionException {
        deoEventDispatcher.notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_CONNECTED, new HashMap<>());
    }

    @DeoTrigger(id = DEO_TRIGGER_ID_DISCONNECTED, category = ConnectionDeoRegistration.DEO_CATEGORY_ID, sortSequence = -1, description = "", input = {})
    @Override
    public void dispatchDisconnectedTrigger() throws DeoExecutionException {
        deoEventDispatcher.notifyEvent(getName(), DEO_CATEGORY_ID, DEO_TRIGGER_ID_DISCONNECTED, new HashMap<>());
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
        return _restClient.isConnected();
    }

    @Override
    public LotStcResponse GetSTCFromLot(LotStc request)
        throws ServiceException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        LotStcResponse response = new LotStcResponse();

        try {
            LotStcRequest lotStcRequest = new LotStcRequest();
            String resourcePath = lotStcRequest.getResourcePath();
            String contentType = lotStcRequest.getMediaType().toString();

            String requestBody = mapper.writeValueAsString(request);

            LinkedHashMap<String, String> headers = SapUtil.buildSAPHeaders(_logger);

            String result = _restClient.sendPostRequestBody(resourcePath, StandardCharsets.UTF_8, contentType, requestBody, headers);

            _logger.debug("RAW RESPONSE LENGTH: " + (result != null ? result.length() : 0));
            if (result != null && !result.isEmpty()) {
                response = mapper.readValue(result, LotStcResponse.class);
                _logger.debug("Successfully deserialized LotStcResponse");
            }
        }
        catch (JsonProcessingException e) {
            _logger.error("Failed to process JSON response - Result parsing error", e);
            throw new ServiceException("Failed to process GetSTCFromLot response", e);
        }
        catch (Exception e) {
            _logger.error("Failed to call GetSTCFromLot API", e);
            throw new ServiceException("Failed to call GetSTCFromLot API", e);
        }

        return response;
    }

    @Override
    public StcLabelResponse GetSTCLabel(StcLabel request) throws ServiceException {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        StcLabelResponse response = new StcLabelResponse();

        try {
            StcLabelRequest stcLabelRequest = new StcLabelRequest();
            String resourcePath = stcLabelRequest.getResourcePath();
            String contentType = stcLabelRequest.getMediaType().toString();

            String requestBody = mapper.writeValueAsString(request);

            LinkedHashMap<String, String> headers = SapUtil.buildSAPHeaders(_logger);

            String result = _restClient.sendPostRequestBody(resourcePath, StandardCharsets.UTF_8, contentType, requestBody, headers);

            _logger.debug("RAW RESPONSE LENGTH: " + (result != null ? result.length() : 0));
            if (result != null && !result.isEmpty()) {
                response = mapper.readValue(result, StcLabelResponse.class);
                _logger.debug("Successfully deserialized StcLabelResponse");
            }
        }
        catch (JsonProcessingException e) {
            _logger.error("Failed to process JSON response - Result parsing error", e);
            throw new ServiceException("Failed to process GetSTCLabel response", e);
        }
        catch (Exception e) {
            _logger.error("Failed to call GetSTCLabel API", e);
            throw new ServiceException("Failed to call GetSTCLabel API", e);
        }

        return response;
    }

    @Override
    public LotSuffixResponse GetLotSuffix(LotSuffix request) throws ServiceException {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        LotSuffixResponse response = new LotSuffixResponse();
        try {
            LotSuffixRequest lotSuffixRequest = new LotSuffixRequest();
            String resourcePath = lotSuffixRequest.getResourcePath();
            String contentType = lotSuffixRequest.getMediaType().toString();

            String requestBody = mapper.writeValueAsString(request);

            LinkedHashMap<String, String> headers = SapUtil.buildSAPHeaders(_logger);

            String result = _restClient.sendPostRequestBody(resourcePath, StandardCharsets.UTF_8, contentType, requestBody, headers);

            _logger.debug("RAW RESPONSE LENGTH: " + (result != null ? result.length() : 0));
            if (result != null && !result.isEmpty()) {
                response = mapper.readValue(result, LotSuffixResponse.class);
                _logger.debug("Successfully deserialized LotSuffixResponse");
            }
        }
        catch (JsonProcessingException e) {
            _logger.error("Failed to process JSON response - Result parsing error", e);
            throw new ServiceException("Failed to process GetLotSuffix response", e);
        }
        catch (Exception e) {
            _logger.error("Failed to call GetSTCLabel API", e);
            throw new ServiceException("Failed to call GetLotSuffix API", e);
        }

        return response;
    }

    @Override
    public void setDeoEventDispatcher(DeoEventDispatcher dispatcher) {
        this.deoEventDispatcher = deoEventDispatcher;
    }
}
