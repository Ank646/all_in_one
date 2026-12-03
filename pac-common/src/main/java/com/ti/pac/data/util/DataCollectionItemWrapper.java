/*
 * Copyright (c) 2026, Texas Instruments Incorporated
 * All Rights Reserved.
 *
 * Texas Instruments Incorporated ("TI")
 * 12500 TI Blvd
 * Dallas, TX 75243
 * USA
 *
 * This software is the property of Texas Instruments Incorporated and is
 * furnished under a license. It may only be used, copied, modified, or
 * distributed in accordance with the terms of such license or as otherwise
 * permitted by Texas Instruments Incorporated or an authorized third party.
 *
 * TI's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package com.ti.pac.data.util;

import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem;
import de.znt.zutil.container.PropertyContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.ZonedDateTime;
import java.util.Date;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Fluent API wrapper for {@link DataCollectionItem} that provides type-safe property container operations
 * with built-in change detection and listener notification.
 *
 * <p>This wrapper simplifies the process of updating properties in a DataCollectionItem's PropertyContainer
 * by providing:</p>
 * <ul>
 *   <li>Automatic change detection to avoid unnecessary updates and listener notifications</li>
 *   <li>Type-safe operations for all PropertyContainer data types (primitives, arrays, dates, etc.)</li>
 *   <li>Fluent method chaining for convenient API usage</li>
 *   <li>Convenience methods for common properties like WIPDataValue and CurrentValue</li>
 *   <li>Support for indexed properties with automatic key generation (_1, _2, etc.)</li>
 *   <li>Automatic editability checks before modifications</li>
 * </ul>
 *
 * <p><strong>Supported Data Types:</strong></p>
 * <ul>
 *   <li>Primitives: String, Integer, Boolean, Double, Float, Long, Short, Byte, Character</li>
 *   <li>Special types: Number, Date, ZonedDateTime</li>
 *   <li>Arrays: String[], int[], boolean[], double[], float[], long[], short[], byte[], Number[]</li>
 * </ul>
 *
 * <p><strong>Example Usage:</strong></p>
 * <pre>{@code
 * DataCollectionItem item = ...;
 * DataCollectionItemWrapper wrapper = DataCollectionItemWrapper.of(item);
 *
 * // Set WIPDataValue with fluent chaining
 * wrapper.setWIPDataValue("12345", String.class)
 *        .setCurrentValue(100, Integer.class);
 *
 * // Set indexed values individually
 * wrapper.setWIPDataValue("Value1", 1, String.class)
 *        .setWIPDataValue("Value2", 2, String.class);
 *
 * // Set multiple indexed values from an array
 * String[] wipValues = {"Value1", "Value2", "Value3"};
 * wrapper.setWIPDataValues(wipValues, String.class);
 * // Sets: WIPDataValue="Value1", WIPDataValue_2="Value2", WIPDataValue_3="Value3"
 *
 * Integer[] currentValues = {100, 200, 300};
 * wrapper.setCurrentValues(currentValues, Integer.class);
 * // Sets: CurrentValue=100, CurrentValue_2=200, CurrentValue_3=300
 *
 * // Set custom property
 * wrapper.setContainerProperty("CustomProperty", 3.14, Double.class);
 * }</pre>
 *
 * <p><strong>Change Detection:</strong></p>
 * The wrapper automatically compares the new value with the existing value in the PropertyContainer.
 * If they are equal, no update is performed and listeners are not notified. This optimization prevents
 * unnecessary processing and UI updates when values haven't actually changed.
 *
 * <p><strong>Batch Processing Optimization:</strong></p>
 * The array methods {@link #setWIPDataValues(Object[], Class)} and {@link #setCurrentValues(Object[], Class)}
 * use batch processing to minimize performance overhead. Instead of notifying listeners after each value,
 * they suppress notifications during the update loop and notify only once at the end if any changes occurred.
 * This is particularly important when setting many values, as it prevents redundant UI updates and processing.
 *
 * <p><strong>Example Performance Comparison:</strong></p>
 * <pre>{@code
 * // Less efficient: 10 separate listener notifications
 * for (int i = 0; i < 10; i++) {
 *     wrapper.setWIPDataValue(values[i], i + 1, String.class);
 * }
 *
 * // More efficient: Only 1 listener notification at the end
 * wrapper.setWIPDataValues(values, String.class);
 *
 * // Custom batch operation: 5 property changes, 1 notification
 * wrapper.executeBatch(() -> {
 *     wrapper.setWIPDataValue("LotID", String.class)
 *            .setCurrentValue(100, Integer.class)
 *            .setCurrentValue(200, 2, Integer.class)
 *            .setContainerProperty("CustomProp", 3.14, Double.class);
 * });
 *
 * // Fluent chaining from factory method
 * DataCollectionItemWrapper.of(item).executeBatch(w -> {
 *     w.setWIPDataValue("LotID", String.class)
 *      .setCurrentValue(100, Integer.class)
 *      .setContainerProperty("Temperature", 25.5, Double.class);
 * });
 * }</pre>
 *
 * <p><strong>Thread Safety:</strong></p>
 * This wrapper is thread-safe for batch operations. Each thread maintains its own batch state using
 * {@link ThreadLocal}, ensuring that concurrent batch operations in different threads do not interfere
 * with each other. Multiple threads can safely:
 * <ul>
 *   <li>Execute batch operations simultaneously without locking</li>
 *   <li>Mix single operations and batch operations without race conditions</li>
 *   <li>Avoid notification suppression conflicts between threads</li>
 * </ul>
 *
 * @author Adli Bazuli, TI PAC Team
 * @see DataCollectionItem
 * @see PropertyContainer
 */
