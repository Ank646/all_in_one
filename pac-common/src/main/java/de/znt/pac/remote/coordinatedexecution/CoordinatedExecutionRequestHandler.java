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

package de.znt.pac.remote.coordinatedexecution;

import de.znt.pac.deo.BindingParameter;
import de.znt.pac.deo.DeoManager;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.*;
import de.znt.remote.AbortException;
import de.znt.remote.AbstractStreamRequestServer;
import de.znt.remote.TimeoutException;
import de.znt.remote.maintenance.MaintenanceCheckHandler;
import de.znt.remote.maintenance.MaintenanceRequestHandler;
import de.znt.util.exception.DuplicateItemException;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Class to handle requests from external system to check conditions if pac is ready for maintenance.
 *
 * @author dbreuer
 */
public class CoordinatedExecutionRequestHandler
    extends MaintenanceRequestHandler
    implements CoordinatedExecution
{
    private Boolean _isRequestPending             = false;
    private Boolean _readyForCoordinatedExecution = false;

    private static final Log LOG = LogFactory.getLog(CoordinatedExecutionRequestHandler.class);

    @Autowired
    private DeoManager _deoManager;

    /**
     * Constructor
     *
     * @param requestServer reference
     */
    protected CoordinatedExecutionRequestHandler(AbstractStreamRequestServer requestServer)
    {
        super(requestServer);
    }

    /**
     * Registers object on deo manager as a global binding parameter
     *
     * @throws DuplicateItemException if object with this name already registered
     */
    @PostConstruct
    public void postinitialize()
        throws DuplicateItemException
    {
        _deoManager.addGlobalBindingParameter("CoordinatedExecution", CoordinatedExecution.class, this);

        register();

        TriggerProvider triggerProvider = _deoManager.getDeoEventDispatcher().getTriggerProvider("System");
        TriggerCategory triggerCategory = triggerProvider.getTriggerCategory("Maintenance");
        if (triggerCategory == null)
        {
            triggerProvider.addTriggerCategory(new TriggerCategoryImpl("Maintenance"));
            triggerCategory = triggerProvider.getTriggerCategory("Maintenance");
        }

        Trigger trigger = triggerCategory.getTrigger("CoordinatedExecution");
        if (trigger == null)
        {
            List<BindingParameter> bindingParameters = new ArrayList<BindingParameter>();
            triggerCategory.addTrigger(new TriggerImpl(triggerProvider, triggerCategory, "CoordinatedExecution", bindingParameters));
        }
    }

    public void handleMaintenanceRequest()
        throws DeoExecutionException
    {
        _deoManager.getDeoEventDispatcher().notifyEvent("System", "Maintenance", "CoordinatedExecution", new HashMap<String, Object>());
    }

    /**
     * @see de.znt.remote.maintenance.MaintenanceRequestHandler#checkReadyForMaintenance(de.znt.remote.maintenance.MaintenanceCheckHandler)
     **/
    @Override
    protected void checkReadyForMaintenance(MaintenanceCheckHandler maintenanceCheckHandler)
    {
        try
        {
            handleMaintenanceRequest();
        }
        catch (DeoExecutionException e)
        {
            throw new RuntimeException(e);
        }
        try
        {
            LOG.info("checkReadyForMaintenance request received for a coordinated execution ...");
            _isRequestPending = true;
            while (_readyForCoordinatedExecution == false)
            {
                maintenanceCheckHandler.notYetReady(1000);
            }
            LOG.info("checkReadyForMaintenance pac is ready for coordinated execution now!");
            maintenanceCheckHandler.readyForMaintenance();
        }
        catch (TimeoutException e)
        {
            LOG.info("checkReadyForMaintenance ended with timeout exception: " + e.getMessage());
            throw new RuntimeException(e);
        }
        catch (AbortException e)
        {
            LOG.info("checkReadyForMaintenance ended with aborted exception: " + e.getMessage());
            throw new RuntimeException(e);
        }
        finally
        {
            _isRequestPending = false;
            _readyForCoordinatedExecution = false;
        }
    }

    /**
     * @see de.znt.pac.remote.coordinatedexecution.CoordinatedExecution#setReadyForExecution(boolean)
     **/
    @Override
    public void setReadyForExecution(boolean ready)
    {
        LOG.info("setReadyForExecution: current value = " + _readyForCoordinatedExecution + ", new value = " + ready);
        _readyForCoordinatedExecution = ready;
    }

    /**
     * @see de.znt.pac.remote.coordinatedexecution.CoordinatedExecution#isRequestPending()
     **/
    @Override
    public boolean isRequestPending()
    {
        return _isRequestPending;
    }

    /**
     * @see de.znt.pac.remote.coordinatedexecution.CoordinatedExecution#isReadyForExecution()
     */
    @Override
    public boolean isReadyForExecution()
    {
        return _readyForCoordinatedExecution;
    }

    public void setRequestPending(boolean isRequestPending)
    {
        _isRequestPending = isRequestPending;
    }
}
// $RCSfile: CoordinatedExecutionRequestHandler.java,v $

