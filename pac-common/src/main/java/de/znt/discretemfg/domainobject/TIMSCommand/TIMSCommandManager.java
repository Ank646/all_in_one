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

package de.znt.discretemfg.domainobject.TIMSCommand;

import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.filter.FilterDomainObjectsSelectAll;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Optional;

public final class TIMSCommandManager
{
    @Autowired(required = true)
    protected DomainObjectManager _domainObjectManager;
    private int _commandHistoryCnt = 10;
    private int _commandHistoryMaxDays = 5;
    private final Log _logger = LogFactory.getLog(getClass());

    @PostConstruct
    protected void initialize()
    {
        _domainObjectManager.addType(TIMSCommand.TYPE);
    }

    public TIMSCommand createTIMSCommand(String name)
    {
        return new TIMSCommand(name);
    }

    public Optional<TIMSCommand> getTIMSCommand(String id)
    {
        return Optional.ofNullable(_domainObjectManager.get(TIMSCommand.TYPE, id));
    }

    public void addTIMSCommand(TIMSCommand command)
            throws DuplicateItemException
    {
        _domainObjectManager.add(command);
    }

    public TIMSCommand removeTIMSCommand(TIMSCommand command)
    {
        return command != null ? _domainObjectManager.remove(command) : null;
    }

    public List<TIMSCommand> getTIMSCommands(FilterDomainObject<TIMSCommand> filter)
    {
        return _domainObjectManager.getAll(TIMSCommand.TYPE, filter);
    }

    public List<TIMSCommand> getTIMSCommands()
    {
        return getTIMSCommands(new FilterDomainObjectsSelectAll<>());
    }

    public int getCommandHistoryCnt()
    {
        return _commandHistoryCnt;
    }

    public void setCommandHistoryCnt(int commandtHistoryCnt)
    {
        _commandHistoryCnt = commandtHistoryCnt;
    }

    public int getCommandHistoryMaxDays()
    {
        return _commandHistoryMaxDays;
    }

    public void setCommandHistoryMaxDays(int commandHistoryMaxDays)
    {
        _commandHistoryMaxDays = commandHistoryMaxDays;
    }

    public void setDomainObjectManager(DomainObjectManager domainObjectManager)
    {
        _domainObjectManager = domainObjectManager;
    }
}
