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

package de.znt.discretemfg.domainobject.job;

import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.TiConfig;
import de.znt.pac.domainobject.DomainObject;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.filter.FilterDomainObjectsByStates;
import de.znt.pac.domainobject.filter.FilterDomainObjectsSelectAll;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

public final class TiProcessJobManager
{
    @Autowired(required = true)
    protected DomainObjectManager _domainObjectManager;

    private int _jobHistoryCnt     = 10;
    private int _jobHistoryMaxDays = 5;

    private final Log _logger = LogFactory.getLog(getClass());

    @PostConstruct
    protected void initialize()
    {
        _domainObjectManager.addType(TiProcessJob.TYPE);
        _jobHistoryCnt = TiConfig.getJobHistoryCountForCleanUp();
        _jobHistoryMaxDays = TiConfig.getJobHistoryMaxDays();
    }

    /**
     * Factory method to create a process job
     *
     * @param name of the process job
     * @return created ProcessJob
     */
    public TiProcessJob createProcessJob(String name)
    {
        return new TiProcessJob(name);
    }

    /**
     * Provides ProcessJob by Id
     *
     * @param id of the process job
     * @return process job Domain Object with requested id
     */
    public Optional<TiProcessJob> getProcessJob(String id)
    {
        return Optional.ofNullable(_domainObjectManager.get(TiProcessJob.TYPE, id));
    }

    /**
     * Provides ProcessJob that holds a container with the given Id
     *
     * @param containerId of the container
     * @return process job Domain Object that holds the container with the requested id
     */
    public Optional<TiProcessJob> getProcessJobByContainerId(String containerId)
    {
        List<TiProcessJob> jobs = _domainObjectManager.getAll(TiProcessJob.TYPE, new FilterDomainObjectsSelectAll<>());
        return jobs.stream().filter(job -> job.getContainerById(containerId).isPresent()).findFirst();
    }

    /**
     * Provides Container that holds a container with the given Id
     *
     * @param containerId of the container
     * @return container Domain Object that is requested
     */
    public Optional<TiContainer> getContainerByContainerId(String containerId)
    {
        List<TiProcessJob> jobs = _domainObjectManager.getAll(TiProcessJob.TYPE, new FilterDomainObjectsSelectAll<>());
        Optional<TiProcessJob> pj = jobs.stream().filter(job -> job.getContainerById(containerId).isPresent()).findFirst();
        if (pj.isPresent())
        {
            return pj.get().getContainerById(containerId);
        }
        return Optional.empty();
    }

    /**
     * Provides ProcessJob that holds a carrier with the given Id
     *
     * @param carrierId of the carrier
     * @return process job Domain Object that holds the carrier with the requested id
     */
    public Optional<TiProcessJob> getProcessJobByCarrierId(String carrierId)
    {
        List<TiProcessJob> jobs = _domainObjectManager.getAll(TiProcessJob.TYPE, new FilterDomainObjectsSelectAll<>());
        return jobs.stream().filter(job -> job.getCarrierById(carrierId).isPresent()).findFirst();
    }

    /**
     * Adds a ProcessJob to the repository
     *
     * @param job to add
     * @throws DuplicateItemException if DomainObject with same id and same type already exists
     */
    public void addProcessJob(TiProcessJob job)
        throws DuplicateItemException
    {
        _domainObjectManager.add(job);
        cleanupJobHistory();
    }

    /**
     * Performs a job history cleanup.
     * The oldest COMPLETED and ABORTED jobs that would exceed the _jobHistoryCnt limit are removed.
     * Aged jobs that are older then _jobHistoryMaxDays days are removed.
     */
    private void cleanupJobHistory()
    {
        // cleanup completed event history
        _logger.debug("Cleanup oldest ProcessJobs in state 'ABORTED' and 'COMPLETED' (keeps " + _jobHistoryCnt + " ProcessJobs in the list)");
        _domainObjectManager.removeOldestDomainObjects(TiProcessJob.TYPE, _jobHistoryCnt, ProcessJobState.ABORTED, ProcessJobState.COMPLETED);

        // calculate date and remove aged events
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, -_jobHistoryMaxDays);
        Date agedDate = calendar.getTime();

