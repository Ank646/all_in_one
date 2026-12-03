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

package de.znt.pac.util;

import com.vaadin.flow.component.textfield.TextField;
import de.znt.ZTypes.ZList;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.*;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.mapping.schema.TiMappingConstant;
import de.znt.pac.ItemNotFoundException;
import de.znt.pac.ProcessAutomationController;
import de.znt.pac.TiConfig;
import de.znt.pac.TimsConstant;
import de.znt.pac.deo.DeoManager;
import de.znt.pac.deo.triggerprovider.secs.SecsControl;
import de.znt.pac.domainobject.filter.FilterDomainObjectsByStates;
import de.znt.pac.domainobject.material.TiMaterial;
import de.znt.pac.domainobject.material.TiTool;
import de.znt.pac.domainobject.message.Message;
import de.znt.pac.domainobject.message.MessageManager;
import de.znt.pac.domainobject.wrapper.TiItemWrapper;
import de.znt.pac.machine.DeviceCommunication;
import de.znt.pac.machine.EQMachineEvent;
import de.znt.pac.machine.EQMachineTraceReport;
import de.znt.pac.machine.Machine;
import de.znt.pac.mapping.MappingManager;
import de.znt.pac.mapping.data.Schema;
import de.znt.pac.mapping.data.SchemaComponent;
import de.znt.pac.mapping.data.SchemaItem;
import de.znt.pac.parameter.ParameterValue;
import de.znt.pac.parameter.ParameterValueSet;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.secs.EquipmentTraceReport;
import de.znt.services.secs.SecsGemService;
import de.znt.zsecs.composite.*;
import de.znt.zsecs.sml.SecsItemType;
import de.znt.zutil.container.PropertyContainer;
import de.znt.zutil.container.PropertyCopyAllFilter;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

import static de.znt.pac.domainobject.message.Message.LEVEL;
import static de.znt.pac.domainobject.message.Message.Level;

public class TiUtils
{
    private static final Log _logger = LogFactory.getLog(TiUtils.class);

    public static final String DATETIME_FORMAT   = "MMM dd,yyyy HH:mm:ss";
    public static final String DATETIME_FORMAT_2 = "yyyy/MM/dd HH:mm:ss";
    public static final String DATETIME_FORMAT_3 = "MM/dd/yyyy HH:mm:ss"; //use in StripMap file

    // Thread-safe DateTimeFormatter instances (replacing SimpleDateFormat)
    private static final DateTimeFormatter FORMATTER_1 = DateTimeFormatter.ofPattern(DATETIME_FORMAT, Locale.ENGLISH);
    private static final DateTimeFormatter FORMATTER_2 = DateTimeFormatter.ofPattern(DATETIME_FORMAT_2);
    private static final DateTimeFormatter FORMATTER_3 = DateTimeFormatter.ofPattern(DATETIME_FORMAT_3);
    private static final DateTimeFormatter EPOCH_PARSER = DateTimeFormatter.ofPattern("yyyy MMM dd HH:mm:ss", Locale.ENGLISH);

    /**
     * Utility to convert current time in millisecond to reader form "MMM dd,yyyy HH:mm:ss"
     *
     * @param currentTimeMillis the current time in millisecond, a long value
     * @return
     */
    public static String getFormattedDate(long currentTimeMillis)
    {
        return convertDateFormat(FORMATTER_1, currentTimeMillis);
    }

    /**
     * Utility to convert current time in millisecond to reader form for OEU "yyyy/MM/dd HH:mm:ss"
     *
     * @param currentTimeMillis the current time in millisecond, a long value
     * @return
     */
    public static String getFormattedDateOEU(long currentTimeMillis)
    {
        return convertDateFormat(FORMATTER_2, currentTimeMillis);
    }

    /**
     * Utility to convert current time in millisecond to reader form for EquipmentAssignment "yyyy/MM/dd HH:mm:ss"
     *
     * @param currentTimeMillis the current time in millisecond, a long value
     * @return
     */
    public static String getFormattedDateEqpAssign(long currentTimeMillis)
    {
        return convertDateFormat(FORMATTER_2, currentTimeMillis);
    }

    /**
     * Utility to convert current time in millisecond to reader form for Strip Map file content "MM/dd/yyyy HH:mm:ss"
     *
     * @param currentTimeMillis the current time in millisecond, a long value
     * @return
     */
    public static String getFormattedDateStripMapFileContent(long currentTimeMillis)
    {
        return convertDateFormat(FORMATTER_3, currentTimeMillis);
    }

    /**
     * Private helper using modern DateTimeFormatter (thread-safe, no instantiation overhead)
     * Replaces old SimpleDateFormat approach which created new formatter on every call
     */
    private static String convertDateFormat(DateTimeFormatter formatter, long currentTimeMillis)
    {
        Instant instant = Instant.ofEpochMilli(currentTimeMillis);
        ZonedDateTime zonedDateTime = instant.atZone(ZoneId.systemDefault());
        return formatter.format(zonedDateTime);
    }

    public static EquipmentPortResource findPort(DeoManager deoManager, TiProcessJob job)
    {
        Equipment equipment = deoManager.getGlobalBindingParameter(Equipment.class);
        for (EquipmentPortResource portResource : equipment.getPortResources())
        {
            String currentContainerId = portResource.getCurrentContainerId();
            if (job != null)
            {
                boolean isContainerMatch = job.getContainers().stream().anyMatch(container -> {
                    boolean foundContainer = container.getId().equals(currentContainerId) || job.getId().equals(currentContainerId);
                    return foundContainer;
                });

                if (!isContainerMatch)
                {
                    isContainerMatch = job.getCarriers().stream().anyMatch(carrier -> {
                        Integer carrierPtn = carrier.getPropertyContainer().getInteger("Ptn", -1);
                        int portResourcePtn = portResource.getPtn();
                        boolean foundCarrier = carrierPtn == portResourcePtn;

                        return foundCarrier;
                    });
                }

                if (isContainerMatch)
                {
                    return portResource;
                }
            }
        }

        return null;
    }

