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

package de.znt.pac.machine;

import de.znt.ZTypes.ZKeyedList;
import de.znt.pac.NamedViewableCopyableEditable;
import de.znt.pac.PacConfig;
import de.znt.pac.machine.DeviceCommunication.DefaultAlarmPolicy;
import de.znt.services.base.ServiceException;

/**
 * Synchronize alarms, events, reports and trace reports with equipment
 *
 * @author fputz
 */
public class ProcessSynchronizeEquipment
    extends NamedViewableCopyableEditable
{

    private static final long serialVersionUID = 1L;

    /**
     * Method to synchronize with the Equipment with all items in single messages.
     *
     * @param devComm         DeviceCommunication object
     * @param devCommStrategy strategy object
     * @param deleteReports   a boolean, to choose if Reports should be first deleted on equipmentSide
     * @param disableEvents   a boolean, to choose if Events should be first disabled on equipmentSide
     * @return error message, if not successful - else null
     */
    public void synchronizeWithEquipmentConsolidated(DeviceCommunication devComm, DevCommSecsStrategy devCommStrategy, boolean deleteReports, boolean disableEvents)
        throws ServiceException
    {
        // define all reports
        // - order of synchronization should not be changed !!!
        // synchronize reports - have to be synchronized before linked to events
        long sessionStartTime = 0;

        if (disableEvents)
        {
            // Disable all events first
            disableAllEvents(devCommStrategy);
            handleSessionMinTime(sessionStartTime);
        }

        // Delete all reports
        if (deleteReports)
        {
            deleteAllReports(devCommStrategy);
            handleSessionMinTime(sessionStartTime);
        }
        else
        {
            logInfo("Not deleting reports ...");
        }

        defineReportsConsolidated(devCommStrategy, devComm.getReports());
        ZKeyedList<EQMachineEvent> events = devComm.getEvents();
        linkEventReportsConsolidated(devCommStrategy, events);
        enableEventsConsolidated(devCommStrategy, events);

        enableDisableAllAlarms(devCommStrategy, devComm.getDefaultAlarmPolicy());
        synchronizeAlarms(devComm.getAlarms());
        synchronizeTraceReports(devComm.getTraceReports());

        enableSpooling(devComm, devCommStrategy);
    }

    /**
     * Method to synchronize with the Equipment with separated messages. <p>
     * All reports at the Equipment are linked like it is defined in this application.
     *
     * @param devComm         DeviceCommunication object
     * @param devCommStrategy strategy object
     * @param deleteReports   a boolean, to choose if Reports should be first deleted on equipmentSide
     * @param disableEvents   a boolean, to choose if Events should be first disabled on equipmentSide
     * @return error message, if not successful - else null
     */
    public void synchronizeWithEquipmentSeparated(DeviceCommunication devComm, DevCommSecsStrategy devCommStrategy, boolean deleteReports, boolean disableEvents)
        throws ServiceException
    {
        if (disableEvents)
        {
            disableAllEvents(devCommStrategy);
        }

        if (deleteReports)
        {
            deleteAllReports(devCommStrategy);
        }
        else
        {
            logInfo("Not deleting reports ...");
        }

        synchronizeReportsSeparated(devComm.getReports(), deleteReports);
        synchronizeEventsSeparated(devComm.getEvents());
        enableDisableAllAlarms(devCommStrategy, devComm.getDefaultAlarmPolicy());
        synchronizeAlarms(devComm.getAlarms());
        synchronizeTraceReports(devComm.getTraceReports());

        enableSpooling(devComm, devCommStrategy);
    }

    /**
     * disable all events at equipment
     *
     * @param devCommStrategy strategy object for SECS access
     * @throws ServiceException on error
     */
    private void disableAllEvents(DevCommSecsStrategy devCommStrategy)
        throws ServiceException
    {
        // Disable all events first
        logInfo("Disable all events ...");
        try
        {
            devCommStrategy.disableAllEvents();
        }
        catch (ServiceException e)
        {
            throw new ServiceException("Error at disabling events: " + e.getLocalizedMessage(), e);
        }
    }

    /**
     * delete all reports at equipment
     *
     * @param devCommStrategy strategy object for SECS access
     * @throws ServiceException on error
     */
    private void deleteAllReports(DevCommSecsStrategy devCommStrategy)
        throws ServiceException
    {
        logInfo("Deleting reports ...");
        try
        {
            devCommStrategy.deleteAllReports();
        }
        catch (ServiceException e)
        {
            throw new ServiceException("Error at deleting reports: " + e.getLocalizedMessage(), e);
        }
    }

    /**
     * Define reports at equipment with one SECS message
     *
     * @param devCommStrategy strategy object for SECS access
     * @param reports         list of reports to define
     * @throws ServiceException on error
     */
    private void defineReportsConsolidated(DevCommSecsStrategy devCommStrategy, ZKeyedList<EQMachineReport> reports)
        throws ServiceException
    {
        long sessionStartTime;
        logInfo("Defining reports ...");
        sessionStartTime = System.currentTimeMillis();
        try
        {
            devCommStrategy.defineAllReports();
        }
        catch (ServiceException e)
        {
            throw new ServiceException("Error at report definition: " + e.getLocalizedMessage(), e);
        }
        handleSessionMinTime(sessionStartTime);
    }

    /**
     * Link event reports at equipment with one SECS message
     *
     * @param devCommStrategy strategy object for SECS access
     * @param events          list of events with report links
     * @throws ServiceException on error
     */
    private void linkEventReportsConsolidated(DevCommSecsStrategy devCommStrategy, ZKeyedList<EQMachineEvent> events)
        throws ServiceException
    {
        long sessionStartTime;
        // link reports to events

        logInfo("Linking reports to events ...");
        sessionStartTime = System.currentTimeMillis();
        try
        {
            devCommStrategy.linkAllEventReports();
        }
        catch (ServiceException e)
        {
            throw new ServiceException("Error at linking events: " + e.getLocalizedMessage(), e);
        }
        handleSessionMinTime(sessionStartTime);
    }

    /**
     * enable events at equipment with one SECS message
     *
     * @param devCommStrategy strategy object for SECS access
     * @param events          list of events to enable
     * @throws ServiceException on error
     */
    private void enableEventsConsolidated(DevCommSecsStrategy devCommStrategy, ZKeyedList<EQMachineEvent> events)
        throws ServiceException
    {
        long sessionStartTime;
        // synchronize events - the reports to be linked must have been synchronized before
        // enable events
        logInfo("Enabling events ...");
        sessionStartTime = System.currentTimeMillis();
        try
        {
            devCommStrategy.setEventsEnabled();
        }
        catch (ServiceException e)
        {
            throw new ServiceException("Error at enabling events: " + e.getLocalizedMessage(), e);
        }
        handleSessionMinTime(sessionStartTime);
    }

    /**
     * synchronize reports, events and alarms
     * - order of synchronization should not be changed !!!
     * synchronize reports - have to be synchronized before linked to events
     *
     * @param reports        list of reports to synchronize
     * @param reportsDeleted true if reports have been deleted before
     * @throws ServiceException on error
     */
    private void synchronizeReportsSeparated(ZKeyedList<EQMachineReport> reports, boolean reportsDeleted)
        throws ServiceException
    {
        logInfo("Synchronize reports ...");

        for (int i = 0; i < reports.getElementCount(); i++)
        {
            EQMachineReport report = reports.getElementAt(i);

            try
            {
                if (reportsDeleted) // if reports are deleted, always define reports at EQ
                {
                    report.define();
                }
                else
                {
                    report.synchronize();
                }
            }
            catch (ServiceException e)
            {
                if (!reportsDeleted)
                {
                    throw new ServiceException("Report " + report.getName() + ": " + e.getLocalizedMessage(), e);
                }
            }
        }
    }

    /**
     * synchronize events - the reports to be linked must have been synchronized before
     *
     * @param events list of events to synchronize
     * @throws ServiceException on error
     */
    private void synchronizeEventsSeparated(ZKeyedList<EQMachineEvent> events)
        throws ServiceException
    {
        logInfo("Synchronize events ...");

        for (int i = 0; i < events.getElementCount(); i++)
        {
            EQMachineEvent event = events.getElementAt(i);

            try
            {
                event.synchronize();
            }
            catch (ServiceException e)
            {
                throw new ServiceException("Event " + event.getName() + ": " + e.getLocalizedMessage(), e);
            }
        }
    }

    /**
     * synchronize all alarms
     *
     * @param alarms list of alarms to synchronize
     * @throws ServiceException on error
     */
    private void synchronizeAlarms(ZKeyedList<EQMachineAlarm> alarms)
        throws ServiceException
    {
        logInfo("Synchronize alarms ...");

        for (int i = 0; i < alarms.getElementCount(); i++)
        {
            EQMachineAlarm alarm = alarms.getElementAt(i);

            try
            {
                alarm.synchronize();
            }
            catch (ServiceException e)
            {
                throw new ServiceException("Alarm " + alarm.getName() + ": " + e.getLocalizedMessage(), e);
            }
        }
    }

    /**
     * synchronize all trace reports
     *
     * @param traceReports list of trace reports to synchronize
     * @throws ServiceException on error
     */
    private void synchronizeTraceReports(ZKeyedList<EQMachineTraceReport> traceReports)
        throws ServiceException
    {
        int i;

        logInfo("Synchronize trace reports ...");

        for (i = 0; i < traceReports.getElementCount(); i++)
        {
            EQMachineTraceReport trace = traceReports.getElementAt(i);

            try
            {
                trace.synchronize();
            }
            catch (ServiceException e)
            {
                throw new ServiceException("Trace report " + trace.getName() + ": " + e.getLocalizedMessage(), e);
            }
        }
    }

    /**
     * enable spooling at equipment (define streams and functions for spooling)
     *
     * @param devComm         DeviceCommunication object providing SECS items
     * @param devCommStrategy strategy object for SECS access
     */
    private void enableSpooling(DeviceCommunication devComm, DevCommSecsStrategy devCommStrategy)
        throws ServiceException
    {
        try
        {
            if (devComm.doRequestSpoolData())
            {
                devCommStrategy.enableSpooling();
            }
        }
        catch (ServiceException e)
        {
            throw new ServiceException("Error when setting spooling stream/functions: " + e.getLocalizedMessage(), e);
        }
    }

    /**
     * Wait for configurd min time
     *
     * @param sessionStartTime to handle
     **/
    private void handleSessionMinTime(long sessionStartTime)
    {
        int minTime = PacConfig.getSecsSynchonizeSessionMinTime();

        if (minTime <= 0)
        {
            return;
        }
        long diff = System.currentTimeMillis() - sessionStartTime;

        if (diff < minTime)
        {
            try
            {
                Thread.sleep(minTime - diff);
            }
            catch (InterruptedException e)
            {
                e.printStackTrace();
            }
        }
    }

    private void enableDisableAllAlarms(DevCommSecsStrategy devCommStrategy, DefaultAlarmPolicy defaultAlarmPolicy)
        throws ServiceException
    {
        switch (defaultAlarmPolicy)
        {
            case EnableAll:
                devCommStrategy.enableAllAlarms(true);
                break;

            case DisableAll:
                devCommStrategy.enableAllAlarms(false);
                break;

            default:
                // no action
        }
    }

}
// $RCSfile: ProcessSynchronizeEquipment.java,v $