public class DataCollectionItemWrapper {

    private static final Logger log = LoggerFactory.getLogger(DataCollectionItemWrapper.class);

    /**
     * Property key for WIP data values. Used with indexed variants (WIPDataValue_1, WIPDataValue_2, etc.)
     */
    public static final String WIP_DATA_KEY = "WipDataValue";

    /**
     * Property key for current values. Used with indexed variants (CurrentValue_1, CurrentValue_2, etc.)
     */
    public static final String CURRENT_VALUE_KEY = "CurrentValue";

    private final DataCollectionItem dataCollectionItem;

    /**
     * Thread-local flag to suppress listener notifications during batch operations.
     * Each thread maintains its own batch state, ensuring thread-safe batch processing
     * without locking overhead or interference between threads.
     *
     * <p>When true, changes are tracked but listeners are not notified until batch completes.</p>
     */
    private final ThreadLocal<Boolean> suppressNotifications = ThreadLocal.withInitial(() -> false);

    /**
     * Thread-local flag tracking whether any changes occurred during a batch operation.
     * Each thread maintains its own change tracking state for thread-safe batch processing.
     *
     * <p>Used to determine if listeners should be notified when batch completes.</p>
     */
    private final ThreadLocal<Boolean> batchHasChanges = ThreadLocal.withInitial(() -> false);

    /**
     * Factory method to create a wrapper instance.
     *
     * @param item the DataCollectionItem to wrap
     * @return a new DataCollectionItemWrapper instance
     */
    public static DataCollectionItemWrapper of(DataCollectionItem item) {
        return new DataCollectionItemWrapper(item);
    }

    /**
     * Constructs a wrapper for the specified DataCollectionItem.
     *
     * @param item the DataCollectionItem to wrap, must not be null
     */
    public DataCollectionItemWrapper(DataCollectionItem item) {
        this.dataCollectionItem = item;
    }