    public static int findPortIndex(DeoManager deoManager, EquipmentPortResource portResource)
    {
        Equipment equipment = deoManager.getGlobalBindingParameter(Equipment.class);
        int indexOf = equipment.getPortResources().indexOf(portResource);
        return indexOf;
    }

    public static String findPortContainerId(DeoManager deoManager, Integer portIndex)
    {
        Equipment equipment = deoManager.getGlobalBindingParameter(Equipment.class);
        for (EquipmentPortResource portResource : equipment.getPortResources())
        {
            if (portResource.getPtn() == portIndex)
            {
                return portResource.getCurrentContainerId();
            }
        }
        return null;
    }

    public static void applyMainLayoutMargin(FlexBoxLayout mainLayout)
    {
        mainLayout.setMargin(Top.S);
    }

    /**
     * Parse a String to Integer value
     *
     * @param value        the String value to parse
     * @param defaultValue default value if string could not be parsed
     * @return parsed integer value or default value if parsing failed
     */
    public static int parseInteger(String value, int defaultValue)
    {
        try
        {
            return Integer.parseInt(value);
        }
        catch (NumberFormatException e)
        {
            e.printStackTrace();
        }
        return defaultValue;
    }

    /**
     * Parse required tool and return a list of TiTool object
     *
     * @param requiredTool the source data to be parsed
     * @return parsed TiTool object
     */
    public static List<TiTool> parseRequiredTool(String[] requiredTool)
    {
        List<TiTool> list = new ArrayList<>();
        for (int i = 0; i < requiredTool.length; i++)
        {
            String[] split = requiredTool[i].split(":");
            String toolPlan = split[0];
            String toolPlanItem = split[1];
            String toolFamily = split[2];
            String toolFamilyQuantity = split[3];

            TiTool tiTool = new TiTool(toolPlan, toolPlanItem, toolFamily, toolFamilyQuantity);
            list.add(tiTool);
        }

        return list;
    }

    public static List<TiTool> parseToolInUse(String[] toolInUse)
    {
        List<TiTool> list = new ArrayList<>();
        for (int i = 0; i < toolInUse.length; i++)
        {
            TiTool tiTool = new TiTool(toolInUse[i]);
            list.add(tiTool);
        }

        return list;
    }

    public static List<TiMaterial> parseRequiredMaterial(String[] requiredMaterial)
    {
        List<TiMaterial> list = new ArrayList<>();
        for (int i = 0; i < requiredMaterial.length; i++)
        {
            String[] split = requiredMaterial[i].split(":");
            String materialPart = split[0];
            String materialPartRevision = split[1];
            String consumerFactor = split[2];
            String alternateConsumeFactor = split[3];

            TiMaterial tiMaterial = new TiMaterial(materialPart, materialPartRevision, consumerFactor, alternateConsumeFactor);
            list.add(tiMaterial);
        }

        return list;
    }

    public static List<TiMaterial> parseMaterialInUse(String[] materialInUse)
    {
        List<TiMaterial> list = new ArrayList<>();
        for (int i = 0; i < materialInUse.length; i++)
        {
            String[] split = materialInUse[i].split(":");
            String materialName = split[0];
            String qty = split[1];
            String qty2 = split[2];
            String materialPart = split[3];
            String materialPartRevision = split[4];

            TiMaterial tiMaterial = new TiMaterial(materialPart, materialPartRevision);
            tiMaterial.setMaterialName(materialName);
            tiMaterial.setQty(qty);
            tiMaterial.setQty2(qty2);
            list.add(tiMaterial);
        }

        return list;
    }

    /**
     * Validate if the event required delegation based on mapping configuration
     *
     * @param mappingManager
     * @param schemaName
     * @param schemaComponentName
     * @param eventName
     * @return boolean
     */
    public static boolean isDelegationValid(MappingManager mappingManager, String schemaName, String schemaComponentName, String eventName)
    {
        //check if wild card is configured
        SchemaItem schemaItem = mappingManager.getSchemaItemByName(schemaName, schemaComponentName, ".*");
        if (schemaItem != null)
        {
            return true;
        }

        //check if eventName is configured
        schemaItem = mappingManager.getSchemaItemByName(schemaName, schemaComponentName, eventName);
        if (schemaItem != null)
        {
            return true;
        }

        //return false if eventName is not configured
        return false;
    }

    /**
     * Convert variable value to String object
     *
     * @param secsComponent the value from equipment
     * @return converted value as String
     */
    public static String getStatusVariableValueAsString(SecsComponent<?> secsComponent)
    {
        if (secsComponent instanceof SecsF4Item)
        {
            return ((SecsF4Item) secsComponent).getFloat(0).toString();
        }
        else if (secsComponent instanceof SecsF8Item)
        {
            return ((SecsF8Item) secsComponent).getDouble(0).toString();
        }
        else if (secsComponent instanceof SecsBoolean)
        {
            return ((SecsBoolean) secsComponent).getBoolean(0).toString();
        }
        else if (secsComponent instanceof SecsBinary)
        {
            return ((SecsBinary) secsComponent).getByte(0).toString();
        }
        else if (secsComponent instanceof SecsI1Item)
        {
            return ((SecsI1Item) secsComponent).getByte(0).toString();
        }
        else if (secsComponent instanceof SecsI2Item)
        {
            return ((SecsI2Item) secsComponent).getShort(0).toString();
        }
        else if (secsComponent instanceof SecsI4Item)
        {
            return ((SecsI4Item) secsComponent).getInteger(0).toString();
        }
        else if (secsComponent instanceof SecsI8Item)
        {
            return ((SecsI8Item) secsComponent).getLong(0).toString();
        }
        else if (secsComponent instanceof SecsU1Item)
        {
            return ((SecsU1Item) secsComponent).getShort(0).toString();
        }
        else if (secsComponent instanceof SecsU2Item)
        {
            return ((SecsU2Item) secsComponent).getInteger(0).toString();
        }
        else if (secsComponent instanceof SecsU4Item)
        {
            return ((SecsU4Item) secsComponent).getLong(0).toString();
        }
        else if (secsComponent instanceof SecsU8Item)
        {
            return ((SecsU8Item) secsComponent).getBigInteger(0).toString();
        }
        else if (secsComponent instanceof SecsComposite)
        {
            // Recursively call getStatusVariableValueAsString for each component in the composite
            StringBuilder compositeValue = new StringBuilder();
            for (SecsComponent<?> component : ((SecsComposite) secsComponent).getValueList())
            {
                compositeValue.append(getStatusVariableValueAsString(component)).append(", ");
            }
            // Remove the trailing comma and space
            if (compositeValue.length() > 0)
            {
                compositeValue.setLength(compositeValue.length() - 2);
            }
            return compositeValue.toString();
        }
        return ((SecsAsciiItem) secsComponent).getString();
    }

