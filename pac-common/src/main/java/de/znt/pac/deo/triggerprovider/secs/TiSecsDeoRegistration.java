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

import de.znt.pac.ProcessAutomationController;
import de.znt.pac.deo.DeoManager;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.pac.deo.triggerprovider.TriggerProviderImpl;
import de.znt.pac.machine.Machine;
import de.znt.services.base.ServiceException;
import de.znt.services.secs.subject.SecsMessagePublisher.Policy;
import de.znt.services.secs.subject.SecsMessageSubject;
import de.znt.services.secs.subject.e142.E142ServiceExtension;
import de.znt.util.error.ErrorManager;
import de.znt.util.exception.DuplicateItemException;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;

public class TiSecsDeoRegistration
{

    protected static final Log LOG = LogFactory.getLog(SecsDeoRegistration.class);

    @Autowired(required = true)
    private ProcessAutomationController _pac;

    @Autowired(required = true)
    private DeoManager _deoManager;

    protected boolean                  _e142Standard;
    protected List<SecsMessageSubject> _genericSubjects = new ArrayList<SecsMessageSubject>();

    private Policy                                 _defaultSubjectPublishingPolicy = Policy.Queued;
    private SecsDeviceCommunicationProviderAdapter _secsProviderAdapter;

    /**
     * @param machine
     * @param genericSubjects
     * @param e142Standard
     * @throws DuplicateItemException
     */
    protected final void registerMachine(DeoManager deoManager, Machine machine, List<SecsMessageSubject> genericSubjects, boolean e142Standard)
        throws DuplicateItemException
    {
        String providerName = machine.getName();
        DeoEventDispatcher triggerEventDispatcher = deoManager.getDeoEventDispatcher();
        _secsProviderAdapter = registerSecsProviderAdapter(machine, providerName, triggerEventDispatcher);

        if (e142Standard)
        {
            addE142Service(_secsProviderAdapter, machine);
        }
        if (genericSubjects.size() > 0)
        {
            initializeGenericSubjects(_secsProviderAdapter, machine, genericSubjects);
        }
    }

    /**
     * Initialize DEO triggers for handling post other triggers
     */
    protected final void registerPostDeoTriggers()
    {
        _secsProviderAdapter.initializePostDeoTriggers();
    }

    /**
     * @param secsProviderAdapter
     * @param machine
     */
    private final void initializeGenericSubjects(TriggerProviderImpl secsProviderAdapter, Machine machine, List<SecsMessageSubject> genericSubjects)
    {
        try
        {
            TiSecsGenericCategory genericCategory = new TiSecsGenericCategory(secsProviderAdapter, machine, genericSubjects);
            genericCategory.createTriggers();
        }
        catch (DuplicateItemException e)
        {
            ErrorManager.handleError(e, this);
        }
    }

    /**
     * @param machine
     * @param providerName
     * @param triggerEventDispatcher
     * @return
     * @throws DuplicateItemException
     */
    private SecsDeviceCommunicationProviderAdapter registerSecsProviderAdapter(Machine machine, String providerName, DeoEventDispatcher triggerEventDispatcher)
        throws DuplicateItemException
    {
        SecsDeviceCommunicationProviderAdapter secsDeviceCommunicationProviderAdapter = new SecsDeviceCommunicationProviderAdapter(providerName, machine, triggerEventDispatcher);
        if (triggerEventDispatcher.getTriggerProvider(providerName) == null)
        {
            LOG.info("Register provider with name '" + providerName + "'.");
            triggerEventDispatcher.addTriggerProvider(secsDeviceCommunicationProviderAdapter);
        }
        else
        {
            LOG.info("Provider with name '" + providerName + "' already registered!");
        }
        return secsDeviceCommunicationProviderAdapter;
    }

    /**
     * @param parentProvider
     * @param machine
     * @throws DuplicateItemException
     */
    private void addE142Service(TriggerProviderImpl parentProvider, Machine machine)
        throws DuplicateItemException
    {
        // register E142 subjects
        try
        {
            new E142ServiceExtension().addSubjects(machine.getSecsService());
        }
        catch (ServiceException e)
        {
            ErrorManager.handleError(e, this);
        }

        SecsE142Category e142Category = new SecsE142Category(parentProvider, machine.getSecsService());
        e142Category.createTriggers();

    }

    /**
     * @return the useE142Standard
     */
    public final boolean isE142Standard()
    {
        return _e142Standard;
    }

    /**
     * @param isE142Standard the isE142Standard to set
     */
    public final void setE142Standard(boolean isE142Standard)
    {
        _e142Standard = isE142Standard;
    }

    /**
     * @return the genericSubjects
     */
    public final List<SecsMessageSubject> getGenericSubjects()
    {
        return _genericSubjects;
    }

    /**
     * @param genericSubjects the genericSubjects to set
     */
    public final void setGenericSubjects(List<SecsMessageSubject> genericSubjects)
    {
        _genericSubjects = genericSubjects;
    }

    /**
     * @return the pac
     */
    public ProcessAutomationController getPac()
    {
        if (_pac == null)
        {
            _pac = ProcessAutomationController.getProcessAutomationController();
        }
        return _pac;
    }

    /**
     * @param pac the pac to set
     */
    public void setPac(ProcessAutomationController pac)
    {
        _pac = pac;
    }

    /**
     * @return the deoManager
     */
    public DeoManager getDeoManager()
    {
        if (_deoManager == null)
        {
            _deoManager = getPac().getDeoManager();
        }
        return _deoManager;
    }

    /**
     * @param deoManager the deoManager to set
     */
    public void setDeoManager(DeoManager deoManager)
    {
        _deoManager = deoManager;
    }

    /**
     * @return Default SECS message publishing policy, see {@link Policy}
     */
    public Policy getDefaultSubjectPublishingPolicy()
    {
        return _defaultSubjectPublishingPolicy;
    }

    /**
     * Set default SECS message publishing policy - will be set during initialization to all SecsService subjects that have no other policy set.
     *
     * @param defaultSubjectPublishingPolicy {@link Policy}
     */
    public void setDefaultSubjectPublishingPolicy(Policy defaultSubjectPublishingPolicy)
    {
        _defaultSubjectPublishingPolicy = defaultSubjectPublishingPolicy;
    }

}