    /**
     * Sets a property to null in the PropertyContainer if it currently has a non-null value.
     * This method handles all supported data types and only performs the update if the current value is not already null.
     *
     * @param <T>               the type of the property
     * @param propertyContainer the PropertyContainer to update
     * @param propertyName      the name of the property to set to null
     * @param propertyType      the class type of the property for type-safe operations
     * @return true if the property was set to null (was previously non-null), false otherwise
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    private <T> boolean setContainerPropertyToNull(
            PropertyContainer propertyContainer, String propertyName, Class<T> propertyType) {
        // String type
        if (String.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getString(propertyName, null) != null) {
                propertyContainer.setString(propertyName, null);
                return true;
            }
            return false;
        }
        // Integer type
        if (Integer.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getInteger(propertyName, null) != null) {
                propertyContainer.setInteger(propertyName, null);
                return true;
            }
            return false;
        }
        // Boolean type
        if (Boolean.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getBoolean(propertyName, null) != null) {
                propertyContainer.setBoolean(propertyName, null);
                return true;
            }
            return false;
        }
        // Double type
        if (Double.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getDouble(propertyName, null) != null) {
                propertyContainer.setDouble(propertyName, null);
                return true;
            }
            return false;
        }
        // Float type
        if (Float.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getFloat(propertyName, null) != null) {
                propertyContainer.setFloat(propertyName, null);
                return true;
            }
            return false;
        }
        // Long type
        if (Long.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getLong(propertyName, null) != null) {
                propertyContainer.setLong(propertyName, null);
                return true;
            }
            return false;
        }
        // Short type
        if (Short.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getShort(propertyName, null) != null) {
                propertyContainer.setShort(propertyName, null);
                return true;
            }
            return false;
        }
        // Byte type
        if (Byte.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getByte(propertyName, null) != null) {
                propertyContainer.setByte(propertyName, null);
                return true;
            }
            return false;
        }
        // Character type
        if (Character.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getChar(propertyName, null) != null) {
                propertyContainer.setChar(propertyName, null);
                return true;
            }
            return false;
        }
        // Number type
        if (Number.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getNumber(propertyName, null) != null) {
                propertyContainer.setNumber(propertyName, null);
                return true;
            }
            return false;
        }
        // Date type
        if (Date.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getDate(propertyName, null) != null) {
                propertyContainer.setDate(propertyName, null);
                return true;
            }
            return false;
        }
        // ZonedDateTime type
        if (ZonedDateTime.class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getZonedDateTime(propertyName, null) != null) {
                propertyContainer.setZonedDateTime(propertyName, null);
                return true;
            }
            return false;
        }
        // Array types - set to null only if current value exists
        if (String[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getStringArray(propertyName, null) != null) {
                propertyContainer.setStringArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (int[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getIntegerArray(propertyName, null) != null) {
                propertyContainer.setIntegerArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (boolean[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getBooleanArray(propertyName, null) != null) {
                propertyContainer.setBooleanArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (double[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getDoubleArray(propertyName, null) != null) {
                propertyContainer.setDoubleArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (float[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getFloatArray(propertyName, null) != null) {
                propertyContainer.setFloatArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (long[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getLongArray(propertyName, null) != null) {
                propertyContainer.setLongArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (short[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getShortArray(propertyName, null) != null) {
                propertyContainer.setShortArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (byte[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getByteArray(propertyName, null) != null) {
                propertyContainer.setByteArray(propertyName, null);
                return true;
            }
            return false;
        }
        if (Number[].class.isAssignableFrom(propertyType)) {
            if (propertyContainer.getNumberArray(propertyName, null) != null) {
                propertyContainer.setNumberArray(propertyName, null);
                return true;
            }
            return false;
        }

        // If we reach here, the type is not supported
        String errorMessage = String.format("Unsupported property type '%s' for property '%s'. " +
                "Supported types: String, Integer, Boolean, Double, Float, Long, Short, Byte, Character, " +
                "Number, Date, ZonedDateTime, and their corresponding array types.",
                propertyType.getName(), propertyName);
        IllegalArgumentException exception = new IllegalArgumentException(errorMessage);
        log.error(errorMessage, exception);
        throw exception;
    }

    /**
     * Sets a non-null property value in the PropertyContainer if it differs from the current value.
     * This method performs change detection by comparing the new value with the existing value.
     * For array types, deep equality comparison is used.
     *
     * @param <T>               the type of the property
     * @param propertyContainer the PropertyContainer to update
     * @param propertyName      the name of the property to set
     * @param value             the new value to set (must not be null)
     * @param propertyType      the class type of the property for type-safe operations
     * @return true if the property was updated (value changed), false if the value was already equal
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    private <T> boolean setContainerProperty(
            PropertyContainer propertyContainer, String propertyName, T value, Class<T> propertyType) {
        // String type
        if (value instanceof String typedValue) {
            if (!typedValue.equals(propertyContainer.getString(propertyName, null))) {
                propertyContainer.setString(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Integer type
        if (value instanceof Integer typedValue) {
            if (!typedValue.equals(propertyContainer.getInteger(propertyName, null))) {
                propertyContainer.setInteger(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Boolean type
        if (value instanceof Boolean typedValue) {
            if (!typedValue.equals(propertyContainer.getBoolean(propertyName, null))) {
                propertyContainer.setBoolean(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Double type
        if (value instanceof Double typedValue) {
            if (!typedValue.equals(propertyContainer.getDouble(propertyName, null))) {
                propertyContainer.setDouble(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Float type
        if (value instanceof Float typedValue) {
            if (!typedValue.equals(propertyContainer.getFloat(propertyName, null))) {
                propertyContainer.setFloat(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Long type
        if (value instanceof Long typedValue) {
            if (!typedValue.equals(propertyContainer.getLong(propertyName, null))) {
                propertyContainer.setLong(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Short type
        if (value instanceof Short typedValue) {
            if (!typedValue.equals(propertyContainer.getShort(propertyName, null))) {
                propertyContainer.setShort(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Byte type
        if (value instanceof Byte typedValue) {
            if (!typedValue.equals(propertyContainer.getByte(propertyName, null))) {
                propertyContainer.setByte(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Character type
        if (value instanceof Character typedValue) {
            if (!typedValue.equals(propertyContainer.getChar(propertyName, null))) {
                propertyContainer.setChar(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Number type (must come after specific numeric types)
        if (value instanceof Number typedValue) {
            if (!typedValue.equals(propertyContainer.getNumber(propertyName, null))) {
                propertyContainer.setNumber(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Date type
        if (value instanceof Date typedValue) {
            if (!typedValue.equals(propertyContainer.getDate(propertyName, null))) {
                propertyContainer.setDate(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // ZonedDateTime type
        if (value instanceof ZonedDateTime typedValue) {
            if (!typedValue.equals(propertyContainer.getZonedDateTime(propertyName, null))) {
                propertyContainer.setZonedDateTime(propertyName, typedValue);
                return true;
            }
            return false;
        }
        // Array types
        if (value instanceof String[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getStringArray(propertyName, null))) {
                propertyContainer.setStringArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof int[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getIntegerArray(propertyName, null))) {
                propertyContainer.setIntegerArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof boolean[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getBooleanArray(propertyName, null))) {
                propertyContainer.setBooleanArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof double[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getDoubleArray(propertyName, null))) {
                propertyContainer.setDoubleArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof float[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getFloatArray(propertyName, null))) {
                propertyContainer.setFloatArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof long[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getLongArray(propertyName, null))) {
                propertyContainer.setLongArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof short[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getShortArray(propertyName, null))) {
                propertyContainer.setShortArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof byte[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getByteArray(propertyName, null))) {
                propertyContainer.setByteArray(propertyName, typedValue);
                return true;
            }
            return false;
        }
        if (value instanceof Number[] typedValue) {
            if (!Objects.deepEquals(typedValue, propertyContainer.getNumberArray(propertyName, null))) {
                propertyContainer.setNumberArray(propertyName, typedValue);
                return true;
            }
            return false;
        }

        // If we reach here, the type is not supported
        String errorMessage = String.format("Unsupported property type '%s' for property '%s'. " +
                "Supported types: String, Integer, Boolean, Double, Float, Long, Short, Byte, Character, " +
                "Number, Date, ZonedDateTime, and their corresponding array types.",
                propertyType.getName(), propertyName);
        IllegalArgumentException exception = new IllegalArgumentException(errorMessage);
        log.error(errorMessage, exception);
        throw exception;
    }

    /**
     * Sets a property value in the DataCollectionItem's PropertyContainer with change detection and listener notification.
     *
     * <p>This method provides the core functionality of the wrapper:</p>
     * <ol>
     *   <li>Validates that the PropertyContainer is editable</li>
     *   <li>Compares the new value with the existing value</li>
     *   <li>Only updates if the value has changed</li>
     *   <li>Notifies listeners only when a change occurs</li>
     * </ol>
     *
     * @param <T>          the type of the property value
     * @param propertyName the name of the property to set
     * @param value        the new value to set, or null to clear the property
     * @param propertyType the class type of the property (e.g., String.class, Integer.class)
     * @return this wrapper instance for method chaining
     * @throws IllegalStateException    if the PropertyContainer is not editable
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    public <T> DataCollectionItemWrapper setContainerProperty(String propertyName, T value, Class<T> propertyType) {
        PropertyContainer propertyContainer = dataCollectionItem.getPropertyContainer();
        if (propertyContainer != null) {
            if (!propertyContainer.isEditable()) {
                String message = String.format("DataCollectionItem %s Property '%s' isn't editable",
                        dataCollectionItem.getId(), propertyName);
                IllegalStateException t = new IllegalStateException(message);
                log.error(message, t);
                throw t;
            }
            boolean changed = false;
            if (value == null) {
                changed = this.setContainerPropertyToNull(propertyContainer, propertyName, propertyType);
            } else {
                changed = this.setContainerProperty(propertyContainer, propertyName, value, propertyType);
            }
            if (changed) {
                if (suppressNotifications.get()) {
                    // During batch operations, track that changes occurred but don't notify yet
                    batchHasChanges.set(true);
                } else {
                    // Normal operation - notify immediately
                    dataCollectionItem.notifyListeners();
                }
            }
        }

        return this;
    }

    /**
     * Sets an indexed CurrentValue property with automatic key generation.
     *
     * <p>For index 1, sets property "CurrentValue". For index > 1, sets "CurrentValue_N" where N is the index.
     * This is commonly used when a DataCollectionItem has multiple current value fields.</p>
     *
     * @param <T>          the type of the value
     * @param value        the current value to set
     * @param index        the index of the current value field (1-based)
     * @param propertyType the class type of the value
     * @return this wrapper instance for method chaining
     * @throws IllegalStateException    if the PropertyContainer is not editable
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    public <T> DataCollectionItemWrapper setCurrentValue(T value, int index, Class<T> propertyType) {
        String key = CURRENT_VALUE_KEY;
        if (index > 1) {
            key += "_" + index;
        }
        return this.setContainerProperty(key, value, propertyType);
    }

    /**
     * Sets the CurrentValue property (non-indexed version).
     *
     * <p>This is a convenience method equivalent to calling {@code setCurrentValue(value, 1, propertyType)}.</p>
     *
     * @param <T>          the type of the value
     * @param value        the current value to set
     * @param propertyType the class type of the value
     * @return this wrapper instance for method chaining
     * @throws IllegalStateException    if the PropertyContainer is not editable
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    public <T> DataCollectionItemWrapper setCurrentValue(T value, Class<T> propertyType) {
        return this.setContainerProperty(CURRENT_VALUE_KEY, value, propertyType);
    }

    /**
     * Sets an indexed WIPDataValue property with automatic key generation.
     *
     * <p>For index 1, sets property "WIPDataValue". For index > 1, sets "WIPDataValue_N" where N is the index.
     * This is commonly used when a DataCollectionItem collects multiple WIP data values that need to be
     * persisted or submitted to the MES system.</p>
     *
     * @param <T>          the type of the value
     * @param value        the WIP data value to set
     * @param index        the index of the WIP data field (1-based)
     * @param propertyType the class type of the value
     * @return this wrapper instance for method chaining
     * @throws IllegalStateException    if the PropertyContainer is not editable
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    public <T> DataCollectionItemWrapper setWIPDataValue(T value, int index, Class<T> propertyType) {
        String key = WIP_DATA_KEY;
        if (index > 1) {
            key += "_" + index;
        }
        return this.setContainerProperty(key, value, propertyType);
    }

    /**
     * Sets the WIPDataValue property (non-indexed version).
     *
     * <p>This is a convenience method equivalent to calling {@code setWIPDataValue(value, 1, propertyType)}.
     * WIPDataValue is commonly used to store data that will be submitted to OpCenter or other MES systems
     * during track-in or track-out operations.</p>
     *
     * @param <T>          the type of the value
     * @param value        the WIP data value to set
     * @param propertyType the class type of the value
     * @return this wrapper instance for method chaining
     * @throws IllegalStateException    if the PropertyContainer is not editable
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    public <T> DataCollectionItemWrapper setWIPDataValue(T value, Class<T> propertyType) {
        return this.setContainerProperty(WIP_DATA_KEY, value, propertyType);
    }

    /**
     * Sets multiple WIPDataValue properties from an array of values with automatic indexed key generation.
     *
     * <p>This convenience method iterates through the array and sets each value to an indexed property:
     * <ul>
     *   <li>values[0] → WIPDataValue</li>
     *   <li>values[1] → WIPDataValue_2</li>
     *   <li>values[2] → WIPDataValue_3</li>
     *   <li>... and so on</li>
     * </ul>
     * </p>
     *
     * <p><strong>Performance Optimization:</strong></p>
     * This method uses batch processing to avoid multiple listener notifications. All values are set
     * first, then listeners are notified only once at the end if any changes occurred. This is
     * significantly more efficient than calling {@link #setWIPDataValue(Object, int, Class)} multiple times.
     *
     * <p><strong>Example:</strong></p>
     * <pre>{@code
     * String[] values = {"Value1", "Value2", "Value3"};
     * wrapper.setWIPDataValues(values, String.class);
     * // Sets: WIPDataValue="Value1", WIPDataValue_2="Value2", WIPDataValue_3="Value3"
     * // Triggers only ONE listener notification at the end
     * }</pre>
     *
     * @param <T>          the type of the values
     * @param values       the array of WIP data values to set
     * @param propertyType the class type of the values
     * @return this wrapper instance for method chaining
     * @throws IllegalStateException    if the PropertyContainer is not editable
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    public <T> DataCollectionItemWrapper setWIPDataValues(T[] values, Class<T> propertyType) {
        if (values == null || values.length == 0) {
            return this;
        }

        // Enable batch mode to suppress intermediate notifications (thread-local)
        suppressNotifications.set(true);
        batchHasChanges.set(false);

        try {
            for (int i = 0; i < values.length; i++) {
                this.setWIPDataValue(values[i], i + 1, propertyType);
            }
        } finally {
            // Always restore normal mode, even if an exception occurs
            suppressNotifications.set(false);

            // Notify listeners once if any changes occurred
            if (batchHasChanges.get()) {
                dataCollectionItem.notifyListeners();
                batchHasChanges.set(false);
            }
        }

        return this;
    }

    /**
     * Sets multiple CurrentValue properties from an array of values with automatic indexed key generation.
     *
     * <p>This convenience method iterates through the array and sets each value to an indexed property:
     * <ul>
     *   <li>values[0] → CurrentValue</li>
     *   <li>values[1] → CurrentValue_2</li>
     *   <li>values[2] → CurrentValue_3</li>
     *   <li>... and so on</li>
     * </ul>
     * </p>
     *
     * <p><strong>Performance Optimization:</strong></p>
     * This method uses batch processing to avoid multiple listener notifications. All values are set
     * first, then listeners are notified only once at the end if any changes occurred. This is
     * significantly more efficient than calling {@link #setCurrentValue(Object, int, Class)} multiple times.
     *
     * <p><strong>Example:</strong></p>
     * <pre>{@code
     * Integer[] values = {100, 200, 300};
     * wrapper.setCurrentValues(values, Integer.class);
     * // Sets: CurrentValue=100, CurrentValue_2=200, CurrentValue_3=300
     * // Triggers only ONE listener notification at the end
     * }</pre>
     *
     * @param <T>          the type of the values
     * @param values       the array of current values to set
     * @param propertyType the class type of the values
     * @return this wrapper instance for method chaining
     * @throws IllegalStateException    if the PropertyContainer is not editable
     * @throws IllegalArgumentException if the propertyType is not supported by PropertyContainer
     */
    public <T> DataCollectionItemWrapper setCurrentValues(T[] values, Class<T> propertyType) {
        if (values == null || values.length == 0) {
            return this;
        }

        // Enable batch mode to suppress intermediate notifications (thread-local)
        suppressNotifications.set(true);
        batchHasChanges.set(false);

        try {
            for (int i = 0; i < values.length; i++) {
                this.setCurrentValue(values[i], i + 1, propertyType);
            }
        } finally {
            // Always restore normal mode, even if an exception occurs
            suppressNotifications.set(false);

            // Notify listeners once if any changes occurred
            if (batchHasChanges.get()) {
                dataCollectionItem.notifyListeners();
                batchHasChanges.set(false);
            }
        }

        return this;
    }