    /**
     * Get exception root cause
     *
     * @param throwable the exception
     * @return root cause of the exception
     */
    public static Throwable getExceptionRootCause(Throwable throwable)
    {
        Throwable rootCause = throwable;
        while (rootCause.getCause() != null)
        {
            rootCause = rootCause.getCause();
        }

        return rootCause;
    }

    /**
     * Retrieve Mapping of SVID as key, String Value as value based on MappingManager configuration<br>
     * Use default value if :
     * <ul>
     *     <li>propertyContainer is not provided</li> OR
     *     <li>key of propertyContainer not found</li>
     * </ul>
     * <p>
     * In Schema Item:
     * <ul>
     *     <li>Name = SVID</li>
     *     <li>Unit = Key of property container</li>
     *     <li>Description = Default Value</li>
     * </ul>
     * </p>
     *
     * @param mappingManager     the Mapping Manager
     * @param operation          Schema Component Name
     * @param propertyContainers propertyContainers
     * @return Mapping of SVID as key, String Value as value
     */
    public static Map<String, Object> getSVByMappingSet(MappingManager mappingManager, String operation, PropertyContainer... propertyContainers)
    {
        return getPropertyContainerValueByMappingSet(mappingManager, TiMappingConstant.SCHEMA_NAME_STATUS_VARIABLE, operation, propertyContainers);
    }

    /**
     * Retrieve Mapping of DVID as key, String Value as value based on MappingManager configuration<br>
     * Use default value if :
     * <ul>
     *     <li>propertyContainer is not provided</li> OR
     *     <li>key of propertyContainer not found</li>
     * </ul>
     * <p>
     * In Schema Item:
     * <ul>
     *     <li>Name = DVID</li>
     *     <li>Unit = Key of property container</li>
     *     <li>Description = Default Value</li>
     * </ul>
     * </p>
     *
     * @param mappingManager     the Mapping Manager
     * @param operation          Schema Component Name
     * @param propertyContainers propertyContainers
     * @return Mapping of DVID as key, String Value as value
     */
    public static Map<String, Object> getDVByMappingSet(MappingManager mappingManager, String operation, PropertyContainer... propertyContainers)
    {
        return getPropertyContainerValueByMappingSet(mappingManager, TiMappingConstant.SCHEMA_NAME_DATA_VARIABLE, operation, propertyContainers);
    }

    /**
     * Retrieve Mapping of ECID as key, String Value as value based on MappingManager configuration<br>
     * Use default value if :
     * <ul>
     *     <li>propertyContainer is not provided</li> OR
     *     <li>key of propertyContainer not found</li>
     * </ul>
     * <p>
     * In Schema Item:
     * <ul>
     *     <li>Name = ECID</li>
     *     <li>Unit = Key of property container</li>
     *     <li>Description = Default Value</li>
     * </ul>
     * </p>
     *
     * @param mappingManager     the Mapping Manager
     * @param operation          Schema Component Name
     * @param propertyContainers propertyContainers
     * @return Mapping of ECID as key, String Value as value
     */
    public static Map<String, Object> getECByMappingSet(MappingManager mappingManager, String operation, PropertyContainer... propertyContainers)
    {
        return getPropertyContainerValueByMappingSet(mappingManager, TiMappingConstant.SCHEMA_NAME_EQUIPMENT_CONSTANT, operation, propertyContainers);
    }

    /**
     * Retrieve Mapping of VID as key, String Value as value based on MappingManager configuration<br>
     * Use default value if :
     * <ul>
     *     <li>propertyContainer is not provided</li> OR
     *     <li>key of propertyContainer not found</li>
     * </ul>
     * <p>
     * In Schema Item:
     * <ul>
     *     <li>Name = VID</li>
     *     <li>Unit = Key of property container</li>
     *     <li>Description = Default Value</li>
     * </ul>
     * </p>
     *
     * @param mappingManager     the Mapping Manager
     * @param schemaName         Schema Name
     * @param operation          Schema Component Name
     * @param propertyContainers propertyContainers
     * @return Mapping of VID as key, String Value as value
     */
    public static Map<String, Object> getPropertyContainerValueByMappingSet(MappingManager mappingManager, String schemaName, String operation, PropertyContainer... propertyContainers)
    {
        Map finalMap = new LinkedHashMap<String, Object>();

        Schema schema = mappingManager.getSchemaByName(schemaName);
        if (schema != null)
        {
            for (SchemaComponent schemaComponent : schema.getSchemaComponents())
            {
                if (schemaComponent.getName().equals(operation))
                {
                    for (SchemaItem schemaItem : schemaComponent.getSchemaItems())
                    {
                        String name = schemaItem.getName();
                        String propertyKey = schemaItem.getUnit();

                        String value = "";

                        // try to get from property container only if the key (Unit in SchemaItem) is set
                        if (propertyContainers != null && propertyContainers.length > 0 && !propertyKey.isEmpty())
                        {
                            for (PropertyContainer propertyContainer : propertyContainers)
                            {
                                value = propertyContainer.getValueAsString(propertyKey, "");

                                // Escape if value is found and valid (not empty)
                                if (value != null && !value.isEmpty())
                                {
                                    break;
                                }
                            }
                        }

                        // Use DefaultValue (Description in SchemaItem) if property container returns empty value
                        if (value == null || value.isEmpty())
                        {
                            value = schemaItem.getDescription();
                        }

                        finalMap.put(name, value);
                    }
                }
            }
        }

        return finalMap;
    }

