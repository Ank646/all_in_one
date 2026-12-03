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

package de.znt.services.amq.subject;

import de.znt.pac.ProcessAutomationController;
import de.znt.services.base.ServiceException;
import de.znt.services.jms.JmsConnection;
import de.znt.services.jms.message.JmsMessage;
import de.znt.services.jms.message.JmsMessageFactory;
import de.znt.services.jms.selector.JmsSelector;
import de.znt.services.jms.subject.JmsQueueSubject;
import de.znt.ti.scenario.TiInbound_GENERAL;
import de.znt.util.conversion.DataCreationException;
import de.znt.util.error.ErrorManager;

import jakarta.jms.JMSException;
import jakarta.jms.Message;

public class GeneralAMQQueueSubject
    extends JmsQueueSubject
{
    public String _queueName;

    public GeneralAMQQueueSubject(String name, String queueName)
    {
        super(name, queueName);
        _queueName = queueName;
    }

    public GeneralAMQQueueSubject(String name, String queueName, JmsSelector selector)
    {
        super(name, queueName, selector);
    }

    @Override
    public void initialize()
        throws ServiceException
    {
        super.initialize();
    }

    @Override
    public void onMessage(Message jmsMsg)
    {
        try
        {
            JmsMessage jmsMessage = JmsMessageFactory.createJmsMessage(jmsMsg);
            logInfo(_queueName + " [" + getName() + "] Received message " + jmsMsg + ": " + jmsMessage);
            logInfo(jmsMessage.getLogText());

            TiInbound_GENERAL inbound = ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiInbound_GENERAL.class);

            // Create a new thread
            Thread thread = new Thread(() -> {
                // Execute the method inside the thread
                JmsMessage reply = inbound.dispatchQueueSubject(getName(), jmsMessage);

                if (reply != null)
                {
                    JmsConnection connection = (JmsConnection) getService().getConnection();
                    try
                    {
                        connection.sendReply(getName(), jmsMsg, reply);
                    }
                    catch (ServiceException e)
                    {
                        throw new RuntimeException(e);
                    }
                }
            });
            thread.start();
        }
        catch (JMSException e)
        {
            ErrorManager.handleError(e, this);
            return;
        }
        catch (ServiceException e)
        {
            ErrorManager.handleError(e, this);
            return;
        }
        catch (DataCreationException e)
        {
            ErrorManager.handleError(e, this);
            return;
        }
    }
}
