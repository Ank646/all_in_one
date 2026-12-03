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

package com.ti.pac.secs;

import de.znt.zsecs.composite.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Utility class for handling SECS (SEMI Equipment Communications Standard) data conversions
 * and extraction operations on types provided by de.znt.zsecs.composite.*
 * <p>
 * This class provides helper methods to extract and convert SECS item values to Java types,
 * with comprehensive error handling and logging. It supports all standard SECS data types
 * including ASCII, Binary, Boolean, and numeric types (signed/unsigned integers and floats).
 * </p>
 *
 * <h2>SECS Data Structure Overview:</h2>
 * <p>
 * SECS messages use hierarchical composite structures:
 * </p>
 * <ul>
 *   <li><strong>SecsComposite</strong> - Container with child elements (corresponds to List [L] in SECS notation)</li>
 *   <li><strong>SecsItem types</strong> - Leaf nodes containing actual data (ASCII, Integer, Float, Boolean, Binary)</li>
 * </ul>
 * <p>
 * Example: For S6F11 message with structure {@code L[3]}, calling {@code extract(rootList, String.class, 1)}
 * extracts the 2nd child element at index 1 (0-indexed) and converts it to a String.
 * </p>
 *
 * <h2>Key Methods:</h2>
 * <ul>
 *   <li>{@link #extract(SecsComponent, Function)} - Extract values using custom parser functions (complex extraction logic)</li>
 *   <li>{@link #extract(SecsComponent, Class, int...)} - Extract values by index path (simple direct access)</li>
 *   <li>{@link #getSecsItemValue(SecsComponent, Class)} - Convert SECS item to Java type</li>
 *   <li>{@link #getSecsItemValue(SecsComponent)} - Extract raw value or array from SECS item</li>
 *   <li>{@link #getSecsItemValueAsJsonNode(SecsComponent)} - Convert SECS item to JsonNode for JSON processing</li>
 *   <li>{@link #getSecsType(SecsComponent)} - Get SECS type notation string (e.g., "U4[3]", "A", "L")</li>
 * </ul>
 *
 * <h2>Usage Examples:</h2>
 * <pre>{@code
 * // Example 1: Simple index-based extraction
 * // Extract CEID from S6F11: rootList -> child[1] (2nd element)
 * String ceid = SecsUtil.extract(rootList, String.class, 1);
 *
 * // Example 2: Nested extraction with multiple indexes
 * // Extract child[2][0][1] as String
 * String value = SecsUtil.extract(rootList, String.class, 2, 0, 1);
 *
 * // Example 3: Extract as specific SECS type
 * SecsComposite reports = SecsUtil.extract(rootList, SecsComposite.class, 2);
 *
 * // Example 4: Complex extraction with custom parser (Groovy style)
 * String mapData = SecsUtil.extract(
 *     stripMapUploadReports,
 *     optional -> optional
 *         .map(it -> (SecsComposite)it.getChild(0))
 *         .map(it -> (SecsComposite)it.getChild(1))
 *         .map(it -> (SecsAsciiItem)it.getChild(0))
 *         .map(SecsAsciiItem::getString)
 * );
 *
 * // Example 5: Direct type conversion
 * String asciiValue = SecsUtil.getSecsItemValue(secsComponent, String.class);
 * Integer numericValue = SecsUtil.getSecsItemValue(secsComponent, Integer.class);
 * }</pre>
 *
 * <h2>Method Selection Guidelines:</h2>
 * <ul>
 *   <li><strong>Use {@code extract(component, Class, indexes...)}</strong> when:
 *     <ul>
 *       <li>You know the exact index path to the data</li>
 *       <li>The structure is fixed and predictable</li>
 *       <li>You want simple, readable code</li>
 *     </ul>
 *   </li>
 *   <li><strong>Use {@code extract(component, parserFunction)}</strong> when:
 *     <ul>
 *       <li>You need conditional logic or filtering</li>
 *       <li>You need to transform data during extraction</li>
 *       <li>The structure varies or requires validation</li>
 *     </ul>
 *   </li>
 * </ul>
 *
 * @author Adli Bazuli
 */
public class SecsUtil {

    public static final Logger LOG = LoggerFactory.getLogger(SecsUtil.class);

    /**
     * Internal ObjectMapper instance used for type conversions.
     * <p>
     * This mapper can be customized via {@link #configureObjectMapper(Consumer)} to adjust
     * serialization/deserialization behavior for specific use cases.
     * </p>
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * Configures the internal ObjectMapper used for SECS data type conversions.
     * <p>
     * This allows customization of the type conversion behavior, such as:
     * </p>
     * <ul>
     *   <li>Enabling/disabling specific features (e.g., FAIL_ON_UNKNOWN_PROPERTIES)</li>
     *   <li>Registering custom modules or deserializers</li>
     *   <li>Configuring date/time formatting</li>
     * </ul>
     *
     * <h3>Usage Example:</h3>
     * <pre>{@code
     * SecsUtil.configureObjectMapper(mapper -> {
     *     mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
     *     mapper.registerModule(new JavaTimeModule());
     * });
     * }</pre>
     *
     * <p>
     * <strong>Note:</strong> This configuration affects all subsequent type conversions
     * performed by this utility class. It should typically be called once during
     * application initialization.
     * </p>
     *
     * @param configurer a consumer that receives the ObjectMapper instance for configuration
     */
    public static void configureObjectMapper(Consumer<ObjectMapper> configurer) {
        configurer.accept(OBJECT_MAPPER);
    }

    /**
     * Extracts a value from a SECS component using a custom parser function.
     * <p>
     * This method wraps the SECS component in an Optional and applies the provided
     * parser function to extract the desired value. If the parser returns null or
     * throws an exception, a SecsDataException is thrown with appropriate error logging.
     * </p>
     *
     * @param <K>            the type of SECS component
     * @param <T>            the type of the extracted value
     * @param secsComponent  the SECS component to extract from (may be null)
     * @param parserFunction the function to extract the value from the component
     * @return the extracted value of type T
     * @throws SecsDataException if the parser function returns null or throws an exception
     */
    public static <K extends SecsComponent<?>,T> T extract(
            K secsComponent,
            Function<Optional<K>, Optional<T>> parserFunction)
            throws SecsDataException {
        try {
            Optional<K> optional = Optional.ofNullable(secsComponent);
            T result = parserFunction.apply(optional).orElse(null);
            if (result == null) {
                throw new SecsDataException("Function returned null");
            }
            return result;
        } catch (Exception e) {
            LOG.error("{}: {}", e.getClass().getName(), e.getMessage());
            throw new SecsDataException(e.getMessage(), e);
        }
    }

    /**
     * Extracts a value from a SECS composite structure using an index path.
     * <p>
     * This is the preferred method for simple, direct extraction when the data structure
     * is known and fixed. It recursively navigates through the SECS composite hierarchy
     * using the provided indexes and converts the final value to the specified type.
     * </p>
     *
     * <h3>How It Works:</h3>
     * <ol>
     *   <li>If no indexes provided, directly converts the component to type T</li>
     *   <li>For each index, retrieves the child at that index from the composite</li>
     *   <li>Recursively processes remaining indexes</li>
     *   <li>Converts the final child to the target type</li>
     * </ol>
     *
     * <h3>Usage Examples:</h3>
     * <pre>{@code
     * // Extract CEID from S6F11 rootList at index 1
     * String ceid = SecsUtil.extract(rootList, String.class, 1);
     *
     * // Extract nested value at path [2][0][1]
     * String stripId = SecsUtil.extract(rootList, String.class, 2, 0, 1);
     *
     * // Extract composite structure at index 2
     * SecsComposite reports = SecsUtil.extract(rootList, SecsComposite.class, 2);
     * }</pre>
     *
     * @param <K>           the type of SECS component
     * @param <T>           the target type for the extracted value
     * @param secsComponent the root SECS component to extract from
     * @param clazz         the target class for type conversion
     * @param indexes       varargs of indexes forming the path to the target value (0-based)
     * @return the extracted and converted value of type T
     * @throws SecsDataException if the component is not a composite, index is out of bounds,
     *                           or type conversion fails
     */
    public static <K extends SecsComponent<?>,T> T extract(K secsComponent, Class<T> clazz, int ...indexes)
            throws SecsDataException {
        if (indexes == null || indexes.length == 0) {
            return getSecsItemValue(secsComponent, clazz);
        }
        if (secsComponent instanceof SecsComposite composite) {
            var secsItem = composite.getChild(indexes[0]);
            var newIndexes = Arrays.copyOfRange(indexes, 1, indexes.length);
            return extract(secsItem, clazz, newIndexes);
        } else {
            throw new SecsDataException("SecsComponent is not a SecsComposite: " + secsComponent.getClass().getName());
        }
    }

    /**
     * Converts a SECS item value to the specified Java type.
     * <p>
     * This method handles all standard SECS data types and converts them to the requested
     * Java type using Jackson's ObjectMapper. Supported SECS types include:
     * </p>
     * <ul>
     *   <li>SecsAsciiItem - ASCII strings</li>
     *   <li>SecsU1Item, SecsU2Item, SecsU4Item, SecsU8Item - Unsigned integers (1, 2, 4, 8 bytes)</li>
     *   <li>SecsI1Item, SecsI2Item, SecsI4Item, SecsI8Item - Signed integers (1, 2, 4, 8 bytes)</li>
     *   <li>SecsF4Item, SecsF8Item - Floating point numbers (4, 8 bytes)</li>
     *   <li>SecsBoolean - Boolean values</li>
     *   <li>SecsBinary - Binary data (byte arrays)</li>
     * </ul>
     * <p>
     * <strong>Note:</strong> For numeric and boolean types, this method extracts the
     * first element (index 0) from the SECS item array. For multi-element arrays,
     * use the SECS item's native getter methods directly (e.g., {@code item.getInteger(index)}).
     * </p>
     *
     * @param <K>           the type of SECS component
     * @param <T>           the target Java type
     * @param secsComponent the SECS component containing the value to convert
     * @param clazz         the target class for conversion
     * @return the converted value of type T
     * @throws SecsDataException if the SECS item type is unsupported or conversion fails
     */
    public static <K extends SecsComponent<?>, T> T getSecsItemValue(K secsComponent, Class<T> clazz) throws SecsDataException {
        try {
            if (clazz.isAssignableFrom(secsComponent.getClass())) {
                @SuppressWarnings("unchecked")
                var value = (T) secsComponent;
                return value;
            }
            if (secsComponent instanceof SecsAsciiItem item) {
                return OBJECT_MAPPER.convertValue(item.getString(), clazz);
            }
            if (secsComponent instanceof SecsU1Item item) {
                return OBJECT_MAPPER.convertValue(item.getShort(0), clazz);
            }
            if (secsComponent instanceof SecsU2Item item) {
                return OBJECT_MAPPER.convertValue(item.getInteger(0), clazz);
            }
            if (secsComponent instanceof SecsU4Item item) {
                return OBJECT_MAPPER.convertValue(item.getLong(0), clazz);
            }
            if (secsComponent instanceof SecsU8Item item) {
                return OBJECT_MAPPER.convertValue(item.getBigInteger(0), clazz);
            }
            if (secsComponent instanceof SecsI1Item item) {
                return OBJECT_MAPPER.convertValue(item.getByte(0), clazz);
            }
            if (secsComponent instanceof SecsI2Item item) {
                return OBJECT_MAPPER.convertValue(item.getShort(0), clazz);
            }
            if (secsComponent instanceof SecsI4Item item) {
                return OBJECT_MAPPER.convertValue(item.getInteger(0), clazz);
            }
            if (secsComponent instanceof SecsI8Item item) {
                return OBJECT_MAPPER.convertValue(item.getLong(0), clazz);
            }
            if (secsComponent instanceof SecsF4Item item) {
                return OBJECT_MAPPER.convertValue(item.getFloat(0), clazz);
            }
            if (secsComponent instanceof SecsF8Item item) {
                return OBJECT_MAPPER.convertValue(item.getDouble(0), clazz);
            }
            if (secsComponent instanceof SecsBoolean item) {
                return OBJECT_MAPPER.convertValue(item.getBoolean(0), clazz);
            }
            if (secsComponent instanceof SecsBinary item) {
                return OBJECT_MAPPER.convertValue(item.getBytes(), clazz);
            }
            throw new SecsDataException("Unsupported SECS item type: " + secsComponent.getClass().getName());
        } catch (Exception e) {
            LOG.error("{} : Failed to convert SECS item value: {}", e.getClass().getName(), e.getMessage());
            throw new SecsDataException("Conversion error: " + e.getMessage(), e);
        }
    }

    /**
     * Extracts raw value or values array from a SECS component without type conversion.
     * <p>
     * This method returns the native Java type for the SECS item, automatically handling
     * both single values and arrays. Unlike {@link #getSecsItemValue(SecsComponent, Class)},
     * this method does not perform type conversion - it returns the data in its natural form.
     * </p>
     *
     * <h3>Return Types by SECS Type:</h3>
     * <ul>
     *   <li><strong>SecsAsciiItem</strong> - Returns {@code String} (never an array)</li>
     *   <li><strong>SecsU1Item</strong> - Returns {@code Short} (single) or {@code short[]} (array)</li>
     *   <li><strong>SecsU2Item</strong> - Returns {@code Integer} (single) or {@code int[]} (array)</li>
     *   <li><strong>SecsU4Item</strong> - Returns {@code Long} (single) or {@code long[]} (array)</li>
     *   <li><strong>SecsU8Item</strong> - Returns {@code BigInteger} (single) or {@code BigInteger[]} (array)</li>
     *   <li><strong>SecsI1Item</strong> - Returns {@code Byte} (single) or {@code byte[]} (array)</li>
     *   <li><strong>SecsI2Item</strong> - Returns {@code Short} (single) or {@code short[]} (array)</li>
     *   <li><strong>SecsI4Item</strong> - Returns {@code Integer} (single) or {@code int[]} (array)</li>
     *   <li><strong>SecsI8Item</strong> - Returns {@code Long} (single) or {@code long[]} (array)</li>
     *   <li><strong>SecsF4Item</strong> - Returns {@code Float} (single) or {@code float[]} (array)</li>
     *   <li><strong>SecsF8Item</strong> - Returns {@code Double} (single) or {@code double[]} (array)</li>
     *   <li><strong>SecsBoolean</strong> - Returns {@code Boolean} (single) or {@code boolean[]} (array)</li>
     *   <li><strong>SecsBinary</strong> - Returns {@code Byte} (single) or {@code byte[]} (array)</li>
     * </ul>
     *
     * <h3>Array Handling:</h3>
     * <p>
     * The method inspects the SECS item's value list size:
     * </p>
     * <ul>
     *   <li>Size = 0: Returns {@code null}</li>
     *   <li>Size = 1: Returns single value (e.g., {@code Integer}, {@code Float})</li>
     *   <li>Size &gt; 1: Returns primitive array (e.g., {@code int[]}, {@code float[]})</li>
     * </ul>
     *
     * <h3>Usage Examples:</h3>
     * <pre>{@code
     * // Example 1: Single value extraction
     * SecsU4Item singleValue = new SecsU4Item(42L);
     * Object result = SecsUtil.getSecsItemValue(singleValue);
     * // Returns: 42L (Long)
     *
     * // Example 2: Array value extraction
     * SecsU4Item arrayValue = new SecsU4Item(10L, 20L, 30L);
     * Object result = SecsUtil.getSecsItemValue(arrayValue);
     * // Returns: long[] {10, 20, 30}
     *
     * // Example 3: ASCII string (always single value)
     * SecsAsciiItem asciiValue = new SecsAsciiItem("EQUIPMENT_ID");
     * Object result = SecsUtil.getSecsItemValue(asciiValue);
     * // Returns: "EQUIPMENT_ID" (String)
     *
     * // Example 4: Processing dynamic data
     * SecsComponent<?> unknownItem = getMessage().getChild(0);
     * Object rawValue = SecsUtil.getSecsItemValue(unknownItem);
     * if (rawValue instanceof int[]) {
     *     int[] values = (int[]) rawValue;
     *     // Process array
     * } else if (rawValue instanceof Integer) {
     *     Integer value = (Integer) rawValue;
     *     // Process single value
     * }
     * }</pre>
     *
     * <h3>When to Use This Method:</h3>
     * <ul>
     *   <li>When you need the raw value without type conversion</li>
     *   <li>When handling dynamic SECS structures where types aren't known in advance</li>
     *   <li>When you need to preserve the exact numeric precision (no conversions)</li>
     *   <li>When building JSON or other structured representations of SECS data</li>
     * </ul>
     *
     * @param <K>           the type of SECS component
     * @param secsComponent the SECS component to extract value from
     * @return the raw value as its native Java type (single value or primitive array), or {@code null} if empty
     * @throws SecsDataException if the SECS item type is unsupported or value extraction fails
     * @see #getSecsItemValue(SecsComponent, Class) for type-converted extraction
     * @see #getSecsItemValueAsJsonNode(SecsComponent) for JSON representation
     */
    public static <K extends SecsComponent<?>> Object getSecsItemValue(K secsComponent) throws SecsDataException {
        try {
            if (secsComponent instanceof SecsAsciiItem item) {
                return item.getString();
            }
            int size = secsComponent.getValueList().size();
            if (size == 0) {
                return null;
            } else if (size == 1) {
                return secsComponent.getValueList().get(0);
            } else {
                if (secsComponent instanceof SecsU1Item item) {
                    short[] values = new short[size];
                    for (int i = 0; i < size; i++) {
                        short value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsU2Item item) {
                    int[] values = new int[size];
                    for (int i = 0; i < size; i++) {
                        int value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsU4Item item) {
                    long[] values = new long[size];
                    for (int i = 0; i < size; i++) {
                        long value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsU8Item item) {
                    BigInteger[] values = new BigInteger[size];
                    for (int i = 0; i < size; i++) {
                        BigInteger value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsI1Item item) {
                    byte[] values = new byte[size];
                    for (int i = 0; i < size; i++) {
                        byte value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsI2Item item) {
                    short[] values = new short[size];
                    for (int i = 0; i < size; i++) {
                        short value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsI4Item item) {
                    int[] values = new int[size];
                    for (int i = 0; i < size; i++) {
                        int value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsI8Item item) {
                    long[] values = new long[size];
                    for (int i = 0; i < size; i++) {
                        long value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsF4Item item) {
                    float[] values = new float[size];
                    for (int i = 0; i < size; i++) {
                        float value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsF8Item item) {
                    double[] values = new double[size];
                    for (int i = 0; i < size; i++) {
                        double value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsBoolean item) {
                    boolean[] values = new boolean[size];
                    for (int i = 0; i < size; i++) {
                        boolean value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                } else if (secsComponent instanceof SecsBinary item) {
                    byte[] values = new byte[size];
                    for (int i = 0; i < size; i++) {
                        byte value = item.getValueList().get(i);
                        values[i] = value;
                    }
                    return values;
                }
            }
            throw new SecsDataException("Unsupported SECS item type: " + secsComponent.getClass().getName());
        } catch (Exception e) {
            LOG.error("{} : Failed to convert SECS item value: {}", e.getClass().getName(), e.getMessage());
            throw new SecsDataException("Conversion error: " + e.getMessage(), e);
        }
    }

    /**
     * Converts a SECS component value to a Jackson JsonNode for JSON processing.
     * <p>
     * This method combines {@link #getSecsItemValue(SecsComponent)} with Jackson's
     * type conversion to produce a JsonNode representation. This is useful when:
     * </p>
     * <ul>
     *   <li>Building JSON messages or Kafka events from SECS data</li>
     *   <li>Serializing SECS structures to JSON format</li>
     *   <li>Integrating with REST APIs or message queues that expect JSON</li>
     *   <li>Creating structured logs with SECS data</li>
     * </ul>
     *
     * <h3>JsonNode Type Mapping:</h3>
     * <table border="1">
     *   <tr>
     *     <th>SECS Type</th>
     *     <th>Java Type</th>
     *     <th>JsonNode Type</th>
     *   </tr>
     *   <tr>
     *     <td>ASCII (A)</td>
     *     <td>String</td>
     *     <td>TextNode</td>
     *   </tr>
     *   <tr>
     *     <td>Integer (I1-I8, U1-U4)</td>
     *     <td>Integer/Long</td>
     *     <td>IntNode/LongNode</td>
     *   </tr>
     *   <tr>
     *     <td>U8</td>
     *     <td>BigInteger</td>
     *     <td>BigIntegerNode</td>
     *   </tr>
     *   <tr>
     *     <td>Float (F4, F8)</td>
     *     <td>Float/Double</td>
     *     <td>FloatNode/DoubleNode</td>
     *   </tr>
     *   <tr>
     *     <td>Boolean</td>
     *     <td>Boolean</td>
     *     <td>BooleanNode</td>
     *   </tr>
     *   <tr>
     *     <td>Arrays</td>
     *     <td>primitive[]</td>
     *     <td>ArrayNode</td>
     *   </tr>
     *   <tr>
     *     <td>Binary (B)</td>
     *     <td>byte[]</td>
     *     <td>BinaryNode</td>
     *   </tr>
     * </table>
     *
     * <h3>Usage Examples:</h3>
     * <pre>{@code
     * // Example 1: Convert single value to JsonNode
     * SecsU4Item ceid = new SecsU4Item(1001L);
     * JsonNode ceidNode = SecsUtil.getSecsItemValueAsJsonNode(ceid);
     * // Returns: IntNode(1001)
     *
     * // Example 2: Convert array to JsonNode
     * SecsI4Item temperatures = new SecsI4Item(25, 26, 24, 27);
     * JsonNode tempNode = SecsUtil.getSecsItemValueAsJsonNode(temperatures);
     * // Returns: ArrayNode([25, 26, 24, 27])
     *
     * // Example 3: Building JSON structure for Kafka
     * ObjectNode kafkaMessage = new ObjectNode(JsonNodeFactory.instance);
     * kafkaMessage.put("equipmentId", "EQP-001");
     * kafkaMessage.set("ceid", SecsUtil.getSecsItemValueAsJsonNode(ceidItem));
     * kafkaMessage.set("reportData", SecsUtil.getSecsItemValueAsJsonNode(dataItem));
     * String json = kafkaMessage.toString();
     *
     * // Example 4: Processing nested SECS structures
     * SecsComposite reports = getReports();
     * ObjectNode reportObj = new ObjectNode(JsonNodeFactory.instance);
     * for (int i = 0; i < reports.getChildCount(); i++) {
     *     SecsComponent<?> item = reports.getChild(i);
     *     String fieldName = "field" + i;
     *     reportObj.set(fieldName, SecsUtil.getSecsItemValueAsJsonNode(item));
     * }
     * }</pre>
     *
     * <h3>Integration with Kafka/JSON APIs:</h3>
     * <pre>{@code
     * // Building a complete Kafka event message
     * public JsonNode buildKafkaEvent(SecsComposite secsData) {
     *     ObjectNode event = new ObjectNode(JsonNodeFactory.instance);
     *
     *     event.put("messageType", "CollectionEvent");
     *     event.put("timestamp", System.currentTimeMillis());
     *
     *     // Extract SECS data as JsonNodes
     *     event.set("ceid", SecsUtil.getSecsItemValueAsJsonNode(
     *         secsData.getChild(0)));
     *     event.set("reports", SecsUtil.getSecsItemValueAsJsonNode(
     *         secsData.getChild(1)));
     *
     *     return event;
     * }
     * }</pre>
     *
     * @param <K>           the type of SECS component
     * @param secsComponent the SECS component to convert
     * @return a JsonNode representing the SECS value (TextNode, NumberNode, ArrayNode, etc.)
     * @throws SecsDataException if the SECS item type is unsupported or conversion fails
     * @see #getSecsItemValue(SecsComponent) for raw value extraction
     */
    public static <K extends SecsComponent<?>> JsonNode getSecsItemValueAsJsonNode(K secsComponent) throws SecsDataException {
        Object value = getSecsItemValue(secsComponent);
        return OBJECT_MAPPER.convertValue(value, JsonNode.class);
    }

    /**
     * Returns the SECS-II type notation string for a given SECS component.
     * <p>
     * This method identifies the SECS data type and returns its standard notation
     * as defined in the SEMI E5 SECS-II standard. For array types (value list size &gt; 1),
     * the notation includes the array size in brackets.
     * </p>
     *
     * <h3>SECS-II Type Notations:</h3>
     * <table border="1">
     *   <tr>
     *     <th>SECS Component</th>
     *     <th>Type Notation</th>
     *     <th>Description</th>
     *     <th>Example</th>
     *   </tr>
     *   <tr>
     *     <td>SecsAsciiItem</td>
     *     <td>A</td>
     *     <td>ASCII string</td>
     *     <td>A</td>
     *   </tr>
     *   <tr>
     *     <td>SecsBinary</td>
     *     <td>B</td>
     *     <td>Binary data</td>
     *     <td>B[16]</td>
     *   </tr>
     *   <tr>
     *     <td>SecsBoolean</td>
     *     <td>Boolean</td>
     *     <td>Boolean value</td>
     *     <td>Boolean[4]</td>
     *   </tr>
     *   <tr>
     *     <td>SecsU1Item</td>
     *     <td>U1</td>
     *     <td>Unsigned 1-byte integer (0-255)</td>
     *     <td>U1[3]</td>
     *   </tr>
     *   <tr>
     *     <td>SecsU2Item</td>
     *     <td>U2</td>
     *     <td>Unsigned 2-byte integer (0-65535)</td>
     *     <td>U2</td>
     *   </tr>
     *   <tr>
     *     <td>SecsU4Item</td>
     *     <td>U4</td>
     *     <td>Unsigned 4-byte integer</td>
     *     <td>U4</td>
     *   </tr>
     *   <tr>
     *     <td>SecsU8Item</td>
     *     <td>U8</td>
     *     <td>Unsigned 8-byte integer</td>
     *     <td>U8[2]</td>
     *   </tr>
     *   <tr>
     *     <td>SecsI1Item</td>
     *     <td>I1</td>
     *     <td>Signed 1-byte integer (-128 to 127)</td>
     *     <td>I1</td>
     *   </tr>
     *   <tr>
     *     <td>SecsI2Item</td>
     *     <td>I2</td>
     *     <td>Signed 2-byte integer</td>
     *     <td>I2[8]</td>
     *   </tr>
     *   <tr>
     *     <td>SecsI4Item</td>
     *     <td>I4</td>
     *     <td>Signed 4-byte integer</td>
     *     <td>I4</td>
     *   </tr>
     *   <tr>
     *     <td>SecsI8Item</td>
     *     <td>I8</td>
     *     <td>Signed 8-byte integer</td>
     *     <td>I8[5]</td>
     *   </tr>
     *   <tr>
     *     <td>SecsF4Item</td>
     *     <td>F4</td>
     *     <td>4-byte floating point</td>
     *     <td>F4</td>
     *   </tr>
     *   <tr>
     *     <td>SecsF8Item</td>
     *     <td>F8</td>
     *     <td>8-byte floating point</td>
     *     <td>F8[10]</td>
     *   </tr>
     *   <tr>
     *     <td>SecsComposite</td>
     *     <td>L</td>
     *     <td>List (composite structure)</td>
     *     <td>L</td>
     *   </tr>
     * </table>
     *
     * <h3>Array Notation:</h3>
     * <p>
     * When a SECS item contains multiple values (value list size &gt; 1), the notation
     * includes the array size in brackets. For example:
     * </p>
     * <ul>
     *   <li>{@code U4[3]} - U4 array with 3 elements</li>
     *   <li>{@code I2[8]} - I2 array with 8 elements</li>
     *   <li>{@code F8[10]} - F8 array with 10 elements</li>
     *   <li>{@code U2} - Single U2 value (no brackets)</li>
     * </ul>
     *
     * <h3>Usage Examples:</h3>
     * <pre>{@code
     * // Example 1: Single value types
     * SecsU4Item ceid = new SecsU4Item(1001L);
     * String type = SecsUtil.getSecsType(ceid);
     * // Returns: "U4"
     *
     * // Example 2: Array types
     * SecsI4Item temperatures = new SecsI4Item(25, 26, 24, 27, 28);
     * String type = SecsUtil.getSecsType(temperatures);
     * // Returns: "I4[5]"
     *
     * // Example 3: ASCII string
     * SecsAsciiItem equipId = new SecsAsciiItem("EQP-001");
     * String type = SecsUtil.getSecsType(equipId);
     * // Returns: "A"
     *
     * // Example 4: List/Composite
     * SecsComposite reportList = new SecsComposite();
     * String type = SecsUtil.getSecsType(reportList);
     * // Returns: "L"
     *
     * // Example 5: Building SECS structure metadata
     * public void logSecsStructure(SecsComponent<?> component) {
     *     String type = SecsUtil.getSecsType(component);
     *     System.out.println("Type: " + type);
     *
     *     if (component instanceof SecsComposite composite) {
     *         for (int i = 0; i < composite.getChildCount(); i++) {
     *             SecsComponent<?> child = composite.getChild(i);
     *             System.out.println("  [" + i + "] " + SecsUtil.getSecsType(child));
     *         }
     *     }
     * }
     * }</pre>
     *
     * <h3>Use Cases:</h3>
     * <ul>
     *   <li>Logging and debugging SECS message structures</li>
     *   <li>Validating SECS data types in message processing</li>
     *   <li>Building SECS message documentation or schemas</li>
     *   <li>Creating Kafka event metadata with SECS type information</li>
     *   <li>Generating human-readable SECS message descriptions</li>
     * </ul>
     *
     * @param secsComponent the SECS component to identify
     * @return SECS-II type notation string (e.g., "U4", "I2[8]", "A", "L")
     *         or empty string if type cannot be determined
     * @see <a href="https://www.semi.org/en/products-services/standards/semi-e5">SEMI E5 SECS-II Standard</a>
     */
    public static String getSecsType(SecsComponent<?> secsComponent) {
        String type = "";
        if (secsComponent instanceof SecsAsciiItem) {
            type = "A";
        } else if (secsComponent instanceof SecsBinary) {
            type = "B";
        } else if (secsComponent instanceof SecsBoolean) {
            type = "Boolean";
        } else if (secsComponent instanceof SecsU1Item) {
            type = "U1";
        } else if (secsComponent instanceof SecsU2Item) {
            type = "U2";
        } else if (secsComponent instanceof SecsU4Item) {
            type = "U4";
        } else if (secsComponent instanceof SecsU8Item) {
            type = "U8";
        } else if (secsComponent instanceof SecsI1Item) {
            type = "I1";
        } else if (secsComponent instanceof SecsI2Item) {
            type = "I2";
        } else if (secsComponent instanceof SecsI4Item) {
            type = "I4";
        } else if (secsComponent instanceof SecsI8Item) {
            type = "I8";
        } else if (secsComponent instanceof SecsF4Item) {
            type = "F4";
        } else if (secsComponent instanceof SecsF8Item) {
            type = "F8";
        } else if (secsComponent instanceof SecsComposite) {
            type = "L";
        }

        if (secsComponent.getValueList().size() > 1) {
            type += "[" + secsComponent.getValueList().size() + "]";
        }

        return type;
    }



}
