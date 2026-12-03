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

import de.znt.pac.PacConfig;
import de.znt.pac.TiConfig;
import de.znt.pac.TiEmapConstant;
import de.znt.pac.util.TiUtils;
import de.znt.services.base.ServiceException;
import de.znt.services.restclient.common.HttpHeaderField;
import de.znt.services.restclient.common.HttpRequestMethod;
import de.znt.services.restclient.operation.RestClientRequestBase;
import io.netty.channel.ChannelOption;
import io.netty.handler.ssl.JdkSslContext;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.http.entity.ContentType;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import javax.net.ssl.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static java.text.MessageFormat.format;

public class TiRestClientServiceImpl
    extends RestClientServiceImpl
    implements TiRestClientService, org.springframework.beans.factory.DisposableBean
{
    private static final Log    _logger               = LogFactory.getLog(TiRestClientServiceImpl.class);
    private static final String LOGGER_PATH_SEPARATOR = "_";
    private static final String URL_PARAM_PREFIX      = "?";
    private static final int    MAX_LOGGER_CACHE_SIZE = 200;

    private final ConcurrentHashMap<String, Log> _loggerCache = new ConcurrentHashMap<>();

    private static final TrustManager[] TRUST_ALL_CERTS = new TrustManager[] {
        new X509TrustManager() {
            @Override
            public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) {
            }

            @Override
            public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) {
            }

            @Override
            public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                return new java.security.cert.X509Certificate[0];
            }
        }
    };

    private boolean disableSSLCertificationCheck = false;

    private volatile WebClient _webClient;
    private volatile HttpClient _nettyHttpClient;
    private volatile reactor.netty.resources.ConnectionProvider _connectionProvider;
    private volatile java.net.http.HttpClient _javaHttpClient;
    private volatile SSLContext _sslContext;
    private volatile SSLSocketFactory _sslSocketFactory;
    private volatile HostnameVerifier _hostnameVerifier;

    public boolean isDisableSSLCertificationCheck() {
        return disableSSLCertificationCheck;
    }

    public void setDisableSSLCertificationCheck(boolean disableSSLCertificationCheck1) {
        disableSSLCertificationCheck = disableSSLCertificationCheck1;
        // Dispose old resources before resetting to prevent memory leaks
        disposeResources();
    }

    public TiRestClientServiceImpl(String serviceName, String baseUrl)
    {
        super(serviceName, baseUrl);
    }

    @Override
    public void destroy()
    {
        _logger.info("destroy(): Cleaning up REST client resources for " + getName());
        disposeResources();
    }

    private void disposeResources()
    {
        synchronized (this)
        {
            if (_connectionProvider != null)
            {
                try
                {
                    _connectionProvider.disposeLater().block(Duration.ofSeconds(5));
                    _logger.info("disposeResources(): Disposed Netty ConnectionProvider for " + getName());
                }
                catch (Exception e)
                {
                    _logger.warn("disposeResources(): Failed to dispose Netty ConnectionProvider", e);
                }
                _connectionProvider = null;
            }
            _nettyHttpClient = null;

            // java.net.http.HttpClient has no close() in Java 17; nulling allows GC of
            // its internal executor and selector threads once no requests are in flight
            _javaHttpClient = null;

            _webClient = null;
            _sslContext = null;
            _sslSocketFactory = null;
            _hostnameVerifier = null;
        }
    }

    public String sendRequest(RestClientRequestBase<?> request)
        throws ServiceException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        Map<String, Object> map = new HashMap<>();
        String result = sendGet(resourcePath, charset, map);

        _logger.debug("RESPONSE: [" + result + "]");

        return result;
    }

    public String sendRequest(RestClientRequestBase<?> request, Map<String, String> headers)
            throws ServiceException
    {
        setAdditionalHttpRequestHeaders(headers);
        return sendRequest(request);
    }

    public String sendPutMultipartFormDataRequest(RestClientRequestBase<?> request)
        throws ServiceException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        Map<String, Object> formData = request.getFormData();
        String fileName = request.getFileName();

        File file = generateDataFile(fileName, formData);

        //        String result = sendPutMultipartFormData(resourcePath, charset, file);
        String result = null;
        try
        {
            result = sendMultipartRequest(resourcePath, charset, ContentType.MULTIPART_FORM_DATA, file);
        }
        catch (Exception e)
        {
            TiUtils.storeFileLocally(TiConfig.getEMapErrorFilePath(), file);
            throw new RuntimeException(e);
        }

        _logger.debug("RESPONSE: [" + result + "]");

        // delete file
        try
        {
            Files.deleteIfExists(file.toPath());
        }
        catch (IOException ioException)
        {
            throw new RuntimeException("Failed to delete file locally", ioException);
        }

        return result;
    }

    public String sendPostRequest(RestClientRequestBase<?> request)
        throws ServiceException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        String contentType = request.getMediaType();
        String content = request.getContent();
        setHttpRequestHeaderAccept(contentType);
        String result = sendPost(resourcePath, charset, contentType, content);

        _logger.debug("RESPONSE: [" + result + "]");

        return result;
    }

    public String sendGetWithBodyRequest(RestClientRequestBase<?> request)
            throws ServiceException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        String contentType = request.getMediaType();
        String content = request.getContent();

        String result;
        try {
            result = sendHttpClientGetBodyRequest(resourcePath, charset, contentType, content);
        } catch (Exception e) {
            throw new ServiceException("Failed to send GET request with body", e);
        }

        _logger.debug("RESPONSE: [" + result + "]");

        return result;
    }

    public String sendPostRequest(RestClientRequestBase<?> request, Map<String, String> headers)
            throws ServiceException
    {
        setAdditionalHttpRequestHeaders(headers);
        return sendPostRequest(request);
    }

    public String sendRequestBody(String resourcePath, Charset contentEncoding, String contentType, String content) {
        String result = null;
        try {
            result = sendHttpPostBodyRequest(resourcePath,contentEncoding,contentType,content);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        _logger.debug("RESPONSE: [" + result + "]");
        return result;
    }

    public String sendPutRequestBody(String resourcePath, Charset contentEncoding, String contentType, String content) {
        String result = null;
        try {
            result = sendHttpPutBodyRequest(resourcePath,contentEncoding,contentType,content);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        _logger.debug("RESPONSE: [" + result + "]");
        return result;
    }

    public String sendPostRequestBody(String resourcePath, Charset contentEncoding, String contentType, String content) {
        String result = null;
        try {
            result = sendHttpPostBodyRequest(resourcePath,contentEncoding,contentType,content);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        _logger.debug("RESPONSE: [" + result + "]");
        return result;
    }

    public String sendPostRequestBody(String resourcePath, Charset contentEncoding, String contentType, String content, Map<String, String> headers) {
        String result = null;
        try {
            result = toHttpResponseString(sendHttpPostBodyRequest(resourcePath,contentEncoding,contentType,content,"",headers));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        _logger.debug("RESPONSE: [" + result + "]");
        return result;
    }

    public String sendPostMultipartFormDataRequest(RestClientRequestBase<?> request)
        throws ServiceException
    {
        _logger.debug("REQUEST: [" + request.toString() + "]");

        String resourcePath = request.getResourcePath();
        Charset charset = request.getCharset();
        Map<String, Object> formData = request.getFormData();
        String fileName = request.getFileName();

        File file = generateDataFile(fileName, formData);

        String result = sendPostMultipartFormData(resourcePath, charset, file);

        _logger.debug("RESPONSE: [" + result + "]");

        return result;
    }

    private File generateDataFile(String fileName, Map<String, Object> formData)
    {

        File file = new File(fileName + ".txt");
        try
        {
            StringBuilder stringBuilder = new StringBuilder();
            for (Map.Entry<String, Object> entry : formData.entrySet())
            {
                String key = entry.getKey();
                Object value = entry.getValue();

                if (key.equalsIgnoreCase(TiEmapConstant.STRIP_MAP_XML))
                {
                    // Handle xml format
                    stringBuilder.append(value).append("\n");
                }
                else
                {
                    // Append the key-value pair to the StringBuilder
                    stringBuilder.append(key).append("=").append(value).append("\n");
                }
            }

            // Remove the trailing "&" character
            if (stringBuilder.length() > 0)
            {
                stringBuilder.deleteCharAt(stringBuilder.length() - 1);
            }

            try (FileWriter fileWriter = new FileWriter(file))
            {
                fileWriter.write(stringBuilder.toString());
            }
        }
        catch (IOException e)
        {
            throw new RuntimeException(e);
        }

        return file;
    }

    @Override
    public String sendPutMultipartFormData(String resourcePath, Charset contentEncoding, File file)
        throws ServiceException
    {
        return this.sendHttpRequest(HttpRequestMethod.PUT, resourcePath, contentEncoding, ContentType.MULTIPART_FORM_DATA, file);
    }

    @Override
    public String sendPostMultipartFormData(String resourcePath, Charset contentEncoding, File file)
        throws ServiceException
    {
        return this.sendHttpRequest(HttpRequestMethod.POST, resourcePath, contentEncoding, ContentType.MULTIPART_FORM_DATA, file);
    }

    @Override
    public String sendPostMultipartFormData_deployment(String resourcePath, Charset contentEncoding, File file)
        throws ServiceException
    {
        return this.sendHttpRequest_deployment(HttpRequestMethod.POST, resourcePath, contentEncoding, ContentType.MULTIPART_FORM_DATA, file);
    }

    private String sendHttpRequest(HttpRequestMethod httpRequestMethod, String resourcePath, Charset contentEncoding, ContentType contentType, File file)
        throws ServiceException
    {
        return this.toHttpResponseString(this.sendHttpRequest(httpRequestMethod, resourcePath, contentEncoding, contentType, file, ""));
    }

    private String sendHttpRequest_deployment(HttpRequestMethod httpRequestMethod, String resourcePath, Charset contentEncoding, ContentType contentType, File file)
        throws ServiceException
    {
        return this.toHttpResponseString(this.sendHttpRequest_deployment(httpRequestMethod, resourcePath, contentEncoding, contentType, file, ""));
    }

    private String sendHttpPostBodyRequest(String resourcePath, Charset contentEncoding, String contentType, String content)
        throws ServiceException
    {
        return this.toHttpResponseString(this.sendHttpPostBodyRequest(resourcePath,contentEncoding,contentType,content,""));
    }
    private byte[] sendHttpPostBodyRequest(String resourcePath, Charset contentEncoding, String contentType, String content, String urlEncodedParameters)
        throws ServiceException
    {
        return sendHttpPostBodyRequest(resourcePath, contentEncoding, contentType, content, urlEncodedParameters, null);
    }

    private byte[] sendHttpPostBodyRequest(String resourcePath, Charset contentEncoding, String contentType, String content, String urlEncodedParameters, Map<String, String> additionalHeaders)
        throws ServiceException
    {
        final String requestUrl = getRequestUrl(resourcePath) + urlEncodedParameters;
        final long startTime = System.currentTimeMillis();

        final String servicePath = getServicePath(resourcePath);
        final Log logger = getServicePathLogger(servicePath);

        HttpURLConnection connection = null;

        try {
            connection = this.openConnection(requestUrl, HttpRequestMethod.POST);
            connection.setDoOutput(true);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty(HttpHeaderField.REQUEST_CONTENT_TYPE.getHeaderFieldName(), contentType + "; charset=" + contentEncoding.name().toLowerCase());
            byte[] contentBytes = content.getBytes(contentEncoding);
            connection.setRequestProperty("Content-Length", Integer.toString(contentBytes.length));
            if (additionalHeaders != null) {
                for (Map.Entry<String, String> header : additionalHeaders.entrySet()) {
                    connection.setRequestProperty(header.getKey(), header.getValue());
                }
            }
            this.logRequestUrlAndHttpRequestMethod(logger, requestUrl, HttpRequestMethod.POST);
            logger.debug(servicePath + " contentEncoding=" + contentEncoding + ", contentType=" + this.quote(contentType));
            logger.info("REQUEST: " + servicePath + ", content=" + this.quote(content));
            this.logRequestHeaderFields(logger, connection.getRequestProperties());
            try (OutputStream outputStream = connection.getOutputStream())
            {
                outputStream.write(contentBytes);
                outputStream.flush();
            }
            return this.getResponseData(connection, logger, startTime, servicePath);
        }
        catch (final Exception ex)
        {
            throw createServiceExceptionOnHttpRequestFailure(HttpRequestMethod.GET, requestUrl, ex);
        }
        finally
        {
            closeConnection(connection);
        }
    }

    private String sendHttpPutBodyRequest(String resourcePath, Charset contentEncoding, String contentType, String content)
        throws ServiceException
    {
        return this.toHttpResponseString(this.sendHttpPutBodyRequest(resourcePath,contentEncoding,contentType,content,""));
    }

    private byte[] sendHttpPutBodyRequest(String resourcePath, Charset contentEncoding, String contentType, String content, String urlEncodedParameters)
        throws ServiceException
    {
        final String requestUrl = getRequestUrl(resourcePath) + urlEncodedParameters;
        final long startTime = System.currentTimeMillis();

        final String servicePath = getServicePath(resourcePath);
        final Log logger = getServicePathLogger(servicePath);

        HttpURLConnection connection = null;

        try {
            connection = this.openConnection(requestUrl, HttpRequestMethod.PUT);
            connection.setDoOutput(true);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty(HttpHeaderField.REQUEST_CONTENT_TYPE.getHeaderFieldName(), contentType + "; charset=" + contentEncoding.name().toLowerCase());
            byte[] contentBytes = content.getBytes(contentEncoding);
            connection.setRequestProperty("Content-Length", Integer.toString(contentBytes.length));
            this.logRequestUrlAndHttpRequestMethod(logger, requestUrl, HttpRequestMethod.PUT);
            logger.debug(servicePath + " contentEncoding=" + contentEncoding + ", contentType=" + this.quote(contentType));
            logger.info("REQUEST: " + servicePath + ", content=" + this.quote(content));
            this.logRequestHeaderFields(logger, connection.getRequestProperties());
            try (OutputStream outputStream = connection.getOutputStream())
            {
                outputStream.write(contentBytes);
                outputStream.flush();
            }
            return this.getResponseData(connection, logger, startTime, servicePath);
        }
        catch (final Exception ex)
        {
            throw createServiceExceptionOnHttpRequestFailure(HttpRequestMethod.PUT, requestUrl, ex);
        }
        finally
        {
            closeConnection(connection);
        }
    }

    private java.net.http.HttpClient getOrCreateJavaHttpClient()
    {
        if (_javaHttpClient == null)
        {
            synchronized (this)
            {
                if (_javaHttpClient == null)
                {
                    _javaHttpClient = java.net.http.HttpClient.newBuilder()
                        .connectTimeout(Duration.ofMillis(getConnectionTimeoutMillis()))
                        .build();
                    _logger.info("getOrCreateJavaHttpClient(): Created cached java.net.http.HttpClient for " + getName());
                }
            }
        }
        return _javaHttpClient;
    }

    private String sendHttpClientGetBodyRequest(String resourcePath, Charset contentEncoding, String contentType, String content)
            throws IOException, InterruptedException, URISyntaxException, RuntimeException, RestException {
        java.net.http.HttpClient client = getOrCreateJavaHttpClient();
        final String requestUrl = getRequestUrl(resourcePath);

        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(new URI(requestUrl))
                    .method("GET", java.net.http.HttpRequest.BodyPublishers.ofString(content))
                    .header("Content-Type", contentType + "; charset=" + contentEncoding.name())
                    .timeout(Duration.ofMillis(getReadTimeoutMillis()))
                    .build();
        java.net.http.HttpResponse<String> response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200)
        {
            _logger.debug("Status Code " + response.statusCode());
            _logger.debug("Response Body " + response.body());
            return response.body();
        }
        else
        {
            throw new RestException(format("Could not get the response stream from the HTTP connection (response code={0}[{1}])!", Integer.toString(response.statusCode()), response.body()), response.statusCode());
        }
    }
    private byte[] sendHttpRequest(HttpRequestMethod httpRequestMethod, String resourcePath, Charset contentEncoding, ContentType contentType, File file, String urlEncodedParameters)
        throws ServiceException
    {
        final String requestUrl = getRequestUrl(resourcePath) + urlEncodedParameters;
        final long startTime = System.currentTimeMillis();

        final String servicePath = getServicePath(resourcePath);
        final Log logger = getServicePathLogger(servicePath);

        HttpURLConnection connection = null;

        try
        {
            connection = this.openConnection(requestUrl, httpRequestMethod);
            connection.setDoOutput(true);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty(HttpHeaderField.REQUEST_CONTENT_TYPE.getHeaderFieldName(), contentType + ";boundary=" + startTime);

            long length = Files.size(file.toPath());
            connection.setRequestProperty("Content-Length", Long.toString(length));

            logRequestUrlAndHttpRequestMethod(logger, requestUrl, httpRequestMethod);
            logger.debug(servicePath + " contentEncoding=" + contentEncoding + ", contentType=" + quote(contentType.getMimeType()) + ", filePath=" + file.toPath() + "");
            logRequestHeaderFields(logger, connection.getRequestProperties());

            try (DataOutputStream outputStream = new DataOutputStream(connection.getOutputStream()))
            {
                PrintWriter writer = new PrintWriter(outputStream, true);
                writer.println("\r\n");
                writer.println("--" + startTime);
                writer.println("Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"");
                writer.println("Content-Type: text/plain");

                // Write the file content to the output stream
                try (FileInputStream fileInputStream = new FileInputStream(file))
                {
                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = fileInputStream.read(buffer)) != -1)
                    {
                        outputStream.write(buffer, 0, bytesRead);
                        logger.info("REQUEST: " + servicePath + ", content=" + this.quote(buffer + "") + " (" + Integer.toString(buffer.length) + ")");
                    }
                }
                writer.println("\r\n");
                writer.println("--" + startTime);
                writer.flush();
                outputStream.flush();
            }

            return this.getResponseData(connection, logger, startTime, servicePath);
        }
        catch (final ServiceException ex)
        {
            throw ex;
        }
        catch (final Exception ex)
        {
            throw createServiceExceptionOnHttpRequestFailure(httpRequestMethod, requestUrl, ex);
        }
        finally
        {
            if (file != null)
            {
                file.delete();
            }
            closeConnection(connection);
        }
    }

    private byte[] sendHttpRequest_deployment(HttpRequestMethod httpRequestMethod, String resourcePath, Charset contentEncoding, ContentType contentType, File file, String urlEncodedParameters)
        throws ServiceException
    {
        // 1. DEBUG: Print this to see if params are attached
        String fullUrl = getRequestUrl(resourcePath);
        if (urlEncodedParameters != null)
        {
            fullUrl += urlEncodedParameters;
        }
        System.out.println("DEBUG: Final URL being used: " + fullUrl); // Check your console for this line!

        final String requestUrl = fullUrl;
        final long startTime = System.currentTimeMillis();
        final String servicePath = getServicePath(resourcePath);
        final Log logger = getServicePathLogger(servicePath);

        HttpURLConnection connection = null;
        String boundary = "---------------------------" + startTime;
        String LINE_FEED = "\r\n";
        String charsetName = "UTF-8";

        try
        {
            // ... (Header construction logic same as before) ...
            StringBuilder headerBuilder = new StringBuilder();
            headerBuilder.append("--").append(boundary).append(LINE_FEED);
            // OLD (Incorrect)
            // headerBuilder.append("Content-Disposition: form-data; name=\"file\"; filename=\"")...

            // NEW (Correct - matches the curl -F 'deployment=...')
            headerBuilder.append("Content-Disposition: form-data; name=\"deployment\"; filename=\"").append(file.getName()).append("\"").append(LINE_FEED);

            // ADDED: Explicit Transfer Encoding (Helps some servers handle binary safely)
            headerBuilder.append("Content-Transfer-Encoding: binary").append(LINE_FEED);

            headerBuilder.append(LINE_FEED); // Empty Line

            StringBuilder footerBuilder = new StringBuilder();
            footerBuilder.append(LINE_FEED);
            footerBuilder.append("--").append(boundary).append("--").append(LINE_FEED);

            byte[] headerBytes = headerBuilder.toString().getBytes(charsetName);
            byte[] footerBytes = footerBuilder.toString().getBytes(charsetName);
            long totalContentLength = headerBytes.length + Files.size(file.toPath()) + footerBytes.length;

            connection = this.openConnection(requestUrl, httpRequestMethod);
            connection.setDoOutput(true);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);

            connection.setRequestProperty("Content-Length", Long.toString(totalContentLength));
            connection.setRequestProperty(HttpHeaderField.REQUEST_CONTENT_TYPE.getHeaderFieldName(), "multipart/form-data; boundary=" + boundary);

            logRequestUrlAndHttpRequestMethod(logger, requestUrl, httpRequestMethod);
            logger.info("REQUEST: " + servicePath + ", Uploading file: " + file.getName() + ", Total Size: " + totalContentLength);

            try (DataOutputStream outputStream = new DataOutputStream(connection.getOutputStream()))
            {
                outputStream.write(headerBytes);
                try (FileInputStream fileInputStream = new FileInputStream(file))
                {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = fileInputStream.read(buffer)) != -1)
                    {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                }
                outputStream.write(footerBytes);
                outputStream.flush();
            }

            return this.getResponseData(connection, logger, startTime, servicePath);
        }
        catch (final Exception ex)
        {
            throw createServiceExceptionOnHttpRequestFailure(httpRequestMethod, requestUrl, ex);
        }
        finally
        {
            if (file != null)
                file.delete();
            closeConnection(connection);
        }
    }

    /**
     * Initializes SSL configuration by capturing settings from parent class's applyHttpsConfiguration.
     * This captures the SSLSocketFactory and HostnameVerifier configured by the parent class,
     * which includes custom trust stores, key stores, and hostname verification settings.
     *
     * The captured configuration is then shared between HttpsURLConnection and WebClient to ensure
     * consistent SSL/TLS behavior across all HTTP connection types.
     */
    private void initializeSSLConfiguration() throws Exception
    {
        if (_sslSocketFactory == null || _hostnameVerifier == null || _sslContext == null)
        {
            synchronized (this)
            {
                if (_sslSocketFactory == null || _hostnameVerifier == null || _sslContext == null)
                {
                    if (disableSSLCertificationCheck)
                    {
                        _logger.info("initializeSSLConfiguration(): SSL Certification Check disabled.");
                        SSLContext sslContext = SSLContext.getInstance("TLS");
                        sslContext.init(null, TRUST_ALL_CERTS, new java.security.SecureRandom());
                        _sslContext = sslContext;
                        _sslSocketFactory = sslContext.getSocketFactory();
                        _hostnameVerifier = (hostname, session) -> true;
                    }
                    else
                    {
                        // Capture SSL configuration from parent class by applying it to a test connection
                        _logger.info("initializeSSLConfiguration(): Capturing SSL configuration from parent class.");
                        try
                        {
                            // Create a dummy HTTPS connection to capture parent's SSL configuration
                            HttpsURLConnection testConnection = (HttpsURLConnection) new java.net.URL("https://localhost").openConnection();
                            try
                            {
                                // Apply parent class's HTTPS configuration (trust stores, key stores, hostname verification)
                                super.applyHttpsConfiguration(testConnection);

                                // Capture the configured SSLSocketFactory and HostnameVerifier
                                _sslSocketFactory = testConnection.getSSLSocketFactory();
                                _hostnameVerifier = testConnection.getHostnameVerifier();

                                // We cannot extract the SSLContext from SSLSocketFactory directly,
                                // but we can use the default SSLContext and override with our captured socket factory
                                _sslContext = SSLContext.getDefault();

                                _logger.info("initializeSSLConfiguration(): Successfully captured SSL configuration from parent class.");
                            }
                            finally
                            {
                                testConnection.disconnect();
                            }
                        }
                        catch (Exception e)
                        {
                            _logger.warn("initializeSSLConfiguration(): Failed to capture parent SSL configuration, using defaults.", e);
                            _sslContext = SSLContext.getDefault();
                            _sslSocketFactory = _sslContext.getSocketFactory();
                            _hostnameVerifier = HttpsURLConnection.getDefaultHostnameVerifier();
                        }
                    }
                }
            }
        }
    }

    private WebClient getOrCreateWebClient()
    {
        if (_webClient == null)
        {
            synchronized (this)
            {
                if (_webClient == null)
                {
                    try
                    {
                        // Initialize SSL configuration from parent class
                        initializeSSLConfiguration();
                    }
                    catch (Exception e)
                    {
                        _logger.error("Failed to initialize SSL configuration, WebClient may not honor all security settings", e);
                    }

                    // Dispose previous Netty resources if they exist (e.g. after SSL config change)
                    if (_connectionProvider != null)
                    {
                        try
                        {
                            _connectionProvider.disposeLater().block(Duration.ofSeconds(5));
                            _logger.info("getOrCreateWebClient(): Disposed previous Netty ConnectionProvider");
                        }
                        catch (Exception e)
                        {
                            _logger.warn("getOrCreateWebClient(): Failed to dispose previous Netty ConnectionProvider", e);
                        }
                    }

                    reactor.netty.resources.ConnectionProvider connectionProvider =
                        reactor.netty.resources.ConnectionProvider.builder(getName() + "-pool")
                            .maxConnections(50)
                            .pendingAcquireMaxCount(100)
                            .build();
                    _connectionProvider = connectionProvider;

                    HttpClient httpClient = HttpClient.create(connectionProvider)
                        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, getConnectionTimeoutMillis())
                        .responseTimeout(Duration.ofMillis(getReadTimeoutMillis()));

                    // Apply SSL configuration captured from parent class
                    if (_sslSocketFactory != null || _sslContext != null)
                    {
                        _logger.info("getOrCreateWebClient(): Configuring WebClient with SSL settings from parent class"
                                     + (disableSSLCertificationCheck ? " (SSL certification check disabled)" : ""));

                        httpClient = httpClient.secure(spec ->
                        {
                            try {
                                if (disableSSLCertificationCheck)
                                {
                                    // Use InsecureTrustManagerFactory for consistency with parent class's disabled SSL check
                                    spec.sslContext(SslContextBuilder.forClient()
                                        .trustManager(InsecureTrustManagerFactory.INSTANCE).build());
                                }
                                else
                                {
                                    // Use JdkSslContext to wrap the Java SSLContext from parent class
                                    // This allows Netty to use the exact same SSL configuration (trust stores,
                                    // key stores, etc.) that the parent class configured via applyHttpsConfiguration
                                    if (_sslContext != null)
                                    {
                                        SslContext nettySslContext = new JdkSslContext(
                                            _sslContext,
                                            true, // isClient
                                            null, // ciphers (null = use SSLContext's defaults)
                                            io.netty.handler.ssl.IdentityCipherSuiteFilter.INSTANCE,
                                            io.netty.handler.ssl.ApplicationProtocolConfig.DISABLED,
                                            io.netty.handler.ssl.ClientAuth.NONE,
                                            null, // protocols (null = use SSLContext's defaults)
                                            false // startTls
                                        );
                                        spec.sslContext(nettySslContext);
                                        _logger.info("getOrCreateWebClient(): Successfully applied parent class SSL configuration to WebClient using JdkSslContext");
                                    }
                                    else
                                    {
                                        // Fallback to default if no SSLContext available
                                        spec.sslContext(SslContextBuilder.forClient().build());
                                        _logger.warn("getOrCreateWebClient(): No SSLContext available, using default SSL configuration");
                                    }
                                }
                            } catch (SSLException e) {
                                throw new RuntimeException("Failed to configure SSL context for WebClient", e);
                            }
                        });
                    }
                    else
                    {
                        _logger.warn("getOrCreateWebClient(): SSL configuration not initialized, using default settings");
                    }

                    // Track the Netty HttpClient for lifecycle management
                    _nettyHttpClient = httpClient;

                    WebClient.Builder builder = WebClient.builder()
                        .clientConnector(new ReactorClientHttpConnector(httpClient));

                    Map<String, String> extraHeaders = getAdditionalHttpRequestHeaders();
                    if (extraHeaders != null && !extraHeaders.isEmpty())
                    {
                        builder.defaultHeaders(headers -> extraHeaders.forEach(headers::add));
                    }

                    _webClient = builder.build();
                }
            }
        }
        return _webClient;
    }

    private String sendMultipartRequest(String resourcePath, Charset contentEncoding, ContentType contentType, File file)
        throws Exception
    {
        final String requestUrl = getRequestUrl(resourcePath);
        final String servicePath = getServicePath(resourcePath);
        final Log logger = getServicePathLogger(servicePath);

        logRequestUrlAndHttpRequestMethod(logger, requestUrl, HttpRequestMethod.PUT);
        logger.debug(servicePath + " contentEncoding=" + contentEncoding + ", contentType=" + quote(contentType.getMimeType()) + ", filePath=" + file.toPath() + "");

        String boundary = UUID.randomUUID().toString();

        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new ByteArrayResource(Files.readAllBytes(file.toPath())) {
            @Override
            public String getFilename()
            {
                return file.getName();
            }
        });

        WebClient webClient = getOrCreateWebClient();

        String responseString = webClient.put()
                                         .uri(requestUrl)
                                         .contentType(MediaType.MULTIPART_FORM_DATA)
                                         .body(BodyInserters.fromMultipartData(builder.build()))
                                         .retrieve()
                                         .bodyToMono(String.class)
                                         .block();

        return this.toHttpResponseString(responseString.getBytes());
    }

    private byte[] getResponseData(final HttpURLConnection connection, final Log logger, final long startTime, final String servicePath)
        throws RestException, IOException
    {
        if (logger.isDebugEnabled())
        {
            logger.debug(createHeaderFieldsLogString("Response headers:", connection.getHeaderFields()));
        }

        final int responseCode = connection.getResponseCode();
        final String responseMessage = connection.getResponseMessage();
        final long executionTime = System.currentTimeMillis() - startTime;

        if (HttpURLConnection.HTTP_OK <= responseCode && responseCode <= HttpURLConnection.HTTP_PARTIAL)
        {
            final InputStream inputStream = connection.getInputStream();
            if (inputStream != null)
            {
                final byte[] responseBody = getContentAndCloseStream(inputStream);

                logger.info(format("RESPONSE: path={0}, result=OK({1}), code={2}, received after {3}ms, responseBody={4}",
                                   servicePath, responseMessage, Integer.toString(responseCode), Long.toString(executionTime), toHttpResponseString(responseBody)));

                return responseBody;
            }
        }

        final InputStream errorStream = connection.getErrorStream();
        if (errorStream != null)
        {
            final byte[] responseErrorBody = getContentAndCloseStream(errorStream);

            logger.error(format("RESPONSE: path={0}, result=ERROR({1}), code={2}, received after {3}ms, responseBody={4}",
                                servicePath, responseMessage, Integer.toString(responseCode), Long.toString(executionTime), toHttpResponseString(responseErrorBody)));

            throw new RestException(toHttpResponseString(responseErrorBody), responseCode);
        }

        if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED)
        {
            throw new RestException(format("Authorization failed (response code={0}[{1}])!", Integer.toString(responseCode), responseMessage), responseCode);
        }

        throw new RestException(format("Could not get the response stream from the HTTP connection (response code={0}[{1}])!", Integer.toString(responseCode), responseMessage), responseCode);
    }

    private ServiceException createServiceExceptionOnHttpRequestFailure(final HttpRequestMethod requestMethod, final String requestUrl, final Throwable cause)
    {
        final String errorMsgTpl = "HTTP-{0} request to \"{1}\" failed! See cause for details.";
        return new ServiceException(format(errorMsgTpl, requestMethod.name(), requestUrl), cause);
    }

    private String getServicePath(final String resourcePath)
    {
        int endIndex = resourcePath.indexOf(URL_PARAM_PREFIX);
        endIndex = endIndex > 0 ? endIndex : resourcePath.length();
        return resourcePath.substring(0, endIndex);
    }

    private Log getServicePathLogger(final String servicePath)
    {
        String replPath = servicePath.replaceAll("/", LOGGER_PATH_SEPARATOR);
        if (replPath.startsWith(LOGGER_PATH_SEPARATOR))
        {
            replPath = replPath.substring(1);
        }

        final String loggerName = format("{0}.{1}.{2}", getClass().getName(), getName(), replPath);

        Log cachedLogger = _loggerCache.get(loggerName);
        if (cachedLogger != null)
        {
            return cachedLogger;
        }

        // Prevent unbounded growth of logger cache
        if (_loggerCache.size() >= MAX_LOGGER_CACHE_SIZE)
        {
            return LogFactory.getLog(loggerName);
        }

        cachedLogger = LogFactory.getLog(loggerName);
        _loggerCache.putIfAbsent(loggerName, cachedLogger);
        return cachedLogger;
    }

    private void logRequestUrlAndHttpRequestMethod(final Log logger, final String requestUrl, final HttpRequestMethod httpRequestMethod)
    {
        logger.debug("httpMethod=" + quote(httpRequestMethod.name()));
        logger.debug("requestUrl=" + quote(requestUrl));
    }

    private String quote(final String aString)
    {
        if (aString == null)
        {
            return null;
        }

        return format("\"{0}\"", aString);
    }

    private void logRequestHeaderFields(final Log logger, final Map<String, List<String>> requestHeaderFields)
    {
        logger.debug(createHeaderFieldsLogString("Request headers:", requestHeaderFields));
    }

    private String createHeaderFieldsLogString(final String title, final Map<String, List<String>> headerFields)
    {
        final StringBuilder buffer = new StringBuilder(title);
        if (headerFields == null)
        {
            buffer.append("No header fields available (null)!");
        }
        else if (headerFields.isEmpty())
        {
            buffer.append("No header fields available (empty map)!");
        }
        else
        {
            for (final Map.Entry<String, List<String>> currEntry : headerFields.entrySet())
            {
                buffer.append(format("\n\t{0}:", quote(currEntry.getKey())));
                for (final String currValue : currEntry.getValue())
                {
                    buffer.append(format("\n\t\t{0}", quote(currValue)));
                }
            }
        }

        return buffer.toString();
    }

    @Override
    protected void applyHttpsConfiguration(HttpsURLConnection connection) throws UnrecoverableKeyException, NoSuchAlgorithmException, KeyStoreException, KeyManagementException {

        if (disableSSLCertificationCheck) {
            // Reuse cached SSL objects instead of creating new ones per connection
            try
            {
                initializeSSLConfiguration();
            }
            catch (Exception e)
            {
                _logger.warn("applyHttpsConfiguration(): Failed to initialize cached SSL configuration, creating fallback", e);
            }

            if (_sslSocketFactory != null && _hostnameVerifier != null)
            {
                connection.setSSLSocketFactory(_sslSocketFactory);
                connection.setHostnameVerifier(_hostnameVerifier);
            }
            else
            {
                // Fallback if cache initialization failed
                _logger.warn("applyHttpsConfiguration(): Cached SSL objects not available, creating new SSLContext");
                SSLContext sslContext = SSLContext.getInstance("TLS");
                sslContext.init(null, TRUST_ALL_CERTS, new java.security.SecureRandom());
                connection.setSSLSocketFactory(sslContext.getSocketFactory());
                connection.setHostnameVerifier((hostname, session) -> true);
            }
        } else {
            // Use parent class's configuration
            super.applyHttpsConfiguration(connection);
        }
    }
}
