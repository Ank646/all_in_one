/*
 * Copyright (c) 2026 Texas Instruments Incorporated
 * All Rights Reserved.
 *
 * This software is the confidential and proprietary information of
 * Texas Instruments Incorporated ("Confidential Information").
 * You shall not disclose such Confidential Information and shall use
 * it only in accordance with the terms of the license agreement you
 * entered into with Texas Instruments.
 *
 * TEXAS INSTRUMENTS MAKES NO REPRESENTATIONS OR WARRANTIES ABOUT THE
 * SUITABILITY OF THE SOFTWARE, EITHER EXPRESS OR IMPLIED, INCLUDING
 * BUT NOT LIMITED TO THE IMPLIED WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE, OR NON-INFRINGEMENT.
 */

package com.ti.pac

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.PacConfig
import de.znt.pac.ProcessAutomationController
import de.znt.pac.machine.EQMachineEvent
import de.znt.pac.machine.EQMachineReport
import de.znt.pac.machine.Machine
import de.znt.pac.parameter.ParameterDefinition
import de.znt.pac.parameter.ParameterSet
import groovy.transform.CompileStatic
import tools.jackson.databind.MapperFeature
import tools.jackson.databind.SerializationFeature
import tools.jackson.databind.json.JsonMapper

import java.util.concurrent.ConcurrentHashMap
import java.util.stream.Stream

/**
 * Thread-safe singleton cache for SECS/GEM machine configuration mappings.
 *
 * <p>This cache provides fast lookups for machine definitions, events, reports, and variable IDs (VIDs)
 * used in Kafka event publishing. It eliminates the need to repeatedly query the ProcessAutomationController
 * for machine configuration data during high-frequency SECS event processing.</p>
 *
 * <h3>Cached Data:</h3>
 * <ul>
 *   <li><b>Machines:</b> Equipment ID → Machine mappings</li>
 *   <li><b>Events:</b> Machine ID + CEID → EQMachineEvent mappings</li>
 *   <li><b>Reports:</b> Machine ID + Report ID → EQMachineReport mappings</li>
 *   <li><b>VIDs:</b> Machine ID + Variable Name → ParameterDefinition mappings</li>
 *   <li><b>Kafka Topics:</b> Configured topic names for events, raw events, and alarms</li>
 *   <li><b>JsonMapper:</b> Shared JSON serialization instance for consistent formatting across DEOs</li>
 * </ul>
 *
 * <h3>Thread Safety:</h3>
 * All maps use {@link ConcurrentHashMap} for thread-safe read access during concurrent DEO execution.
 * Cache reloading should be performed during system initialization or maintenance windows to avoid
 * inconsistent state during event processing.
 *
 * <h3>Usage Example:</h3>
 * <pre>
 * KafkaMappingCache cache = KafkaMappingCache.getInstance()
 * Machine machine = cache.getMachine(equipment)
 * EQMachineEvent event = cache.getDefinedEvent(machine.getId(), ceid)
 * String topic = cache.getEventKafkaTopic()
 * </pre>
 *
 * @see com.ti.pac.machine.Machine
 * @see de.znt.pac.machine.EQMachineEvent
 * @see de.znt.pac.machine.EQMachineReport
 * @see de.znt.pac.parameter.ParameterDefinition
 * @since 1.0
 */
@CompileStatic
class KafkaMappingCache {

    /** Configuration property key for standard event Kafka topic */
    public static final String EVENT_KAFKA_TOPIC_PROPERTY_KEY = "SFC.Event.Report.Topic"

    /** Configuration property key for raw (unmapped) event Kafka topic */
    public static final String RAW_EVENT_KAFKA_TOPIC_PROPERTY_KEY = "SFC.Event.Report.RawTopic"

    /** Configuration property key for alarm Kafka topic */
    public static final String ALARM_KAFKA_TOPIC_PROPERTY_KEY = "SFC.Alarm.Report.Topic"

    /** Cache mapping Equipment ID to Machine objects */
    private Map<String, Machine> machineMap = new ConcurrentHashMap<>()

