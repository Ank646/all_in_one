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
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.services.base.ServiceException;
import de.znt.services.restclient.TiRestClientService;
import de.znt.services.restclient.TiRestClientServiceImpl;
import de.znt.services.tw.operation.*;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.nio.charset.Charset;
import java.util.LinkedHashMap;

public class TwServiceImpl
    implements TwService
{
    private static final Log _logger = LogFactory.getLog(TwServiceImpl.class);

    TiRestClientServiceImpl _restClient;

    public TwServiceImpl(TiRestClientServiceImpl restClient)
    {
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
        return connected;
    }

    public TwLoginResponse sendTwLoginRequest(TwLoginRequest request)
        throws ServiceException, JsonProcessingException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");
        TwLoginResponse twLoginResponse = new TwLoginResponse();
        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        String contentType = request.getMediaType();

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("srvname", request.getSrvname());
        linkedHashMap.put("command", request.getCommand());
        linkedHashMap.put("arguments", request.getArguments());

        ObjectMapper mapper = new ObjectMapper();
        String content = mapper.writeValueAsString(linkedHashMap);

        _restClient.setHttpRequestHeaderAccept(contentType);
        try
        {
            String result = _restClient.sendPost(resourcePath, charset, contentType, content);
            twLoginResponse = mapper.readValue(result, TwLoginResponse.class);
            twLoginResponse.setSuccess(true);
            _logger.debug("RESPONSE: [" + result + "]");
        }
        catch (ServiceException e)
        {
            String errorMsg = e.getMessage();
            twLoginResponse = mapper.readValue(errorMsg, TwLoginResponse.class);
            twLoginResponse.setSuccess(false);
            _logger.debug("RESPONSE: [" + errorMsg + "]");
        }
        return twLoginResponse;
    }

    public TwBinSumResponse sendTwBinSumRequest(TwBinSumRequest request)
        throws ServiceException, JsonProcessingException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");
        TwBinSumResponse twBinSumResponse = new TwBinSumResponse();
        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        String contentType = request.getMediaType();

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("scriptname", request.getScriptname());
        linkedHashMap.put("arguments", request.getArguments());

        ObjectMapper mapper = new ObjectMapper();
        String content = mapper.writeValueAsString(linkedHashMap);

        _restClient.setHttpRequestHeaderAccept(contentType);
        try
        {
            String result = _restClient.sendPost(resourcePath, charset, contentType, content);
            twBinSumResponse = mapper.readValue(result, TwBinSumResponse.class);
            twBinSumResponse.setSuccess(true);
            _logger.debug("RESPONSE: [" + result + "]");
        }
        catch (ServiceException e)
        {
            String errorMsg = e.getMessage();
            twBinSumResponse = mapper.readValue(errorMsg, TwBinSumResponse.class);
            twBinSumResponse.setSuccess(false);
            _logger.debug("RESPONSE: [" + errorMsg + "]");
        }
        return twBinSumResponse;
    }

    public TwRunScriptResponse sendTwRunScriptRequest(TwRunScriptRequest request)
        throws ServiceException, JsonProcessingException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");
        TwRunScriptResponse twRunScriptResponse = new TwRunScriptResponse();
        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        String contentType = request.getMediaType();

        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        String content = request.getContent();
        _restClient.setHttpRequestHeaderAccept(contentType);
        try
        {
            //String result = _restClient.sendRequestBody(resourcePath,charset,contentType,content);
            String result = _restClient.sendPostRequest(request);
            twRunScriptResponse = mapper.readValue(result, TwRunScriptResponse.class);
            twRunScriptResponse.setSuccess(true);
            _logger.debug("RESPONSE: [" + result + "]");
        }
        catch (Exception e)
        {
            String errorMsg = e.getMessage();
            twRunScriptResponse = mapper.readValue(errorMsg, TwRunScriptResponse.class);
            twRunScriptResponse.setSuccess(false);
            _logger.debug("RESPONSE: [" + errorMsg + "]");
        }
        return twRunScriptResponse;
    }

    public TwLogoutResponse sendTwLogoutRequest(TwLogoutRequest request)
        throws ServiceException, JsonProcessingException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");
        TwLogoutResponse twLogoutResponse = new TwLogoutResponse();
        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        String contentType = request.getMediaType();

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("srvname", request.getSrvname());
        linkedHashMap.put("command", request.getCommand());
        linkedHashMap.put("arguments", request.getArguments());

        ObjectMapper mapper = new ObjectMapper();
        String content = mapper.writeValueAsString(linkedHashMap);

        _restClient.setHttpRequestHeaderAccept(contentType);
        try
        {
            String result = _restClient.sendPost(resourcePath, charset, contentType, content);
            twLogoutResponse = mapper.readValue(result, TwLogoutResponse.class);
            twLogoutResponse.setSuccess(true);
            _logger.debug("RESPONSE: [" + result + "]");
        }
        catch (ServiceException e)
        {
            String errorMsg = e.getMessage();
            twLogoutResponse = mapper.readValue(errorMsg, TwLogoutResponse.class);
            twLogoutResponse.setSuccess(false);
            _logger.debug("RESPONSE: [" + errorMsg + "]");
        }
        return twLogoutResponse;
    }

    public TwLotCloseResponse sendTwLotCloseRequest(TwLotCloseRequest request)
        throws ServiceException, JsonProcessingException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");
        TwLotCloseResponse twLotCloseResponse = new TwLotCloseResponse();
        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        String contentType = request.getMediaType();

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("srvname", request.getSrvname());
        linkedHashMap.put("command", request.getCommand());
        linkedHashMap.put("arguments", request.getArguments());

        ObjectMapper mapper = new ObjectMapper();
        String content = mapper.writeValueAsString(linkedHashMap);

        _restClient.setHttpRequestHeaderAccept(contentType);
        try
        {
            String result = _restClient.sendPost(resourcePath, charset, contentType, content);
            twLotCloseResponse = mapper.readValue(result, TwLotCloseResponse.class);
            twLotCloseResponse.setSuccess(true);
            _logger.debug("RESPONSE: [" + result + "]");
        }
        catch (ServiceException e)
        {
            String errorMsg = e.getMessage();
            twLotCloseResponse = mapper.readValue(errorMsg, TwLotCloseResponse.class);
            twLotCloseResponse.setSuccess(false);
            _logger.debug("RESPONSE: [" + errorMsg + "]");
        }
        return twLotCloseResponse;
    }

}
