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

package de.znt.services.camstar;

import de.znt.camstar.dto.CamstarDoc;
import de.znt.pac.TiConfig;
import de.znt.services.camstar.config.CamstarConnectionSettings;
import de.znt.services.jms.JmsInterfaceConfig;
import de.znt.services.jms.JmsInterfaceConfigImpl;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.jms.ConnectionFactory;

public class TiCamstarConfigImpl
    implements CamstarConfig
{
    private       String              _jmsCamstarOutboundTopics;
    private       String              _jmsTopicMessageSelector;
    private       String              _jmsCamstarOutboundQueues;
    private       String              _jmsQueueMessageSelector;
    private       String              _jmsCamstarInboundQueue;
    private       String              _jmsBrokerURL;
    private       String              _jmsClientId;
    private final JmsInterfaceConfig  _jmsInterfaceConfig;
    private       JmsMessageProcessor _messageProcessor;
    private       ConnectionFactory   _jmsConnectionFactory;

    private boolean _sessionModeEnabled            = false;
    private long    _sessionPingTimeSeconds        = 4 * 60;
    private long    _maxSessionInactiveTimeMinutes = 8 * 60;

    private String _remoteHost;
    private int    _remotePort;

    private Log _logger = LogFactory.getLog(CamstarConfigImpl.class);

    private        String  _sessionUser;
    private        String  _sessionDomain                       = ".";
    private        String  _sessionPassword;
    private        boolean _sessionPasswordEncrypted;
    private        int     _sessionPasswordEncryptionLevel      = CamstarDoc.DEFAULT_SESSION_ENCRYPTION_LEVEL;
    private static Boolean _trimCDATA                           = null;
    private        boolean _asynchronSubjectNotificationEnabled = false;

    private CamstarConnectionSettings _camstarConnectionSettings;

    public TiCamstarConfigImpl()
    {
        this(new JmsInterfaceConfigImpl(null, "camstar_service.ResponseQueue"));
    }

    /**
     * Constructor
     *
     * @param jmsInterfaceConfig
     * @param messageProcessor     to use to process outgoing and incoming messages
     * @param jmsConnectionFactory to use for the connection
     */
    public TiCamstarConfigImpl(JmsInterfaceConfig jmsInterfaceConfig, JmsMessageProcessor messageProcessor, ConnectionFactory jmsConnectionFactory)
    {
        _jmsInterfaceConfig = jmsInterfaceConfig;
        _messageProcessor = messageProcessor;
        _jmsConnectionFactory = jmsConnectionFactory;
    }

    /**
     * Constructor
     *
     * @param jmsInterfaceConfig
     */
    public TiCamstarConfigImpl(JmsInterfaceConfig jmsInterfaceConfig)
    {
        this(jmsInterfaceConfig, null, null);
    }

    /**
     * @return the remoteHost
     */
    @Override
    public String getRemoteHost()
    {
        return _remoteHost;
    }

    /**
     * @param remoteHost the remoteHost to set
     */
    public void setRemoteHost(String remoteHost)
    {
        _remoteHost = remoteHost;
    }

    /**
     * @return the remotePort
     */
    @Override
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

    /**
     * @return the sessionUser
     */
    @Override
    public String getSessionUser()
    {
        String opcenterUser = TiConfig.getOpcenterUser();
        return opcenterUser;
    }

    /**
     * Sets the technical user.
     *
     * @param sessionUser the sessionUser to set
     */
    public void setSessionUser(String sessionUser)
    {
        _sessionUser = sessionUser;
    }

    /**
     * @return the opcenterPassword from PAC property
     */
    @Override
    public String getSessionPassword()
    {
        String opcenterPassword = TiConfig.getOpcenterPassword();
        return opcenterPassword;
    }

    /**
     * Sets the technical user password
     *
     * @param sessionPassword the sessionPassword to set
     */
    public void setSessionPassword(String sessionPassword)
    {
        _sessionPassword = sessionPassword;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#isSessionPasswordEncrypted()
     **/
    @Override
    public boolean isSessionPasswordEncrypted()
    {
        return _sessionPasswordEncrypted;
    }

    /**
     * @param sessionPasswordEncrypted the sessionPasswordEncrypted to set
     */
    public void setSessionPasswordEncrypted(boolean sessionPasswordEncrypted)
    {
        _sessionPasswordEncrypted = sessionPasswordEncrypted;
    }

    /**
     * @return the jmsCamstarInputQueue
     */
    @Override
    public String getJmsCamstarInboundQueue()
    {
        return _jmsCamstarInboundQueue;
    }

    /**
     * Sets the Camstar JMS Inbound queue
     *
     * @param jmsCamstarInboundQueue to set
     */
    public void setJmsCamstarInboundQueue(String jmsCamstarInboundQueue)
    {
        _jmsCamstarInboundQueue = jmsCamstarInboundQueue;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsClientId()
     **/
    @Override
    public String getJmsClientId()
    {
        return _jmsClientId;
    }

    /**
     * Sets the JMS client ID
     *
     * @param jmsClientId to set
     */
    public void setJmsClientId(String jmsClientId)
    {
        _jmsClientId = jmsClientId;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsBrokerURL()
     **/
    @Override
    public String getJmsBrokerURL()
    {
        return _jmsBrokerURL;
    }

    /**
     * Sets the JMS broker URL
     *
     * @param jmsBrokerURL to set
     */
    public void setJmsBrokerURL(String jmsBrokerURL)
    {
        _jmsBrokerURL = jmsBrokerURL;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsCamstarOutboundQueues()
     **/
    @Override
    public String getJmsCamstarOutboundQueues()
    {
        return _jmsCamstarOutboundQueues;
    }

    /**
     * Sets the Camstar JMS outbound queue names to listen on
     *
     * @param jmsCamstarOutboundQueues to set
     */
    public void setJmsCamstarOutboundQueues(String jmsCamstarOutboundQueues)
    {
        _jmsCamstarOutboundQueues = jmsCamstarOutboundQueues;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#isSessionModeEnabled()
     **/
    @Override
    public boolean isSessionModeEnabled()
    {
        return _sessionModeEnabled;
    }

    /**
     * Enables the session mode.
     * true: use session mode - Application has to create sessions and has to bind sessions. If no session is bounded, pac uses a technical session.
     * pac caches the session as long as the logout method is called.
     * pac validates if the cached sessions are still valid at Camstar (periodically check in background, see {@link CamstarConfig#getMaxSessionInactiveTimeMinutes() and CamstarConfig#getMaxSessionLifetimeSeconds())
     * false: use connection mode - Camstar verifies user and password for each service call (LDAP / AD user and password information cached at Camstar).
     *
     * @param sessionModeEnabled
     */
    public void setSessionModeEnabled(boolean sessionModeEnabled)
    {
        _sessionModeEnabled = sessionModeEnabled;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getSessionDomain()
     **/
    @Override
    public String getSessionDomain()
    {
        return _sessionDomain;
    }

    /**
     * Session domain parameter for the technical user
     *
     * @param sessionDomain to set
     */
    public void setSessionDomain(String sessionDomain)
    {
        _sessionDomain = sessionDomain;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getSessionPingTimeSeconds()
     **/
    @Override
    public long getSessionPingTimeSeconds()
    {
        return _sessionPingTimeSeconds;
    }

    /**
     * Sets the session ping timeout in seconds.
     * Set this time shorter then the session expire time at Camstar MES
     *
     * @param sessionPingTimeSeconds to set
     */
    public void setSessionPingTimeSeconds(long sessionPingTimeSeconds)
    {
        _sessionPingTimeSeconds = sessionPingTimeSeconds;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getMaxSessionInactiveTimeMinutes()
     **/
    @Override
    public long getMaxSessionInactiveTimeMinutes()
    {
        return _maxSessionInactiveTimeMinutes;
    }

    /**
     * Sets the max session inactive time in minutes.
     * In no transaction is called for this period of time (no operator interaction), the session will be closed automatically by pac.
     *
     * @param maxSessionInactiveTimeMinutes time in minutes
     */
    public void setMaxSessionInactiveTimeMinutes(long maxSessionInactiveTimeMinutes)
    {
        _maxSessionInactiveTimeMinutes = maxSessionInactiveTimeMinutes;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#isAsynchronSubjectNotificationEnabled()
     **/
    @Override
    public boolean isAsynchronSubjectNotificationEnabled()
    {
        return _asynchronSubjectNotificationEnabled;
    }

    /**
     * @param asynchronSubjectNotificationEnabled the asynchronSubjectNotificationEnabled to set
     */
    public void setAsynchronSubjectNotificationEnabled(boolean asynchronSubjectNotificationEnabled)
    {
        _asynchronSubjectNotificationEnabled = asynchronSubjectNotificationEnabled;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsCamstarOutboundTopics()
     **/
    @Override
    public String getJmsCamstarOutboundTopics()
    {
        return _jmsCamstarOutboundTopics;
    }

    /**
     * @param jmsCamstarOutboundTopics the jmsCamstarOutboundTopics to set
     */
    public void setJmsCamstarOutboundTopics(String jmsCamstarOutboundTopics)
    {
        _jmsCamstarOutboundTopics = jmsCamstarOutboundTopics;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsTopicMessageSelector()
     **/
    @Override
    public String getJmsTopicMessageSelector()
    {
        return _jmsTopicMessageSelector;
    }

    /**
     * @param jmsTopicMessageSelector the jmsTopicMessageSelector to set
     */
    public void setJmsTopicMessageSelector(String jmsTopicMessageSelector)
    {
        _jmsTopicMessageSelector = jmsTopicMessageSelector;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsQueueMessageSelector()
     **/
    @Override
    public String getJmsQueueMessageSelector()
    {
        return _jmsQueueMessageSelector;
    }

    /**
     * @param jmsQueueMessageSelector the jmsQueueMessageSelector to set
     */
    public void setJmsQueueMessageSelector(String jmsQueueMessageSelector)
    {
        _jmsQueueMessageSelector = jmsQueueMessageSelector;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsInterfaceConfig()
     */
    @Override
    public JmsInterfaceConfig getJmsInterfaceConfig()
    {
        return _jmsInterfaceConfig;
    }

    /**
     * @param messageProcessor the JmsMessageProcessor to set
     */
    public void setJmsMessageProcessor(JmsMessageProcessor messageProcessor)
    {
        _messageProcessor = messageProcessor;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsMessageProcessor()
     */
    @Override
    public JmsMessageProcessor getJmsMessageProcessor()
    {
        return _messageProcessor;
    }

    /**
     * Sets the JMS ConnectionFactory
     *
     * @param jmsConnectionFactory to set
     */
    public void setJmsConnectionFactory(ConnectionFactory jmsConnectionFactory)
    {
        _jmsConnectionFactory = jmsConnectionFactory;
    }

    /**
     * @see de.znt.services.camstar.CamstarConfig#getJmsConnectionFactory()
     */
    @Override
    public ConnectionFactory getJmsConnectionFactory()
    {
        return _jmsConnectionFactory;
    }

    @Override
    public CamstarConnectionSettings getConnectionSettings()
    {
        return _camstarConnectionSettings;
    }

    @Override
    public int getSessionPasswordEncryptionLevel()
    {
        return _sessionPasswordEncryptionLevel;
    }

    /**
     * Sets session password encryption level.
     *
     * @param sessionPasswordEncryptionLevel
     */
    public void setSessionPasswordEncryptionLevel(int sessionPasswordEncryptionLevel)
    {
        _sessionPasswordEncryptionLevel = sessionPasswordEncryptionLevel;
    }

    public void setConnectionSettings(CamstarConnectionSettings camstarConnectionSettings)
    {
        _camstarConnectionSettings = camstarConnectionSettings;
    }

    /**
     * @see java.lang.Object#toString()
     **/
    @Override
    public String toString()
    {
        return "CamstarConfig for " + _remoteHost + " " + _remotePort;
    }

    /**
     * Provides information if trim data is set
     *
     * @return the trimCDATA
     */
    public static boolean isTrimCDATAStatic()
    {
        return _trimCDATA == null ? false : _trimCDATA;
    }

    /**
     * Provides information if trim data is set
     *
     * @return the trimCDATA
     */
    public boolean isTrimCDATA()
    {
        return isTrimCDATAStatic();
    }

    /**
     * Sets the trim data
     *
     * @param trimCDATA the trimCDATA to set
     */
    public void setTrimCDATA(boolean trimCDATA)
    {
        if (_trimCDATA != null)
        {
            _logger.warn("setTrimCDATA twice, old:" + _trimCDATA + ", new:" + trimCDATA + ".");
        }

        _trimCDATA = trimCDATA;
    }
}