    /**
     * Create Secs variable item based on SecsItemType
     *
     * @param dataType SecsItemType
     * @param value    of VID
     * @return SecsComponent
     */
    public static SecsComponent createSecsVariableItem(SecsItemType dataType, String value)
    {
        switch (dataType)
        {
            case BOOLEAN:
                return new SecsBoolean(Boolean.valueOf(value));
            default:
                return SecsDataItem.createDataItem(dataType, value);
        }
    }

    public static String getPacInstanceIpAndJettyPort()
        throws UnknownHostException
    {
        InetAddress localHost = InetAddress.getLocalHost();
        String ipAddress = localHost.getHostAddress();

        String pacInstanceIpAndJettyPort = ipAddress + ":" + TiConfig.getIntProperty("GUI.WebServer.SSLPort", 28001);
        return pacInstanceIpAndJettyPort;
    }

    public static Message createSuccessMessage(MessageManager messageManager, String messageKey)
    {
        Message message = messageManager.createMessage(Level.Info, messageKey);
        message.getPropertyContainer().setString(LEVEL, "Success");

        return message;
    }

    public static Message createSuccessMessage(MessageManager messageManager, String messageKey, String context)
    {
        return createSuccessMessage(messageManager, "[" + context + "] " + messageKey);
    }

    public static Message createSuccessMessage(MessageManager messageManager, String messageKey, String context, String context2)
    {
        return createSuccessMessage(messageManager, "[" + context + "," + context2 + "] " + messageKey);
    }

    public static Message createSuccessMessage(MessageManager messageManager, String messageKey, TiProcessJob tiProcessJob)
    {
        if (TiConfig.includeMessageContextEnable() && tiProcessJob != null)
        {
            String carrierList = "";
            String portId = "";
            for (TiContainer container : tiProcessJob.getContainers())
            {
                if (!carrierList.contains(container.getCarrierId()))
                {
                    if (!carrierList.isEmpty())
                    {
                        carrierList += "|";
                    }
                    carrierList = carrierList + container.getCarrierId();
                }
                if (container.getPtn() != null)
                {
                    portId = container.getPtn().toString();
                }
            }
            if (!portId.isEmpty())
            {
                carrierList = carrierList + "," + "Port : " + portId;
            }
            return createSuccessMessage(messageManager, messageKey, tiProcessJob.getId(),carrierList);
        }
        return createSuccessMessage(messageManager, messageKey);
    }

    public static Message createSuccessMessage(MessageManager messageManager, String messageKey, TiContainer tiContainer)
    {
        if (TiConfig.includeMessageContextEnable() && tiContainer != null)
        {
            return createSuccessMessage(messageManager, messageKey, tiContainer.getId());
        }
        return createSuccessMessage(messageManager, messageKey);
    }

    /**
     * Automatically increments the key/value pairs and adds them to the map. <br>
     * The keys are incremented in the format "key.<n>" and "value.<n>", where <n> is a sequential integer starting from 1.
     * Each call to this method will add a new key/value pair with the next available index.
     * <p>
     * For example, calling addKeyContent("name", "Alarm1") when the map is empty will result in:
     * <ul>
     *   <li>key.1 = "name"</li>
     *   <li>value.1 = "Alarm1"</li>
     * </ul>
     *
     * @param key   the key to be added, paired with the corresponding value
     * @param value the value to be added, paired with the corresponding key
     */
    public static void addKeyContent(LinkedHashMap<String, Object> map, String key, Object value)
    {
        int keyCount = getKeyContentSize(map);
        map.put(TimsConstant.KEY + "." + (keyCount + 1), key);
        map.put(TimsConstant.VALUE + "." + (keyCount + 1), value);
    }

    /**
     * Returns the count of keys in the map that follow the pattern "key.1", "key.2", etc.
     * This method iterates through the map, incrementing the count for each sequential key found
     * until a missing key in the sequence is encountered.
     *
     * @return the number of keys that match the pattern "key.<n>" where <n> is a sequential integer starting from 1.
     */
    public static int getKeyContentSize(LinkedHashMap<String, Object> map)
    {
        int keyCount = 0;
        while (map.get(TimsConstant.KEY + "." + (keyCount + 1)) != null)
        {
            keyCount += 1;
        }

        return keyCount;
    }

    /**
     * Filters out special characters from the given marking string.
     * <p>
     * This method retrieves a list of special characters from {@code TiConfig.getMarkingStringSpecialCharacter()}.
     * It then iterates through the list and removes all occurrences of each special character from the
     * {@code originalMarkingString}.
     * </p>
     *
     * @param originalMarkingString the original string containing marking characters
     * @return the filtered string with special characters removed, or {@code null} if the input string is {@code null}
     */
    public static String filterMarkingString(String originalMarkingString)
    {
        String[] specialCharacters = TiConfig.getMarkingStringSpecialCharacter();
        for (int i = 0; i < specialCharacters.length; i++)
        {
            originalMarkingString = originalMarkingString.replace(specialCharacters[i], "");
        }

        return originalMarkingString;
    }

    /**
     * Gets the current epoch time in milliseconds.
     * <p>
     * This method retrieves the current system time in milliseconds since the Unix epoch (January 1, 1970, 00:00:00 GMT)
     * and returns it. The current system time is obtained using {@code System.currentTimeMillis()}.
     * </p>
     *
     * @return the current epoch time in milliseconds
     */
    public static long getCurrentEpochTimeInMillis()
    {
        long currentTimeMillis = System.currentTimeMillis();
        Instant instant = Instant.ofEpochMilli(currentTimeMillis);
        ZonedDateTime zonedDateTime = instant.atZone(ZoneId.systemDefault());
        long epochTimeInMillis = zonedDateTime.toEpochSecond() * 1000;

        return epochTimeInMillis;
    }

