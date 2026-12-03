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

package de.znt.pac.machine;

import de.znt.ZTypes.ZList;
import de.znt.pac.InvalidNameException;
import de.znt.pac.connection.ConnectionManager;
import de.znt.pac.connection.ConnectionManagerImpl;
import de.znt.pac.deo.DeoManager;
import de.znt.pac.deo.error.DeoConfigException;
import de.znt.pac.deo.triggerprovider.secs.TiSecsDeoRegistration;
import de.znt.pac.machine.DeviceCommunication.DefaultAlarmPolicy;
import de.znt.pac.services.ServiceRegistration;
import de.znt.services.secs.SecsDataTypeConfig;
import de.znt.services.secs.SecsGemService;
import de.znt.services.secs.SecsService;
import de.znt.services.secs.ZSecsConnection;
import de.znt.services.secs.subject.SecsMessagePublisher.Policy;
import de.znt.services.secs.subject.SecsSubjectImpl;
import de.znt.services.util.ZFileUtil;
import de.znt.util.PropertyHelper;
import de.znt.util.exception.DuplicateItemException;
import de.znt.zsecs.SecsEncodingConfiguration;
import de.znt.zsecs.SecsSession;
import de.znt.zutil.SpringUtil;
import de.znt.zutil.startable.DefaultRunLevels;
import de.znt.zutil.startable.Startable;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.support.AbstractXmlApplicationContext;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Enumeration;
import java.util.List;
import java.util.Properties;

import static java.lang.String.format;

/**
 * Registration class for SECS machines.
 *
 * @author dbreuer
 */
