//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package de.znt.services.rms;

import de.znt.pac.deo.BindingParameter;
import de.znt.pac.deo.DeoManager;
import de.znt.pac.deo.RequiresDeoEventDispatcher;
import de.znt.pac.deo.error.DeoConfigException;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.pac.deo.trigger.TriggerIdentifier;
import de.znt.rms.jmsparser.base.JmsParserBase;
import de.znt.rms.jmsparser.base.MessageHeader;
import de.znt.rms.jmsparser.base.MessageStatus;
import de.znt.rms.jmsparser.base.ReplyBase;
import de.znt.rms.jmsparser.base.RequestBase;
import de.znt.rms.jmsparser.common.ParserEnum;
import de.znt.rms.jmsparser.common.ParserEnum.HeaderType;
import de.znt.rms.jmsparser.common.ParserEnum.ServiceName;
import de.znt.rms.jmsparser.common.ParserEnum.Status;
import de.znt.rms.jmsparser.converter.JmsFormMessage;
import de.znt.rms.jmsparser.parserclass.inbound.reply.HoldRecipeReply;
import de.znt.rms.jmsparser.parserclass.inbound.reply.ReleaseRecipeReply;
import de.znt.rms.jmsparser.parserclass.inbound.reply.RequestRecipeReply;
import de.znt.rms.jmsparser.parserclass.inbound.reply.UpdateRecipeUsageReply;
import de.znt.rms.jmsparser.parserclass.inbound.reply.UploadRecipeReply;
import de.znt.rms.jmsparser.parserclass.inbound.reply.ValidateRecipeReply;
import de.znt.rms.jmsparser.parserclass.inbound.request.HoldRecipeRequest;
import de.znt.rms.jmsparser.parserclass.inbound.request.ReleaseRecipeRequest;
import de.znt.rms.jmsparser.parserclass.inbound.request.RequestRecipeRequest;
import de.znt.rms.jmsparser.parserclass.inbound.request.UpdateRecipeUsageRequest;
import de.znt.rms.jmsparser.parserclass.inbound.request.UploadRecipeRequest;
import de.znt.rms.jmsparser.parserclass.inbound.request.ValidateRecipeRequest;
import de.znt.rms.jmsparser.parserclass.outbound.reply.DeleteEquipmentRecipeReply;
import de.znt.rms.jmsparser.parserclass.outbound.reply.DownloadEquipmentRecipeReply;
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentRecipeListReply;
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentRecipeUploadReply;
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentStatusReply;
import de.znt.rms.jmsparser.parserclass.outbound.request.DeleteEquipmentRecipeRequest;
import de.znt.rms.jmsparser.parserclass.outbound.request.DownloadEquipmentRecipeRequest;
import de.znt.rms.jmsparser.parserclass.outbound.request.RequestEquipmentRecipeListRequest;
import de.znt.rms.jmsparser.parserclass.outbound.request.RequestEquipmentRecipeUploadRequest;
import de.znt.rms.jmsparser.parserclass.outbound.request.RequestEquipmentStatusRequest;
import de.znt.services.base.ConnectionObserver;
import de.znt.services.base.ConnectionObservers;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ObservableConnection;
import de.znt.services.base.ServiceException;
import de.znt.services.base.trigger.TriggerBindingData;
import de.znt.services.base.trigger.TriggerDescriptor;
import de.znt.util.error.ErrorManager;
import de.znt.util.exception.DuplicateItemException;
import de.znt.services.jms.JmsInterfaceImpl;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.annotation.PostConstruct;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.springframework.beans.factory.annotation.Autowired;

public class RmsServiceImpl implements RmsService, ExternalService, RequiresDeoEventDispatcher, MessageListener, ConnectionListener, ObservableConnection {
    private static final Logger LOG = LogManager.getLogger(RmsServiceImpl.class);
    private final String _name;
    private DeoEventDispatcher _deoEventDispatcher;
    private final JmsConnector _connector;
    private ExternalServiceResolver _externalServiceResolver;
    @Autowired
    private DeoManager _deoManager;
    private String _authenticationToken = "";
    private final Map<String, String> _connectedEquipment;
    private final Map<String, List<RequestHandler>> _requestHandlers = new LinkedHashMap();
    private final ConnectionObservers _connectionObservers = new ConnectionObservers();
    private String _hostName = "";
    private Boolean _separateEquipmentTriggers = false;
    private String _deoTriggerProvider = "";
    private String _deoTriggerCategory = "";
    private int _maxFieldLogLength = 0;