    /**
     * Returns the epoch time of a specific time
     * <p>
     * This method converts the input time stamp in YYYYMMMDDhhmmss since the Unix epoch (January 1, 1970, 00:00:00 GMT)
     * and returns it.
     * </p>
     *
     * @return the epoch time of a specific time in milliseconds
     */
    public static long convertToEpochTimeInMillis(String dateTimeToConvert)
    {
        try
        {
            LocalDateTime localDateTime = LocalDateTime.parse(dateTimeToConvert, EPOCH_PARSER);
            ZonedDateTime zonedDateTime = localDateTime.atZone(ZoneId.systemDefault());
            return zonedDateTime.toInstant().toEpochMilli();
        }
        catch (DateTimeParseException e)
        {
            throw new RuntimeException("Failed to parse date: " + dateTimeToConvert, e);
        }
    }

    /**
     * Retrieves the SecsGemService instance associated with the specified equipment.
     * <p>
     * This method fetches the SecsGemService instance by querying the global binding
     * parameters using the equipment name.
     * </p>
     *
     * @param equipmentName the name of the equipment for which to retrieve the SecsGemService
     * @return the SecsGemService instance associated with the specified equipment
     */
    public static SecsGemService getSecsService(String equipmentName)
    {
        SecsGemService secsGemService = getDeoManager().getGlobalBindingParameter(equipmentName + ":Service", SecsGemService.class);
        return secsGemService;
    }

    /**
     * Retrieves the SecsControl instance associated with the specified equipment.
     * <p>
     * This method fetches the SecsControl instance by querying the global binding
     * parameters using the equipment name.
     * </p>
     *
     * @param equipmentName the name of the equipment for which to retrieve the SecsControl
     * @return the SecsControl instance associated with the specified equipment
     */
    public static SecsControl getSecsControl(String equipmentName)
    {
        SecsControl secsControl = getDeoManager().getGlobalBindingParameter(equipmentName + ":SecsControl", SecsControl.class);
        return secsControl;
    }

    /**
     * Translates the given variable name to its corresponding VID for the specified equipment.
     * <p>
     * Attempts to resolve as an SV VID first, then as a DV VID if not found.
     *
     * @param equipmentName The name of the equipment.
     * @param name          The variable name to translate.
     * @return The corresponding VID as an integer, or {@code -1} if not found.
     */
    public static int translateVid(String equipmentName, String name)
    {
        SecsControl secsControl = getSecsControl(equipmentName);
        try
        {
            return (int) secsControl.translateSvVid(name);
        }
        catch (ItemNotFoundException e)
        {
            try
            {
                return (int) secsControl.translateDvVid(name);
            }
            catch (ItemNotFoundException ex)
            {
                return -1;
            }
        }
    }

    /**
     * Retrieves the Equipment instance associated with the specified equipment.
     * <p>
     * This method fetches the Equipment instance by querying the global binding
     * parameters using the equipment name.
     * </p>
     *
     * @param equipmentName the name of the equipment for which to retrieve the Equipment
     * @return the Equipment instance associated with the specified equipment
     */
    public static Equipment getEquipment(String equipmentName)
    {
        Equipment equipment = getDeoManager().getGlobalBindingParameter(equipmentName + ":Equipment", Equipment.class);
        return equipment;
    }

    /**
     * Retrieves trace report SV names for the specified equipment.
     * <p>
     * This method iterates through all machines managed by the {@code ProcessAutomationController},
     * finds the machine with the specified name, and collects trace report SV names (String Variable names) from it.
     * The trace report SV names are stored in a map where the key is the trace report ID and the value
     * is an array of SV names.
     * </p>
     *
     * @param equipmentName the name of the equipment for which to retrieve trace report SV names
     * @return a map where the key is the trace report ID and the value is an array of SV names associated with that trace report
     */
    public static Map<Integer, String[]> getTraceReportVids(String equipmentName)
    {
        Map<Integer, String[]> traceReportSvNames = new HashMap<>();
        ZList<Machine> machineTree = ProcessAutomationController.getProcessAutomationController().getMachineManager().getAllMachines();
        machineTree.stream().iterator().forEachRemaining(it -> {
            if (it.getName().equals(equipmentName))
            {
                for (EQMachineTraceReport traceReport : it.getDeviceCommunication().getTraceReports())
                {
                    EquipmentTraceReport report = traceReport.getEquipmentTraceReport();
                    ParameterValueSet valueSet = report.getValueSet();

                    String[] traceSvNames = getSvNamesFromValueSet(valueSet);
                    traceReportSvNames.put(traceReport.getTraceId().getIntValue(), traceSvNames);
                }
            }
        });

        return traceReportSvNames;
    }

    public static Boolean isTraceReportStarted(String equipmentName, String traceReportName)
    {
        AtomicReference<Boolean> traceStarted = new AtomicReference<>(false);
        ZList<Machine> machineTree = ProcessAutomationController.getProcessAutomationController().getMachineManager().getAllMachines();
        machineTree.stream().iterator().forEachRemaining(it -> {
            if (it.getName().equals(equipmentName) && it.getDeviceCommunication().getTraceReport(traceReportName).isStarted())
            {
                traceStarted.set(true);
            }
        });

        return traceStarted.get();
    }

    /**
     * Retrieves an array of parameter names from the given ParameterValueSet.
     * <p>
     * This method iterates through the ParameterValueSet, extracts the names of the parameters,
     * and collects them into an array of strings. If a parameter name is null, it is not included
     * in the resulting array.
     * </p>
     *
     * @param valueSet the ParameterValueSet from which to retrieve parameter names
     * @return an array of parameter names from the given ParameterValueSet
     */
    private static String[] getSvNamesFromValueSet(ParameterValueSet valueSet)
    {
        int parCount = valueSet.getSize();
        List<String> vidFromPar = new ArrayList<String>();

        for (int i = 0; i < parCount; i++)
        {
            ParameterValue value = valueSet.getParameterValue(i);
            String vid = value.getName();

            if (vid != null)
            {
                vidFromPar.add(vid);
            }
        }
        String[] traceVIDs = vidFromPar.toArray(new String[0]);
        return traceVIDs;
    }

