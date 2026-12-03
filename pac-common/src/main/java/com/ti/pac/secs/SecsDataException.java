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

/**
 * Exception thrown when SECS data extraction, parsing, or conversion operations fail.
 * <p>
 * This checked exception is used throughout the SECS utility classes to indicate errors
 * during SECS message processing, including structure validation, data extraction,
 * and type conversion operations.
 * </p>
 *
 * <h2>Common Scenarios:</h2>
 * <ul>
 *   <li><strong>Structure Errors:</strong> SECS message structure doesn't match expected format
 *     <ul>
 *       <li>Component is not a SecsComposite when composite is expected</li>
 *       <li>Index out of bounds when navigating composite hierarchy</li>
 *       <li>Missing required child elements</li>
 *     </ul>
 *   </li>
 *   <li><strong>Type Conversion Errors:</strong> Unable to convert SECS item to target Java type
 *     <ul>
 *       <li>Unsupported SECS item type</li>
 *       <li>Invalid type conversion (e.g., non-numeric string to Integer)</li>
 *       <li>Null or empty values when non-null expected</li>
 *     </ul>
 *   </li>
 *   <li><strong>Parser Function Errors:</strong> Custom parser function returns null or throws exception
 *     <ul>
 *       <li>Filter operations return empty Optional</li>
 *       <li>Map operations encounter null values</li>
 *       <li>Runtime exceptions in lambda expressions</li>
 *     </ul>
 *   </li>
 * </ul>
 *
 * <h2>Usage Examples:</h2>
 * <pre>{@code
 * // Example 1: Catching extraction errors
 * try {
 *     String ceid = SecsUtil.extract(rootList, String.class, 1);
 *     processEvent(ceid);
 * } catch (SecsDataException e) {
 *     logger.error("Failed to extract CEID from S6F11: " + e.getMessage());
 *     return BAD_ACK;
 * }
 *
 * // Example 2: Handling structure validation errors
 * try {
 *     SecsComposite reports = SecsUtil.extract(rootList, SecsComposite.class, 2);
 *     if (reports.getSize() < 3) {
 *         throw new SecsDataException("Expected at least 3 reports, found: " + reports.getSize());
 *     }
 * } catch (SecsDataException e) {
 *     logger.error("Invalid S6F11 structure: " + e.getMessage());
 *     return BAD_ACK;
 * }
 *
 * // Example 3: Wrapping parser errors with context
 * try {
 *     String stripId = SecsUtil.extract(reports, optional ->
 *         optional.map(it -> (SecsComposite)it.getChild(1))
 *                 .map(it -> (SecsAsciiItem)it.getChild(0))
 *                 .map(SecsAsciiItem::getString)
 *                 .filter(id -> !id.isBlank())
 *     );
 * } catch (SecsDataException e) {
 *     throw new SecsDataException("Unable to extract strip ID: " + e.getMessage(), e);
 * }
 * }</pre>
 *
 * <h2>Error Handling Best Practices:</h2>
 * <ul>
 *   <li><strong>Log with context:</strong> Include message type, operation, and relevant data in error logs</li>
 *   <li><strong>Return appropriate ACKs:</strong> Return BAD_ACK to equipment when message processing fails</li>
 *   <li><strong>Preserve stack traces:</strong> Use the chained constructor to preserve original exception context</li>
 *   <li><strong>Fail fast:</strong> Don't continue processing after extraction errors - return immediately</li>
 *   <li><strong>User notifications:</strong> Log critical errors to UI logger (MessageManager) for operator visibility</li>
 * </ul>
 *
 * <h2>Related Classes:</h2>
 * <ul>
 *   <li>{@link SecsUtil} - Throws this exception for data extraction and conversion failures</li>
 * </ul>
 *
 * @author Adli Bazuli
 * @see SecsUtil#extract(de.znt.zsecs.composite.SecsComponent, Class, int...)
 * @see SecsUtil#extract(de.znt.zsecs.composite.SecsComponent, java.util.function.Function)
 * @see SecsUtil#getSecsItemValue(de.znt.zsecs.composite.SecsComponent, Class)
 */
public class SecsDataException extends Exception {

    /**
     * Constructs a new SecsDataException with the specified error message.
     * <p>
     * Use this constructor when the exception is not caused by another exception,
     * such as validation errors or null value checks.
     * </p>
     *
     * @param message the detail message describing the error condition
     *
     * @see #SecsDataException(String, Exception)
     */
    public SecsDataException(String message) {
        super(message);
    }

    /**
     * Constructs a new SecsDataException with the specified error message and cause.
     * <p>
     * Use this constructor to wrap lower-level exceptions while adding contextual
     * information. This preserves the complete stack trace for debugging.
     * </p>
     *
     * <h3>Example:</h3>
     * <pre>{@code
     * try {
     *     // ... extraction logic ...
     * } catch (ClassCastException | IndexOutOfBoundsException e) {
     *     throw new SecsDataException("Failed to extract strip ID from reports[1][1][0]", e);
     * }
     * }</pre>
     *
     * @param message the detail message describing the error condition
     * @param e       the underlying exception that caused this error
     *
     * @see #SecsDataException(String)
     */
    public SecsDataException(String message, Exception e) {
        super(message, e);
    }

}