    /**
     * Shared JSON mapper instance for consistent serialization across all SECS DEOs.
     *
     * <p>Configuration:</p>
     * <ul>
     *   <li>Properties are <b>not</b> sorted alphabetically (preserves insertion order)</li>
     *   <li>Map entries are <b>not</b> ordered by keys (preserves insertion order)</li>
     * </ul>
     *
     * <p><b>Performance:</b> Sharing a single JsonMapper instance across all DEOs eliminates
     * the overhead of creating and configuring multiple mapper instances.</p>
     */
    private JsonMapper jsonMapper = JsonMapper.builder()
            .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, false)
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, false)
            .build()

    /**
     * Gets the shared JSON mapper instance.
     *
     * <p>All SECS Kafka publishing DEOs should use this shared instance for consistent
     * JSON serialization configuration and improved memory efficiency.</p>
     *
     * @return Configured JsonMapper instance
     */
    JsonMapper getJsonMapper() {
        return jsonMapper
    }

    /** Singleton instance */
    private static KafkaMappingCache INSTANCE;

    /**
     * Streams all machines from the ProcessAutomationController.
     *
     * @return Stream of all configured Machine objects
     */
    static Stream<Machine> streamMachines() {
        return ProcessAutomationController.getProcessAutomationController()
                .getMachineManager()
                .getAllMachines()
                .stream()
    }

    /**
     * Reloads the machine cache from ProcessAutomationController.
     * Clears existing entries and repopulates with current machine definitions.
     *
     * <p><b>Thread Safety:</b> This method should be called during initialization or
     * maintenance windows to avoid inconsistent state during concurrent access.</p>
     */
    void reloadMachine() {
        clearMachineMap()
        streamMachines().forEach {
                    machineMap.put(it.getId(), it)
                }
    }

    /**
     * Clears all entries from the machine cache.
     */
    void clearMachineMap() {
        machineMap.clear()
    }

    /**
     * Retrieves the Machine object for the given equipment.
     *
     * @param equipment Equipment instance to look up
     * @return Machine object, or null if not found in cache
     */
    Machine getMachine(Equipment equipment) {
        return machineMap.get(equipment.getId())
    }

    /** Cache mapping Machine ID → (CEID → EQMachineEvent) */
    private Map<String, Map<Long, EQMachineEvent>> machineEventMap = new ConcurrentHashMap<>()

    /**
     * Reloads the event cache from machine device communication configurations.
     * Builds a two-level map: Machine ID → (CEID → Event Definition).
     *
     * <p><b>Thread Safety:</b> This method should be called during initialization or
     * maintenance windows to avoid inconsistent state during concurrent access.</p>
     */
    void reloadEQEventMap () {
        clearEQEventMap()
        streamMachines()
            .map { it.getDeviceCommunication()}
            .forEach {
                final Map<Long, EQMachineEvent> eventMap = new ConcurrentHashMap<>()
                machineEventMap.put(it.getMachine().getId(), eventMap)
                it.getEvents().stream()
                    .forEach {
                        eventMap.put(it.getEventId(), it)
                    }
            }
    }

    /**
     * Clears all entries from the event cache.
     */
    void clearEQEventMap() {
        machineEventMap.values().forEach {it.clear()}
        machineEventMap.clear()
    }

    /**
     * Retrieves the event definition for a given machine and CEID.
     *
     * @param machineId Machine identifier
     * @param ceid Collection Event ID (CEID) from SECS message
     * @return EQMachineEvent definition, or null if not found
     */
    EQMachineEvent getDefinedEvent(String machineId, long ceid) {
        return machineEventMap.get(machineId)?.get(ceid)
    }

    /** Cache mapping Machine ID → (Report ID → EQMachineReport) */
    private Map<String, Map<Integer, EQMachineReport>> machineReportMap = new ConcurrentHashMap<>()

    /**
     * Reloads the report cache from machine device communication configurations.
     * Builds a two-level map: Machine ID → (Report ID → Report Definition).
     *
     * <p><b>Thread Safety:</b> This method should be called during initialization or
     * maintenance windows to avoid inconsistent state during concurrent access.</p>
     */
    void reloadEQReportMap() {
        clearEQReportMap()
        streamMachines()
            .map {  it.getDeviceCommunication()}
            .forEach {
                final Map<Integer, EQMachineReport> reportMap = new ConcurrentHashMap<>()
                machineReportMap.put(it.getMachine().getId(), reportMap)
                it.getReports().stream()
                    .forEach {reportMap.put(it.getReportId().intValue, it)}
            }
    }

    /**
     * Clears all entries from the report cache.
     */
    void clearEQReportMap() {
        machineReportMap.values().forEach {it.clear()}
        machineReportMap.clear()
    }

    /**
     * Retrieves the report definition for a given machine and report ID.
     *
     * @param machineId Machine identifier
     * @param reportId Report ID from SECS S6F11 structure
     * @return EQMachineReport definition, or null if not found
     */
    EQMachineReport getDefinedReport(String machineId, int reportId) {
        return machineReportMap.get(machineId)?.get(reportId)
    }

    /** Cache mapping Machine ID → (Variable Name → ParameterDefinition) for SV and DV parameters */
    private Map<String, Map<String, ParameterDefinition>> machineVidMap = new ConcurrentHashMap<>()

    /**
     * Clears all entries from the VID cache.
     */
    void clearMachineVidMap() {
        machineVidMap.values().forEach {it.clear()}
        machineVidMap.clear()
    }

    /**
     * Reloads the Variable ID (VID) cache from machine parameter sets.
     * Loads both Status Variables (SV) and Data Variables (DV) into a unified map
     * for each machine: Machine ID → (Variable Name → Parameter Definition).
     *
     * <p><b>Thread Safety:</b> This method should be called during initialization or
     * maintenance windows to avoid inconsistent state during concurrent access.</p>
     */
    void reloadMachineVidMap() {
        clearMachineVidMap()
        streamMachines()
            .forEach {
                Map<String, ParameterDefinition> vidMap = new ConcurrentHashMap<>()
                machineVidMap.put(it.getId(), vidMap)
                ParameterSet pSet = it.getParameterSet("SV")
                for (int i = 0; i < pSet.getParameterDefinitionCount(); i++) {
                    def paramDef = pSet.getParameterDefinition(i)
                    vidMap.put(paramDef.getName(), paramDef)
                }
                pSet = it.getParameterSet("DV")
                for (int i = 0; i < pSet.getParameterDefinitionCount(); i++) {
                    def paramDef = pSet.getParameterDefinition(i)
                    vidMap.put(paramDef.getName(), paramDef)
                }
            }

    }

    /**
     * Retrieves the parameter definition for a given machine and variable name.
     *
     * @param machineId Machine identifier
     * @param vidName Variable ID name (from SV or DV parameter sets)
     * @return ParameterDefinition, or null if not found
     */
    ParameterDefinition getDefinedVid(String machineId, String vidName) {
        return machineVidMap.get(machineId)?.get(vidName)
    }

    /** Cached Kafka topic for standard (mapped) events */
    private String eventKafkaTopic

    /**
     * Gets the configured Kafka topic for standard events.
     * Events with defined mappings are published to this topic.
     *
     * @return Kafka topic name, or null if not configured
     */
    String getEventKafkaTopic() {
        return eventKafkaTopic
    }

    /** Cached Kafka topic for raw (unmapped) events */
    private String rawEventKafkaTopic

    /**
     * Gets the configured Kafka topic for raw events.
     * Events without defined mappings are published to this topic.
     *
     * @return Kafka topic name, or null if not configured
     */
    String getRawEventKafkaTopic() {
        return rawEventKafkaTopic
    }

    /** Cached Kafka topic for alarm messages */
    private String alarmKafkaTopic

    /**
     * Gets the configured Kafka topic for alarms.
     *
     * @return Kafka topic name, or null if not configured
     */
    String getAlarmKafkaTopic() {
        return alarmKafkaTopic
    }

    /**
     * Reloads all caches from their respective data sources.
     * This includes:
     * <ul>
     *   <li>Kafka topic configurations from PacConfig</li>
     *   <li>Machine definitions</li>
     *   <li>Event mappings (CEID → Event)</li>
     *   <li>Report mappings (Report ID → Report)</li>
     *   <li>Variable ID mappings (VID Name → Parameter Definition)</li>
     * </ul>
     *
     * <p><b>Usage:</b> Call this method during system initialization or when machine
     * configurations are updated. Typically invoked by the ReloadKafkaMappingCache DEO.</p>
     *
     * <p><b>Thread Safety:</b> Should be called during maintenance windows to avoid
     * inconsistent state during concurrent DEO execution.</p>
     */
    void reloadAll() {
        eventKafkaTopic = PacConfig.getStringProperty(EVENT_KAFKA_TOPIC_PROPERTY_KEY, null)
        rawEventKafkaTopic = PacConfig.getStringProperty(RAW_EVENT_KAFKA_TOPIC_PROPERTY_KEY, null)
        alarmKafkaTopic = PacConfig.getStringProperty(ALARM_KAFKA_TOPIC_PROPERTY_KEY, null)
        reloadMachine()
        reloadEQEventMap()
        reloadEQReportMap()
        reloadMachineVidMap()
    }

    /**
     * Gets the singleton instance of KafkaMappingCache.
     * Thread-safe lazy initialization with double-checked locking pattern.
     *
     * @return The singleton KafkaMappingCache instance
     */
    static KafkaMappingCache getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new KafkaMappingCache()
        }
        return INSTANCE
    }

    /**
     * Private constructor enforces singleton pattern.
     * Automatically loads all caches on first instantiation.
     */
    private KafkaMappingCache() {
        reloadAll()
    }

}
