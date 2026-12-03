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

package de.znt.pac.deo.triggerprovider.secs;

import de.znt.pac.TiConfig;
import de.znt.pac.deo.BindingParameter;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.TriggerCategory;
import de.znt.pac.deo.trigger.TriggerCategoryImpl;
import de.znt.pac.deo.trigger.TriggerImpl;
import de.znt.pac.deo.trigger.TriggerProvider;
import de.znt.pac.deo.triggerprovider.TriggerProviderImpl;
import de.znt.pac.machine.Machine;
import de.znt.services.base.ServiceException;
import de.znt.services.base.ServiceSubjectListener;
import de.znt.services.secs.SecsGemService;
import de.znt.services.secs.SecsService;
import de.znt.services.secs.subject.SecsMessagePublisher;
import de.znt.services.secs.subject.SecsMessageSubject;
import de.znt.services.secs.subject.SecsMessageSubjectListener;
import de.znt.services.secs.subject.TiSecsMessageSubject;
import de.znt.util.error.ErrorManager;
import de.znt.util.exception.DuplicateItemException;
import de.znt.zsecs.SecsMessage;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Create category with manual configured secs subjects
 */
public final class TiSecsGenericCategory
{

    private static final Log LOG = LogFactory.getLog(TiSecsGenericCategory.class);

    public static final String PRIMARY_MSG_TRIGGER_ALL = "All";

    final TriggerCategoryImpl _category = new TriggerCategoryImpl("Generic");
    final Machine             _machine;
    final TriggerProviderImpl _parentProvider;

    private List<SecsMessageSubject> _subjects;

    /**
     * @param provider
     * @param machine
     * @param subjects
     * @throws DuplicateItemException
     */
    public TiSecsGenericCategory(TriggerProviderImpl provider, Machine machine, List<SecsMessageSubject> subjects)
        throws DuplicateItemException
    {
        _parentProvider = provider;
        _machine = machine;

        AtomicBoolean useEnableAllTrigger = new AtomicBoolean(false);
        subjects.iterator().forEachRemaining(it -> {
            if (it instanceof TiSecsMessageSubject)
            {
                SecsMessagePublisher.Policy publishingPolicy = it.getPublishingPolicy();
                if (((TiSecsMessageSubject) it).isEnableAllTrigger())
                {
                    useEnableAllTrigger.set(true);
                    int maxSubjCount = TiConfig.getIntProperty("Simulator.MaxSubjectCount", 99);
                    for (byte i = 1; i <= maxSubjCount; i++)
                    {
                        for (byte j = 1; j <= maxSubjCount; j = (byte) (j + 2))
                        {
                            SecsMessageSubject subject = new SecsMessageSubject(i, j);
                            subject.setPublishingPolicy(publishingPolicy);
                            if (_subjects == null)
                            {
                                _subjects = new ArrayList();
                            }
                            _subjects.add(subject);

                            LOG.info(subject.toString() + " added to generic DEO trigger category!");
                        }
                    }
                }
            }
        });

        if (!useEnableAllTrigger.get())
        {
            _subjects = subjects;
        }

        provider.addTriggerCategory(_category);
    }

    /**
     * Create Secs Message subject triggers
     */
    protected void createTriggers()
    {
        SecsService secsService = _machine.getSecsService();
        if (secsService == null)
        {
            LOG.error("Only supported with secs service!");
            return;
        }
        if (_subjects == null)
        {
            LOG.error("No subjects defined!");
            return;
        }

        for (SecsMessageSubject subject : _subjects)
        {
            if (TiConfig.getBooleanProperty("Esa.SECS.DispatchAllGenericSubject", true))
            {
                try
                {
                    secsService.addSubject(subject);
                    DeoSecsMessageTrigger deoTrigger = new DeoSecsMessageTrigger(_parentProvider, _category, PRIMARY_MSG_TRIGGER_ALL, createMachineDefaultBindings(_machine));
                    subject.setListener(deoTrigger);
                    _category.addTrigger(deoTrigger);
                }
                catch (ServiceException e)
                {
                    LOG.error("Subject with name '" + subject.getName() + "' already registered!");
                }
                catch (DuplicateItemException e)
                {
                    LOG.error("Trigger with name '" + PRIMARY_MSG_TRIGGER_ALL + "' already registered!");
                }
            }
            else
            {
                try
                {
                    secsService.addSubject(subject);
                    DeoSecsMessageTrigger deoTrigger = new DeoSecsMessageTrigger(_parentProvider, _category, subject.getName(), createMachineDefaultBindings(_machine));
                    subject.setListener(deoTrigger);
                    _category.addTrigger(deoTrigger);
                }
                catch (ServiceException e)
                {
                    LOG.error("Subject with name '" + subject.getName() + "' already registered!");
                }
                catch (DuplicateItemException e)
                {
                    LOG.error("Trigger with name '" + subject.getName() + "' already registered!");
                }
            }
        }
    }

    /**
     * @param machine
     * @return
     */
    private List<BindingParameter> createMachineDefaultBindings(Machine machine)
    {
        List<BindingParameter> bindingParameters = _parentProvider.createDefaultBindings();
        bindingParameters.add(BindingParameter.createBindingInputParameter(SecsDeviceCommunicationProviderAdapter.BINDING_PARAM_SECSSERVICE, SecsGemService.class, machine.getSecsService()));

        bindingParameters.add(BindingParameter.createBindingInputParameter(SecsDtoSubjectTrigger.PRIMARY, SecsMessage.class));
        bindingParameters.add(BindingParameter.createBindingResultParameter(SecsDtoSubjectTrigger.SECONDARY, SecsMessage.class));

        return bindingParameters;
    }

    /**
     *
     */
    private class DeoSecsMessageTrigger
        extends TriggerImpl
        implements SecsMessageSubjectListener

    {

        /**
         * @param provider
         * @param category
         * @param name
         * @param bindingParameters
         */
        public DeoSecsMessageTrigger(TriggerProvider provider, TriggerCategory category, String name, List<BindingParameter> bindingParameters)
        {
            super(provider, category, name, bindingParameters);
        }

        private static final long serialVersionUID = 1L;

        /**
         * @see ServiceSubjectListener#isAsyncSubjectListener()
         **/
        @Override
        public boolean isAsyncSubjectListener()
        {
            return false;
        }

        /**
         * @see SecsMessageSubjectListener#notify(SecsMessage)
         **/
        @Override
        public SecsMessage notify(SecsMessage secsMessage)
        {
            // update event
            addBindingParameter(BindingParameter.createBindingInputParameter(SecsDtoSubjectTrigger.PRIMARY, secsMessage));
            try
            {
                Map<String, Object> result = _parentProvider.notifyEvent(this, getBindingParameters());
                return (SecsMessage) result.get(SecsDtoSubjectTrigger.SECONDARY);
            }
            catch (DeoExecutionException e)
            {
                ErrorManager.handleError(e, this);
            }
            return null;
        }

    }

}