    public static final String TRIGGER_REQUEST_EQUIPMENT_STATUS        = "RequestEquipmentStatus";
    public static final String TRIGGER_REQUEST_EQUIPMENT_RECIPE_LIST   = "RequestEquipmentRecipeList";
    public static final String TRIGGER_REQUEST_EQUIPMENT_RECIPE_UPLOAD = "RequestEquipmentRecipeUpload";
    public static final String TRIGGER_DOWNLOAD_EQUIPMENT_RECIPE       = "DownloadEquipmentRecipe";
    public static final String TRIGGER_DELETE_EQUIPMENT_RECIPE         = "DeleteEquipmentRecipe";

    public RmsServiceImpl(String name, Map<String, String> connectedEquipment, JmsConnectorConfig config) {
        if (name != null && !name.isBlank()) {
            if (connectedEquipment != null && !connectedEquipment.isEmpty()) {
                this._connectedEquipment = new LinkedHashMap();
                Iterator var4 = connectedEquipment.entrySet().iterator();

                while(true) {
                    while(true) {
                        while(var4.hasNext()) {
                            Map.Entry<String, String> entry = (Map.Entry)var4.next();
                            String equipmentName = (String)entry.getKey();
                            String serviceName = (String)entry.getValue();
                            LOG.info("Adding equipment '{}' controlled by external service '{}'", equipmentName, serviceName);
                            if (equipmentName != null && !equipmentName.isBlank()) {
                                if (serviceName != null && !serviceName.isBlank()) {
                                    this._connectedEquipment.put(equipmentName, serviceName);
                                } else {
                                    LOG.error("An invalid external service name has been given");
                                }
                            } else {
                                LOG.error("An invalid equipment name has been given");
                            }
                        }

                        this._name = name;
                        this._connector = new JmsConnector(config, this, this, new ArrayList(this._connectedEquipment.keySet()));
                        return;
                    }
                }
            } else {
                throw new IllegalArgumentException("At least one mapping from an equipment name to a service name must be provided");
            }
        } else {
            throw new IllegalArgumentException("A service name must be provided");
        }
    }

    public String getName() {
        return this._name;
    }

    public void initialize() throws ServiceException {
        this.setupConnectionTriggers();
        this.setupTriggersForIncomingRequests();
        this._connector.connect();
    }

    public void terminate() throws ServiceException {
        try {
            this._connector.disconnect();
        } catch (Exception var2) {
            throw new ServiceException("Closing the connection to the JMS broker failed", var2);
        }
    }

    public void testConnection() throws ServiceException {
        this._connector.testConnection();
        Iterator var1 = this._connectedEquipment.entrySet().iterator();

        while(var1.hasNext()) {
            Map.Entry<String, String> entry = (Map.Entry)var1.next();
            String equipmentServiceName = (String)entry.getValue();
            ExternalService service = this._externalServiceResolver.getService(equipmentServiceName);
            if (service == null) {
                LOG.error("Could not find an external service instance with the name '{}'", equipmentServiceName);
            } else {
                try {
                    service.testConnection();
                } catch (Exception var6) {
                    LOG.warn("The external service with the name '{}' is not yet connected to its external system", service.getName());
                }
            }
        }

    }

    public boolean isConnected() {
        try {
            this._connector.testConnection();
            return true;
        } catch (ServiceException var2) {
            LOG.info("Connection test for '{}' failed with {}.", this.getName(), var2.getMessage());
            return false;
        }
    }

    public void setDeoEventDispatcher(DeoEventDispatcher dispatcher) {
        this._deoEventDispatcher = dispatcher;
    }