        _logger.debug("Cleanup ProcessJobs that have been created before '" + agedDate + "'");
        _domainObjectManager.removeDomainObjectsOlderThanDate(TiProcessJob.TYPE, agedDate);
    }

    /**
     * Removes process job from the repository
     *
     * @param job to remove
     * @return removed process job
     */
    public TiProcessJob removeProcessJob(TiProcessJob job)
    {
        removeLeftOverDataCollectionObject(job);
        return job != null ? _domainObjectManager.remove(job) : null;
    }

    /**
     * Removes all leftover data collection objects associated with the given process job.
     * <p>
     * For each container in the job, it finds all {@link DataCollectionPlan} domain objects whose IDs start with
     * the container ID and removes them from the domain object manager.
     *
     * @param job The {@link TiProcessJob} whose related data collection objects should be removed.
     */
    private void removeLeftOverDataCollectionObject(TiProcessJob job)
    {
        List<DomainObject> list = new ArrayList();
        for (TiContainer container : job.getContainers())
        {
            List<DomainObject> tempList = _domainObjectManager.getAll(DataCollectionPlan.TYPE, new FilterDomainObject<DomainObject>()
            {
                @Override
                public boolean select(DomainObject domainObject)
                {
                    return domainObject.getId().startsWith(container.getId());
                }
            });

            list.addAll(tempList);
        }

        list.forEach(domainObject -> _domainObjectManager.remove(domainObject));
    }

    /**
     * Provides all ProcessJobs from the repository selected by the filter
     *
     * @param filter to select the process jobs
     * @return List of selected process jobs
     */
    public List<TiProcessJob> getProcessJobs(FilterDomainObject<TiProcessJob> filter)
    {
        return _domainObjectManager.getAll(TiProcessJob.TYPE, filter);
    }

    /**
     * Provides all ProcessJobs from the repository that contain an Item with the given itemId
     *
     * @param itemId id of the item
     * @return ProcessJob that containes the item with the given itemId
     */
    public List<TiProcessJob> getProcessJobsByItemId(String itemId)
    {
        List<TiProcessJob> list = _domainObjectManager.getAll(TiProcessJob.TYPE);
        return list.stream().filter(job -> job.getItemById(itemId).isPresent()).collect(Collectors.toList());
    }

    /**
     * Retrieves the first {@link TiContainer} that contains the specified item ID across all process jobs.
     *
     * @param itemId The ID of the item to search for.
     * @return The first matching {@link TiContainer}, or {@code null} if not found.
     */
    public TiContainer getContainerByItemId(String itemId)
    {
        final TiContainer[] foundContainer = {null};
        List<TiProcessJob> list = _domainObjectManager.getAll(TiProcessJob.TYPE);
        list.forEach(job -> {
            List<TiContainer> tiContainerList = job.getContainers().stream().filter(container -> container.getItemById(itemId).isPresent()).collect(Collectors.toList());
            if (tiContainerList.size() > 0)
            {
                foundContainer[0] = tiContainerList.get(0);
            }
        });

        return foundContainer[0];
    }

    /**
     * Provides all ProcessJobs from the repository
     *
     * @return List of process jobs
     */
    public List<TiProcessJob> getProcessJobs()
    {
        return getProcessJobs(new FilterDomainObjectsSelectAll<>());
    }

    public TiContainer getNextUnprocessedContainer()
    {
        List<TiProcessJob> tiProcessJobs = getProcessJobs();
        for (TiProcessJob tiProcessJob : tiProcessJobs)
        {
            FilterDomainObjectsByStates<TiContainer> filter = new FilterDomainObjectsByStates<TiContainer>(TiContainerState.TRACKED_IN, TiContainerState.START_READY);
            List<TiContainer> tiContainers = tiProcessJob.getContainers(filter);
            if (tiContainers.size() > 0)
            {
                return tiContainers.get(0);
            }
        }
        return null;
    }

    /**
     * @return the jobtHistoryCnt
     */
    public int getJobHistoryCnt()
    {
        return _jobHistoryCnt;
    }

    /**
     * @param jobtHistoryCnt the jobtHistoryCnt to set
     */
    public void setJobHistoryCnt(int jobtHistoryCnt)
    {
        _jobHistoryCnt = jobtHistoryCnt;
    }

    /**
     * @return the jobHistoryMaxDays
     */
    public int getJobHistoryMaxDays()
    {
        return _jobHistoryMaxDays;
    }

    /**
     * @param jobHistoryMaxDays the jobHistoryMaxDays to set
     */
    public void setJobHistoryMaxDays(int jobHistoryMaxDays)
    {
        _jobHistoryMaxDays = jobHistoryMaxDays;
    }

    /**
     * @param domainObjectManager
     */
    public void setDomainObjectManager(DomainObjectManager domainObjectManager)
    {
        _domainObjectManager = domainObjectManager;
    }
}
