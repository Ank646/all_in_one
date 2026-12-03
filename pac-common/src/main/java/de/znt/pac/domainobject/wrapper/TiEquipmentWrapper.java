/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.pac.domainobject.wrapper;

import de.znt.ZTypes.ZList;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.oistarter.logging.Log;
import de.znt.oistarter.logging.LogFactory;
import de.znt.pac.ProcessAutomationController;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.machine.DeviceCommunication;
import de.znt.pac.machine.Machine;
import de.znt.pac.machine.MachineManager;
import de.znt.pac.machine.ProcessMachine;
import de.znt.pac.machine.state.ConnectionState;
import de.znt.pac.machine.state.ControlState;
import de.znt.pac.machine.state.ProcessState;
import de.znt.pac.util.TiUtils;
import de.znt.zsecs.sml.SecsItemType;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class TiEquipmentWrapper
{
    private static       Log    _logger                            = LogFactory.getLog(TiEquipmentWrapper.class);
    public static final  String PROCESS_STATE_CATEGORY             = "ProcessStateCategory";
    public static final  String CONTROL_STATE_CATEGORY             = "ControlStateCategory";
    public static final  String SUB_STATE_1                        = "SubState1";
    public static final  String SUB_STATE_2                        = "SubState2";
    public static final  String ACCESS_MODE                        = "AccessMode";
    public static final  String OPERATOR_ID                        = "OperatorId";
    public static final  String TOOL_IN_USE                        = "ToolInUse";
    public static final  String REQUIRED_TOOL                      = "RequiredTool";
    public static final  String RESOURCE_CHANGE_COUNT              = "ResourceChangeCount";
    public static final  String REQUIRED_MATERIAL                  = "RequiredMaterial";
    public static final  String MATERIAL_IN_USE                    = "MaterialInUse";
    public static final  String EQUIPMENT_SETUP_REQUIRED           = "EquipmentSetupRequired";
    private static final String MATERIAL_SETUP_REQUIRED            = "MaterialSetupRequired";
    private static final String WIP_DATA_REQUIRED                  = "WipDataRequired";
    public static final  String EQUIPMENT_ASSIGNMENT_DATETIME      = "EqpAssign_Datetime";
    public static final  String EQUIPMENT_ASSIGNMENT_DATETIME_LONG = "EqpAssign_Datetime_Long";
    public static final  String AVAILABILITY                       = "Availability";
    public static final  String PROCESS_JOB_ID                     = "ProcessJobId";
    public static final  String CURRENT_CONTAINER_ID               = "CurrentContainerId";
    public static final  String HEATER_BLOCK_CHANGED               = "HeaterBlockChanged";
    public static final  String WIRE_TYPE_CHANGED                  = "WireTypeChanged";
    public static final  String PREV_PROCESS_RECIPE                = "PrevProcessRecipe";
    public static final  String CURRENT_RING_WAFER                 = "CurrentRingWafer";
    public static final  String CURRENT_RING_LOT                   = "CurrentRingLot";
    public static final  String BIN_LIST                           = "BinList";
    public static final  String STRP_X                             = "StrpX";
    public static final  String STRP_Y                             = "StrpY";
    public static final  String PARENT_CARRIER                     = "ParentCarrier";
    public static final  String MATERIAL_CHANGED                   = "MaterialChanged";
    public static final  String IS_RMS_REQUEST_RECIPE_UPLOAD       = "IsRmsRequestRecipeUpload";
    public static final  String IS_PP_UPLOAD_EVENT_RECEIVED        = "IsPpUploadEventReceived";

    private Equipment _equipment;

    public TiEquipmentWrapper(Equipment equipment)
    {
        _equipment = equipment;
    }

    private void setStringProperty(String key, String value)
    {
        if (value == null)
        {
            _logger.warn("WARNING: [" + _equipment.getId() + "]: Set string property key '" + key + "' value is null");
            value = "";
        }
        else
        {
            _logger.info("[" + _equipment.getId() + "]: Set string property key '" + key + "' value to '" + value + "'");
        }
        _equipment.getPropertyContainer().setString(key, value);
    }

    private String getStringProperty(String key, String defaultValue)
    {
        return _equipment.getPropertyContainer().getString(key, defaultValue);
    }

    private void setStringArrayProperty(String key, String[] value)
    {
        _logger.info("[" + _equipment.getId() + "]: Set string array property key '" + key + "' value to '" + value + "'");
        _equipment.getPropertyContainer().setStringArray(key, value);
    }

    private String[] getStringArrayProperty(String key, String[] defaultValue)
    {
        return _equipment.getPropertyContainer().getStringArray(key, defaultValue);
    }

    private void setIntegerProperty(String key, int value)
    {
        _logger.info("[" + _equipment.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipment.getPropertyContainer().setInteger(key, value);
    }

    private int getIntegerProperty(String key, int defaultValue)
    {
        return _equipment.getPropertyContainer().getInteger(key, defaultValue);
    }

    private void setLongProperty(String key, long value)
    {
        _logger.info("[" + _equipment.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipment.getPropertyContainer().setLong(key, value);
    }

    private Long getLongProperty(String key, Long defaultValue)
    {
        return _equipment.getPropertyContainer().getLong(key, defaultValue);
    }

    private void setBooleanProperty(String key, boolean value)
    {
        _logger.info("[" + _equipment.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _equipment.getPropertyContainer().setBoolean(key, value);
    }

    private boolean getBooleanProperty(String key, boolean defaultValue)
    {
        return _equipment.getPropertyContainer().getBoolean(key, defaultValue);
    }

    /**
     * Get equipment AMHS access mode
     *
     * @return
     */
    public String getAccessMode()
    {
        return _equipment.getPropertyContainer().getString(ACCESS_MODE, "Manual");
    }

    /**
     * Set equipment AMHS access mode
     *
     * @param accessMode the AHMS access mode
     */
    public void setAccessMode(String accessMode)
    {
        _equipment.getPropertyContainer().setString(ACCESS_MODE, accessMode);
    }

    /**
     * Get equipment sub state 1
     *
     * @return
     */
    public String getSubState1()
    {
        return _equipment.getPropertyContainer().getString(SUB_STATE_1, "-");
    }

    /**
     * Set equipment sub state 1
     *
     * @param state the equipment sub state 1
     */
    public void setSubState1(String state)
    {
        _equipment.getPropertyContainer().setString(SUB_STATE_1, state);
        _equipment.notifyListeners();
    }

    /**
     * Get equipment sub state 2
     *
     * @return
     */
    public String getSubState2()
    {
        return _equipment.getPropertyContainer().getString(SUB_STATE_2, "-");
    }

    /**
     * Set equipment sub state 2
     *
     * @param state the equipment sub state 2
     */
    public void setSubState2(String state)
    {
        _equipment.getPropertyContainer().setString(SUB_STATE_2, state);
        _equipment.notifyListeners();
    }

    /**
     * Get control state from machine state object
     *
     * @return control state
     */
    public ControlState getControlState()
    {
        MachineManager machineManager = ProcessAutomationController.getProcessAutomationController().getMachineManager();
        ZList<Machine> allMachines = machineManager.getAllMachines();
        for (Machine it : allMachines)
        {
            String machineId = it.getId();
            if (machineId.equals(_equipment.getId()))
            {
                ControlState controlState = it.getMachineState().getControlState();
                return controlState;
            }
        }

        return null;
    }

    /**
     * Get connection state from machine state object
     *
     * @return connection state
     */
    public ConnectionState getConnectionState()
    {
        MachineManager machineManager = ProcessAutomationController.getProcessAutomationController().getMachineManager();
        ZList<Machine> allMachines = machineManager.getAllMachines();
        for (Machine it : allMachines)
        {
            String machineId = it.getId();
            if (machineId.equals(_equipment.getId()))
            {
                ConnectionState connectionState = it.getMachineState().getConnectionState();
                return connectionState;
            }
        }

        return null;
    }

    /**
     * Get process state from machine state object
     *
     * @return process state
     */
    public ProcessState getProcessState()
    {
        MachineManager machineManager = ProcessAutomationController.getProcessAutomationController().getMachineManager();
        ZList<Machine> allMachines = machineManager.getAllMachines();
        for (Machine it : allMachines)
        {
            String machineId = it.getId();
            if (machineId.equals(_equipment.getId()))
            {
                ProcessState processState = it.getMachineState().getProcessState();
                return processState;
            }
        }

        return null;
    }

    /**
     * Set control state category to Offline
     */
    public void setControlStateCategoryToOffline()
    {
        setControlStateCategory("Offline");
    }

    /**
     * Set control state category to OnlineLocal
     */
    public void setControlStateCategoryToOnlineLocal()
    {
        setControlStateCategory("OnlineLocal");
    }

    /**
     * Set control state category to OnlineRemote
     */
    public void setControlStateCategoryToOnlineRemote()
    {
        setControlStateCategory("OnlineRemote");
    }

    /**
     * Set control state category to Unknown
     */
    public void setControlStateCategoryToUnknown()
    {
        setControlStateCategory("Unknown");
    }

    /**
     * Set control state category for UI CSS definition
     *
     * @param stateCategory the category to be set
     */
    public void setControlStateCategory(String stateCategory)
    {
        _equipment.getPropertyContainer().setString(CONTROL_STATE_CATEGORY, stateCategory);
    }

    /**
     * Refresh control state category
     */
    public void refreshControlStateCategory()
    {
        ControlState controlState = getControlState();
        if (controlState.isOnline())
        {
            if (controlState.isLocal())
            {
                setControlStateCategory("OnlineLocal");
            }
            else
            {
                setControlStateCategory("OnlineRemote");
            }
        }
        else if (controlState.isOffline())
        {
            setControlStateCategory("Offline");
        }
        else
        {
            setControlStateCategory("Unknown");
        }
    }

    /**
     * Get control state category for UI CSS definition
     *
     * @return
     */
    public String getControlStateCategory()
    {
        return _equipment.getPropertyContainer().getString(CONTROL_STATE_CATEGORY, "");
    }

    /**
     * Set process state category for UI CSS definition
     *
     * @param processStateCategory the category to be set
     */
    public void setProcessStateCategory(String processStateCategory)
    {
        _equipment.getPropertyContainer().setString(PROCESS_STATE_CATEGORY, processStateCategory);
    }

    /**
     * Refresh process state category
     */
    public void refreshProcessStateCategory()
    {
        ProcessState processState = getProcessState();
        if (processState.isProcessing())
        {
            setProcessStateCategory("IsProcessing");
        }
        else if (processState.isReady2Start())
        {
            setProcessStateCategory("IsReady2Start");
        }
        else
        {
            setProcessStateCategory("Error");
        }
    }

    /**
     * Get process state category for UI CSS definition
     *
     * @return
     */
    public String getProcessStateCategory()
    {
        return _equipment.getPropertyContainer().getString(PROCESS_STATE_CATEGORY, "");
    }

    /**
     * Get operator id for process and UI binding
     *
     * @return
     */
    public String getOperatorId()
    {
        return getStringProperty(OPERATOR_ID, "");
    }

    /**
     * Set operator id for process and UI binding
     *
     * @param operatorId the operator id to be persist
     */
    public void setOperatorId(String operatorId)
    {
        setStringProperty(OPERATOR_ID, operatorId);
    }

    /**
     * Record tool-in-use, the tool has been set up in Opcenter
     *
     * @param tool the tool which has been set up in Opcenter
     */
    public void addToolInUse(String tool)
    {
        _equipment.getPropertyContainer().addToStringArray(TOOL_IN_USE, tool);
    }

    /**
     * Remove tool-in-use property
     */
    public void clearToolInUse()
    {
        _equipment.getPropertyContainer().removeProperty(TOOL_IN_USE);
    }

    /**
     * Remote required tools property
     */
    public void clearRequiredTool()
    {
        _equipment.getPropertyContainer().removeProperty(REQUIRED_TOOL);
    }

    /**
     * Add required tool to property
     *
     * @param toolDetail the details to be displayed on PAC UI
     */
    public void addRequiredTool(String toolDetail)
    {
        _equipment.getPropertyContainer().addToStringArray(REQUIRED_TOOL, toolDetail);
    }

    /**
     * Return required tools property
     *
     * @return
     */
    public String[] getRequiredTool()
    {
        return _equipment.getPropertyContainer().getStringArray(REQUIRED_TOOL, new String[0]);
    }

    /**
     * Return tool-in-use property
     *
     * @return
     */
    public String[] getToolInUse()
    {
        return _equipment.getPropertyContainer().getStringArray(TOOL_IN_USE, new String[0]);
    }

    /**
     * Set resource change count
     *
     * @param currentCount the current counter
     */
    public void setCurrResourceChangeCount(String currentCount)
    {
        _equipment.getPropertyContainer().setString(RESOURCE_CHANGE_COUNT, currentCount);
    }

    /**
     * Get new resource change count
     *
     * @return
     */
    public String getCurrResourceChangeCount()
    {
        return _equipment.getPropertyContainer().getString(RESOURCE_CHANGE_COUNT, "0");
    }

    /**
     * Remove required material property
     */
    public void clearRequiredMaterial()
    {
        _equipment.getPropertyContainer().removeProperty(REQUIRED_MATERIAL);
    }

    /**
     * Add required material to property
     *
     * @param materialDetail the detail to be displayed on PAC UI
     */
    public void addRequiredMaterial(String materialDetail)
    {
        _equipment.getPropertyContainer().addToStringArray(REQUIRED_MATERIAL, materialDetail);
    }

    /**
     * Remove material-in-use property
     */
    public void clearMaterialInUse()
    {
        _equipment.getPropertyContainer().removeProperty(MATERIAL_IN_USE);
    }

    /**
     * Record material-in-use, the material has been set up in Opcenter
     *
     * @param materialInUse the material which has been set up in Opcenter
     */
    public void addMaterialInUse(String materialInUse)
    {
        _equipment.getPropertyContainer().addToStringArray(MATERIAL_IN_USE, materialInUse);
    }

    /**
     * Return required material property
     *
     * @return
     */
    public String[] getRequiredMaterial()
    {
        return _equipment.getPropertyContainer().getStringArray(REQUIRED_MATERIAL, new String[0]);
    }

    /**
     * Return material-in-use property
     *
     * @return
     */
    public String[] getMaterialInUse()
    {
        return _equipment.getPropertyContainer().getStringArray(MATERIAL_IN_USE, new String[0]);
    }

    /**
     * Cache required recipe
     *
     * @param recipe the recipe to be used in production
     */
    public void setRecipe(String recipe)
    {
        _equipment.getPropertyContainer().setString("Recipe", recipe);
    }

    /**
     * Cache required recipe revision
     *
     * @param recipeRev the recipe revision currently active for production
     */
    public void setRecipeRev(String recipeRev)
    {
        _equipment.getPropertyContainer().setString("RecipeRevision", recipeRev);
    }

    /**
     * Return recipe property
     *
     * @return
     */
    public String getRecipe()
    {
        return _equipment.getPropertyContainer().getString("Recipe", "");
    }

    /**
     * Return recipe revision property
     *
     * @return
     */
    public String getRecipeRevision()
    {
        return _equipment.getPropertyContainer().getString("RecipeRevision", "");
    }

    public void setEquipmentSetupRequired(boolean required)
    {
        DomainObjects.access(() -> {
            _equipment.getPropertyContainer().setBoolean(EQUIPMENT_SETUP_REQUIRED, required);
        });
    }

    public boolean isEquipmentSetupRequired()
    {
        return _equipment.getPropertyContainer().getBoolean(EQUIPMENT_SETUP_REQUIRED, false);
    }

    public void setMaterialSetupRequired(boolean required)
    {
        DomainObjects.access(() -> {
            _equipment.getPropertyContainer().setBoolean(MATERIAL_SETUP_REQUIRED, required);
        });
    }

    public boolean isMaterialSetupRequired()
    {
        return _equipment.getPropertyContainer().getBoolean(MATERIAL_SETUP_REQUIRED, false);
    }

    public void setWipDataRequired(boolean required)
    {
        _equipment.getPropertyContainer().setBoolean(WIP_DATA_REQUIRED, required);
    }

    public boolean isWipDataRequired()
    {
        return _equipment.getPropertyContainer().getBoolean(WIP_DATA_REQUIRED, false);
    }

    public DeviceCommunication getDeviceCommunication()
    {
        ZList<Machine> allMachines = ProcessAutomationController.getProcessAutomationController().getMachineManager().getAllMachines();
        for (Machine machine : allMachines)
        {
            if (machine.getId().equals(_equipment.getId()))
            {
                return machine.getDeviceCommunication();
            }
        }
        return null;
    }

    /**
     * Retrieve Machine
     *
     * @return Machine
     */
    public Machine getMachine()
    {
        ZList<Machine> allMachines = ProcessAutomationController.getProcessAutomationController().getMachineManager().getAllMachines();
        for (Machine machine : allMachines)
        {
            if (machine.getId().equals(_equipment.getId()))
            {
                return machine;
            }
        }
        return null;
    }

    /**
     * Set Datetime that received EquipmentAssignment
     *
     * @param datetime in Long
     */
    public void setEquipmentAssignmentDatetimeLong(Long datetime)
    {
        setLongProperty(EQUIPMENT_ASSIGNMENT_DATETIME_LONG, datetime);
        String datetimeString = TiUtils.getFormattedDateEqpAssign(datetime);
        setEquipmentAssignmentDatetime(datetimeString);
    }

    /**
     * Return Datetime that received EquipmentAssignment
     *
     * @return datetime in Long
     */
    public Long getEquipmentAssignmentDatetimeLong()
    {
        return getLongProperty(EQUIPMENT_ASSIGNMENT_DATETIME_LONG, null);
    }

    /**
     * Set Datetime that received EquipmentAssignment
     *
     * @param datetime in String
     */
    public void setEquipmentAssignmentDatetime(String datetime)
    {
        setStringProperty(EQUIPMENT_ASSIGNMENT_DATETIME, datetime);
    }

    /**
     * Return Datetime that received EquipmentAssignment
     *
     * @return datetime in String
     */
    public String getEquipmentAssignmentDatetime()
    {
        return getStringProperty(EQUIPMENT_ASSIGNMENT_DATETIME, null);
    }

    /**
     * Reset EquipmentAssignment :
     * <li>OperatorId</li>
     */
    public void resetEquipmentAssignment()
    {
        setOperatorId("");
        //        setEquipmentAssignmentDatetimeLong(null);
        //        setEquipmentAssignmentDatetime("");
    }

    /**
     * Return Availability
     *
     * @return boolean
     */
    public Boolean getAvailability()
    {
        return getBooleanProperty(AVAILABILITY, false);
    }

    /**
     * Set Availablity
     *
     * @param availability
     */
    public void setAvailability(Boolean availability)
    {
        setBooleanProperty(AVAILABILITY, availability);
    }

    /**
     * Return SecsItemType
     *
     * @param parameterName EquipmentConstant name
     * @return
     */
    public SecsItemType getECSecsItemType(String parameterName)
    {
        return getSecsItemType(ProcessMachine.SECS_EC, parameterName);
    }

    /**
     * Return SecsItemType
     *
     * @param parameterName DataVariable name
     * @return
     */
    public SecsItemType getDVSecsItemType(String parameterName)
    {
        return getSecsItemType(ProcessMachine.SECS_DV, parameterName);
    }

    /**
     * Return SecsItemType
     *
     * @param parameterName StatusVariable name
     * @return
     */
    public SecsItemType getSVSecsItemType(String parameterName)
    {
        return getSecsItemType(ProcessMachine.SECS_SV, parameterName);
    }

    /**
     * Return SecsItemType
     *
     * @param vidType       EC, DV or SV
     * @param parameterName EC, DV or SV name
     * @return
     */
    public SecsItemType getSecsItemType(String vidType, String parameterName)
    {
        Machine machine = getMachine();
        String secsDataType = machine.getParameterSet(vidType).getParameterDefinition(parameterName).getSecsDataType();
        return SecsItemType.valueOf(secsDataType.toUpperCase());
    }

    /**
     * Return flag which indicate - heater block changed
     *
     * @return boolean
     */
    public boolean isHeaterBlockChanged()
    {
        return getBooleanProperty(HEATER_BLOCK_CHANGED, false);
    }

    /**
     * Set flag which indicate - heater block changed
     *
     * @param heaterBlockChanged
     */
    public void setHeaterBlockChanged(boolean heaterBlockChanged)
    {
        setBooleanProperty(HEATER_BLOCK_CHANGED, heaterBlockChanged);
    }

    /**
     * Return flag which indicate - wire type changed
     *
     * @return boolean
     */
    public boolean isWireTypeChanged()
    {
        return getBooleanProperty(WIRE_TYPE_CHANGED, false);
    }

    /**
     * Set flag which indicate - wire type changed
     *
     * @param wireTypeChanged
     */
    public void setWireTypeChanged(boolean wireTypeChanged)
    {
        setBooleanProperty(WIRE_TYPE_CHANGED, wireTypeChanged);
    }

    /**
     * Return if equipment conversion is ready:
     * <li>heaterBlockChanged = true</li>
     * <li>wireTypeChanged = true</li>
     *
     * @return boolean
     */
    public boolean isEquimentConversionReady()
    {
        return isHeaterBlockChanged() && isWireTypeChanged();
    }

    /**
     * Reset flags indicator of equipment conversion:
     * <li>heaterBlockChanged = false</li>
     * <li>wireTypeChanged = false</li>
     */
    public void resetEquipmentConversion()
    {
        setHeaterBlockChanged(false);
        setWireTypeChanged(false);
    }

    /**
     * Cache previous process recipe
     *
     * @param prevProcessRecipe
     */
    public void setPrevProcessRecipe(String prevProcessRecipe)
    {
        setStringProperty(PREV_PROCESS_RECIPE, prevProcessRecipe);
    }

    /**
     * Return cached process recipe
     *
     * @return
     */
    public String getPrevProcessRecipe()
    {
        return getStringProperty(PREV_PROCESS_RECIPE, null);
    }

    /**
     * Sets the current container ID.
     * <p>
     * This method updates the property {@code CURRENT_CONTAINER_ID} with the specified container ID.
     * </p>
     *
     * @param currentContainerId the ID of the current container to be set
     */
    public void setCurrentContainerId(String currentContainerId)
    {
        setStringProperty(CURRENT_CONTAINER_ID, currentContainerId);
    }

    /**
     * Retrieves the current container ID.
     * <p>
     * This method retrieves the value of the property {@code CURRENT_CONTAINER_ID}. If the property is not set,
     * it returns an empty string by default.
     * </p>
     *
     * @return the ID of the current container, or an empty string if not set
     */
    public String getCurrentContainerId()
    {
        return getStringProperty(CURRENT_CONTAINER_ID, "");
    }

    public void setCurrentRingWafer(String ringId, String waferId)
    {
        String[] str = new String[] {ringId, waferId};
        setStringArrayProperty(CURRENT_RING_WAFER, str);
    }

    public void clearRingWafer()
    {
        setStringArrayProperty(CURRENT_RING_WAFER, new String[0]);
    }

    public List<String> getCurrentRingWafer()
    {
        return Arrays.asList(getStringArrayProperty(CURRENT_RING_WAFER, new String[0]));
    }

    public void setCurrentRingLot(String ringId, String lotId)
    {
        String[] str = new String[] {ringId, lotId};
        setStringArrayProperty(CURRENT_RING_LOT, str);
    }

    public List<String> getCurrentRingLot()
    {
        return Arrays.asList(getStringArrayProperty(CURRENT_RING_LOT, new String[0]));
    }

    public String getBinList()
    {
        return getStringProperty(BIN_LIST, "");
    }

    public void setBinList(String binList)
    {
        setStringProperty(BIN_LIST, binList);
    }

    public Integer getStrpX()
    {
        return getIntegerProperty(STRP_X, 0);
    }

    public void setStrpX(Integer strpX)
    {
        setIntegerProperty(STRP_X, strpX);
    }

    public Integer getStrpY()
    {
        return getIntegerProperty(STRP_Y, 0);
    }

    public void setStrpY(Integer strpY)
    {
        setIntegerProperty(STRP_Y, strpY);
    }

    public void setParentCarrier(String parentCarrier)
    {
        setStringProperty(PARENT_CARRIER, parentCarrier);
    }

    public String getParentCarrier()
    {
        return getStringProperty(PARENT_CARRIER, "");
    }

    public void setMaterialChanged(boolean changed)
    {
        setBooleanProperty(MATERIAL_CHANGED, changed);
    }

    public boolean isMaterialChanged()
    {
        return getBooleanProperty(MATERIAL_CHANGED, false);
    }

    /**
     * DomainObjects.access is required because the setter getter is used in Thread
     */
    public boolean isRmsRequestRecipeUpload()
    {
        AtomicBoolean value = new AtomicBoolean(false);
        DomainObjects.access(
            () -> {
                value.set(getBooleanProperty(IS_RMS_REQUEST_RECIPE_UPLOAD, false));
            }
        );
        return value.get();
    }

    /**
     * DomainObjects.access is required because the setter getter is used in Thread
     */
    public void setRmsRequestRecipeUpload(boolean rmsRequestRecipeUpload)
    {
        DomainObjects.access(
            () -> {
                setBooleanProperty(IS_RMS_REQUEST_RECIPE_UPLOAD, rmsRequestRecipeUpload);
            }
        );
    }

    /**
     * DomainObjects.access is required because the setter getter is used in Thread
     */
    public boolean isPpUploadEventReceived()
    {
        AtomicBoolean value = new AtomicBoolean(false);
        DomainObjects.access(
            () -> {
                value.set(getBooleanProperty(IS_PP_UPLOAD_EVENT_RECEIVED, false));
            }
        );
        return value.get();
    }

    /**
     * DomainObjects.access is required because the setter getter is used in Thread
     */
    public void setPpUploadEventReceived(boolean ppUploadEventReceived)
    {
        DomainObjects.access(
            () -> {
                setBooleanProperty(IS_PP_UPLOAD_EVENT_RECEIVED, ppUploadEventReceived);
            }
        );
    }

    public void clearRmsPpUploadFlag()
    {
        setRmsRequestRecipeUpload(false);
        setPpUploadEventReceived(false);
    }
}