    /**
     * Retrieves the DeoManager instance from the ProcessAutomationController.
     * <p>
     * This method fetches the DeoManager instance.
     * </p>
     *
     * @return the DeoManager instance
     */
    private static DeoManager getDeoManager()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager();
    }

    /**
     * Checks if the provided file content represents a TAR file.
     * <p>
     * This method checks if the given byte array has the characteristics of a TAR file. Specifically,
     * it checks if the file content is at least 512 bytes long and if it contains the magic number "ustar"
     * at the expected offset.
     * </p>
     *
     * @param fileContent the byte array containing the file content to be checked
     * @return {@code true} if the file content represents a TAR file, {@code false} otherwise
     * @throws UnsupportedEncodingException if the encoding is not supported
     */
    public static boolean isTarFile(byte[] fileContent)
        throws UnsupportedEncodingException
    {
        // TAR header must be at least 512 bytes
        if (fileContent.length < 512)
        {
            return false;
        }

        // The magic number "ustar" starts at byte 257 and is 5 bytes long
        int ustarOffset = 257;
        int ustarLength = 5;
        String expectedMagic = "ustar";

        String magic = new String(fileContent, ustarOffset, ustarLength, "UTF-8");
        return magic.equals(expectedMagic);
    }

    public static void storeFileLocally(String filePath, File file)
    {
        try
        {
            // Ensure the directory exists, create it if necessary
            Path directoryPath = Paths.get(filePath);
            if (Files.notExists(directoryPath))
            {
                Files.createDirectories(directoryPath);
            }

            // Define the target file path
            Path targetPath = directoryPath.resolve(file.getName());
            Files.copy(file.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            _logger.error("File stored locally at: " + targetPath.toString());
        }
        catch (IOException ioException)
        {
            throw new RuntimeException("Failed to store file locally", ioException);
        }
    }

    /**
     * Currently only used for ASM Infinite
     *
     * @param tiContainer
     * @param itemId
     */
    public static void assignNewValidIdToNextInterimItem(TiContainer tiContainer, String itemId)
    {
        FilterDomainObjectsByStates<Item> filter = new FilterDomainObjectsByStates<Item>(ItemState.INIT, ItemState.PROCESSING);
        //        Item interimItem = tiContainer.getNextItem(true, filter);

        List<Item> items = tiContainer.getItems(filter);

        for (Item interimItem : items)
        {
            // check if oldItemId == "", to assure it is not renamed yet
            if ((new TiItemWrapper(interimItem)).getOldItemId().isEmpty())
            {
                Item newItem = new Item(itemId);
                interimItem.getPropertyContainer().copyPropertiesTo(newItem.getPropertyContainer(), new PropertyCopyAllFilter());
                TiItemWrapper tiItemWrapper = new TiItemWrapper(newItem);
                tiItemWrapper.setId(itemId);
                tiItemWrapper.setOldItemId(interimItem.getId());
                //                newItem.setScribeId(interimItem.getId());
                newItem.setScribeId(itemId);

                tiContainer.addItem(newItem);
                tiContainer.removeItem(interimItem);
                break;
            }
        }
    }

    /**
     * Replaces a dummy (old) item in the given container with a new item using the specified new item ID.
     * <p>
     * Properties from the old item are copied to the new item. The new item is assigned with new identifiers,
     * and added to the container, while the old item is removed.
     *
     * @param tiContainer The container in which the item replacement occurs.
     * @param oldItem     The existing dummy item to be replaced.
     * @param newItemId   The new item ID to assign to the replacement item.
     */
    public static void replaceDummyItemWithNewValidItemId(TiContainer tiContainer, Item oldItem, String newItemId)
    {
        Item newItem = new Item(newItemId);
        oldItem.getPropertyContainer().copyPropertiesTo(newItem.getPropertyContainer(), new PropertyCopyAllFilter());
        TiItemWrapper tiItemWrapper = new TiItemWrapper(newItem);
        tiItemWrapper.setId(newItemId);
        tiItemWrapper.setOldItemId(oldItem.getId());
        newItem.setScribeId(newItemId);

        tiContainer.addItem(newItem);
        tiContainer.removeItem(oldItem);
    }

    public static boolean isLotValidToRemove(TiProcessJob processJob)
    {
        if (processJob == null)
        {
            return true;
        }
        return processJob.isDOState(TiContainerState.INIT, TiContainerState.TRACKED_OUT, TiContainerState.MOVED_OUT, TiContainerState.COMPLETED, TiContainerState.ABORTED, TiContainerState.ONHOLD);
    }

    public static boolean isLotValidToRemove(TiContainer container)
    {
        return container.isDOState(TiContainerState.INIT, TiContainerState.MOVED_IN, TiContainerState.MOVED_OUT, TiContainerState.ABORTED);
    }

    public static String[] getContainerNameList(TiProcessJob processJob)
    {
        List<String> containerNameList = new ArrayList<>();
        for (TiContainer container : processJob.getContainers())
        {
            containerNameList.add(container.getId());
        }

        return containerNameList.toArray(new String[containerNameList.size()]);
    }

    /**
     * Retrieves the CEID (Collection Event ID) corresponding to the specified CE name.
     * <p>
     * <strong>Note:</strong> Currently, only the first machine from the machine list is supported.
     *
     * @param ceName The name of the collection event.
     * @return The CEID associated with the given CE name.
     */
    public static long getCeIdByCeName(String ceName)
    {
        DeviceCommunication deviceCommunication = ProcessAutomationController.getProcessAutomationController()
                                                                             .getMachineManager()
                                                                             .getAllMachines()
                                                                             .get(0)
                                                                             .getDeviceCommunication();
        EQMachineEvent event = deviceCommunication.getEvent(ceName);
        return event.getEventId();
    }

    /*public static void main(String[] args)
    {
        String format = "FLLLLWW-CC";
        String formatType = "ABBBBNN-AN";
        String actualValue = "R00WG04-A7";
        String fabLetters = "R";
        String fabLotNumber = "00WG";
        String waferNumber = "04";
        String checkSum = "A7";
        validateFormatAndContent(formatType, actualValue, format, fabLetters, fabLotNumber, waferNumber, checkSum);

        *//*format = "FXXYLLLLL.WWCC"; X and Y will be part of the Fab lot number*//*
        format = "FLLLLLLLL.WWCC";
        formatType = "AAABNNNNN.NNAN";
        actualValue = "UTEJ02011.01A3";
        fabLetters = "U";
        fabLotNumber = "TEJ02011";
        waferNumber = "01";
        checkSum = "A3";
        validateFormatAndContent(formatType, actualValue, format, fabLetters, fabLotNumber, waferNumber, checkSum);

        format = "FLLLLLL-WWCC";
        formatType = "ABBBBBB-NNAN";
        actualValue = "N8ML692-03A3";
        fabLetters = "N";
        fabLotNumber = "8ML692";
        waferNumber = "03";
        checkSum = "A3";
        validateFormatAndContent(formatType, actualValue, format, fabLetters, fabLotNumber, waferNumber, checkSum);
    }*/

    public static void validateFormatAndContent(String formatType, String value, String format, String fabLetters, String fabLotNumber, String waferNumber, String checkSum)
    {
        if (formatType.length() != value.length())
        {
            throw new IllegalArgumentException("Length mismatch between formatType and value.");
        }

        // 1. Validate format character-by-character
        for (int i = 0; i < formatType.length(); i++)
        {
            char ft = formatType.charAt(i);
            char v = value.charAt(i);

            switch (ft)
            {
                case 'A':
                    if (!Character.isLetter(v))
                    {
                        throw new IllegalArgumentException("Expected letter at position " + (i + 1) + ", got '" + v + "'");
                    }
                    break;
                case 'N':
                    if (!Character.isDigit(v))
                    {
                        throw new IllegalArgumentException("Expected digit at position " + (i + 1) + ", got '" + v + "'");
                    }
                    break;
                case 'B':
                    if (!Character.isLetterOrDigit(v))
                    {
                        throw new IllegalArgumentException("Expected letter or digit at position " + (i + 1) + ", got '" + v + "'");
                    }
                    break;
                default:
                    if (ft != v)
                    {
                        throw new IllegalArgumentException("Expected '" + ft + "' at position " + (i + 1) + ", got '" + v + "'");
                    }
            }
        }

        // 2. Parse dynamic positions from format
        String raw = value.replace("-", "");
        String cleanFormat = format.replace("-", "");

        int fabStart = cleanFormat.indexOf("F");
        int fabEnd = fabStart + countConsecutive(format, 'F');

        int lotStart = cleanFormat.indexOf("L");
        int lotEnd = lotStart + countConsecutive(format, 'L');

        int waferStart = cleanFormat.indexOf("W");
        int waferEnd = waferStart + countConsecutive(format, 'W');

        int checksumStart = value.length() - 2; // always last 2 chars
        int checksumEnd = value.length();

        String fab = substringSafe(raw, fabStart, fabEnd);
        String lot = substringSafe(raw, lotStart, lotEnd);
        String wafer = substringSafe(raw, waferStart, waferEnd);
        String checksum = substringSafe(value, checksumStart, checksumEnd);

        if (!fab.equals(fabLetters))
        {
            throw new IllegalArgumentException("Fab letters mismatch: expected '" + fabLetters + "', got '" + fab + "'");
        }
        if (!lot.equals(fabLotNumber))
        {
            throw new IllegalArgumentException("Fab lot number mismatch: expected '" + fabLotNumber + "', got '" + lot + "'");
        }
        if (!wafer.equals(waferNumber))
        {
            throw new IllegalArgumentException("Wafer number mismatch: expected '" + waferNumber + "', got '" + wafer + "'");
        }
        if (!checksum.equals(checkSum))
        {
            throw new IllegalArgumentException("Checksum mismatch: expected '" + checkSum + "', got '" + checksum + "'");
        }
    }

    private static int countConsecutive(String format, char c)
    {
        int count = 0;
        for (int i = 0; i < format.length(); i++)
        {
            if (format.charAt(i) == c)
                count++;
            else if (count > 0)
                break;
        }
        return count;
    }

    private static String substringSafe(String str, int start, int end)
    {
        return (start < str.length()) ? str.substring(start, Math.min(end, str.length())) : "";
    }

    public static String extractFabLetter(String scribeExpression)
    {
        if (scribeExpression == null || !scribeExpression.contains("-"))
        {
            return "";
        }

        scribeExpression = scribeExpression.replace("\"", "").trim();

        String[] parts = scribeExpression.split("-");
        return parts.length > 0 ? parts[0] : "";
    }

    public static void setExpectedScribeId(TiContainer tiContainer)
    {
        String fabLetter = tiContainer.getFabLetter();
        String fabLotNumber = tiContainer.getFabLotNumber();
        tiContainer.getItems().forEach(item -> {
            String itemNumber = item.getItemNumber();
            if (itemNumber.startsWith("D"))
            {
                String scribeId = item.getScribeId();
                if (scribeId.startsWith(tiContainer.getId()))
                {
                    String expectedScribeId = fabLetter + "-" + fabLotNumber + "-" + itemNumber.substring(itemNumber.length() - 2);
                    new TiItemWrapper(item).setExpectedScribeId(expectedScribeId);
                }
            }
        });
    }

    public static String getMFAPortId(String machineId, String portId)
    {
        return TiConfig.getStringProperty("MFA.PortTransfer.Building","B2") +
                "_" + machineId +
                "_" + TiConfig.getStringProperty("MFA.PortTransfer.PortType" + portId,"UL") +
                "-P0" + portId;
    }

    public static String getMFAPortTransferState(String transferState)
    {
        String state = "";
        //Out Of Service|Transfer Blocked|Ready To Load|Ready To Unload"
        //PortInService|PortOutOfService|PortTransferBlocked|PortReadyToLoad|PortReadyToUnload
        if (transferState.toUpperCase().equals("OUT OF SERVICE")) {
            state = TiConfig.getStringProperty("MFA.PortTransfer.OutOfService","PortOutOfService");
        } else if (transferState.toUpperCase().equals("TRANSFER BLOCKED")) {
            state = TiConfig.getStringProperty("MFA.PortTransfer.TransferBlocked","PortTransferBlocked");
        } else if (transferState.toUpperCase().equals("READY TO LOAD")) {
            state = TiConfig.getStringProperty("MFA.PortTransfer.ReadyToLoad","PortReadyToLoad");
        } else if (transferState.toUpperCase().equals("READY TO UNLOAD")) {
            state = TiConfig.getStringProperty("MFA.PortTransfer.ReadyToUnload","PortReadyToUnload");
        } else if (transferState.toUpperCase().equals("IN SERVICE")) {
            state = TiConfig.getStringProperty("MFA.PortTransfer.InService", "PortInService");
        }
        else {
            state ="";
        }
        return state;
    }

    public static void clearInputValue(TextField input)
    {
        input.getElement().executeJs("$0.value = ''; $0.focus();",input.getElement());
        input.setValue(""); //Maintain the server-side data integrity
    }

    public static List<Short> getSlotsByWaferSelectionRule(TiContainer container, Carrier carrier)
    {
        List<Short> result = new ArrayList<>();
        Optional<TIParamNameInfo> opt = container.getParamNameInfoById(TiConfig.getWaferSelectionParamName());
        List<String> waferSelectionRules = Arrays.asList((opt.isEmpty() ? TiConfig.getDefaultWaferSelection() : opt.get().getParamValue()).split(","));

        LinkedHashMap<Short,String> carrierSelectionMap = identifySlotSelectionMap(carrier);
        List<Item> slots = carrier.getItems();
        for (Item slot : slots)
        {
            Short slotId = Short.parseShort(slot.getId());
            String containerId = new TiItemWrapper(slot).getContainerId();
            if (containerId.equals(container.getId()))
            {
                List<String> slotSelectionRule = new ArrayList<>(Arrays.asList(carrierSelectionMap.get(slotId).split(",")));
                slotSelectionRule.retainAll(waferSelectionRules);
                if (!slotSelectionRule.isEmpty())
                {
                    result.add(slotId);
                }
            }
        }
        return result;
    }

    private static LinkedHashMap<Short,String> identifySlotSelectionMap(Carrier carrier)
    {
        HashMap<String, Integer> topIndexMap = new HashMap<String,Integer>();
        HashMap<String, Integer> bottomIndexMap = new HashMap<String,Integer>();

        LinkedHashMap<Short, String> result = new LinkedHashMap<Short,String>();
        List<Item> slots = carrier.getItems();
        for (Item slot : slots)
        {
            Short slotId = Short.parseShort(slot.getId());
            String containerId = new TiItemWrapper(slot).getContainerId();
            if (!containerId.isEmpty())
            {
                int itemNumber = Integer.parseInt(slot.getItemNumber());
                Integer bottomIndex = Integer.parseInt(bottomIndexMap.getOrDefault(containerId, 0).toString()) + 1;
                bottomIndexMap.put(containerId, bottomIndex);
                String matchingRule = "ALL,ALL_SLOTS,ALL_SLOT,ALL_WAFERS,ALL_WAFER" +
                        ((slotId % 2) == 1 ? ",ODD_SLOT,ODD_SLOTS" : ",EVEN_SLOT,EVEN_SLOTS") +
                        ((itemNumber % 2) == 1 ? ",ODD_WAFER,ODD_WAFERS" : ",EVEN_WAFER,EVEN_WAFERS") +
                        ",BOT" + Integer.toString(bottomIndex) + ",BOT" + StringUtils.leftPad(bottomIndex.toString(), 2, '0') +
                        ",BTM" + bottomIndex.toString() + ",BTM" + StringUtils.leftPad(bottomIndex.toString(), 2, '0') +
                        ",B" + bottomIndex.toString() + ",B" + StringUtils.leftPad(bottomIndex.toString(), 2, '0') +
                        (bottomIndex == 1 ? ",BOTTOM_WAFER,BOT_WAFER,BTM_WAFER" : "");
                result.put(slotId, matchingRule);
            }
            else
            {
                result.put(slotId, "EMPTY");
            }
        }

        for (int i = slots.size() - 1; i >= 0; i--)
        {
            Item slot = slots.get(i);
            Short slotId = Short.parseShort(slot.getId());
            String containerId = new TiItemWrapper(slot).getContainerId();
            if (!containerId.isEmpty())
            {
                int midItem = Math.round(Float.parseFloat(bottomIndexMap.getOrDefault(containerId, 0).toString()) / 2);
                Integer topIndex = Integer.parseInt(topIndexMap.getOrDefault(containerId, 0).toString()) + 1;
                Integer midIndex = midItem - topIndex;
                topIndexMap.put(containerId, topIndex);
                String matchingRule = result.get(slotId) +
                        ",TOP" + topIndex.toString() + ",TOP" + StringUtils.leftPad(topIndex.toString(), 2, '0') +
                        ",T" + topIndex.toString() + ",T" + StringUtils.leftPad(topIndex.toString(), 2, '0') +
                        (topIndex == 1 ? ",TOP_WAFER" : "") +
                        ",MID" + midIndex.toString() + ",MID" + StringUtils.leftPad(midIndex.toString(), 2, '0') +
                        ",M" + midIndex.toString() + ",M" + StringUtils.leftPad(midIndex.toString(), 2, '0') +
                        (topIndex == midItem ? ",MIDDLE_WAFER,MID_WAFER" : "");
                result.put(slotId, matchingRule);
            }
            else
            {
                result.put(slotId, "EMPTY");
            }
        }

        return result;
    }

    public static Map<String, Map<String,String>> retrieveSchemaItems(MappingManager mappingManager, String schemaName, String schemaComponentName)
    {
        HashMap<String, Map<String,String>> mapping = new HashMap();
        SchemaComponent schemaComponent = mappingManager.getSchemaComponentByName(schemaName, schemaComponentName);
        if (schemaComponent != null)
        {
            for (SchemaItem schemaItem : schemaComponent.getSchemaItems())
            {
                HashMap<String, String> details = new HashMap();
                details.put("type", schemaItem.getType().value());
                details.put("unit", schemaItem.getUnit());
                details.put("description", schemaItem.getDescription());
                mapping.put(schemaItem.getName(), details);
            }
        }
        return mapping;
    }

    public static boolean isLotActive(String lotStatus)
    {
        if (!(lotStatus.equals("Closed")))
        {
            return true;
        }
        else
        {
            return false;
        }
    }
}
