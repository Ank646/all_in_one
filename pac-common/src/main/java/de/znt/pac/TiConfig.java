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

package de.znt.pac;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.lang.reflect.Array;
import java.util.*;

public class TiConfig
    extends PacConfig
{

    /*TI.ShopFloor.BackEnd=Assembly
    TI.ShopFloor.FrontEnd=Wafer
    TI.ShopFloor.Sorter=Assembly*/
    public static final String ASSEMBLY = "Assembly";
    public static final String WAFER    = "Wafer";

    public static String MAPPING_TRACE_REPORT               = "TraceReport";
    public static String MAPPING_ADHOC_WIP_DATA             = "AdhocWipData";
    public static String MAPPING_EQUIPMENT_CONSTANT_REQUEST = "EquipmentConstantRequest";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * Retrieves a PAC configuration property as a list of typed objects.
     * <p>
     * This method reads a delimited string property, splits it by the specified delimiter,
     * and converts each element to the target type using Jackson ObjectMapper.
     * </p>
     *
     * @param <T>          the type of elements in the returned list
     * @param propertyKey  the configuration property key to retrieve
     * @param delimiter    the delimiter used to split the property value (e.g., ",", ";")
     * @param clazz        the target class type for list elements
     * @param defaultValue the default list to return if the property is not found or empty
     * @return a list of typed objects parsed from the property value, or the default value if not found
     */
    public static <T> List<T> getListProperty(String propertyKey, String delimiter, Class<T> clazz, List<T> defaultValue) {
        return Optional.ofNullable(
                    PacConfig.getStringArrayProperty(propertyKey, null, delimiter))
                .map(Arrays::asList)
                .map(list ->
                        list.stream()
                                .map(s -> OBJECT_MAPPER.convertValue(s, clazz))
                                .toList())
                .orElse(defaultValue);
    }

    /**
     * Retrieves a PAC configuration property as an array of typed objects.
     * <p>
     * This method reads a delimited string property, splits it by the specified delimiter,
     * and converts each element to the target type using Jackson ObjectMapper, returning
     * a native Java array.
     * </p>
     *
     * @param <T>          the type of elements in the returned array
     * @param propertyKey  the configuration property key to retrieve
     * @param delimiter    the delimiter used to split the property value (e.g., ",", ";")
     * @param clazz        the target class type for array elements
     * @param defaultValue the default array to return if the property is not found or empty
     * @return an array of typed objects parsed from the property value, or the default value if not found
     */
    public static <T> T[] getArrayProperty(String propertyKey, String delimiter, Class<T> clazz, T[] defaultValue) {
        return Optional.ofNullable(
                        PacConfig.getStringArrayProperty(propertyKey, null, delimiter))
                .map(array -> {
                            @SuppressWarnings("unchecked")
                            T[] result = (T[]) Array.newInstance(clazz, array.length);
                            for (int i = 0; i < array.length; i++) {
                                T item = OBJECT_MAPPER.convertValue(array[i], clazz);
                                result[i] = item;
                            }
                            return result;
                        })
                .orElse(defaultValue);
    }


    /**
     * Get Opcenter user
     *
     * @return opcenter user
     */
    public static String getOpcenterUser()
    {
        return getStringProperty("CamstarService.User", "");
    }

    /**
     * Get Opcenter password
     *
     * @return opcenter password
     */
    public static String getOpcenterPassword()
    {
        return getStringProperty("CamstarService.Password", "");
    }

    /**
     * Get event scenario delegation configuration by event name
     *
     * @param eventName the event name to be used for resolving the scenario
     * @return scenario
     */
    public static String getMappedEventScenarioByName(String eventName)
    {
        return getStringProperty("EquipmentScenario.Event." + eventName + ".DelegateScenario", "");
    }

    /**
     * Get event scenario delegation configuration by event id
     *
     * @param eventId     the event id to be used for resolving the scenario
     * @param equipmentId the equipment id to be used for resolving the scenario [Optional]
     * @return scenario
     */
    public static String getMappedEventScenarioById(long eventId, String... equipmentId)
    {
        if (equipmentId != null && equipmentId.length > 0)
        {
            if (getStringProperty("EquipmentScenario." + equipmentId[0] + ".Event." + eventId + ".DelegateScenario", "") != "")
            {
                return getStringProperty("EquipmentScenario." + equipmentId[0] + ".Event." + eventId + ".DelegateScenario", "");
            }
        }
        return getStringProperty("EquipmentScenario.Event." + eventId + ".DelegateScenario", "");
    }

    /**
     * Get configured PAC service
     *
     * @return pacService
     */
    public static String getPacService()
    {
        return getStringProperty("PacService", "pacDefault");
    }

    /**
     * Get configured status block for displaying the status on UI
     *
     * @param state the state to be displayed
     * @return true when state is configured
     */
    public static boolean isStatusBlockEnabled(String state)
    {
        return getBooleanProperty("UI.StatusBlock." + state + ".Enable", false);
    }

    /**
     * Display job list or port list depends on equipment process
     *
     * @return
     */
    public static String getEquipmentProcessType()
    {
        return getStringProperty("UI.JobList.Display", "ByJob");
    }

    /**
     * Determines whether the Equipment Port State should be displayed in the UI Port List.
     *
     * @return {@code true} if Equipment Port State display is enabled, {@code false} otherwise.
     */
    public static boolean displayPortEquipmentState()
    {
        return getBooleanProperty("UI.PortList.EquipmentState.Display", true);
    }

    /**
     * Determines whether the Opcenter Resource State should be displayed in the UI Port List.
     *
     * @return {@code true} if Opcenter Resource State display is enabled, {@code false} otherwise.
     */
    public static boolean displayPortResourceState()
    {
        return getBooleanProperty("UI.PortList.ResourceState.Display", true);
    }

    /**
     * Determines whether the Load Port Access Mode should be displayed in the UI Port List.
     *
     * @return {@code true} if Load Port Access Mode display is enabled, {@code false} otherwise.
     */
    public static boolean displayAccessMode()
    {
        return getBooleanProperty("UI.PortList.AccessMode.Display", true);
    }

    /**
     * Get port equipment state for WIP operation
     *
     * @return
     */
    public static String[] getPortEquipmentStateForProcess()
    {
        return getStringArrayProperty("UI.PortList.AllowTrackIn.EquipmentState", "Waiting for Host", ",");
    }

    /**
     * Get port resource state for WIP operation
     *
     * @return
     */
    public static String[] getPortResourceStateForProcess()
    {
        return getStringArrayProperty("UI.PortList.AllowTrackIn.ResourceState", "Checked-In", ",");
    }

    /**
     * Determines whether to include the context in the UI message display panel.
     *
     * @return {@code true} if include context in UI message display enabled, {@code false} otherwise.
     */
    public static boolean includeMessageContextEnable()
    {
        return getBooleanProperty("UI.MessagePanel.IncludeContext.Enable", true);
    }

    public static String getShopFloor()
    {
        return getStringProperty("TI.ShopFloor", ASSEMBLY);
    }

    public static Integer getWaferCarrierCapacity()
    {
        return getIntProperty("TI.WaferCarrier.Capacity", 25);
    }

    public static Integer getWaferCarrierSlotLength()
    {
        return 3;
    } // slot number must have length of 3 - changing this will lead to strange behavior in Opcenter

    public static Integer getOccupiedSlotMapId(String equipmentId)
    {
        return getIntProperty("EquipmentScenario." + equipmentId + ".SlotMap.Occupied", 3);
    }

    public static Integer getEmptySlotMapId(String equipmentId)
    {
        return getIntProperty("EquipmentScenario." + equipmentId + ".SlotMap.Empty", 1);
    }

    public static String getMachineModel()
    {
        return getStringProperty("MachineModel", "Not-Def");
    }

    public static String getOeuServiceTopic()
    {
        return getStringProperty("OeuService.Topic", "OEU.eqEvent." + getPacService());
    }

    public static String getTimsServiceTopic()
    {
        return getStringProperty("TIMS.Service.Topic", "TIMS.eqEvent.");
        //return getStringProperty("TIMS.Service.Topic", "TIMS.eqEvent." + getPacService());
    }

    public static int getWishWaferMapFinalRotation()
    {
        return getIntProperty("WISH.WaferMap.Download.FinalRotation", 0);
    }

    public static int getWaferMapOrientation(String waferFlat)
    {
        return getIntProperty("WISH.WaferMap.Download.Orientation." + waferFlat, -1);
    }

    public static String getWishWaferMapBinCodeEquipment()
    {
        return getStringProperty("WISH.WaferMap.Download.BinCodeEquipment", null);
    }

    public static String getWishWaferMapBinCodeEquipmentType()
    {
        return getStringProperty("WISH.WaferMap.Download.BinCodeEquipmentType", null);
    }

    public static String getWishWaferMapNullBinCode()
    {
        return getStringProperty("WISH.WaferMap.Download.NullBinCode", "");
    }

    public static String getWishWaferMapNullBinCodeType()
    {
        return getStringProperty("WISH.WaferMap.Download.NullBinCodeType", null);
    }

    public static String getWishWaferMapMapFormat()
    {
        return getStringProperty("WISH.WaferMap.Download.MapFormat", null);
    }

    public static int getWishWaferMapPraxis()
    {
        return getIntProperty("WISH.WaferMap.Download.Praxis", 0);
    }

    public static String getWishWaferMapXYDies()
    {
        return getStringProperty("WISH.WaferMap.Download.XYDies", null);
    }

    public static String getWishWaferMapNegativeCol()
    {
        return getStringProperty("WISH.WaferMap.Download.NegativeColumn", null);
    }

    public static String getWishWaferMapNegativeRow()
    {
        return getStringProperty("WISH.WaferMap.Download.NegativeRow", null);
    }

    public static int getWishWaferMapStrpSetup()
    {
        return getIntProperty("WISH.WaferMap.Download.StrpSetup", 0);
    }

    public static String getWishWaferMapToolType()
    {
        return getStringProperty("WISH.WaferMap.Download.ToolType", null);
    }

    public static String getWishWaferMapProcessType()
    {
        return getStringProperty("WISH.WaferMap.Download.ProcessType", null);
    }

    public static String getWishWaferMapIdType()
    {
        return getStringProperty("WISH.WaferMap.Download.IdType", null);
    }

    public static Boolean isStartRefDieAtZero()
    {
        return getBooleanProperty("WISH.WaferMap.Download.StartRefDieAtZero", true);
    }

    public static Boolean isWaferMapStartAtNegativePosition()
    {
        return getBooleanProperty("WISH.WaferMap.Download.StartAtNegativePosition", true);
    }

    public static String getWishHeaderClientId()
    {
        return getStringProperty("WISH.HeaderClientId", "");
    }

    /**
     * Determine if CMDA response code for current equipment is valid or an error
     *
     * @param streamFunction
     * @param number
     */
    public static boolean isAckCodeValid(String streamFunction, Number number)
    {
        return getBooleanProperty(streamFunction + ".ResponseCode." + number, false);
    }

    /**
     * Retrieve the hour(s) of tolerance for resetting the EquipmentAssignment.
     *
     * @return hour
     */
    public static int getEqpAssignResetToleranceHour()
    {
        return getIntProperty("EquipmentAssignment.ResetToleranceHour", 1);
    }

    /**
     * Retrieve css style for TiStatusBlock
     *
     * @param category Status block category
     * @param value    status block value
     * @return isprocessing, isready2start, error, unknown
     */
    public static String getTiStatusBlockCssStyle(String category, String value)
    {
        List<String> isProcessingList = Arrays.asList(getStringArrayProperty("TiStatusBlock.CssStyle." + category + ".IsProcessingList", "", ","));

        if (isProcessingList.contains(value))
        {
            return "isprocessing";
        }

        List<String> isReady2StartList = Arrays.asList(getStringArrayProperty("TiStatusBlock.CssStyle." + category + ".IsReady2StartList", "", ","));

        if (isReady2StartList.contains(value))
        {
            return "isready2start";
        }

        List<String> errorList = Arrays.asList(getStringArrayProperty("TiStatusBlock.CssStyle." + category + ".ErrorList", "", ","));

        if (errorList.contains(value))
        {
            return "error";
        }

        // Not defined
        return "unknown";
    }

    /**
     * Get CamstarService defined ErrorCode which indicates the update request has no changes
     *
     * @param serviceType
     * @return NoChange error code
     */
    public static String getCamstarNoChangeErrorCode(String serviceType)
    {
        return getStringProperty("CamstarService." + serviceType + ".ErrorCode.NoChange", "");

    }

    public static String getPacOmTenantURLExtension()
    {
        String tenant = getStringProperty("PacOm.Tenant", "");
        if (!tenant.isEmpty())
        {
            return "?tenant=" + tenant;
        }
        return "";
    }

    public static String getPacOmMultiTenantURLExtension()
    {
        return getStringProperty("PacOm.Tenant", "");
    }

    public static String getPacOmApplicationFilter()
    {
        return getStringProperty("PacOm.Application.Filter", "");
    }

    /**
     * Checks if the eMap Ping Test is enabled.
     * <p>
     * This method retrieves the value of the property "eMap.PingTest.Enable" as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if the eMap Ping Test is enabled, {@code false} otherwise
     */
    public static Boolean isEMapPingTestEnabled()
    {
        return getBooleanProperty("eMap.PingTest.Enable", false);
    }

    /**
     * Retrieves the format of the eMap Strip Map.
     * <p>
     * This method retrieves the value of the property "eMap.StripMap.Format" as a string.
     * If the property is not found, it returns "E142" by default.
     * </p>
     *
     * @return the format of the eMap Strip Map, or "E142" if the property is not found
     */
    public static String getEMapStripMapFormat()
    {
        return getStringProperty("eMap.StripMap.Format", "E142");
    }

    public static String getEMapXsdName()
    {
        return getStringProperty("eMap.StripMap.XsdName", "");
    }

    /**
     * Retrieves the eMap Strip Map conversion model.
     * <p>
     * This method retrieves the value of the property "eMap.StripMap.ConversionModel" as a string.
     * If the property is not found, it returns "Wirebond_KNS" by default.
     * </p>
     *
     * @return the eMap Strip Map conversion model, or "Wirebond_KNS" if the property is not found
     */
    public static String getEmapConversionModel()
    {
        return getStringProperty("eMap.StripMap.ConversionModel", "Wirebond_KNS");
    }

    /**
     * If timeout configured, when client UI inactive timeout reach, the UI will redirect to operator main page
     *
     * @return timeout in millisecond
     */
    public static int getClientUiInactivityTimeout()
    {
        return getIntProperty("GUI.ClientInactivity.TimeoutInMillis", 60000);
    }

    /**
     * During testing phase, if need to skip WIPMain move transaction, set to false in INSTANCE.properties
     *
     * @return default = true
     */
    public static Boolean isOpcenterWIPMainEnabled()
    {
        return getBooleanProperty("Opcenter.WIPMain.MoveTransaction.Enabled", true);
    }

    /**
     * Return SVID for loaded PPID for recipe change validation
     *
     * @return
     */
    public static String getLoadedPpidSvid()
    {
        return getStringProperty("LoadedPpid.SVID", null);
    }

    /**
     * Process timer max limit
     *
     * @return
     */
    public static int getProcessTimerMaxLimit()
    {
        return getIntProperty("ProcessTimer.MaxLimitInMillisecond", 0);
    }

    /**
     * Marking string special character(s)
     *
     * @return the special character(s)
     */
    public static String[] getMarkingStringSpecialCharacter()
    {
        return getStringArrayProperty("MarkingString.SpecialCharacters", "$", ",");
    }

    /**
     * Checks if the auto-cleanup process job feature is enabled.
     * <p>
     * This method retrieves the value of the property {@code "GUI.AutoCleanupProcessJob.Enable"} as a boolean.
     * If the property is not found, it returns {@code true} by default.
     * </p>
     *
     * @return {@code true} if the auto-cleanup process job feature is enabled, {@code false} otherwise
     */
    public static boolean isAutoCleanupProcessJobEnabled()
    {
        return getBooleanProperty("GUI.AutoCleanupProcessJob.Enable", true);
    }

    /**
     * Checks if the recipe tab display feature is enabled.
     * <p>
     * This method retrieves the value of the property {@code "GUI.TrackInRecipeTabDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if the recipe tab display feature is enabled, {@code false} otherwise
     */
    public static boolean isRecipeTabDisplayEnable()
    {
        return getBooleanProperty("GUI.TrackInRecipeTabDisplay.Enable", false);
    }

    /**
     * Checks if the carrier setup tab display feature is enabled.
     * <p>
     * This method retrieves the value of the property {@code "GUI.CarrierSetupTabDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if the carrier setup tab display feature is enabled, {@code false} otherwise
     */
    public static boolean isCarrierSetupTabDisplayEnable()
    {
        return getBooleanProperty("GUI.CarrierSetupTabDisplay.Enable", false);
    }

    /**
     * Checks if the defect tab display feature is enabled.
     * <p>
     * This method retrieves the value of the property {@code "GUI.DefectTabDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code true} by default.
     * </p>
     *
     * @return {@code true} if the defect tab display feature is enabled, {@code false} otherwise
     */
    public static boolean isDefectTabDisplayEnable()
    {
        return getBooleanProperty("GUI.DefectTabDisplay.Enable", true);
    }

    /**
     * Checks if the batch member tab display feature is enabled.
     * <p>
     * This method retrieves the value of the property {@code "GUI.BatchMemberTabDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if the batch member tab display feature is enabled, {@code false} otherwise
     */
    public static boolean isBatchProcessingEnable()
    {
        return getBooleanProperty("GUI.BatchMemberTabDisplay.Enable", false);
    }

    /**
     * Control if to hide the batch members tab for manual addition / deletion of batch members
     * This is used control the UI display but won't impact the batch feature.
     *
     * <p>
     * This method retrieves the value of the property {@code "GUI.HideBatchMemberTabDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if the hiding of the batch member tab is enabled, {@code false} otherwise
     */
    public static boolean hideBatchProcessingTab()
    {
        return getBooleanProperty("GUI.HideBatchMemberTabDisplay.Enable", false);
    }

    /**
     * Control if to hide the wip data tab for manual wip data entry
     * This is used control the UI display and wip data is expected to be submitted automatically.
     *
     * <p>
     * This method retrieves the value of the property {@code "GUI.HideWipDataTabDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if the hiding of the wip data tab is enabled, {@code false} otherwise
     */
    public static boolean hideWipDataTab()
    {
        return getBooleanProperty("GUI.HideWipDataTabDisplay.Enable", false);
    }

    /**
     * Control if to hide the documents tab for document set display
     * This is used control the UI display.
     *
     * <p>
     * This method retrieves the value of the property {@code "GUI.HideDocumentsTabDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if the hiding of the documents tab is enabled, {@code false} otherwise
     */
    public static boolean hideDocumentsTab()
    {
        return getBooleanProperty("GUI.HideDocumentsTabDisplay.Enable", false);
    }

    /**
     * Checks if to lock the item selection grid.
     * <p>
     * This method retrieves the value of the property {@code "GUI.HideItemGrid.Enable"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if lock the item selection grid, {@code false} otherwise
     */
    public static boolean lockItemGrid()
    {
        return getBooleanProperty("GUI.LockItemGrid.Enable", false);
    }

    /**
     * Checks if to allow partial qty track in.
     * <p>
     * This method retrieves the value of the property {@code "GUI.AllowPartialTrackIn.Enable"} as a boolean.
     * If the property is not found, it returns {@code true} by default.
     * </p>
     *
     * @return {@code true} if allow partial qty track in, {@code false} otherwise
     */
    public static boolean allowPartialTrackIn()
    {
        return getBooleanProperty("GUI.AllowPartialTrackIn.Enable", false);
    }

    /**
     * Checks if to allow partial qty track out.
     * <p>
     * This method retrieves the value of the property {@code "GUI.AllowPartialTrackOut.Enable"} as a boolean.
     * If the property is not found, it returns {@code true} by default.
     * </p>
     *
     * @return {@code true} if allow partial qty track out, {@code false} otherwise
     */
    public static boolean allowPartialTrackOut()
    {
        return getBooleanProperty("GUI.AllowPartialTrackOut.Enable", false);
    }

    /**
     * Checks if the child lot list display feature is enabled.
     * <p>
     * This method retrieves the value of the property {@code "GUI.ChildLotListDisplay.Enable"} as a boolean.
     * If the property is not found, it returns {@code true} by default.
     * </p>
     *
     * @return {@code true} if the child lot list display feature is enabled, {@code false} otherwise
     */
    public static boolean displayChildLotList()
    {
        return getBooleanProperty("GUI.ChildLotListDisplay.Enable", true);
    }

    /**
     * Check if need to pop up message on auto move out
     *
     * @return The type as a boolean. Defaults to {@code "true"} if not set. If {@code "False" do not display message on auto move out}
     */
    public static boolean displayAutoMoveOutPopUp()
    {
        return getBooleanProperty("GUI.AutoMoveOutPopUp.Enable", true);
    }

    /**
     * Checks if accept 2D barcode scanning.
     * <p>
     * This method retrieves the value of the property {@code "Input2DBarcode.Lot"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if accept input from 2D barcode, {@code false} otherwise
     */
    public static boolean lot2DBarcodeInput()
    {
        return getBooleanProperty("Input2DBarcode.Lot", false);
    }

    /**
     * Detector to check for 2D barcode input.
     * <p>
     * This method retrieves the value of the property {@code "Input2DBarcode.Lot.Detector"} as a string.
     * If the property is not found, it returns empty string by default.
     * </p>
     *
     * @return 2D barcode detector if configured, empty string otherwise
     */
    public static String lot2DBarcodeInputDetector()
    {
        return getStringProperty("Input2DBarcode.Lot.Detector", "");
    }

    /**
     * Delimiter to separate fields from 2D barcode input.
     * <p>
     * This method retrieves the value of the property {@code "Input2DBarcode.Lot.Delim"} as a string.
     * If the property is not found, it returns empty string by default.
     * </p>
     *
     * @return 2D barcode delimiter if configured, empty string otherwise
     */
    public static String lot2DBarcodeInputDelim()
    {
        return getStringProperty("Input2DBarcode.Lot.Delim", "");
    }

    /**
     * Prefix to extract lot field from 2D barcode input.
     * <p>
     * This method retrieves the value of the property {@code "Input2DBarcode.Lot.Prefix"} as a string.
     * If the property is not found, it returns empty string by default.
     * </p>
     *
     * @return 2D barcode lot field prefix if configured, empty string otherwise
     */
    public static String lot2DBarcodeInputPrefix()
    {
        return getStringProperty("Input2DBarcode.Lot.Prefix", "");
    }

    /**
     * Checks if lot must have input carrier associated to it.
     * <p>
     * This method retrieves the value of the property {@code "LotConfig.InputCarrier"} as a boolean.
     * If the property is not found, it returns {@code true} by default.
     * </p>
     *
     * @return {@code true} if input carrier is required, {@code false} otherwise
     */
    public static boolean inputCarrierRequired()
    {
        return getBooleanProperty("LotConfig.InputCarrier", true);
    }

    /**
     * Checks if to perform recipe comparison between existing and RMS.
     * <p>
     * This method retrieves the value of the property {@code "RecipeScenario.CompareRecipe"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if recipe comparison is required, {@code false} otherwise
     */
    public static boolean doCompareRecipe()
    {
        return getBooleanProperty("RecipeScenario.CompareRecipe", false);
    }

    /**
     * Checks if to clean up existing recipe on the equipment.
     * <p>
     * This method retrieves the value of the property {@code "RecipeScenario.DeleteRecipe"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if recipe clean up is required, {@code false} otherwise
     */
    public static boolean doDeleteRecipe()
    {
        return getBooleanProperty("RecipeScenario.DeleteRecipe", false);
    }

    /**
     * Checks if to download recipe from RMS on the equipment.
     * <p>
     * This method retrieves the value of the property {@code "RecipeScenario.DownloadRecipe"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     * Recipe download will be performed even if this is set to false in the case where recipe comparison founds existing recipe differ than RMS.
     *
     * @return {@code true} if recipe download is required, {@code false} otherwise
     */
    public static boolean doDownloadRecipe()
    {
        return getBooleanProperty("RecipeScenario.DownloadRecipe", false);
    }

    /**
     * Checks if to skip delete & download recipe if recipe already in used by another job.
     * <p>
     * This method retrieves the value of the property {@code "RecipeScenario.SkipRunningRecipeDownload"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     * If set to true, recipe deletion & download will not be performed if there is another job running the same recipe.
     *
     * @return {@code true} if skip delete & download when there is another job running the same recipe, {@code false} otherwise
     */
    public static boolean doSkipRunningRecipeDownload()
    {
        return getBooleanProperty("RecipeScenario.SkipRunningRecipeDownload", false);
    }

    /**
     * Checks if to skip delete all recipes if there is another job running.
     * <p>
     * This method retrieves the value of the property {@code "RecipeScenario.SkipRecipeDeleteOnJobProcessing"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     * If set to true, recipes deletion will not be performed if there is another job running.
     *
     * @return {@code true} if skip delete when there is another job running, {@code false} otherwise
     */
    public static boolean doSkipRecipeDeleteOnJobProcessing()
    {
        return getBooleanProperty("RecipeScenario.SkipRecipeDeleteOnJobProcessing", false);
    }

    /**
     * Checks if to verify recipe existence on equipment.
     * <p>
     * This method retrieves the value of the property {@code "RecipeScenario.VerifyRecipeList"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if recipe list verification required, {@code false} otherwise
     */
    public static boolean doVerifyRecipeList()
    {
        return getBooleanProperty("RecipeScenario.VerifyRecipeList", false);
    }

    /**
     * Recipe prefix character(s)
     *
     * @return the prefix characters for recipe listing.
     */
    public static String getRecipePrefix()
    {
        return getStringProperty("RecipeScenario.VerifyRecipeList.prefix", "");
    }

    public static String getRecipePrefix(String serviceName)
    {
        return getStringProperty("RecipeScenario." + serviceName + ".VerifyRecipeList.prefix", getRecipePrefix());
    }

    /**
     * Recipe suffix character(s)
     *
     * @return the suffix characters for recipe listing.
     */
    public static String getRecipeSuffix()
    {
        return getStringProperty("RecipeScenario.VerifyRecipeList.suffix", "");
    }

    public static String getRecipeSuffix(String serviceName)
    {
        return getStringProperty("RecipeScenario." + serviceName + ".VerifyRecipeList.suffix", getRecipeSuffix());
    }

    /**
     * Equipment recipe directory
     *
     * @return the equipment recipe directory.
     */
    public static String getRecipeDirectory()
    {
        return getStringProperty("RmsScenario.RecipeDirectory", "");
    }

    public static String getRecipeDirectory(String serviceName)
    {
        return getStringProperty("RmsScenario." + serviceName + ".RecipeDirectory", getRecipeDirectory());
    }

    /**
     * Equipment recipe directory separator
     *
     * @return the recipe directory separator for recipe listing.
     */
    public static String getRecipeDirectorySeparator()
    {
        return getStringProperty("RmsScenario.RecipeDirectorySeparator", "");
    }

    public static String getRecipeDirectorySeparator(String serviceName)
    {
        return getStringProperty("RmsScenario." + serviceName + ".RecipeDirectorySeparator", getRecipeDirectorySeparator());
    }

    /**
     * Checks if to select recipe on equipment.
     * <p>
     * This method retrieves the value of the property {@code "RecipeScenario.SelectRecipe"} as a boolean.
     * If the property is not found, it returns {@code false} by default.
     * </p>
     *
     * @return {@code true} if recipe selection required, {@code false} otherwise
     */
    public static boolean doSelectRecipe()
    {
        return getBooleanProperty("RecipeScenario.SelectRecipe", false);
    }

    public static boolean useAsciiForRecipeDownload(String serviceName)
    {
        return getBooleanProperty("Rms." + serviceName + ".UseAsciiForRecipeDownload", getBooleanProperty("Rms.UseAsciiForRecipeDownload", true));
    }

    /**
     * Determines whether the sorter UI should be displayed.
     * <p>
     * This method retrieves the value of the {@code "UI.Sorter.Display"} property from the PAC property.
     * If the property is set to {@code true}, the sorter UI will be displayed. If the property is not set,
     * the method returns {@code false} by default, indicating that the sorter UI should not be displayed.
     * </p>
     *
     * @return {@code true} if the sorter UI should be displayed, {@code false} otherwise
     */
    public static boolean displaySorterUI()
    {
        return getBooleanProperty("UI.Sorter.Display", false);
    }

    /**
     * @return {@code true} if the application is WaferExchange, {@code false} otherwise
     */
    public static boolean isSorterWaferExchange()
    {
        return getBooleanProperty("UI.Sorter.IsWaferExchange", false);
    }

    /**
     * Determines the total wafer count to be used by Sorter in the Port Panel
     *
     * @return {@code default = 25}
     */
    public static int getSorterWaferMaxCount()
    {
        return getIntProperty("UI.Sorter.Wafer.MaxCount", 25);
    }

    /**
     * Determines whether the lot state UI component should be displayed.
     * <p>
     * This method retrieves the value of the {@code "UI.LotState.Display"} property from the PAC property.
     * If the property is set to {@code true}, the lot state UI component will be displayed. If the property is not set,
     * the method returns {@code false} by default, indicating that the lot state UI component should not be displayed.
     * </p>
     *
     * @return {@code true} if the lot state UI component should be displayed, {@code false} otherwise
     */
    public static boolean displayLotState()
    {
        return getBooleanProperty("UI.LotState.Display", false);
    }

    public static String getEMapErrorFilePath()
    {
        return getStringProperty("eMap.Error.FilePath", getHomePath() + File.separator + "dat" + File.separator + "EMapFailedFile");
    }

    public static String getEMapGoodBinCode()
    {
        return getStringProperty("eMap.GoodBinCode", "188");
    }

    public static String getEMapIgnoreBinCode()
    {
        return getStringProperty("eMap.IgnoreBinCode", "111");
    }

    public static String getEMapIgnoreBinCodeLossReason()
    {
        return getStringProperty("eMap.IgnoreBinCode.LossReason", "MISSING_DIE");
    }

    public static boolean isSubmitDefectByItem()
    {
        return getBooleanProperty("UI.Defect.ByItem", true);
    }

    public static boolean isSingleLotProcessing()
    {
        return getBooleanProperty("UI.SingleLot.Processing", true);
    }

    public static boolean eapFirstJobWipOp()
    {
        return getBooleanProperty("EAP.WipOp.FirstJob", false);
    }

    public static String getApcKafkaTopic()
    {
        return getStringProperty("APC.Kafka.Topic", "APC.VID.KNS");
    }

    public static boolean isAutoStartMachineEnabled()
    {
        return getBooleanProperty("UI.AutoStartMachine.Enable", true);
    }

    public static String waferIdMismatchHoldReason()
    {
        return getStringProperty("WaferExchanger.WaferId.Mismatch.HoldReason", getDefaultHoldReason());
    }

    public static boolean isWaferIdMismatchHoldEnable()
    {
        return getBooleanProperty("WaferExchanger.WaferId.Mismatch.HoldEnable", false);
    }

    public static String getPerlScriptExecutableFilePath()
    {
        return getStringProperty("PerlScript.ExecutionFile.Path", "C:/Strawberry/perl/bin/perl.exe");
    }

    public static String getSecsItemType()
    {
        return getStringProperty("Secs.Variable.Type", "U2");
    }

    public static boolean enforceCarrierAssociation(String wipFlag)
    {
        return getBooleanProperty("EnforceCarrierAssociation." + wipFlag + ".Enable", false);
    }

    public static int getCurrentPassByWipOperation(String wipOperation)
    {
        return getIntProperty("eMap.StripMap.CurrentPass." + wipOperation, 1);
    }

    public static int getRedirectUiInputTimeoutInMs()
    {
        return getIntProperty("RedirectUI.Input.TimeoutInMillis", 500);
    }

    /**
     * Retrieves the configured SECS port transfer state name for the given equipment and state.
     *
     * @param equipmentName The name of the equipment.
     * @param state         The port transfer state as an integer.
     * @return The configured port transfer state name, or {@code "Undefined"} if not set.
     */
    public static String getConfigSecsPortTransferState(String equipmentName, int state)
    {

        return getStringProperty("Secs.TransferState." + equipmentName + "." + state, "Undefined");
    }

    public static String getConfigSecsPortAssociationState(String equipmentName, int state)
    {

        return getStringProperty("Secs.AssociationState." + equipmentName + "." + state, "Undefined");
    }

    public static String getConfigSecsPortReservationState(String equipmentName, int state)
    {

        return getStringProperty("Secs.ReservationState." + equipmentName + "." + state, "Undefined");
    }

    public static String getValidateLotCarrierValidPortTransferStates()
    {
        return getStringProperty("EAP.ValidateLotCarrier.ValidPortTransferStates", "Ready To Load");
    }

    /**
     * Retrieves the configured origin location value for dummy strips.
     *
     * @return The origin location as an integer. Defaults to {@code 0} if not set.
     */
    public static int getDummyStripOriginLocation()
    {
        return getIntProperty("DummyStrip.OriginLocation.Value", 0);
    }

    /**
     * Retrieves the configured grade value for dummy strips.
     *
     * @return The strip grade as a string. Defaults to {@code "4"} if not set.
     */
    public static String getDummyStripGrade()
    {
        return getStringProperty("DummyStrip.StripGrade.Value", "4");
    }

    /**
     * Retrieves the configured status value for dummy strips.
     *
     * @return The strip status as a string. Defaults to {@code "2"} if not set.
     */
    public static String getDummyStripStatus()
    {
        return getStringProperty("DummyStrip.StripStatus.Value", "2");
    }

    /**
     * Retrieves the configured SECS access mode name for the given equipment and state.
     *
     * @param equipmentName The name of the equipment.
     * @param state         The access mode state as an integer.
     * @return The configured access mode name, or {@code "Undefined"} if not set.
     */
    public static String getConfigSecsAccessMode(String equipmentName, int state)
    {
        String stateName = getStringProperty("Secs.AccessMode." + equipmentName + "." + state, "Undefined");

        return stateName;
    }

    /**
     * Generates a suffix for the process & control job name.
     * <p>
     * If enabled via configuration, appends the current timestamp as the suffix.
     *
     * @return A string suffix (e.g., "-1678901234567") or an empty string if disabled.
     */
    public static String getProcessJobControlJobSuffix()
    {
        boolean appendTimestamp = getBooleanProperty("Secs.ProcessJobControlJob.AppendTimeStamp", false);
        if (appendTimestamp)
        {
            return "-" + System.currentTimeMillis();
        }

        return "";
    }

    /**
     * Determines whether the Track In button is hidden for lots added by equipment event handle.
     *
     * @return {@code true} if hiding the Track In button is allowed, {@code false} otherwise.
     */
    public static boolean allowHideTrackInButton()
    {
        return getBooleanProperty("UI.AllowHideTrackInButton.ForLotAddedByAutomation", false);
    }

    public static String getEMAPPreviousGoodBinCode()
    {
        return getStringProperty("eMap.PreviousGoodBinCode", "188");
    }

    public static String getEMAPFalloutBinCode()
    {
        return getStringProperty("eMap.FalloutBinCode", "");
    }

    /**
     * Retrieves a map of chamber names to their corresponding variable names.
     * <p>
     * The values are parsed from the property {@code "Secs.ChamberState.VariableName.List"} with format {@code "Chamber:Variable"}.
     *
     * @return A {@link Map} where the key is the chamber name and the value is the variable name.
     * @throws RuntimeException if any entry does not follow the {@code "Chamber:Variable"} format.
     */
    public static Map getChamberStateNames()
    {
        LinkedHashMap variableMap = new LinkedHashMap();
        String[] chamberAndVariable = getStringArrayProperty("Secs.ChamberState.VariableName.List", "", ",");

        for (int i = 0; i < chamberAndVariable.length; i++)
        {
            String[] split = chamberAndVariable[i].split(":");
            if (split.length == 2)
            {
                String chamberName = split[0].trim();
                String variableName = split[1].trim();
                variableMap.put(chamberName, variableName);
            }
            else
            {
                throw new RuntimeException("Invalid chamber:variable format: " + chamberAndVariable[i]);
            }
        }

        return variableMap;
    }

    /**
     * Retrieves the list of chamber states considered as "Up".
     *
     * @return An array of "Up" chamber state value in String. Returns an empty array if the property is not set.
     */
    public static String[] getChamberUpState()
    {
        return getStringArrayProperty("Secs.ChamberState.Up.List", "", ",");
    }

    /**
     * Retrieves the equipment state value used to represent a chamber down condition.
     *
     * @return The equipment state as a string. Defaults to {@code "UDT"} if not set.
     */
    public static Object getOpcenterChamberDownState()
    {
        return getStringProperty("Opcenter.ChamberDown.EqpState", "UDT");
    }

    /**
     * Retrieves the comment associated with the chamber down state.
     *
     * @return The state comment as a string. Defaults to {@code "Sync equipment chamber state via PAC"} if not set.
     */
    public static Object getOpcenterChamberDownStateComment()
    {
        return getStringProperty("Opcenter.ChamberDown.EqpStateComment", "Sync equipment chamber state via PAC");
    }

    /**
     * Retrieves the PAC instance type.
     *
     * @return The type as a boolean. Defaults to {@code "True"} if not set. If {@code "False" no equipment check during track in}
     */
    public static boolean getIsEquipmentPAC()
    {
        return getBooleanProperty("Pac.Type.Equipment", true);
    }

    /**
     * Check if to perform track out 0 on exception (error / abort).
     *
     * @return The type as a boolean.
     * <p>
     * Defaults to {@code "True"} if not set. If {@code "False"} leave lot in tracked in on exception
     */
    public static boolean doTrackOutZeroOnException()
    {
        return getBooleanProperty("ExceptionHandling.TrackOutZero.Enable", true);
    }

    /**
     * Check if to stop performing track out 0 on exception after start processing (error / abort).
     *
     * @return The type as a boolean.
     * <p>
     * Defaults to {@code "True"} if not set. If {@code "False"} then perform track out even after start processing.
     */
    public static boolean isRemoveTrackOutZeroAfterStart()
    {
        return getBooleanProperty("ExceptionHandling.RemoveTrackOutZeroAfterStart.Enable", true);
    }

    /**
     * Check if to perform lot hold on exception (error / abort) after start processing.
     *
     * @return The type as a boolean.
     * <p>
     * Defaults to {@code "True"} if not set. If {@code "False"} do not put lot hold on exception
     */
    public static boolean doLotHoldOnExceptionAfterStart()
    {
        return getBooleanProperty("ExceptionHandling.LotHoldAfterStart.Enable", true);
    }

    /**
     * Check if to perform lot rework after track out zero.
     *
     * @return The type as a boolean.
     * <p>
     * Defaults to {@code "True"} if not set. If {@code "False"} do not perform lot rework after track out zero
     */
    public static boolean doLotReworkAfterTrackOutZero()
    {
        return getBooleanProperty("ExceptionHandling.TrackOutZeroLotRework.Enable", true);
    }

    /**
     * Gets Lot Rework Reason if defined.
     */
    public static String getTrackOutZeroLotReworkReason()
    {
        return getStringProperty("ExceptionHandling.TrackOutZeroLotReworkReason", "");
    }

    /**
     * Gets Process Job Exception Action if defined.
     */
    public static String getProcessJobExceptionAction()
    {
        return getStringProperty("ExceptionHandling.ProcessJobAction", "");
    }

    /**
     * Checks whether the strip map upload verification is enabled.
     *
     * @return {@code true} if verification is enabled, {@code false} otherwise.
     */
    public static boolean isVerifyStripMapUploadsEnabled()
    {
        return getBooleanProperty("eMap.VerifyStripMapUploads.Enabled", true);
    }

    /**
     * Checks whether handling of missing strip maps is enabled.
     *
     * @return {@code true} if recovery for missing strip maps is enabled, {@code false} otherwise.
     */
    public static boolean isHandleMissingStripEnabled()
    {
        return getBooleanProperty("eMap.MissingStripMap.RecoveryEnabled", true);
    }

    /**
     * Gets the Substrate ID format if defined.
     */
    public static String getSubstrateFormat()
    {
        return getStringProperty("EquipmentScenario.EventContext.SubstrateID.Format", "");
    }

    /**
     * Gets the Substrate Location ID format if defined.
     */
    public static String getSubstrateLocationFormat()
    {
        return getStringProperty("EquipmentScenario.EventContext.SubstrateLocationID.Format", "");
    }

    /**
     * Gets the Default Hold Reason.
     */
    public static String getDefaultHoldReason()
    {
        return getStringProperty("LotHold.HoldReason.Default", "");
    }

    /**
     * Gets the Default Hold Comment.
     */
    public static String getDefaultHoldComment()
    {
        return getStringProperty("LotHold.HoldComment.Default", "");
    }

    /**
     * Gets the Wafer Processed Count Mismatch Hold Reason.
     */
    public static String getWaferProcessCountMismatchHoldReason()
    {
        return getStringProperty("LotHold.HoldReason.WaferProcessCountMismatch", getDefaultHoldReason());
    }

    /**
     * Gets the Hold Reason for holds triggered by Equipment Event/Alarm.
     */
    public static String getEquipmentErrorHoldReason()
    {
        return getStringProperty("LotHold.HoldReason.EquipmentError", getDefaultHoldReason());
    }

    /**
     * Checks whether the application is currently running in test mode.
     *
     * @return {@code true} if test mode is enabled, {@code false} otherwise.
     */
    public static boolean isRunningTestMode()
    {
        return getBooleanProperty("UI.TestMode", false);
    }

    /**
     * Skip the equipment setup for lots track in individually in a batch processing .
     *
     * @return {@code true} if skip equipment setup is enabled, {@code false} otherwise.
     */
    public static boolean isSkipEquipmentSetup()
    {
        return getBooleanProperty("Opcenter.EquipmentSetup.Skip", false);
    }

    /**
     * Retrieves the alias name for the specified port resource.
     *
     * @param resourceId The ID of the port resource.
     * @return The alias as a string, or an empty string if not set.
     */
    public static String getPortResourceAlias(String resourceId)
    {
        return getStringProperty("PortResource." + resourceId + ".Alias", "");
    }

    /**
     * Retrieves the port number offset for a specified equipment.
     *
     * @param resourceId The ID of the equipment.
     * @return The the offset as integer, or 0 if not set.
     */
    public static Integer getPortNumberOffset(String resourceId)
    {
        return getIntProperty("EquipmentScenario." + resourceId + ".PortNumberOffset", 0);
    }

    /**
     * Get the TI Area config
     */
    public static String getTIArea()
    {
        return getStringProperty("TI.Area", "");
    }

    /**
     * Retrieves the configured recipe mode value for the process job.
     *
     * @return The recipe mode as an {@link Integer}. Defaults to {@code 2} if not set.
     */
    public static Integer getProcessJobRecipeMode()
    {
        return getIntProperty("ProcessJob.RecipeMode.Value", 2);
    }

    /**
     * Retrieves the configured object specification value for the control job.
     *
     * @return The control job object specification as a string, or an empty string if not set.
     */
    public static String getControlJobObjectSpec()
    {
        return getStringProperty("ControlJob.ObjectSpec.Value", "");
    }

    /**
     * Check whether the equipment support S7F3 SECS message for downloading recipe file content.
     *
     * @return {@code true} if S7F3 SECS message is supported, {@code false} otherwise.
     */
    public static boolean isRecipeDownloadThruS7F3Supported()
    {
        return getBooleanProperty("Equipment.RecipeDownload.UsingS7F3", true);
    }

    /**
     * Check whether the equipment support S7F5 SECS message for uploading recipe file content.
     *
     * @return {@code true} if S7F5 SECS message is supported, {@code false} otherwise.
     */
    public static boolean isRecipeUploadThruS7F5Supported()
    {
        return getBooleanProperty("Equipment.RecipeUpload.UsingS7F5", true);
    }

    /**
     * Check whether the equipment support S7F5 SECS message for uploading recipe file content.
     *
     * @return {@code true} if S7F5 SECS message is supported, {@code false} otherwise.
     */
    public static boolean isRecipeHandlingThruFormattedRecipe()
    {
        return getBooleanProperty("Equipment.RecipeHandling.UsingFormattedRecipe", false);
    }

    /**
     * Check whether the slots value under ASCII data type.
     *
     * @return {@code true} if data is ASCII data type, {@code false} otherwise.
     */
    public static boolean isCarrierSlotAsciiType()
    {
        return getBooleanProperty("Equipment.SlotMapWaitingForHost.UsingAsciiTypeForSlots", false);
    }

    /**
     * Get the port needs to display the instruction dialog.
     *
     * @return the list if port separated by commas if more tha one port.
     */
    public static String getCommonInsPagePort()
    {
        return getStringProperty("UI.CommonInstructionPage.Port", "");
    }

    public static boolean stopEquipmentResourceCreationWhenKafkaError()
    {
        return getBooleanProperty("StopEquipmentResourceCreationWhenKafkaNotConnected", true);
    }

    public static String getConfigSecsPortTransferStateReadyToUnload()
    {
        return getStringProperty("Secs.TransferState.ReadyToUnload", "");
    }

    public static String getCarrierFamily()
    {
        return getStringProperty("Carrier.CarrierFamily", "");
    }

    public static boolean getCrossShopFloor()
    {
        return getBooleanProperty("TI.CrossShopFloor.Enabled", false);
    }

    public static boolean getSkipPortStateValidation()
    {
        return getBooleanProperty("UI.PortList.Skip.State.Validation", false);
    }

    /**
     * Retrieves the number of job history entries to retain before cleanup is triggered.
     *
     * @return The maximum number of job history entries to keep. Defaults to {@code 5} if not configured.
     */
    public static int getJobHistoryCountForCleanUp()
    {
        return getIntProperty("TiProcessJobManager.JobHistoryCnt", 5);
    }

    /**
     * Retrieves the maximum age (in days) of job history entries to retain before cleanup.
     *
     * @return The maximum number of days to keep job history. Defaults to {@code 10} if not configured.
     */
    public static int getJobHistoryMaxDays()
    {
        return getIntProperty("TiProcessJobManagerJobHistoryMaxDays", 10);
    }
    public static boolean getCleanOnHoldProcessJob() { return getBooleanProperty("UI.Clean.On.Hold.ProcessJob", false); };

    public static boolean includePortForTrackIn() { return getBooleanProperty("Opcenter.WIPMain.IncludePortForTrackIn", false); };

    public static boolean storeParentCarrier() { return getBooleanProperty("ResolveLotId.StoreParentCarrier", false); };

    public static String getWaferSelectionParamName()
    {
        return getStringProperty("Opcenter.Lot.WaferSelectionParamName", "BP_WAFER_SELECTION_RULE");
    }

    public static String getDefaultWaferSelection()
    {
        return getStringProperty("Equipment.DefaultWaferSelection", "ALL_WAFERS");
    }

    /**
     * Retrieves a map of variable names to their VID limit thresholds.
     * <p>
     * The values are parsed from the property {@code "Secs.VidLimit.VariableName.List"} with format {@code "VariableName:LimitValue"}.
     *
     * @return A {@link Map} where the key is the variable name and the value is the limit threshold as String.
     * @throws RuntimeException if any entry does not follow the {@code "VariableName:LimitValue"} format.
     */
    public static Map getVidLimit()
    {
        LinkedHashMap vidLimitMap = new LinkedHashMap();
        String[] variableAndLimit = getStringArrayProperty("Secs.VidLimit.VariableName.List", "", ",");

        for (int i = 0; i < variableAndLimit.length; i++)
        {
            String[] split = variableAndLimit[i].split(":");
            if (split.length == 2)
            {
                String variableName = split[0].trim();
                String limitValue = split[1].trim();
                vidLimitMap.put(variableName, limitValue);
            }
            else
            {
                throw new RuntimeException("Invalid variable:limit format: " + variableAndLimit[i]);
            }
        }

        return vidLimitMap;
    }

    /**
     * Retrieves the primary ePC XML-RPC server IP address.
     * <p>
     * This method retrieves the value of the property {@code "epc.xmlrpc.server1"} as a string.
     * If the property is not found, it returns an empty string by default.
     * </p>
     *
     * @return the ePC XML-RPC server IP address, or empty string if not configured
     */
    public static String getEpcXmlRpcServer1()
    {
        return getStringProperty("epc.xmlrpc.server1", "");
    }

    public static String getEpcXmlRpcServer2()
    {
        return getStringProperty("epc.xmlrpc.server2", "");
    }

    public static boolean isSmsIntegrationEnabled()
    {
        return getBooleanProperty("MES.SMS.Communication.Enabled", false);
    }

    /**
     * Retrieves the number of grid columns for the Loss Data collection layout.
     *
     * @return The column count. Defaults to {@code 2} if not configured.
     */
    public static int getLossDataGridColumnCount()
    {
        return getIntProperty("GUI.LossDataGrid.ColumnCount", 2);
    }

    /**
     * Retrieves the number of grid columns for the SMS WIP Data collection layout.
     *
     * @return The column count. Defaults to {@code 2} if not configured.
     */
    public static int getSmsWipDataGridColumnCount()
    {
        return getIntProperty("GUI.SmsWipDataGrid.ColumnCount", 2);
    }


    /**
     * Flag to blank the TrackOut Qty.
     *
     * @return The flag, default false.
     */
    public static boolean isForceKeyInTrackOutQty() {
        return getBooleanProperty("GUI.ForceKeyInTrackOutQty", false);
    }

    /**
     * Determine which SMS parm used in Template for TrackOut Qty.
     *
     * @return The flag, default false.
     */
    public static List<String> getSmsTrackOutQtyParms() {
        return Arrays.asList(getStringArrayProperty("SmsConfig.TrackOutQtyParms", "", ","));
    }

    /**
     * Retrieves the number of columns for the MVDB Material Setup form layout.
     *
     * @return The column count. Defaults to {@code 1} if not configured.
     */
    public static int getMvdbMaterialSetupColumnCount()
    {
        return getIntProperty("GUI.MvdbMaterialSetup.ColumnCount", 1);
    }

    public static String getSmsFacility()
    {
        return getStringProperty("SmsConfig.Facility", "");
    }

    public static String getSmsSitecode()
    {
        return getStringProperty("SmsConfig.SiteCode", "");
    }

    /**
     * Retrieves the list of SMS Supercarrier KPARM identifiers used to determine which
     * WIP Data items should display additional carrier ID fields.
     * Configuration property: TICms.SmsSuperCarrierKparms
     * Multiple KPARMs can be specified as a comma-separated list.
     *
     * @return List of KPARM identifiers. Returns empty list if not configured.
     */
    public static List<String> getSmsSupercarrierKparms()
    {
        return Arrays.asList(getStringArrayProperty("TICms.SmsSuperCarrierKparms", "", ","));
    }

    /**
     * Retrieves the label text for SMS SuperCarrier fields.
     * Configuration property: TICms.SmsSuperCarrierLabel
     *
     * @return The label text. Returns "SuperCarrier" if not configured.
     */
    public static String getSmsSupercarrierLabel()
    {
        return getStringProperty("TICms.SmsSuperCarrierLabel", "SuperCarrier");
    }

    /**
     * Retrieves the label text for SMS Carrier fields.
     * Configuration property: TICms.SmsCarrierLabel
     *
     * @return The label text. Returns "Carrier" if not configured.
     */
    public static String getSmsCarrierLabel()
    {
        return getStringProperty("TICms.SmsCarrierLabel", "Carrier");
    }

    /**
     * Retrieves the number of carrier textboxes to display for SMS supercarrier items.
     * Configuration property: TICms.SmsCarrierCount
     *
     * @return The number of carrier fields. Returns 2 if not configured.
     */
    public static int getSmsCarrierCount()
    {
        return getIntProperty("TICms.SmsCarrierCount", 2);
    }

    public static boolean showSmsAbortOptions(){
        return getBooleanProperty("SmsConfig.ShowSmsAbortOptions", false);
    }

    public static boolean isSmsAbortHoldEnabled(){
        return getBooleanProperty("SmsConfig.SmsAbortOptions.HoldEnabled", false);
    }

    public static boolean isSmsAbortHoldAndCancelLoginEnabled(){
        return getBooleanProperty("SmsConfig.SmsAbortOptions.HoldAndCancelLoginEnabled", false);
    }
    public static boolean displayRingWaferRegistrationPageTab(String wipFlag, String waferSize)
    {
        return getBooleanProperty("GUI.DisplayRingWaferRegistration." + wipFlag + "." + waferSize  + ".Enable", false);
    }

    public static boolean isPiecePartTabDisplayEnable()
    {
        return getBooleanProperty("SmsConfig.GUI.PiecePartTabDisplay.Enable", false);
    }

    public static int getSmsMaxConcurrentJob()
    {
        return getIntProperty("SmsConfig.MaxNumberOfProcessJob", 5);
    }
    public static boolean displayTNRResidualPageTab(String wipFlag)
    {
        return getBooleanProperty("GUI.DisplayTNRResidual." + wipFlag + ".Enable", false);
    }

    /**
     * When enabled, WipDataValue entered by the user is persisted across page changes
     * in the data collection grid. When disabled (default), the value resets to CurrentValue
     * on each page change.
     *
     * @return true if WipDataValue should persist across page changes
     */
    public static boolean isPersistentWipDataValue()
    {
        return getBooleanProperty("GUI.DataCollection.PersistentWipDataValue", false);
    }
    public static boolean enforceTNRResidualPage(String wipFlag)
    {
        return getBooleanProperty("EnforceTNRResidualPage." + wipFlag + ".Enable", false);
    }
    public static boolean enforceLotBinsInProcess(String wipFlag)
    {
        return getBooleanProperty("EnforceLotBinsInProcess." + wipFlag + ".Enable", false);
    }
    public static boolean isCustomTNRRecipe()
    {
        return getBooleanProperty("Opcenter.CustomTNRRecipe", false);
    }

    public static String getSAPLabelResoursePath() { return  getStringProperty("SAP.API.Label.ResourcePath","/sap/opu/odata/TXN/GW_AUTO_COMBINE_SRV/LotSet"); }

    public static String getSAPLabelUsername() { return getStringProperty("SAP.API.Label.Username", ""); }

    public static String getSAPLabelPassword() { return getStringProperty("SAP.API.Label.Password", ""); }
}