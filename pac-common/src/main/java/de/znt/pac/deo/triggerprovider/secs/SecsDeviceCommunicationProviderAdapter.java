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

package de.znt.pac.deo.triggerprovider.secs;

import de.znt.ZModels.Event.ModelChangedEvent;
import de.znt.ZModels.Event.ModelChangedListener;
import de.znt.ZTypes.ZKeyedList;
import de.znt.pac.PacConfig;
import de.znt.pac.deo.BindingParameter;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.*;
import de.znt.pac.deo.triggerprovider.TriggerProviderImpl;
import de.znt.pac.deo.triggerprovider.timer.PeriodicalTrigger;
import de.znt.pac.deo.triggerprovider.timer.TimerTrigger;
import de.znt.pac.machine.*;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.secs.AlarmInfo;
import de.znt.secs.events.EQAlarmChangedEvent;
import de.znt.secs.events.EQEventReceivedEvent;
import de.znt.secs.events.EQTraceReportEvent;
import de.znt.secs.zsecs.EqServiceEvent;
import de.znt.services.secs.MsgConverter;
import de.znt.services.secs.SecsGemService;
import de.znt.services.secs.SecsService;
import de.znt.services.secs.msg.TiZSecsEventWrapper;
import de.znt.services.secs.msg.ZSecsAlarmWrapper;
import de.znt.services.secs.msg.ZSecsMsg;
import de.znt.services.secs.subject.*;
import de.znt.util.error.ErrorManager;
import de.znt.util.exception.DuplicateItemException;
import de.znt.zsecs.SecsMessage;

import java.util.*;

/**
 * Sets up Secs triggers for connection state, alarms, events, trace reports and periodic timers
 */