    public String onNewMessage(String message) {
        long startTimeMillis = System.currentTimeMillis();
        MessageHeader requestHeader = (MessageHeader)null;

        MessageStatus status;
        try {
            requestHeader = JmsFormMessage.parseJsonToHeaderObject(message);
        } catch (Throwable var17) {
            LOG.error("Could not read message header from message: {}", message, var17);
            status = this.buildErrorStatus("Could not read message header from message: " + message);
            return this.buildErrorReply(this.createReplyHeader((MessageHeader)null), status);
        }

        try {
            ParserEnum.ServiceName serviceName = requestHeader.getServiceName();
            MessageHeader replyHeader = this.createReplyHeader(requestHeader);
            RequestBase request = this.createRequestObject(serviceName, message);
            if (request == null) {
                status = this.buildErrorStatus("Unsupported service: " + serviceName);
                return this.buildErrorReply(replyHeader, status);
            } else {
                String equipmentName = request.getEquipmentName();
                LOG.info("Handling request '{}' for equipment '{}'", serviceName, equipmentName);
                List<RequestHandler> requestHandlers = (List)this._requestHandlers.get(equipmentName);
                if (requestHandlers == null) {
                    status = this.buildErrorStatus("Unsupported equipment: '" + equipmentName + "'");
                    return this.buildErrorReply(replyHeader, status);
                } else {
                    RequestHandler requestHandler = (RequestHandler)requestHandlers.stream().filter((h) -> {
                        return h.canHandleRequest(serviceName);
                    }).findFirst().orElse((RequestHandler) null);
                    if (requestHandler != null) {
                        String externalServiceName = (String)this._connectedEquipment.get(equipmentName);
                        ExternalService externalService = this._externalServiceResolver.getService(externalServiceName);
                        if (externalService != null) {
                            if (externalService.isConnected()) {
                                ReplyBase reply = requestHandler.handleRequest(request, this, equipmentName, externalService, this._deoEventDispatcher);
                                long processingTime = System.currentTimeMillis() - startTimeMillis;
                                replyHeader.setProcessingTime(processingTime);
                                return JmsFormMessage.createJsonMessage(replyHeader, reply);
                            } else {
                                LOG.error("The equipment '{}' is not connected", equipmentName);
                                status = this.buildErrorStatus("The equipment '" + equipmentName + "' is not connected");
                                return this.buildErrorReply(replyHeader, status);
                            }
                        } else {
                            LOG.error("Could not find service for equipment name '{}'", equipmentName);
                            status = this.buildErrorStatus("Unsupported equipment: '" + equipmentName + "'");
                            return this.buildErrorReply(replyHeader, status);
                        }
                    } else {
                        status = this.buildErrorStatus("No handler available for the service request '" + serviceName + "'");
                        return this.buildErrorReply(replyHeader, status);
                    }
                }
            }
        } catch (Throwable var16) {
            LOG.error("Processing the request message failed. Message={}", message, var16);
            status = this.buildErrorStatus(var16);
            return this.buildErrorReply(this.createReplyHeader(requestHeader), status);
        }
    }

    public void onConnected() {
        this._connectionObservers.notifyConnectionConnected();
        TriggerIdentifier trigger = new TriggerIdentifier("RMS", "Connection", "Connected");
        Map<String, Object> parameters = Map.of("Service", this, "ServiceName", this.getName());
        this.fireTrigger(trigger, parameters);
    }

    public void onDisconnected() {
        this._connectionObservers.notifyConnectionDisconnected();
        TriggerIdentifier trigger = new TriggerIdentifier("RMS", "Connection", "Disconnected");
        Map<String, Object> parameters = Map.of("Service", this, "ServiceName", this.getName());
        this.fireTrigger(trigger, parameters);
    }

    public HoldRecipeReply holdRecipe(HoldRecipeRequest request) throws ServiceException {
        return (HoldRecipeReply)this.sendRequest(ServiceName.HoldRecipe, request, HoldRecipeReply.class);
    }

    public ReleaseRecipeReply releaseRecipe(ReleaseRecipeRequest request) throws ServiceException {
        return (ReleaseRecipeReply)this.sendRequest(ServiceName.ReleaseRecipe, request, ReleaseRecipeReply.class);
    }