public class TiSecsMachineRegistration
    extends TiSecsDeoRegistration
    implements Startable
{

    private static final Log    _log                          = LogFactory.getLog(SecsMachineRegistration.class);
    private static final String LINKTEST_INTERVAL             = "LinktestInterval";
    private static final String T8_TIMEOUT                    = "T8Timeout";
    private static final String T7_TIMEOUT                    = "T7Timeout";
    private static final String T6_TIMEOUT                    = "T6Timeout";
    private static final String T5_TIMEOUT                    = "T5Timeout";
    private static final String T3_TIMEOUT                    = "T3Timeout";
    private static final String DEVICE_ID                     = "DeviceId";
    private static final String REMOTE_PORT                   = "RemotePort";
    private static final String REMOTE_IP_ADDR                = "RemoteIPAddr";
    private static final String LOCAL_PORT                    = "LocalPort";
    private static final String LOCAL_IP_ADDR                 = "LocalIPAddr";
    private static final String CONNECTION_MODE               = "ConnectionMode";
    private static final String HEART_BEAT_INTERVAL           = "HeartbeatInterval";
    private static final String DETERMINATE_DEVICE_ID         = "DeterminateDeviceId";
    private static final String SUPPORT_INTERLEAVING_MESSAGES = "SupportInterleavingMessages";

    private static final String SECS1_CONFIG_PREFIX = "Secs1Config.";
    private static final String HSMS_CONFIG_PREFIX  = "HsmsConfig.";

    private int     _t3Timeout                        = 45;
    private int     _t5Timeout                        = 10;
    private int     _t6Timeout                        = 5;
    private int     _t7Timeout                        = 10;
    private int     _t8Timeout                        = 5;
    private int     _linktestInterval                 = 60;
    private int     _deviceId                         = 0;
    private int     _heartBeatInterval                = 60;
    private boolean _determinateDeviceId              = true;
    private boolean _secs1SupportInterleavingMessages = true;

    private       String _connectionMode = "active";
    private       String _remoteIPAddr   = "localhost";
    private       int    _remotePort     = 5000;
    private       String _localIPAddr    = "localhost";
    private       int    _localPort      = 5000;
    private final String _machineName;

    private boolean            _hsmsMode                                      = true;
    private boolean            _dynamicEventReportDefinitionSupported         = true;
    private DefaultAlarmPolicy _defaultAlarmPolicy                            = DefaultAlarmPolicy.NoAction;
    private SecsDataTypeConfig _dataTypeConfig                                = null;
    private boolean            _linkAllEventReportsIncludeEventsWithoutReport = true;

    private boolean _supportEventAcknowledgeByApplication = false;

    private SecsEncodingConfiguration _secsEncodingConfiguration = null;

    private SecsService _secsService;

    @Autowired(required = true)
    private ConnectionManager _connectionManager;

    /**
     * Constructor
     *
     * @param machineName name of the machine
     */
    public TiSecsMachineRegistration(String machineName)
    {
        _machineName = machineName;
    }

    /**
     * @see Startable#enterRunLevel(short)
     **/
    @Override
    public void enterRunLevel(short runLevel)
        throws Exception
    {
        switch (runLevel)
        {
            case DefaultRunLevels.LEVEL_1_INTERNAL_STRUCTURE:
                initializeMachine();
                registerDeoTriggers();
                initializeDefaultSubjectPublishingPolicy();
                break;
            case DefaultRunLevels.LEVEL_2_ESTABLISH_CONNECTION:
                registerPostDeoTriggers();

            default:
                break;
        }
    }

    /**
     * @see Startable#leaveRunLevel(short)
     **/
    @Override
    public void leaveRunLevel(short runLevel)
        throws Exception
    {
    }

    /**
     * Add object as startable
     */
    @PostConstruct
    protected void initialize()
        throws DuplicateItemException, DeoConfigException, IOException
    {
        initializeSecsService();

        if (getPac() != null)
        {
            getPac().getStartables().add(0, this);
        }
    }

    private void initializeSecsService()
        throws IOException
    {
        _secsService = loadSecsServiceBean();

        // add logging delegate object
        ZSecsConnection connection = (ZSecsConnection) _secsService.getConnection();
        SecsSession session = connection.getSession();
        connection.setSession(new SecsLoggerSession(session));

        if (_dataTypeConfig != null)
        {
            _secsService.setSecsDataTypeConfig(_dataTypeConfig);
        }

        if (_secsEncodingConfiguration != null)
        {
            session.getConnectionSettings().setEncodingConfiguration(_secsEncodingConfiguration);
        }

        // initialize secs service with connection test interval of 60 seconds to update connection status
        _connectionManager.addService(_secsService, _t3Timeout, -1, false, false);
    }

    /**
     * Reverses registration performed by {@link #initialize()}.
     */
    @PreDestroy
    public void removeService()
    {
        _log.info(format("Service '%s': Removing service.", _secsService));
        if (_secsService != null)
        {
            _log.debug(format("Service '%s': removeService(): Removing service %s from connection manager.", _secsService.getName(), _secsService));
            _connectionManager.removeService(_secsService);
        }
    }

    /**
     * Initialized the machine
     * - create machine model on demand
     * - initialize secs service
     * - register global binding parameters
     */
    private void initializeMachine()
    {
        // create machine if not exist
        Machine machine = null;
        try
        {
            machine = getMachine();
        }
        catch (InvalidNameException ivne)
        {
            createSecsMachine(_machineName);
            machine = getMachine();
        }

        machine.setSecsService(_secsService);
        DeviceCommunication deviceCommunication = machine.getDeviceCommunication();
        if (deviceCommunication != null)
        {
            deviceCommunication.setDynamicEventReportDefinitionSupported(_dynamicEventReportDefinitionSupported);
            deviceCommunication.setDefaultAlarmPolicy(_defaultAlarmPolicy);
            deviceCommunication.setLinkAllEventReportsIncludeEventsWithoutReport(_linkAllEventReportsIncludeEventsWithoutReport);
        }

        // register SECS service in global context
        DeoManager deoManager = getDeoManager();
        deoManager.replaceGlobalBindingParameter(_machineName + ServiceRegistration.SERVICE_TYPE, SecsGemService.class, _secsService);
    }

    /**
     * Creates an SecsService by loading a Spring context using the configured parameters
     */
    public SecsService loadSecsServiceBean()
        throws IOException
    {
        Properties prop = new Properties();

        String prefix = SECS1_CONFIG_PREFIX;
        String template = "classpath:/de/znt/pac/resources/xml/Secs1Template.xml";
        String beanName = "ZSecsBeanSecs1";

        if (_hsmsMode)
        {
            prefix = HSMS_CONFIG_PREFIX;
            template = "classpath:/de/znt/pac/resources/xml/HsmsTemplate.xml";
            beanName = "ZSecsBean";
        }

        prop.load(new ZFileUtil().openURL("classpath:/de/znt/zsecs/resources/config/zsecs-default.pro").openStream());

        prop.put(prefix + CONNECTION_MODE, _connectionMode);
        prop.put(prefix + REMOTE_IP_ADDR, _remoteIPAddr);
        prop.put(prefix + REMOTE_PORT, "" + _remotePort);
        prop.put(prefix + LOCAL_IP_ADDR, _localIPAddr);
        prop.put(prefix + LOCAL_PORT, "" + _localPort);
        prop.put(prefix + DEVICE_ID, "" + _deviceId);
        prop.put(prefix + T3_TIMEOUT, "" + _t3Timeout);
        prop.put(prefix + T5_TIMEOUT, "" + _t5Timeout);
        prop.put(prefix + T6_TIMEOUT, "" + _t6Timeout);
        prop.put(prefix + T7_TIMEOUT, "" + _t7Timeout);
        prop.put(prefix + T8_TIMEOUT, "" + _t8Timeout);
        prop.put(prefix + LINKTEST_INTERVAL, "" + _linktestInterval);
        // Heart beat interval property is only used for SECS 1 connection
        prop.put(prefix + HEART_BEAT_INTERVAL, "" + _heartBeatInterval);
        prop.put(prefix + DETERMINATE_DEVICE_ID, "" + _determinateDeviceId);
        prop.put(prefix + SUPPORT_INTERLEAVING_MESSAGES, "" + _secs1SupportInterleavingMessages);
        prop.put("Bean.Name", _machineName);
        if (_supportEventAcknowledgeByApplication)
        {
            prop.put("SessionConfigName", "CustomSessionConfigNoS6F12AutoReply");
            prop.put("SimpleSecsEventSubject.SendingReply", "true");
            String eventHandlingStrategy = PropertyHelper.getProperty(DeviceCommunication.PROPERTY_KEY_EVENTHANDLING);
            if (eventHandlingStrategy != null && eventHandlingStrategy.equals(DeviceCommunication.EHTSTRING_SYNCHRON) == false)
            {
                throw new IllegalArgumentException("For supporting event acknowledge by application (supportEventAcknowledgeByApplication=true), "
                                                   + DeviceCommunication.PROPERTY_KEY_EVENTHANDLING + " must be configured as " + DeviceCommunication.EHTSTRING_SYNCHRON);
            }
        }

        AbstractXmlApplicationContext loadSpringContext = SpringUtil.loadSpringContext(template, prop, null);
        return (SecsService) loadSpringContext.getBean(beanName);
    }

    /**
     * Provides the machine
     */
    protected Machine getMachine()
    {
        ZList<Machine> allMachines = getPac().getMachineManager().getAllMachines();
        Enumeration<Machine> machineEnum = allMachines.elements();
        while (machineEnum.hasMoreElements())
        {
            Machine machine = machineEnum.nextElement();
            String machineName = machine.getName();
            if (machineName.equals(_machineName))
            {
                return machine;
            }
        }
        throw new InvalidNameException("Machine with name '" + _machineName + "' does not exist!");
    }

    private Machine createSecsMachine(String machineName)
    {
        Machine machine = new SecsMachine(machineName);
        MachineManager machineManager = getPac().getMachineManager();
        MachineTree mTree = machineManager.createMachineTree(machineName);
        MachineTreeNode newNode = (MachineTreeNode) mTree.createNode(machineName);
        ((MachineTreeNode) mTree.getRoot()).add(newNode);
        newNode.setMachine(machine);
        machineManager.addMachineTree(mTree);
        return machine;
    }

    private void registerDeoTriggers()
        throws DuplicateItemException
    {
        registerMachine(getDeoManager(), getMachine(), _genericSubjects, _e142Standard);
    }

    private void initializeDefaultSubjectPublishingPolicy()
    {
        List<SecsSubjectImpl> subjects = getMachine().getSecsService().getSubjects(SecsSubjectImpl.class);
        subjects.forEach(subject -> {
            if (subject.getPublishingPolicy() == Policy.Default)
            {
                subject.setPublishingPolicy(getDefaultSubjectPublishingPolicy());
            }
        });
    }

    /**
     * @return the t3Timeout
     */
    public int getT3Timeout()
    {
        return _t3Timeout;
    }

    /**
     * @param t3Timeout the t3Timeout to set
     */
    public void setT3Timeout(int t3Timeout)
    {
        _t3Timeout = t3Timeout;
    }

    /**
     * @return the t5Timeout
     */
    public int getT5Timeout()
    {
        return _t5Timeout;
    }

    /**
     * @param t5Timeout the t5Timeout to set
     */
    public void setT5Timeout(int t5Timeout)
    {
        _t5Timeout = t5Timeout;
    }

    /**
     * @return the tTimeout
     */
    public int getT6Timeout()
    {
        return _t6Timeout;
    }

    /**
     * @param tTimeout the tTimeout to set
     */
    public void setT6Timeout(int tTimeout)
    {
        _t6Timeout = tTimeout;
    }

    /**
     * @return the t7Timeout
     */
    public int getT7Timeout()
    {
        return _t7Timeout;
    }

    /**
     * @param t7Timeout the t7Timeout to set
     */
    public void setT7Timeout(int t7Timeout)
    {
        _t7Timeout = t7Timeout;
    }

    /**
     * @return the t8Timeout
     */
    public int getT8Timeout()
    {
        return _t8Timeout;
    }

    /**
     * @param t8Timeout the t8Timeout to set
     */
    public void setT8Timeout(int t8Timeout)
    {
        _t8Timeout = t8Timeout;
    }

    /**
     * @return the linktestInterval
     */
    public int getLinktestInterval()
    {
        return _linktestInterval;
    }

    /**
     * @param linktestInterval the linktestInterval to set
     */
    public void setLinktestInterval(int linktestInterval)
    {
        _linktestInterval = linktestInterval;
    }

    /**
     * @return the configured heart beat interval. Default value is 60 seconds
     */
    public int getHeartBeatInterval()
    {
        return _heartBeatInterval;
    }

    /**
     * @param heartBeatInterval the heart beat interval in seconds
     */
    public void setHeartBeatInterval(int heartBeatInterval)
    {
        _heartBeatInterval = heartBeatInterval;
    }

    /**
     * @return the deviceId
     */
    public int getDeviceId()
    {
        return _deviceId;
    }

    /**
     * @param deviceId the deviceId to set
     */
    public void setDeviceId(int deviceId)
    {
        _deviceId = deviceId;
    }

    /**
     * @return the connectionMode
     */
    public String getConnectionMode()
    {
        return _connectionMode;
    }

    /**
     * @param connectionMode the connectionMode to set
     */
    public void setConnectionMode(String connectionMode)
    {
        _connectionMode = connectionMode;
    }

    /**
     * @return the remoteIPAddr
     */
    public String getRemoteIPAddr()
    {
        return _remoteIPAddr;
    }

    /**
     * @param remoteIPAddr the remoteIPAddr to set
     */
    public void setRemoteIPAddr(String remoteIPAddr)
    {
        _remoteIPAddr = remoteIPAddr;
    }

    /**
     * @return the remotePort
     */
    public int getRemotePort()
    {
        return _remotePort;
    }

    /**
     * @param remotePort the remotePort to set
     */
    public void setRemotePort(int remotePort)
    {
        _remotePort = remotePort;
    }

    public boolean isHsmsMode()
    {
        return _hsmsMode;
    }

    /**
     * @param hsmsMode Use HSMS mode at SECS service
     */
    public void setHsmsMode(boolean hsmsMode)
    {
        _hsmsMode = hsmsMode;
    }

    public int getLocalPort()
    {
        return _localPort;
    }

    public void setLocalPort(int localPort)
    {
        _localPort = localPort;
    }

    public String getLocalIPAddr()
    {
        return _localIPAddr;
    }

    public void setLocalIPAddr(String localIPAddr)
    {
        _localIPAddr = localIPAddr;
    }

    /**
     * @return true, if dynamic event report definition is supported by the equipment
     */
    public boolean isDynamicEventReportDefinitionSupported()
    {
        return _dynamicEventReportDefinitionSupported;
    }

    /**
     * @param dynamicEventReportDefinitionSupported flag, whether dynamic event report definition is supported by the equipment
     */
    public void setDynamicEventReportDefinitionSupported(boolean dynamicEventReportDefinitionSupported)
    {
        _dynamicEventReportDefinitionSupported = dynamicEventReportDefinitionSupported;
    }

    /**
     * @return {@link DefaultAlarmPolicy}
     */
    public DefaultAlarmPolicy getDefaultAlarmPolicy()
    {
        return _defaultAlarmPolicy;
    }

    /**
     * Set policy for default handling of SECS alarms which are not configured in PAC<br>
     * Possible values:
     * <ul>
     * <li>EnableAll - enable all undefined alarms</li>
     * <li>DisableAll - disable all undefined alarms</li>
     * <li>NoAction - keep equipment configuration</li>
     * </ul>
     *
     * @param policy see {@link DefaultAlarmPolicy}
     */
    public void setDefaultAlarmPolicy(DefaultAlarmPolicy policy)
    {
        _defaultAlarmPolicy = policy;
    }

    public void setSecsDataTypeConfig(SecsDataTypeConfig dataTypeConfig)
    {
        _dataTypeConfig = dataTypeConfig;
    }

    public SecsDataTypeConfig getSecsDataTypeConfig()
    {
        return _dataTypeConfig;
    }

    /**
     * Define behavior for linking all event reports using S2F35
     *
     * @param includeEventsWithoutReport <ul><li><i>true</i> - the S2F35 message is sent including the events without reports
     *                                   <li><i>false</i> - the S2F35 message is sent omitting the events without reports
     */
    public void setLinkAllEventReportsIncludeEventsWithoutReport(boolean includeEventsWithoutReport)
    {
        _linkAllEventReportsIncludeEventsWithoutReport = includeEventsWithoutReport;
    }

    /**
     * @return flag if PAC is requiring determinate SECS device ID
     */
    public boolean isDeterminateDeviceId()
    {
        return _determinateDeviceId;
    }

    /**
     * Set flag if PAC is requiring determinate SECS device ID.<br>
     * If set to false, PAC is allowing any device ID for incoming messages.<br>
     * For outgoing messages, PAC is using the device ID from the given request message (if available) or the one specified in {@link SecsMachineRegistration#setDeviceId(int)}
     *
     * @param determinateDeviceId flag if PAC is requiring determinate SECS device ID
     */
    public void setDeterminateDeviceId(boolean determinateDeviceId)
    {
        _determinateDeviceId = determinateDeviceId;
    }

    /**
     * @return flag if interleaving messages are allowed for SECS I protocol transactions
     */
    public boolean isSecs1SupportInterleavingMessages()
    {
        return _secs1SupportInterleavingMessages;
    }

    /**
     * Allow interleaving messages for SECS I protocol transactions
     * <ul>
     * <li>true (default): Primary messages of a transaction are sent anytime when the application requests to send a message - independent from the reply to a previous request.</li>
     * <li>false: Primary messages of a transaction are sent after the reply to the previous request has been received.</li>
     * </ul>
     *
     * @param secs1SupportInterleavingMessages flag if interleaving messages are allowed for SECS I protocol transactions
     */
    public void setSecs1SupportInterleavingMessages(boolean secs1SupportInterleavingMessages)
    {
        _secs1SupportInterleavingMessages = secs1SupportInterleavingMessages;
    }

    /**
     * @return flag if specifying event acknowledge code by application is supported.
     */
    public boolean isSupportEventAcknowledgeByApplication()
    {
        return _supportEventAcknowledgeByApplication;
    }

    /**
     * Support specifying SECS event (S6F11) acknowledge code by application.<br>
     * <ul>
     * <li>true: The application may define an acknowledge code in the event handling using {@link de.znt.pac.deo.triggerprovider.secs.SecsEvent#setAcknowledgeCode(Integer)}.<br>
     * If the application doesn't set an acknowledge code, S6F12 with ACKC6=0 replied is to the equipment.<br>
     * <b>Caution: The S6F12 reply is sent to the tool after event handling by the event is finished. It is recommended to avoid time consuming event handling.</b></li>
     * <li>false (default): S6F12 with ACKC6=0 is replied to the equipment before informing the application about the received event.</li>
     * </ul>
     *
     * @param supportEventAcknowledgeByApplication flag if specifying event acknowledge code by application is supported.
     */
    public void setSupportEventAcknowledgeByApplication(boolean supportEventAcknowledgeByApplication)
    {
        _supportEventAcknowledgeByApplication = supportEventAcknowledgeByApplication;
    }

    /**
     * @return configuration for binary encoding of SECS items, see {@link SecsEncodingConfiguration}
     */
    public SecsEncodingConfiguration getSecsEncodingConfiguration()
    {
        return _secsEncodingConfiguration;
    }

    /**
     * Set configuration of SECS binary encoding/decoding
     *
     * @param secsEncodingConfiguration SECS encoding configuration, see {@link SecsEncodingConfiguration}
     */
    public void setSecsEncodingConfiguration(SecsEncodingConfiguration secsEncodingConfiguration)
    {
        _secsEncodingConfiguration = secsEncodingConfiguration;
    }

    /**
     * Get the service that has been created by this registration.
     */
    public SecsService getService()
    {
        return _secsService;
    }

    void setConnectionManager(ConnectionManagerImpl connectionManager)
    {
        _connectionManager = connectionManager;
    }

    @Override
    public String toString()
    {
        return "SecsMachineRegistration{" +
               "_deviceId=" + _deviceId +
               ", _remoteIPAddr='" + _remoteIPAddr + '\'' +
               ", _remotePort=" + _remotePort +
               ", _machineName='" + _machineName + '\'' +
               ", _hsmsMode=" + _hsmsMode +
               '}';
    }
}