    /**
     * Executes multiple property updates in batch mode with only a single listener notification at the end.
     * The wrapper instance is passed to the consumer, enabling fluent chaining from the factory method.
     *
     * <p>This method enables you to chain multiple property updates and have listeners notified only once
     * after all changes are complete, rather than after each individual change. This is useful when you need
     * to update several properties and want to minimize performance overhead from multiple notifications.</p>
     *
     * <p><strong>Thread-Safe:</strong> Each thread has its own batch state, so multiple threads can
     * safely execute batch operations simultaneously without interference.</p>
     *
     * <p><strong>Example Usage with Chaining:</strong></p>
     * <pre>{@code
     * // Chain directly from factory method
     * DataCollectionItemWrapper.of(item).executeBatch(w -> {
     *     w.setWIPDataValue("LotID", String.class)
     *      .setWIPDataValue("Operation", 2, String.class)
     *      .setCurrentValue(100, Integer.class)
     *      .setCurrentValue(200, 2, Integer.class)
     *      .setContainerProperty("CustomProp", 3.14, Double.class);
     * });
     * // All 5 property changes trigger only ONE listener notification at the end
     *
     * // Or with existing wrapper variable
     * wrapper.executeBatch(w -> {
     *     w.setWIPDataValue("LotID", String.class)
     *      .setCurrentValue(100, Integer.class);
     * });
     * }</pre>
     *
     * @param batchOperation the consumer that receives the wrapper and performs batch operations
     * @return this wrapper instance for method chaining
     */
    public DataCollectionItemWrapper executeBatch(Consumer<DataCollectionItemWrapper> batchOperation) {
        // Enable batch mode to suppress intermediate notifications (thread-local)
        suppressNotifications.set(true);
        batchHasChanges.set(false);

        try {
            // Execute the batch operation, passing 'this' wrapper to the consumer
            batchOperation.accept(this);
        } finally {
            // Always restore normal mode, even if an exception occurs
            suppressNotifications.set(false);

            // Notify listeners once if any changes occurred
            if (batchHasChanges.get()) {
                dataCollectionItem.notifyListeners();
                batchHasChanges.set(false);
            }
        }

        return this;
    }