    public RequestRecipeReply requestRecipe(RequestRecipeRequest request) throws ServiceException {
        return (RequestRecipeReply)this.sendRequest(ServiceName.RequestRecipe, request, RequestRecipeReply.class);
    }

    public UpdateRecipeUsageReply updateRecipeUsage(final UpdateRecipeUsageRequest request) throws ServiceException {
        return (UpdateRecipeUsageReply)this.sendRequest(ServiceName.UpdateRecipeUsage, request, UpdateRecipeUsageReply.class);
    }

    public UploadRecipeReply uploadRecipe(UploadRecipeRequest request) throws ServiceException {
        return (UploadRecipeReply)this.sendRequest(ServiceName.UploadRecipe, request, UploadRecipeReply.class);
    }

    public ValidateRecipeReply validateRecipe(final ValidateRecipeRequest request) throws ServiceException {
        return (ValidateRecipeReply)this.sendRequest(ServiceName.ValidateRecipe, request, ValidateRecipeReply.class);
    }

    public String getAuthenticationToken() {
        return this._authenticationToken;
    }

    public void setAuthenticationToken(final String authenticationToken) {
        this._authenticationToken = authenticationToken;
    }

    public void addConnectionChangedListener(final ConnectionObserver connectionObserver) {
        this._connectionObservers.addObserver(connectionObserver);
    }

    public void removeConnectionChangedListener(final ConnectionObserver connectionObserver) {
        this._connectionObservers.removeObserver(connectionObserver);
    }

    @PostConstruct
    private void postConstruct() {
        this._externalServiceResolver = new ExternalServiceResolver(this._deoManager);
        if (_maxFieldLogLength > 0) {
            configureJmsMessageLogging();
        }
    }

    private void configureJmsMessageLogging() {
        try {
            LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
            Configuration config = ctx.getConfiguration();
            String loggerName = JmsInterfaceImpl.class.getName() + "." + JmsInterfaceImpl.class.getSimpleName() + "Message";
            LoggerConfig loggerConfig = config.getLoggerConfig(loggerName);
            if (!loggerConfig.getName().equals(loggerName)) {
                loggerConfig = new LoggerConfig(loggerName, Level.ALL, true);
                config.addLogger(loggerName, loggerConfig);
            }
            loggerConfig.addFilter(new MessageLengthFilter(_maxFieldLogLength));
            ctx.updateLoggers();
            LOG.info("JMS field log length limit set to {} characters for logger '{}'", _maxFieldLogLength, loggerName);
        } catch (Exception e) {
            LOG.warn("Failed to install JMS message log length filter", e);
        }
    }

    private String truncateForLog(String text) {
        if (text == null || _maxFieldLogLength <= 0) {
            return text;
        }
        return truncateLargeFields(text, _maxFieldLogLength);
    }

    private static String truncateLargeFields(String message, int maxFieldLength) {
        boolean truncated = false;
        StringBuilder result = new StringBuilder(message.length());
        int i = 0;
        while (i < message.length()) {
            int colonQuote = message.indexOf("\":\"", i);
            if (colonQuote < 0) {
                result.append(message, i, message.length());
                break;
            }
            int valueStart = colonQuote + 3;
            int valueEnd = indexOfUnescapedQuote(message, valueStart);
            if (valueEnd < 0) {
                result.append(message, i, message.length());
                break;
            }
            result.append(message, i, valueStart);
            int valueLength = valueEnd - valueStart;
            if (valueLength > maxFieldLength) {
                result.append(message, valueStart, valueStart + maxFieldLength);
                result.append("...[").append(valueLength).append(" chars truncated]");
                truncated = true;
            } else {
                result.append(message, valueStart, valueEnd);
            }
            i = valueEnd;
        }
        return truncated ? result.toString() : message;
    }

