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
package de.znt.pac.domainobject;

import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.domainobject.filter.FilterAllDomainObjects;
import de.znt.pac.domainobject.filter.FilterByDomainObjectStates;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.model.VMDomainObjectManager;
import de.znt.pac.domainobject.observer.DomainObjectManagerChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectManagerEventListener;
import de.znt.pac.domainobject.repository.DomainObjectRepository;
import de.znt.pac.users.PacUserManager;
import de.znt.util.data.event.WeakEventListenerList;
import de.znt.zutil.startable.DefaultRunLevels;
import de.znt.zutil.startable.Startable;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * Object to create and store domain objects.
 * It provides access to the domain objects as well.
 */
public class DomainObjectManagerImpl
    implements DomainObjectManager, Startable
{
    private final WeakEventListenerList<DomainObjectManagerChangedEvent> _eventListenerList = new WeakEventListenerList<>();
    private final Log                                                    _logger            = LogFactory.getLog(getClass());

    @Autowired
    private PacUserManager _pacUserManager;

    private final DomainObjectRepository _repository;

    /**
     * Constructor
     *
     * @param repository object to store the data on
     */
    public DomainObjectManagerImpl(DomainObjectRepository repository)
    {
        _repository = repository;
    }

    @Override
    public <T extends DomainObject> T get(DomainObjectType type, String id)
    {
        return _repository.get(type, id);
    }

    @Override
    public <T extends DomainObject> T add(T domainObject)
        throws DuplicateItemException
    {
        _repository.create(domainObject);
        notifyObservers(new DomainObjectManagerChangedEvent(this, domainObject, DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_ADDED));
        return domainObject;
    }

    @Override
    public <T extends DomainObject> T remove(T domainObject)
    {
        T result = _repository.remove(domainObject);

        if (result != null)
        {
            notifyObservers(new DomainObjectManagerChangedEvent(this, result, DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_REMOVED));
        }
        return result;
    }

    @Override
    public void addType(DomainObjectType type, boolean persistent)
    {
        _repository.addType(type, persistent);
        notifyObservers(new DomainObjectManagerChangedEvent(this, type, DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_TYPE_ADDED));
    }

    @Override
    public void addType(DomainObjectType type, boolean persistent, boolean autoCommitEnabled) {
        this.addType(type, persistent);
    }

    @Override
    public void addType(DomainObjectType type)
    {
        _repository.addType(type);
        notifyObservers(new DomainObjectManagerChangedEvent(this, type, DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_TYPE_ADDED));
    }

    @Override
    public <T extends DomainObject> List<T> getAll(DomainObjectType type)
    {
        return Collections.unmodifiableList(_repository.getAll(type));
    }

    @Override
    public <T extends DomainObject> List<T> getAll(DomainObjectType type, FilterDomainObject<T> filter)
    {
        return Collections.unmodifiableList(_repository.findAll(type, filter));
    }

    @Override
    public List<DomainObjectType> getAllTypes()
    {
        return Collections.unmodifiableList(_repository.getAllTypes());
    }

    /**
     * @see de.znt.util.data.ObservableObject#addListener(de.znt.util.data.event.EventListener)
     **/
    @Override
    public void addListener(DomainObjectManagerEventListener listener)
    {
        _eventListenerList.addListener(listener);
        _logger.debug("addEventListener() " + listener + ".");
    }

    @Override
    public void removeListener(DomainObjectManagerEventListener listener)
    {
        _eventListenerList.removeListener(listener);
        _logger.debug("removeEventListener() " + listener + ".");
    }

    @Override
    public void removeOldestDomainObjects(DomainObjectType type, int maxCnt, DomainObjectState... states)
    {
        List<DomainObject> result;
        if (states == null || states.length == 0)
        {
            result = _repository.findAll(type, new FilterAllDomainObjects());
        }
        else
        {
            result = _repository.findAll(type, new FilterByDomainObjectStates(states));
        }

        int cnt = result.size() - maxCnt;
        for (int index = 0; index < cnt; index++)
        {
            remove(result.get(index));
        }
    }

    @Override
    public void removeOldestDomainObjects(DomainObjectType type, int maxCount, FilterDomainObject<DomainObject> filter)
    {
        List<DomainObject> result;
        if (filter == null)
        {
            result = _repository.findAll(type, new FilterAllDomainObjects<>());
        }
        else
        {
            result = _repository.findAll(type, filter);
        }

        int cnt = result.size() - maxCount;
        for (int index = 0; index < cnt; index++)
        {
            remove(result.get(index));
        }
    }

    @Override
    public void removeDomainObjectsOlderThanDate(DomainObjectType type, Date date, DomainObjectState... states)
    {
        List<DomainObject> result;

        if (states == null || states.length == 0)
        {
            result = _repository.findAll(type, new FilterAllDomainObjects());
        }
        else
        {
            result = _repository.findAll(type, new FilterByDomainObjectStates(states));
        }

        for (DomainObject domainObject : result)
        {
            long doStateTime = domainObject.getDOStateTime(DomainObjectState.INIT);

            if (doStateTime < date.getTime())
            {
                _logger.info("removeDomainObjectsOlderThanDate " + domainObject.getId() + " state:" + DomainObjectState.INIT + ", date:" + new Date(doStateTime));

                remove(domainObject);
            }
        }
    }

    /**
     * Notify observers
     *
     * @param event notification event
     */
    public void notifyObservers(DomainObjectManagerChangedEvent event)
    {
        _eventListenerList.notifyListeners(event);
    }

    @Override
    public void enterRunLevel(short level)
        throws Exception
    {
        switch (level)
        {
            case DefaultRunLevels.LEVEL_1_INTERNAL_STRUCTURE:
                _pacUserManager.addProcessNavigatorModel(new VMDomainObjectManager(this));
                break;
        }
    }

    @Override
    public void leaveRunLevel(short level)
        throws Exception
    {
    }

    @Override
    public String toString()
    {
        return getClass().getSimpleName();
    }

    public WeakEventListenerList<DomainObjectManagerChangedEvent> getEventListenerList()
    {
        return _eventListenerList;
    }
}
