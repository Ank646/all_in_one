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

package de.znt.pac.domainobject.message;

import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.message.Message.Level;
import de.znt.util.error.ErrorManager;
import de.znt.zpers.transaction.ZPersSessionHelper;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.annotation.PostConstruct;
import java.util.Date;
import java.util.List;

/**
 * Object to manage operator messages and alarms. Both types are limited by 100 elements.
 *
 * @author dbreuer
 */
public class MessageManager
    extends MessageLogger
{

    @Autowired(required = true)
    private DomainObjectManager _domainObjectManager;

    private static final Log LOG = LogFactory.getLog(MessageManager.class);

    private static final String UNSUPPORTED_WRITING_STACKTRACE = "Writing Stack Trace to UI log is unsupported";
    private static final int LIMITED_MESSAGE_ID = 200;

    private int     _maxMessageCnt      = 100;
    private int     _maxAlarmCnt        = 100;
    private boolean _persistentMessages = true;
    private boolean _persistentAlarms   = true;

    private final Object _domainObjectMessageMonitor = new Object();
    private final Object _domainObjectAlarmMonitor   = new Object();

    public MessageManager()
    {
    }

    public MessageManager(boolean persistentMessages, boolean persistentAlarms)
    {
        _persistentMessages = persistentMessages;
        _persistentAlarms = persistentAlarms;
    }

    /**
     * Registers the domain object types Message and Alarm
     */
    @PostConstruct
    public void initialize()
    {
        _domainObjectManager.addType(Message.TYPE, _persistentMessages);
        _domainObjectManager.addType(Alarm.TYPE, _persistentAlarms);
    }

    /**
     * Sets reference of the domain object manager
     *
     * @param domainObjectManager reference
     */
    protected void setDomainObjectManager(DomainObjectManager domainObjectManager)
    {
        _domainObjectManager = domainObjectManager;
    }

    /**
     * Creates an alarm domain object
     *
     * @param id       Alarm ID
     * @param message  Alarm message
     * @param source   Alarm source
     * @param severity Alarm severity
     * @param isSet    Determines whether alarm is set
     * @return Alarm domain object
     */
    public Alarm createAlarm(String id, String message, String source, String severity, boolean isSet)
    {
        return new Alarm(id, message, source, severity, isSet);
    }

    /**
     * Creates an alarm domain object
     *
     * @param date     Alarm date
     * @param id       Alarm ID
     * @param message  Alarm message
     * @param source   Alarm source
     * @param severity Alarm severity
     * @param isSet    Determines whether alarm is set
     * @return Alarm domain object
     */
    public Alarm createAlarm(Date date, String id, String message, String source, String severity, boolean isSet)
    {
        return new Alarm(date, id, message, source, severity, isSet);
    }

    /**
     * Clear all messages
     */
    public void clearMessages()
    {
        try
        {
            synchronized (_domainObjectMessageMonitor)
            {
                _domainObjectManager.removeOldestDomainObjects(Message.TYPE, 0);
            }
        }
        finally
        {
            if (_persistentMessages)
            {
                ZPersSessionHelper.checkPoint();
            }
        }
    }

    /**
     * Clear all messages
     */
    public void clearAlarms()
    {
        try
        {
            synchronized (_domainObjectAlarmMonitor)
            {
                _domainObjectManager.removeOldestDomainObjects(Alarm.TYPE, 0);
            }
        }
        finally
        {
            if (_persistentAlarms)
            {
                ZPersSessionHelper.checkPoint();
            }
        }
    }

    /**
     * Removes the oldest alarms from the repository to maintain the maximum alarm count limit.
     * Called internally when adding new alarms to prevent exceeding {@link #_maxAlarmCnt}.
     */
    private void clearOldestAlarms()
    {
        _domainObjectManager.removeOldestDomainObjects(Alarm.TYPE, _maxAlarmCnt);
    }

    /**
     * Provides list of alarms
     *
     * @return List of Alarm
     */
    public List<Alarm> getAlarms()
    {
        synchronized (_domainObjectAlarmMonitor)
        {
            return _domainObjectManager.getAll(Alarm.TYPE);
        }
    }

    /**
     * Add an alarm to the list of domain objects
     *
     * @param alarm to add
     * @throws DuplicateItemException if item already exists
     */
    public void addAlarm(Alarm alarm)
        throws DuplicateItemException
    {
        try
        {
            synchronized (_domainObjectAlarmMonitor)
            {
                _domainObjectManager.add(alarm);
                clearOldestAlarms();
            }
        }
        finally
        {
            if (_persistentAlarms)
            {
                ZPersSessionHelper.checkPoint();
            }
        }
    }

    /**
     * Removes alarm from the repository
     *
     * @param alarm to remove
     * @return removed alarm
     */
    public Alarm removeAlarm(Alarm alarm)
    {
        try
        {
            synchronized (_domainObjectAlarmMonitor)
            {
                return _domainObjectManager.remove(alarm);
            }
        }
        finally
        {
            if (_persistentAlarms)
            {
                ZPersSessionHelper.checkPoint();
            }
        }
    }

    /**
     * Creates an message domain object
     *
     * @param date         Message date
     * @param level        Message level
     * @param messageKey   Message translation key
     * @param replacements Message placeholder replacements
     * @return Message domain object
     */
    public Message createMessage(Date date, Level level, String messageKey, String... replacements)
    {
        return new Message(date, level, messageKey, replacements);
    }

    /**
     * Creates an message domain object
     *
     * @param level        Message level
     * @param messageKey   Message translation key
     * @param replacements Message placeholder replacements
     * @return Message domain object
     */
    public Message createMessage(Level level, String messageKey, String... replacements)
    {
        return new Message(level, messageKey, replacements);
    }

    /**
     * Creates a message domain object with a limited ID for memory efficiency.
     * Uses a fixed ID value to reduce memory allocation compared to auto-generated IDs.
     *
     * @param level        Message level
     * @param messageKey   Message translation key
     * @param replacements Message placeholder replacements
     * @return Message domain object with limited ID
     */
    public static Message createMessageWithLimitedId(Message.Level level, String messageKey, String... replacements) {
        return new Message(new Date(), level, LIMITED_MESSAGE_ID, messageKey, replacements);
    }

    /**
     * Creates an message domain object
     *
     * @param level      Message level
     * @param messageKey Message translation key
     * @return Message domain object
     */
    public Message createMessage(Level level, String messageKey)
    {
        return new Message(level, messageKey);
    }

    /**
     * @see de.znt.pac.domainobject.message.MessageLogger#addMessage(de.znt.pac.domainobject.message.Message)
     **/
    @Override
    public void addMessage(Message message)
    {
        try
        {
            synchronized (_domainObjectMessageMonitor)
            {
                try
                {
                    logMessage(message);
                    _domainObjectManager.add(message);
                }
                catch (DuplicateItemException e)
                {
                    ErrorManager.handleError(e, this);
                }
                clearOldestMessages();
            }
        }
        finally
        {
            if (_persistentMessages)
            {
                ZPersSessionHelper.checkPoint();
            }
        }
    }

    /**
     * Logs a message to the standard log (LOG4J) based on its level.
     * This is separate from the UI message system and uses Apache Commons Logging.
     *
     * @param message The message to log
     */
    private void logMessage(Message message)
    {
        String text = message.toString();

        if (message.isInfo())
            LOG.info(text);
        else if (message.isDebug())
            LOG.debug(text);
        else if (message.isWarn())
            LOG.warn(text);
        else if (message.isError())
            LOG.error(text);
        else if (message.isFatal())
            LOG.fatal(text);
        else if (message.isTrace())
            LOG.trace(text);
        else
            LOG.info(text);
    }

    /**
     * Removes the oldest messages from the repository to maintain the maximum message count limit.
     * Called internally when adding new messages to prevent exceeding {@link #_maxMessageCnt}.
     */
    private void clearOldestMessages()
    {
        _domainObjectManager.removeOldestDomainObjects(Message.TYPE, _maxMessageCnt);
    }

    /**
     * Provides list of messages
     *
     * @return List of Messages
     */
    public List<Message> getMessages()
    {
        synchronized (_domainObjectMessageMonitor)
        {
            return _domainObjectManager.getAll(Message.TYPE);
        }
    }

    /**
     * @return the maxMessageCnt
     */
    public int getMaxMessageCnt()
    {
        return _maxMessageCnt;
    }

    /**
     * @param maxMessageCnt the maxMessageCnt to set
     */
    public void setMaxMessageCnt(int maxMessageCnt)
    {
        _maxMessageCnt = maxMessageCnt;
    }

    /**
     * @return the maxAlarmCnt
     */
    public int getMaxAlarmCnt()
    {
        return _maxAlarmCnt;
    }

    /**
     * @param maxAlarmCnt the maxAlarmCnt to set
     */
    public void setMaxAlarmCnt(int maxAlarmCnt)
    {
        _maxAlarmCnt = maxAlarmCnt;
    }

    /**
     * Logs an error message to the UI message system.
     *
     * @param message the error message to log
     */
    @Override
    public void error(Object message) {
        writeMessage(Level.Error, message);
    }

    /**
     * Logging stack traces to the UI message system is not supported to prevent memory issues.
     *
     * @param message the error message
     * @param cause the throwable (not logged to prevent memory leaks)
     * @throws UnsupportedOperationException always thrown to prevent stack trace logging
     */
    @Override
    public void error(Object message, Throwable cause) {
        throw new UnsupportedOperationException(UNSUPPORTED_WRITING_STACKTRACE);
    }

    /**
     * Logs a warning message to the UI message system.
     *
     * @param message the warning message to log
     */
    @Override
    public void warn(Object message) {
        writeMessage(Level.Warn, message);
    }

    /**
     * Logging stack traces to the UI message system is not supported to prevent memory issues.
     *
     * @param message the warning message
     * @param throwable the throwable (not logged to prevent memory leaks)
     * @throws UnsupportedOperationException always thrown to prevent stack trace logging
     */
    @Override
    public void warn(Object message, Throwable throwable) {
        throw new UnsupportedOperationException(UNSUPPORTED_WRITING_STACKTRACE);
    }

    /**
     * Logs a fatal message to the UI message system.
     *
     * @param message the fatal message to log
     */
    @Override
    public void fatal(Object message) {
        writeMessage(Level.Fatal, message);
    }

    /**
     * Logging stack traces to the UI message system is not supported to prevent memory issues.
     *
     * @param message the fatal message
     * @param throwable the throwable (not logged to prevent memory leaks)
     * @throws UnsupportedOperationException always thrown to prevent stack trace logging
     */
    @Override
    public void fatal(Object message, Throwable throwable) {
        throw new UnsupportedOperationException(UNSUPPORTED_WRITING_STACKTRACE);
    }

    /**
     * Logs a trace message to the UI message system.
     *
     * @param message the trace message to log
     */
    @Override
    public void trace(Object message) {
        writeMessage(Level.Trace, message);
    }

    /**
     * Logging stack traces to the UI message system is not supported to prevent memory issues.
     *
     * @param message the trace message
     * @param throwable the throwable (not logged to prevent memory leaks)
     * @throws UnsupportedOperationException always thrown to prevent stack trace logging
     */
    @Override
    public void trace(Object message, Throwable throwable) {
        throw new UnsupportedOperationException(UNSUPPORTED_WRITING_STACKTRACE);
    }

    /**
     * Logs an informational message to the UI message system.
     *
     * @param message the informational message to log
     */
    @Override
    public void info(Object message) {
        writeMessage(Level.Info, message);
    }

    /**
     * Logging stack traces to the UI message system is not supported to prevent memory issues.
     *
     * @param message the info message
     * @param throwable the throwable (not logged to prevent memory leaks)
     * @throws UnsupportedOperationException always thrown to prevent stack trace logging
     */
    @Override
    public void info(Object message, Throwable throwable) {
        throw new UnsupportedOperationException(UNSUPPORTED_WRITING_STACKTRACE);
    }

    /**
     * Logs a debug message to the UI message system.
     *
     * @param message the debug message to log
     */
    @Override
    public void debug(Object message) {
        writeMessage(Level.Debug, message);
    }

    /**
     * Logging stack traces to the UI message system is not supported to prevent memory issues.
     *
     * @param message the debug message
     * @param throwable the throwable (not logged to prevent memory leaks)
     * @throws UnsupportedOperationException always thrown to prevent stack trace logging
     */
    @Override
    public void debug(Object message, Throwable throwable) {
        throw new UnsupportedOperationException(UNSUPPORTED_WRITING_STACKTRACE);
    }

    /**
     * Logs a success message to the UI message system.
     * Success messages are logged as INFO level with a "Success" level property.
     *
     * @param message the success message to log
     */
    public void success(Object message) {
        writeMessage(Level.Info, message, "Success");
    }

    /**
     * Writes a message to the UI message system with the specified level.
     *
     * @param level   Message level
     * @param message Message object to log
     */
    private void writeMessage(Level level, Object message)
    {
        writeMessage(level, message, null);
    }

    /**
     * Writes a message to the UI message system with the specified level and optional level property override.
     *
     * @param level         Message level
     * @param object        Message object to log
     * @param levelProperty Optional level property override (e.g., "Success")
     */
    private void writeMessage(Level level, Object object, String levelProperty) {
        final Message message;
        if (object instanceof String text) {
            message = createMessage(level, text);
        } else {
            message = createMessage(level, object.toString());
        }
        final String propValue;
        if (levelProperty != null && !levelProperty.isBlank()) {
            propValue = levelProperty;
        } else {
            propValue = level.name();
        }
        message.getPropertyContainer().setString(Message.LEVEL, propValue);
        addMessage(message);
    }

    /**
     * Writes a message to the UI message system using translation key and replacements.
     *
     * @param level         Message level
     * @param levelProperty Optional level property override (e.g., "Success")
     * @param text          Message translation key
     * @param replacements  Message placeholder replacements
     */
    private void writeMessage(Level level, String levelProperty, String text, String ...replacements) {
        Message message = new Message(level, text,  replacements);
        final String propValue;
        if (levelProperty != null && !levelProperty.isBlank()) {
            propValue = levelProperty;
        } else {
            propValue = level.name();
        }
        message.getPropertyContainer().setString(Message.LEVEL, propValue);
        addMessage(message);
    }

    /**
     * Adds a trace-level message to the UI message system.
     *
     * @param key          Message translation key
     * @param replacements Message placeholder replacements
     */
    @Override
    public void addTraceMessage(String key, String... replacements) {
        writeMessage(Level.Trace, null, key, replacements);
    }

    /**
     * Adds a warning-level message to the UI message system.
     *
     * @param key          Message translation key
     * @param replacements Message placeholder replacements
     */
    @Override
    public void addWarnMessage(String key, String... replacements) {
        writeMessage(Level.Warn, null, key, replacements);
    }

    /**
     * Adds a fatal-level message to the UI message system.
     *
     * @param key          Message translation key
     * @param replacements Message placeholder replacements
     */
    @Override
    public void addFatalMessage(String key, String... replacements) {
        writeMessage(Level.Fatal, null, key, replacements);
    }

    /**
     * Adds an error-level message to the UI message system.
     *
     * @param key          Message translation key
     * @param replacements Message placeholder replacements
     */
    @Override
    public void addErrorMessage(String key, String... replacements) {
        writeMessage(Level.Error, null, key, replacements);
    }

    /**
     * Adds an info-level message to the UI message system.
     *
     * @param key          Message translation key
     * @param replacements Message placeholder replacements
     */
    @Override
    public void addInfoMessage(String key, String... replacements) {
        writeMessage(Level.Info, null, key, replacements);
    }

    /**
     * Adds a debug-level message to the UI message system.
     *
     * @param key          Message translation key
     * @param replacements Message placeholder replacements
     */
    @Override
    public void addDebugMessage(String key, String... replacements) {
        writeMessage(Level.Debug, null, key, replacements);
    }

    /**
     * Adds a success message to the UI message system.
     * Success messages are logged as INFO level with a "Success" level property.
     *
     * @param key          Message translation key
     * @param replacements Message placeholder replacements
     */
    public void addSuccessMessage(String key, String... replacements) {
        writeMessage(Level.Info, "Success", key, replacements);
    }



}