    private static int indexOfUnescapedQuote(String s, int start) {
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') {
                i++;
            } else if (c == '"') {
                return i;
            }
        }
        return -1;
    }

    private static class MessageLengthFilter extends AbstractFilter {
        private final int _maxLength;

        private MessageLengthFilter(int maxLength) {
            this._maxLength = maxLength;
        }

        @Override
        public Result filter(LogEvent event) {
            String message = event.getMessage().getFormattedMessage();
            String truncated = truncateLargeFields(message, _maxLength);
            if (truncated == message) {
                return Result.NEUTRAL;
            }
            LOG.info("{}: {}", event.getLoggerName(), truncated);
            return Result.DENY;
        }
    }

    private void setupTriggersForIncomingRequests() throws ServiceException {
        Iterator var1 = this._connectedEquipment.entrySet().iterator();

        while(var1.hasNext()) {
            Map.Entry<String, String> entry = (Map.Entry)var1.next();
            String equipmentName = (String)entry.getKey();
            String equipmentServiceName = (String)entry.getValue();
            ArrayList<RequestHandler> requestHandlers = new ArrayList();
            this._requestHandlers.put(equipmentName, requestHandlers);
            if (_separateEquipmentTriggers)
            {
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, equipmentServiceName, TRIGGER_DELETE_EQUIPMENT_RECIPE, "Delete a recipe from the equipment", ServiceName.DeleteEquipmentRecipe, DeleteEquipmentRecipeRequest.class, DeleteEquipmentRecipeReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, equipmentServiceName, TRIGGER_DOWNLOAD_EQUIPMENT_RECIPE, "Transfer a recipe from the RMS to the equipment", ServiceName.DownloadEquipmentRecipe, DownloadEquipmentRecipeRequest.class, DownloadEquipmentRecipeReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, equipmentServiceName, TRIGGER_REQUEST_EQUIPMENT_RECIPE_LIST, "Transfer the list of recipes from the equipment to the RMS", ServiceName.RequestEquipmentRecipeList, RequestEquipmentRecipeListRequest.class, RequestEquipmentRecipeListReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, equipmentServiceName, TRIGGER_REQUEST_EQUIPMENT_RECIPE_UPLOAD, "Transfer a recipe from the equipment to the RMS", ServiceName.RequestEquipmentRecipeUpload, RequestEquipmentRecipeUploadRequest.class, RequestEquipmentRecipeUploadReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, equipmentServiceName, TRIGGER_REQUEST_EQUIPMENT_STATUS, "Get the status of the equipment", ServiceName.RequestEquipmentStatus, RequestEquipmentStatusRequest.class, RequestEquipmentStatusReply.class));
            }
            else
            {
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, _deoTriggerCategory, TRIGGER_DELETE_EQUIPMENT_RECIPE, "Delete a recipe from the equipment", ServiceName.DeleteEquipmentRecipe, DeleteEquipmentRecipeRequest.class, DeleteEquipmentRecipeReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, _deoTriggerCategory, TRIGGER_DOWNLOAD_EQUIPMENT_RECIPE, "Transfer a recipe from the RMS to the equipment", ServiceName.DownloadEquipmentRecipe, DownloadEquipmentRecipeRequest.class, DownloadEquipmentRecipeReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, _deoTriggerCategory, TRIGGER_REQUEST_EQUIPMENT_RECIPE_LIST, "Transfer the list of recipes from the equipment to the RMS", ServiceName.RequestEquipmentRecipeList, RequestEquipmentRecipeListRequest.class, RequestEquipmentRecipeListReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, _deoTriggerCategory, TRIGGER_REQUEST_EQUIPMENT_RECIPE_UPLOAD, "Transfer a recipe from the equipment to the RMS", ServiceName.RequestEquipmentRecipeUpload, RequestEquipmentRecipeUploadRequest.class, RequestEquipmentRecipeUploadReply.class));
                requestHandlers.add(new RequestHandler(_deoTriggerProvider, _deoTriggerCategory, TRIGGER_REQUEST_EQUIPMENT_STATUS, "Get the status of the equipment", ServiceName.RequestEquipmentStatus, RequestEquipmentStatusRequest.class, RequestEquipmentStatusReply.class));
            }

            ExternalService equipmentService = this._externalServiceResolver.getService(equipmentServiceName);
            if (equipmentService == null) {
                LOG.error("No external service with the name '{}' was found. External service '{}' is ought to control equipment '{}'", equipmentServiceName, equipmentServiceName, equipmentName);
            } else {
                Iterator var7 = requestHandlers.iterator();

                while(var7.hasNext()) {
                    RequestHandler requestHandler = (RequestHandler)var7.next();

                    try {
                        this._deoEventDispatcher.registerTriggerObject(requestHandler.getTriggerDescriptor(equipmentService.getClass()));
                    } catch (DuplicateItemException var10) {
                    } catch (DeoConfigException var11) {
                        throw new ServiceException("Could not setup DEO triggers for incoming RMS message", var11);
                    }
                }
            }
        }
    }

    private MessageStatus buildErrorStatus(Throwable throwable) {
        MessageStatus status = new MessageStatus();
        status.setCode((long)Status.Unexpected_Error.getValue());
        status.setStatus(false);
        if (throwable != null) {
            while(true) {
                if (throwable.getCause() == null) {
                    status.setMessage(throwable.getMessage());
                    break;
                }

                throwable = throwable.getCause();
            }
        }

        return status;
    }

    private MessageStatus buildErrorStatus(String error) {
        MessageStatus status = new MessageStatus();
        status.setCode((long)Status.Unexpected_Error.getValue());
        status.setStatus(false);
        status.setMessage(error);
        return status;
    }

    private String buildErrorReply(MessageHeader header, MessageStatus status) {
        try {
            ReplyBase reply = new ReplyBase();
            reply.setMessageStatus(status);
            return JmsFormMessage.createJsonMessage(header, reply);
        } catch (Throwable var4) {
            ErrorManager.handleError(var4, this);
            return null;
        }
    }

    private MessageHeader createReplyHeader(MessageHeader requestHeader) {
        MessageHeader replyHeader = new MessageHeader();
        replyHeader.setAuthenticationToken(this._authenticationToken);
        replyHeader.setType(HeaderType.Reply);
        replyHeader.setId("-1");
        replyHeader.setHostName(this._hostName);
        replyHeader.setSourceHostName("");
        replyHeader.setTimeStamp(new Timestamp(System.currentTimeMillis()));
        if (requestHeader != null) {
            replyHeader.setId(requestHeader.getId());
            replyHeader.setServiceName(requestHeader.getServiceName());
            replyHeader.setDirection(requestHeader.getDirection());
            replyHeader.setSourceHostName(requestHeader.getSourceHostName());
            replyHeader.setTimeStamp(requestHeader.getTimeStamp());
        }

        return replyHeader;
    }

    protected  <T extends ReplyBase> T sendRequest(ParserEnum.ServiceName serviceName, RequestBase request, Class<T> replyClass) throws ServiceException {
        MessageHeader requestHeader = new MessageHeader();
        requestHeader.setType(HeaderType.Request);
        requestHeader.setServiceName(serviceName);
        requestHeader.setAuthenticationToken(this._authenticationToken);
        requestHeader.setId(UUID.randomUUID().toString());
        requestHeader.setHostName(this._hostName);
        requestHeader.setSourceHostName("");
        requestHeader.setTimeStamp(new Timestamp(System.currentTimeMillis()));
        String requestMessage = (String)null;

        try {
            requestMessage = JmsFormMessage.createJsonMessage(requestHeader, request);
        } catch (Throwable var10) {
            throw new ServiceException("Creating a JSON messages from the request object failed: " + request, var10);
        }

        String responseMessage = this._connector.send(serviceName.name(), requestMessage);
        JmsParserBase<T> replyMessage = (JmsParserBase)null;

        try {
            replyMessage = JmsFormMessage.parseJsonToObject(responseMessage, replyClass);
        } catch (Throwable var9) {
            String truncatedResponse = truncateForLog(responseMessage);
            throw new ServiceException("Creating a reply object from the JSON message failed: " + truncatedResponse, var9);
        }

        MessageStatus messageStatus = replyMessage.retrieveMessageStatus();
        if (!messageStatus.getStatus()) {
            LOG.error("The request '{}' failed with code '{}': {}", serviceName, messageStatus.getCode(), messageStatus.getMessage());
        }

        return (T) replyMessage.getBody();
    }

    private RequestBase createRequestObject(ParserEnum.ServiceName serviceName, String requestMessage) throws Throwable {
        switch (serviceName) {
            case RequestEquipmentStatus:
                return (RequestBase)JmsFormMessage.parseJsonToObject(requestMessage, RequestEquipmentStatusRequest.class).getBody();
            case DeleteEquipmentRecipe:
                return (RequestBase)JmsFormMessage.parseJsonToObject(requestMessage, DeleteEquipmentRecipeRequest.class).getBody();
            case DownloadEquipmentRecipe:
                return (RequestBase)JmsFormMessage.parseJsonToObject(requestMessage, DownloadEquipmentRecipeRequest.class).getBody();
            case RequestEquipmentRecipeList:
                return (RequestBase)JmsFormMessage.parseJsonToObject(requestMessage, RequestEquipmentRecipeListRequest.class).getBody();
            case RequestEquipmentRecipeUpload:
                return (RequestBase)JmsFormMessage.parseJsonToObject(requestMessage, RequestEquipmentRecipeUploadRequest.class).getBody();
            default:
                LOG.error("Received request for an unsupported service: {}", serviceName);
                return null;
        }
    }

    private void setupConnectionTriggers() {
        TriggerIdentifier trigger;
        List parameters;
        try {
            trigger = new TriggerIdentifier("RMS", "Connection", "Connected");
            parameters = List.of(BindingParameter.createBindingInputParameter("Service", RmsService.class), BindingParameter.createBindingInputParameter("ServiceName", String.class));
            this._deoEventDispatcher.registerTriggerObject(new TriggerDescriptor(trigger, new TriggerBindingData(parameters)));
        } catch (DeoConfigException | DuplicateItemException var4) {
            LOG.error("Adding the 'Connected' trigger failed", var4);
        }

        try {
            trigger = new TriggerIdentifier("RMS", "Connection", "Disconnected");
            parameters = List.of(BindingParameter.createBindingInputParameter("Service", RmsService.class), BindingParameter.createBindingInputParameter("ServiceName", String.class));
            this._deoEventDispatcher.registerTriggerObject(new TriggerDescriptor(trigger, new TriggerBindingData(parameters)));
        } catch (DeoConfigException | DuplicateItemException var3) {
            LOG.error("Adding the 'Disconnected' trigger failed", var3);
        }

    }

    private void fireTrigger(TriggerIdentifier triggerIdentifier, Map<String, Object> parameters) {
        if (this._deoEventDispatcher == null) {
            LOG.warn("No DEO event dispatcher available, thus cannot fire trigger '{}'", triggerIdentifier.toString());
        } else {
            try {
                String provider = triggerIdentifier.getProvider();
                String category = triggerIdentifier.getCategory();
                String id = triggerIdentifier.getId();
                this._deoEventDispatcher.notifyEvent(provider, category, id, parameters);
            } catch (DeoExecutionException var6) {
                ErrorManager.handleError(var6, this);
            }

        }
    }

    public void setHostName(final String hostName) {
        this._hostName = hostName;
    }

    public Boolean getSeparateEquipmentTriggers() {
        return _separateEquipmentTriggers;
    }

    public void setSeparateEquipmentTriggers(Boolean _separateEquipmentTriggers) {
        this._separateEquipmentTriggers = _separateEquipmentTriggers;
    }

    public String getDeoTriggerProvider() {
        return _deoTriggerProvider;
    }

    public void setDeoTriggerProvider(String deoTriggerProvider) {
        this._deoTriggerProvider = deoTriggerProvider;
    }

    public String getDeoTriggerCategory() {
        return _deoTriggerCategory;
    }

    public void setDeoTriggerCategory(String deoTriggerCategory) {
        this._deoTriggerCategory = deoTriggerCategory;
    }

    public int getMaxFieldLogLength() {
        return _maxFieldLogLength;
    }

    public void setMaxFieldLogLength(int maxMessageLogLength) {
        this._maxFieldLogLength = maxMessageLogLength;
    }
}
