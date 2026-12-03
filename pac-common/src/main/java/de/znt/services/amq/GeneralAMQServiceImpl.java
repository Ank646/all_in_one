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

package de.znt.services.amq;

import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.deo.error.DeoConfigException;
import de.znt.services.amq.subject.GeneralAMQQueueSubject;
import de.znt.services.base.ServiceException;
import de.znt.services.jms.JmsInterfaceConfig;
import de.znt.services.jms.JmsServiceImpl;
import de.znt.services.jms.subject.JmsTopicSubject;
import de.znt.util.error.ErrorManager;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;

public class GeneralAMQServiceImpl
    extends JmsServiceImpl
    implements GeneralAMQService
{
    private static final Log _logger = LogFactory.getLog(GeneralAMQServiceImpl.class);
    private String _queueSubjects = "";
    private String _topicSubjects = "";

    public GeneralAMQServiceImpl(String name, String connectionClientId, ConnectionFactory connectionFactory, JmsInterfaceConfig interfaceConfig, int serviceTimeout)
    {
        super(name, connectionClientId, connectionFactory, interfaceConfig, serviceTimeout);
    }

    @Override
    protected void initializeConnection()
        throws ServiceException
    {
        try
        {
            createConfiguredSubjects();
        }
        catch (JMSException e)
        {
            throw new RuntimeException(e);
        }
        catch (DuplicateItemException e)
        {
            throw new RuntimeException(e);
        }
        catch (DeoConfigException e)
        {
            throw new RuntimeException(e);
        }

        super.initializeConnection();
    }

    private void createConfiguredSubjects()
        throws JMSException, DuplicateItemException, DeoConfigException
    {
        // handle configured QUEUEs
        String[] queueNameArray = convert2StringArray(_queueSubjects);
        for (int index = 0; index < queueNameArray.length; index++)
        {
            String name = getName(queueNameArray[index], 0);
            String queueName = getName(queueNameArray[index], 1);

            try
            {
                addSubject(new GeneralAMQQueueSubject(name, queueName));
            }
            catch (ServiceException e)
            {
                ErrorManager.handleError(e, this);
            }
        }

        // handle configured TOPICs
        String[] topicNameArray = convert2StringArray(_topicSubjects);
        for (int index = 0; index < topicNameArray.length; index++)
        {
            String name = getName(topicNameArray[index], 0);
            String topicName = getName(topicNameArray[index], 1);

            try
            {
                addSubject(new JmsTopicSubject(name, topicName, false));
            }
            catch (ServiceException e)
            {
                ErrorManager.handleError(e, this);
            }
        }
    }

    /**
     * Finds the right index
     *
     * @param queueName whole configured string
     * @param index     to get from the the configured queue
     * @return String
     */
    private String getName(String queueName, int index)
    {
        String[] splits = queueName.split(":");
        if (splits.length <= index)
        {
            return queueName.trim();
        }
        return splits[index].trim();
    }

    /**
     * @param commaSeparatedString
     * @return
     */
    private String[] convert2StringArray(String commaSeparatedString)
    {
        if (commaSeparatedString == null || commaSeparatedString.length() == 0)
        {
            return new String[0];
        }
        return commaSeparatedString.split(",");
    }

    public String getQueueSubjects()
    {
        return _queueSubjects;
    }

    public void setQueueSubjects(String queueSubjects)
    {
        this._queueSubjects = queueSubjects;
    }

    public String getTopicSubjects()
    {
        return _topicSubjects;
    }

    public void setTopicSubjects(String queueTopics)
    {
        this._topicSubjects = queueTopics;
    }
}