public class SecsDeviceCommunicationProviderAdapter
    extends TriggerProviderImpl
    implements LinkedTriggerChangedListener
{

    private static final long serialVersionUID = 1L;

    public static final String IMAGES_PAC_MACHINE_TREE_GIF = "images/pac/MachineTree.gif";

    private static final String TRIGGER_DESCRIPTION_HANDLE_ALL_SECS_EVENTS = "SecsDeviceCommunicationProviderAdapter.TriggerDescriptionHandleAllSecsEvents";
    private static final String TRIGGER_DESCRIPTION_HANDLE_ALL_SECS_ALARMS = "SecsDeviceCommunicationProviderAdapter.TriggerDescriptionHandleAllSecsAlarms";

    private static final String TRIGGER_DESCRIPTION_HANDLE_ALL_SECS_TRACE_REPORTS = "SecsDeviceCommunicationProviderAdapter.TriggerDescriptionHandleAllSecsTraceReports";
    private static final String TRIGGER_DESCRIPTION_SECS_DISCONNECTED             = "SecsDeviceCommunicationProviderAdapter.TriggerDescriptionSecsDisconnected";
    private static final String TRIGGER_DESCRIPTION_SECS_CONNECTED                = "SecsDeviceCommunicationProviderAdapter.TriggerDescriptionSecsConnected";

    public static final String BINDING_PARAM_MACHINE     = "Machine";
    public static final String BINDING_PARAM_SECSMSG     = "SecsMessage";
    public static final String BINDING_PARAM_SECSSERVICE = "SecsService:Service";
    public static final String EVENT_TRIGGER_ALL         = "All";
    public static final String EVENT_TRIGGER_POST_ALL    = "PostAll";
    public static final String ALARM_TRIGGER_ALL         = "All";
    public static final String ALARM_TRIGGER_POST_ALL    = "PostAll";
    public static final String TRACE_REPORT_TRIGGER_ALL  = "All";

    private final TriggerCategoryImpl _categoryEvent       = new TriggerCategoryImpl("Event");
    private final TriggerCategoryImpl _categoryAlarm       = new TriggerCategoryImpl("Alarm");
    private final TriggerCategoryImpl _categoryTraceReport = new TriggerCategoryImpl("TraceReport");
    private final TriggerCategoryImpl _categoryConnection  = new TriggerCategoryImpl("Connection");
    private final TriggerCategoryImpl _categoryTimer       = new TriggerCategoryImpl("Timer");

    private       DeviceCommunication _deviceCommunication;
    private final Machine             _machine;

    private final SecsConnectionTriggerAdapter _secsConnectionTrigger     = new SecsConnectionTriggerAdapter();
    private final SecsAllAlarmsTriggerAdapter  _secsAllAlarmsTrigger      = new SecsAllAlarmsTriggerAdapter(ALARM_TRIGGER_ALL);
    private final SecsAllAlarmsTriggerAdapter  _secsPostAllAlarmsTrigger  = new SecsAllAlarmsTriggerAdapter(ALARM_TRIGGER_POST_ALL);
    private final SecsAllEventsTriggerAdapter  _secsAllEventsTrigger      = new SecsAllEventsTriggerAdapter(EVENT_TRIGGER_ALL);
    private final SecsAllEventsTriggerAdapter  _secsPostAllEventsTrigger  = new SecsAllEventsTriggerAdapter(EVENT_TRIGGER_POST_ALL);
    //    private final SecsAllTraceReportsTriggerAdapter _secsAllTraceReportsTrigger = new SecsAllTraceReportsTriggerAdapter(TRACE_REPORT_TRIGGER_ALL);
    private final EqSecsMachineListenerImpl    _eqSecsMachineListenerImpl = new EqSecsMachineListenerImpl();

    private final TriggerCategoryChangeListener _eventUpdater = new TriggerCategoryChangeListener();
    private final TriggerCategoryChangeListener _alarmUpdater = new TriggerCategoryChangeListener();
    private final TriggerCategoryChangeListener _trdUpdater   = new TriggerCategoryChangeListener();

    public SecsDeviceCommunicationProviderAdapter(String name, Machine machine, DeoEventDispatcher triggerEventDispatcher)
    {
        super(name);
        setDeoEventDispatcher(triggerEventDispatcher);
        _machine = machine;

        setIcon(IMAGES_PAC_MACHINE_TREE_GIF);

        _categories.add(_categoryEvent);
        _categories.add(_categoryAlarm);
        _categories.add(_categoryTraceReport);
        _categories.add(_categoryConnection);
        _categories.add(_categoryTimer);

        initializeTriggers();
    }

    /**
     *
     */
    private void initializeTriggers()
    {
        if (_machine == null)
        {
            logError("Missing machine reference!");
            return;
        }

        if (!PacConfig.addSecsTriggerDefaultParameters())
        {
            logDebug("Adding default binding input parameters to Secs triggers is disabled");
        }

        _deviceCommunication = _machine.getDeviceCommunication();
        _secsConnectionTrigger.initialize(_machine.getSecsService());

        MachineState machineState = _machine.getMachineState();

        // EVENTS
        initializeTriggers(_deviceCommunication.getEvents(), _categoryEvent, SecsEvent.class, _eventUpdater);
        _secsAllEventsTrigger.initialize(_machine.getSecsService());

        // ALARM
        initializeTriggers(_deviceCommunication.getAlarms(), _categoryAlarm, SecsAlarm.class, _alarmUpdater);
        _secsAllAlarmsTrigger.initialize(_machine.getSecsService());

        // TRACE REPORTS
        initializeTraceDataTriggers(_deviceCommunication.getTraceReports(), _categoryTraceReport, SecsTraceReport.class, _trdUpdater);
        //        _secsAllTraceReportsTrigger.initialize(_machine.getSecsService());

        createPeriodicalTimers();

        machineState.removeEqSecsMachineListener(_eqSecsMachineListenerImpl);
        machineState.addEqSecsMachineListener(_eqSecsMachineListenerImpl);
    }

    /**
     * Initialize DEO triggers for handling post other triggers
     */
    public void initializePostDeoTriggers()
    {
        _secsPostAllEventsTrigger.initialize(_machine.getSecsService());
        _secsPostAllAlarmsTrigger.initialize(_machine.getSecsService());
    }

    class SecsAllEventsTriggerAdapter
        implements SecsEventListener

    {
        private static final String  EVENT_INPUT_PARAMETER = "Event";
        private final        Trigger _trigger;

        private SecsAllEventsTriggerAdapter(String triggerId)
        {
            _trigger = new TriggerImpl(SecsDeviceCommunicationProviderAdapter.this, _categoryEvent, triggerId, PacAllI18n.localize(TRIGGER_DESCRIPTION_HANDLE_ALL_SECS_EVENTS),
                                       new ArrayList<>());
        }

        private void initialize(SecsService service)
        {
            try
            {
                SimpleSecsEventSubject subject = service.getSubject(SimpleSecsEventSubject.class);
                subject.addSecsEventListener(this);

                // add trigger ONLY for simple secs events !
                // dispatcher secs are not supported.
                List<BindingParameter> bindingParameters = createMachineDefaultBindings();
                bindingParameters.add(BindingParameter.createBindingInputParameter(EVENT_INPUT_PARAMETER, SecsEvent.class));
                bindingParameters.add(BindingParameter.createBindingInputParameter(BINDING_PARAM_SECSMSG, SecsMessage.class));
                _trigger.setBindingParameters(bindingParameters);
                try
                {
                    _categoryEvent.addTrigger(_trigger);
                }
                catch (DuplicateItemException e)
                {
                    ErrorManager.handleError(e, this);
                }
            }
            catch (Exception e)
            {
                logWarning("No 'SimpleSecsEventSubject' subject registered!");
            }

        }

        /**
         * @see de.znt.services.base.ServiceSubjectListener#isAsyncSubjectListener()
         */
        @Override
        public boolean isAsyncSubjectListener()
        {
            return false;
        }

        /**
         * @see de.znt.services.secs.subject.SecsNotificationListener#getNotificationPriority()
         */
        @Override
        public byte getNotificationPriority()
        {
            return 0;
        }

        /**
         * @see de.znt.services.secs.subject.SecsEventListener#eventReceived(de.znt.services.secs.msg.ZSecsMsg)
         */
        @Override
        public Integer eventReceived(ZSecsMsg eventMsg)
        {
            try
            {
                if (_deoEventDispatcher.isTriggerWired(getId(), _categoryEvent.getId(), _trigger.getId()))
                {
                    TiZSecsEventWrapper wrapper = new TiZSecsEventWrapper(eventMsg);
                    long eventId = wrapper.getEventId();
                    EQMachineEvent event = _deviceCommunication.getEvent(eventId);
                    SecsEvent secsEvent = new SecsEventImpl(eventMsg.getDeviceID(), String.valueOf(eventId), eventId);
                    if (event != null)
                    {
                        EqServiceEvent srvEvent = (EqServiceEvent) event.getEquipmentEvent();
                        secsEvent = srvEvent.createSecsEvent(eventMsg);
                    }
                    else
                    {
                        logWarning("Received an undefined event: " + eventId);
                    }

                    SecsMessage primarySecsMessage = MsgConverter.convertToSecsMsg(eventMsg);
                    _trigger.addBindingParameter(BindingParameter.createBindingInputParameter(EVENT_INPUT_PARAMETER, secsEvent));
                    _trigger.addBindingParameter(BindingParameter.createBindingInputParameter(BINDING_PARAM_SECSMSG, primarySecsMessage));
                    notifyEvent(_trigger, _trigger.getBindingParameters());
                    return secsEvent.getAcknowledgeCode();
                }
            }
            catch (DeoExecutionException e)
            {
                ErrorManager.handleError(e, this);
            }
            return null;
        }

        public Trigger getTrigger()
        {
            return _trigger;
        }
    }

    class SecsAllAlarmsTriggerAdapter
        implements SecsAlarmListener
    {

        private static final String  ALARM_INPUT_PARAMETER = "Alarm";
        private final        Trigger _trigger;

        private SecsAllAlarmsTriggerAdapter(String triggerId)
        {
            _trigger = new TriggerImpl(SecsDeviceCommunicationProviderAdapter.this, _categoryAlarm, triggerId, PacAllI18n.localize(TRIGGER_DESCRIPTION_HANDLE_ALL_SECS_ALARMS),
                                       new ArrayList<>());
        }

        private void initialize(SecsService service)
        {
            try
            {
                SecsAlarmSubject subject = service.getSubject(SecsAlarmSubject.class);
                subject.addSecsAlarmListener(this);
            }
            catch (Exception e)
            {
                logWarning("No 'SecsAlarmSubject' subject registered!");
            }
            try
            {
                SecsAlarmDispatcherSubject dispatcherSubject = service.getSubject(SecsAlarmDispatcherSubject.class);
                dispatcherSubject.addSecsAlarmListener(this);
            }
            catch (Exception e)
            {
                logWarning("No 'SecsAlarmDispatcherSubject' subject registered!");
            }
            List<BindingParameter> bindingParameters = createMachineDefaultBindings();
            bindingParameters.add(BindingParameter.createBindingInputParameter(BINDING_PARAM_SECSMSG, SecsMessage.class));
            bindingParameters.add(BindingParameter.createBindingInputParameter(ALARM_INPUT_PARAMETER, SecsAlarm.class));
            _trigger.setBindingParameters(bindingParameters);
            try
            {
                _categoryAlarm.addTrigger(_trigger);
            }
            catch (DuplicateItemException e)
            {
                ErrorManager.handleError(e, this);
            }
        }

        /**
         * {@inheritDoc}
         *
         * @see de.znt.services.base.ServiceSubjectListener#isAsyncSubjectListener()
         */
        @Override
        public boolean isAsyncSubjectListener()
        {
            return true;
        }

        /**
         * @see de.znt.services.secs.subject.SecsNotificationListener#getNotificationPriority()
         **/
        @Override
        public byte getNotificationPriority()
        {
            return 0;
        }

        /**
         * @see de.znt.services.secs.subject.SecsAlarmListener#alarmReceived(de.znt.services.secs.msg.ZSecsMsg)
         **/
        @Override
        public void alarmReceived(ZSecsMsg alarmMsg)
        {
            try
            {
                if (_deoEventDispatcher.isTriggerWired(getId(), _categoryAlarm.getId(), _trigger.getId()))
                {
                    SecsAlarm alarmChangedEvent = createDomainAlarm(alarmMsg);
                    // combine default binding parameters with current parameters in new list
                    Map<String, BindingParameter> bindingParameterMap = new LinkedHashMap<>();
                    _trigger.getBindingParameters().forEach(bindingParameter -> bindingParameterMap.put(bindingParameter.getId(), bindingParameter));
                    SecsMessage primarySecsMessage = MsgConverter.convertToSecsMsg(alarmMsg);
                    bindingParameterMap.put(BINDING_PARAM_SECSMSG, BindingParameter.createBindingInputParameter(BINDING_PARAM_SECSMSG, primarySecsMessage));
                    bindingParameterMap.put(ALARM_INPUT_PARAMETER, BindingParameter.createBindingInputParameter(ALARM_INPUT_PARAMETER, alarmChangedEvent));
                    notifyEvent(_trigger, new ArrayList<>(bindingParameterMap.values()));
                }
            }
            catch (DeoExecutionException e)
            {
                ErrorManager.handleError(e, this);
            }
        }

        private SecsAlarm createDomainAlarm(ZSecsMsg alarmMsg)
        {
            ZSecsAlarmWrapper wrapper = new ZSecsAlarmWrapper(alarmMsg);
            byte code = wrapper.getAlarmCode();
            long alarmId = wrapper.getAlarmIdAsLong();
            EQMachineAlarm alarm = _deviceCommunication.getAlarm(alarmId);
            String alarmName = String.valueOf(alarmId);
            if (alarm != null)
            {
                alarmName = alarm.getName();
            }

            String text = wrapper.getAlarmText();
            long time = System.currentTimeMillis();
            AlarmInfo alarmInfo = new AlarmInfo(alarmId, alarmName, code, text, time);

            return new EQAlarmChangedEvent(this, alarmMsg.getDeviceID(), alarmInfo);
        }

        public Trigger getTrigger()
        {
            return _trigger;
        }
    }

    /*class SecsAllTraceReportsTriggerAdapter
        implements SecsTraceReportListener

    {
        private static final String TRACE_REPORT_INPUT_PARAMETER = "TraceReport";

        private final Trigger _trigger;

        private SecsAllTraceReportsTriggerAdapter(String triggerId)
        {
            _trigger = new TriggerImpl(SecsDeviceCommunicationProviderAdapter.this, _categoryTraceReport, triggerId, PacAllI18n.localize(TRIGGER_DESCRIPTION_HANDLE_ALL_SECS_TRACE_REPORTS),
                                       new ArrayList<>());
        }

        private void initialize(SecsService service)
        {
            try
            {
                SimpleSecsTraceReportSubject subject = service.getSubject(SimpleSecsTraceReportSubject.class);
                subject.addSecsTraceReportListener(this);

                List<BindingParameter> bindingParameters = createMachineDefaultBindings();
                bindingParameters.add(BindingParameter.createBindingInputParameter(TRACE_REPORT_INPUT_PARAMETER, EqServiceTraceReport.class));
                bindingParameters.add(BindingParameter.createBindingInputParameter(BINDING_PARAM_SECSMSG, SecsMessage.class));
                _trigger.setBindingParameters(bindingParameters);
                try
                {
                    _categoryTraceReport.addTrigger(_trigger);
                }
                catch (DuplicateItemException e)
                {
                    ErrorManager.handleError(e, this);
                }
            }
            catch (Exception e)
            {
                logWarning("No 'SimpleSecsTraceReportSubject' subject registered!");
            }

        }

        *//**
 * @see de.znt.services.base.ServiceSubjectListener#isAsyncSubjectListener()
 *//*
        @Override
        public boolean isAsyncSubjectListener()
        {
            return false;
        }

        *//**
 * @see de.znt.services.secs.subject.SecsNotificationListener#getNotificationPriority()
 *//*
        @Override
        public byte getNotificationPriority()
        {
            return 0;
        }

        *//**
 * @see de.znt.services.secs.subject.SecsTraceReportListener#traceReportReceived(de.znt.services.secs.msg.ZSecsMsg)
 *//*
        @Override
        public void traceReportReceived(ZSecsMsg traceReportMsg)
        {
            try
            {
                if (_deoEventDispatcher.isTriggerWired(getId(), _categoryTraceReport.getId(), _trigger.getId()))
                {
                    // extract eventId from eventMsg
                    ZSecsTraceReportWrapper wrapper = new ZSecsTraceReportWrapper(traceReportMsg);
                    int traceId = wrapper.getTraceId();

                    // get modelling and persisted data, SampleTime will be empty for first time
                    EQMachineTraceReport traceReport = _deviceCommunication.getTraceReport(traceId);

                    if (traceReport != null)
                    {
                        // fill traceReport object with data from message
                        EqServiceTraceReport secsTraceReport = (EqServiceTraceReport) traceReport.getEquipmentTraceReport();
                        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
                        Date now = new Date();
                        String sampleTime = dateFormat.format(now);
                        secsTraceReport.getInfo().setSampleTime(sampleTime);

                        SecsMessage primarySecsMessage = MsgConverter.convertToSecsMsg(traceReportMsg);
                        _trigger.addBindingParameter(BindingParameter.createBindingInputParameter(TRACE_REPORT_INPUT_PARAMETER, secsTraceReport));
                        _trigger.addBindingParameter(BindingParameter.createBindingInputParameter(BINDING_PARAM_SECSMSG, primarySecsMessage));
                        notifyEvent(_trigger, _trigger.getBindingParameters());
                    }
                    else
                    {
                        logWarning("Received an undefined trace report: " + traceId);
                    }
                }
            }
            catch (DeoExecutionException e)
            {
                ErrorManager.handleError(e, this);
            }
        }

        public Trigger getTrigger()
        {
            return _trigger;
        }
    }*/

    /**
     * @author dbreuer
     */
    class SecsConnectionTriggerAdapter
        implements SecsConnectionListener
    {
        private final Trigger _connectedTrigger;
        private final Trigger _disconnectedTrigger;

        private SecsConnectionTriggerAdapter()
        {
            _connectedTrigger = new TriggerImpl(SecsDeviceCommunicationProviderAdapter.this, _categoryConnection, "Connected", PacAllI18n.localize(TRIGGER_DESCRIPTION_SECS_CONNECTED), new ArrayList<>());
            _disconnectedTrigger = new TriggerImpl(SecsDeviceCommunicationProviderAdapter.this, _categoryConnection, "Disconnected", PacAllI18n.localize(TRIGGER_DESCRIPTION_SECS_DISCONNECTED), new ArrayList<>());
        }

        private void initialize(SecsService service)
        {
            SecsConnectionSubject connectionSubject = (SecsConnectionSubject) service.getSubject(SecsConnectionSubject.SUBJECT_ID);
            connectionSubject.addSecsConnectionListener(this);

            _connectedTrigger.setBindingParameters(createMachineDefaultBindings());
            _disconnectedTrigger.setBindingParameters(createMachineDefaultBindings());

            _categoryConnection.removeAllTriggers();
            try
            {
                _categoryConnection.addTrigger(_connectedTrigger);
                _categoryConnection.addTrigger(_disconnectedTrigger);
            }
            catch (DuplicateItemException e)
            {
                ErrorManager.handleError(e, this);
            }
        }

        /**
         * {@inheritDoc}
         *
         * @see de.znt.services.secs.subject.SecsConnectionListener#connectionEstablished()
         */
        @Override
        public void connectionEstablished()
        {
            try
            {
                notifyEvent(_connectedTrigger, _connectedTrigger.getBindingParameters());
            }
            catch (DeoExecutionException e)
            {
                ErrorManager.handleError(e, this);
            }
        }

        /**
         * {@inheritDoc}
         *
         * @see de.znt.services.secs.subject.SecsConnectionListener#connectionClosed()
         */
        @Override
        public void connectionClosed()
        {
            try
            {
                notifyEvent(_disconnectedTrigger, _disconnectedTrigger.getBindingParameters());
            }
            catch (DeoExecutionException e)
            {
                ErrorManager.handleError(e, this);
            }
        }

        /**
         * {@inheritDoc}
         *
         * @see de.znt.services.base.ServiceSubjectListener#isAsyncSubjectListener()
         */
        @Override
        public boolean isAsyncSubjectListener()
        {
            return true;
        }
    }

    class EqSecsMachineListenerImpl
        implements EqSecsMachineListener
    {

        /**
         * {@inheritDoc}
         *
         * @see de.znt.pac.machine.EqSecsMachineListener#eqMachineEventOccurred(de.znt.pac.machine.Machine, de.znt.secs.events.EQEventReceivedEvent)
         */
        @Override
        public void eqMachineEventOccurred(Machine machine, EQEventReceivedEvent event)
        {
            String eventName = event.getEventName();
            Trigger eventTrigger = _categoryEvent.getTrigger(eventName);

            if (eventTrigger != null)
            {
                // update event
                eventTrigger.addBindingParameter(BindingParameter.createBindingInputParameter(_categoryEvent.getId(), SecsEvent.class, event));
                try
                {
                    notifyEvent(eventTrigger, eventTrigger.getBindingParameters());
                }
                catch (DeoExecutionException e)
                {
                    ErrorManager.handleError(e, this);
                }
            }
            else
            {
                logError("eqMachineEventOccurred: no event trigger with name '" + eventName + "' found!");
            }
        }

        /**
         * {@inheritDoc}
         *
         * @see de.znt.pac.machine.EqSecsMachineListener#eqMachineAlarmChanged(de.znt.pac.machine.Machine, de.znt.secs.events.EQAlarmChangedEvent)
         */
        @Override
        public void eqMachineAlarmChanged(Machine machine, EQAlarmChangedEvent event)
        {
            String alarmName = event.getInfo().getAlarmName();
            Trigger alarmTrigger = _categoryAlarm.getTrigger(alarmName);

            if (alarmTrigger != null)
            {
                // update alarm
                alarmTrigger.addBindingParameter(BindingParameter.createBindingInputParameter(_categoryAlarm.getId(), SecsAlarm.class, event));
                try
                {
                    notifyEvent(alarmTrigger, alarmTrigger.getBindingParameters());
                }
                catch (DeoExecutionException e)
                {
                    ErrorManager.handleError(e, this);
                }
            }
            else
            {
                logInfo("eqMachineAlarmChanged: no alarm trigger with name '" + alarmName + "' found!");
            }
        }

        /**
         * {@inheritDoc}
         *
         * @see de.znt.pac.machine.EqSecsMachineListener#eqMachineTraceEventOccurred(de.znt.pac.machine.Machine, de.znt.secs.events.EQTraceReportEvent)
         */
        @Override
        public void eqMachineTraceEventOccurred(Machine machine, EQTraceReportEvent event)
        {
            Trigger traceTrigger = _categoryTraceReport.getTrigger(TRACE_REPORT_TRIGGER_ALL);

            if (traceTrigger != null)
            {
                // update trace report
                traceTrigger.addBindingParameter(BindingParameter.createBindingInputParameter(_categoryTraceReport.getId(), SecsTraceReport.class, event));
                try
                {
                    notifyEvent(traceTrigger, traceTrigger.getBindingParameters());
                }
                catch (DeoExecutionException e)
                {
                    ErrorManager.handleError(e, this);
                }
            }
            else
            {
                logError("eqMachineTraceEventOccurred: no trace data trigger with name '" + TRACE_REPORT_TRIGGER_ALL + "' found!");
            }
        }

    }

    /**
     * {@inheritDoc}
     *
     * @see de.znt.pac.deo.trigger.TriggerProvider#initialize()
     */
    @Override
    public synchronized void initialize()
    {
        initializePeriodicalTimers();
    }

    /**
     *
     */
    private synchronized void createPeriodicalTimers()
    {
        int elementCount = _categoryTimer.getTriggers().size();
        if (elementCount > 0)
        {
            logInfo("Periodical timers are already initialized!");
            return;
        }
        List<BindingParameter> bindingParameters = createMachineDefaultBindings();
        try
        {
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "01 second", 1, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "02 seconds", 2, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "03 seconds", 3, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "04 seconds", 4, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "05 seconds", 5, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "10 seconds", 10, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "15 seconds", 15, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "30 seconds", 30, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "45 seconds", 45, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "01 minute", 60, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "05 minutes", 5 * 60, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "15 minutes", 15 * 60, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "30 minutes", 30 * 60, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "01 hour", 60 * 60, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "12 hours", 12 * 60 * 60, bindingParameters));
            _categoryTimer.addTrigger(new PeriodicalTrigger(this, _categoryTimer, "24 hours", 24 * 60 * 60, bindingParameters));
        }
        catch (DuplicateItemException e)
        {
            ErrorManager.handleError(e, this);
        }
    }

    private void initializePeriodicalTimers()
    {
        List<Trigger> triggers = _categoryTimer.getTriggers();
        for (Trigger trigger : triggers)
        {

            if (_deoEventDispatcher == null)
            {
                logInfo("Deo Event Dispatcher is not set!");
                ((TimerTrigger) trigger).deinitialize();
            }
            else if (_deoEventDispatcher.getTriggerObserver() == null)
            {
                logInfo("Trigger Observer is not set!");
                ((TimerTrigger) trigger).deinitialize();
            }
            else if (!_deoEventDispatcher.getTriggerObserver().isTrigger2ExecuteWired(trigger))
            {
                logInfo("No DEO is wired on trigger '" + trigger.getId() + "'.");
                ((TimerTrigger) trigger).deinitialize();
            }
            else
            {
                logInfo("Initialize timer trigger, because deos are wired: " + trigger.getId());
                ((TimerTrigger) trigger).initialize(_deoEventDispatcher.getTriggerObserver());
                trigger.setBindingParameters(createMachineDefaultBindings());
            }
        }
    }

    private void initializeTriggers(ZKeyedList<? extends EQMachineItem> eqMachineItem, TriggerCategoryImpl category, Class<?> bindingParameterClass, TriggerCategoryChangeListener updater)
    {
        synchronized (category)
        {
            updater.initialize(eqMachineItem, category, bindingParameterClass);

            category.removeAllTriggers();
            Enumeration<? extends EQMachineItem> eqMachineItemsEnum = eqMachineItem.elements();
            while (eqMachineItemsEnum.hasMoreElements())
            {
                createTrigger(category, bindingParameterClass, eqMachineItemsEnum.nextElement());
            }
            category.sortTriggersByName();
        }

    }

    protected void createTrigger(TriggerCategoryImpl category, Class<?> bindingParameterClass, EQMachineItem eqMachineItem)
    {
        List<BindingParameter> bindingParameters = createMachineDefaultBindings();
        bindingParameters.add(BindingParameter.createBindingInputParameter(category.getId(), bindingParameterClass));

        try
        {
            EQMachineEvent event = _machine.getDeviceCommunication().getEvent(eqMachineItem.getId());
            if (event != null && event.isEnabled())
            {
                category.addTrigger(new TriggerImpl(this, category, eqMachineItem.getId(), bindingParameters));
            }
            else
            {
                logDebug("Add trigger for " + eqMachineItem.getId() + " is skipped, since event was disabled.");
            }
        }
        catch (DuplicateItemException e)
        {
            ErrorManager.handleError(e, this);
        }
    }

    private void initializeTraceDataTriggers(ZKeyedList<? extends EQMachineItem> eqMachineItem, TriggerCategoryImpl category, Class<?> bindingParameterClass, TriggerCategoryChangeListener updater)
    {
        synchronized (category)
        {
            updater.initialize(eqMachineItem, category, bindingParameterClass);

            category.removeAllTriggers();
            Enumeration<? extends EQMachineItem> eqMachineItemsEnum = eqMachineItem.elements();
            while (eqMachineItemsEnum.hasMoreElements())
            {
                createTraceDataAllTrigger(category, bindingParameterClass, eqMachineItemsEnum.nextElement());
            }
            category.sortTriggersByName();
        }

    }

    protected void createTraceDataAllTrigger(TriggerCategoryImpl category, Class<?> bindingParameterClass, EQMachineItem eqMachineItem)
    {
        List<BindingParameter> bindingParameters = createMachineDefaultBindings();
        bindingParameters.add(BindingParameter.createBindingInputParameter(category.getId(), bindingParameterClass));

        try
        {
            Trigger trigger = category.getTrigger(TRACE_REPORT_TRIGGER_ALL);
            if (trigger == null)
            {
                category.addTrigger(new TriggerImpl(this, category, TRACE_REPORT_TRIGGER_ALL, bindingParameters));
            }
            /*EQMachineEvent event = _machine.getDeviceCommunication().getEvent(eqMachineItem.getId());
            if (event != null && event.isEnabled())
            {
            }
            else
            {
                logDebug("Add trigger for " + TRACE_REPORT_TRIGGER_ALL + " is skipped, since event was disabled.");
            }*/
        }
        catch (DuplicateItemException e)
        {
            ErrorManager.handleError(e, this);
        }
    }

    private class TriggerCategoryChangeListener
        implements ModelChangedListener
    {
        private ZKeyedList<? extends EQMachineItem> _eqMachineItems;
        private TriggerCategoryImpl                 _category;
        private Class<?>                            _bindingParameterClass;

        private void initialize(ZKeyedList<? extends EQMachineItem> eqMachineItem, TriggerCategoryImpl category, Class<?> bindingParameterClass)
        {
            _eqMachineItems = eqMachineItem;
            _category = category;
            _bindingParameterClass = bindingParameterClass;

            if (!eqMachineItem.isModelChangedListener(this))
            {
                eqMachineItem.addModelChangedListener(this);
            }
        }

        /**
         * @see de.znt.ZModels.Event.ModelChangedListener#modelChanged(de.znt.ZModels.Event.ModelChangedEvent)
         */
        @Override
        public void modelChanged(ModelChangedEvent event)
        {
            Enumeration<? extends EQMachineItem> eqMachineItemsEnum = _eqMachineItems.elements();

            while (eqMachineItemsEnum.hasMoreElements())
            {
                EQMachineItem machineItem = eqMachineItemsEnum.nextElement();
                String id = machineItem.getId();
                if (_category.getTrigger(id) == null)
                {
                    logDebug("Add trigger for " + machineItem.getName());
                    createTrigger(_category, _bindingParameterClass, machineItem);
                }
            }

            // collect triggers to remove
            List<Trigger> triggers = _category.getTriggers();
            List<Trigger> triggersToRemove = new ArrayList<>();
            for (Trigger trigger : triggers)
            {
                if (_eqMachineItems.getElement(trigger.getId()) == null)
                {
                    if (trigger == _secsAllEventsTrigger.getTrigger() || trigger == _secsPostAllEventsTrigger.getTrigger()
                        || trigger == _secsAllAlarmsTrigger.getTrigger() || trigger == _secsPostAllAlarmsTrigger.getTrigger()
                        /*|| trigger == _secsAllTraceReportsTrigger.getTrigger()*/)
                    {
                        continue;
                    }
                    triggersToRemove.add(trigger);
                }
            }
            // remove the triggers from the category
            for (Trigger trigger : triggersToRemove)
            {
                logDebug("Add trigger " + trigger.getId());
                _category.removeTrigger(trigger);
            }

            initializeTriggerDecorators();
        }

    }

    /**
     *
     */
    private void initializeTriggerDecorators()
    {
        List<TriggerProvider> providerlist = new ArrayList<>();
        providerlist.add(this);
        _deoEventDispatcher.initializeTriggerDecorators(providerlist);
    }

    private List<BindingParameter> createMachineDefaultBindings()
    {
        if (!PacConfig.addSecsTriggerDefaultParameters())
        {
            return new ArrayList<>();
        }

        List<BindingParameter> bindingParameters = createDefaultBindings();
        if (PacConfig.addGlobalParameters(_machine.getClass()))
        {
            bindingParameters.add(BindingParameter.createBindingInputParameter(BINDING_PARAM_MACHINE, _machine));
        }
        bindingParameters.add(BindingParameter.createBindingInputParameter(BINDING_PARAM_SECSSERVICE, SecsGemService.class, _machine.getSecsService()));
        return bindingParameters;
    }

    /**
     * @see LinkedTriggerChangedListener#linkedTriggersChanged()
     */
    @Override
    public void linkedTriggersChanged()
    {
        initializePeriodicalTimers();
    }

    /**
     * @return the machine
     */
    public Machine getMachine()
    {
        return _machine;
    }

}