    /**
     * Controls notification suppression for subsequent property changes.
     * Use {@link #notifyListeners()} to notify listeners of accumulated changes and re-enable notifications.
     *
     * <p>This is useful for custom batch operations where you want fine-grained control over when notifications occur.
     * Note: For most use cases, prefer {@link #executeBatch(Consumer)} which handles suppression and notification automatically.</p>
     *
     * <p><strong>Warning:</strong> If you disable suppression with {@code setSuppressNotifications(false)},
     * any pending changes will NOT be notified. Use {@link #notifyListeners()} instead to ensure
     * accumulated changes are properly notified before re-enabling notifications.</p>
     *
     * @param suppress true to suppress notifications, false to allow them (without notifying pending changes)
     * @return this wrapper instance for method chaining
     */
    public DataCollectionItemWrapper setSuppressNotifications(boolean suppress) {
        this.suppressNotifications.set(suppress);
        if (suppress) {
            this.batchHasChanges.set(false);
        }
        return this;
    }

    /**
     * Checks if notifications are currently suppressed for this thread.
     *
     * <p>This method returns the current suppression state for the calling thread.
     * Since suppression state is thread-local, different threads may have different values.</p>
     *
     * @return true if notifications are currently suppressed, false otherwise
     */
    public boolean isSuppressNotifications() {
        return this.suppressNotifications.get();
    }

    /**
     * Notifies listeners if any changes occurred while notifications were suppressed,
     * then re-enables notifications for subsequent property changes.
     *
     * <p>This method should be called after {@link #setSuppressNotifications(boolean)} and subsequent property updates
     * to notify listeners of the accumulated changes.</p>
     *
     * @return this wrapper instance for method chaining
     */
    public DataCollectionItemWrapper notifyListeners() {
        if (batchHasChanges.get()) {
            dataCollectionItem.notifyListeners();
            batchHasChanges.set(false);
        }
        this.suppressNotifications.set(false);
        return this;
    }

    /**
     * Returns the wrapped DataCollectionItem.
     *
     * @return the wrapped DataCollectionItem instance
     */
    public DataCollectionItem getDataCollectionItem() {
        return dataCollectionItem;
    }

}
