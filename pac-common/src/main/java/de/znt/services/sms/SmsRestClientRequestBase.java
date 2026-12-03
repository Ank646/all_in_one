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
package de.znt.services.sms;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.services.restclient.operation.RestClientRequestBase;
import de.znt.services.restclient.operation.RestClientResponseBase;
import tools.jackson.core.JacksonException;
import tools.jackson.core.json.JsonWriteFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Abstract base class for SMS REST client requests that provides JSON serialization support.
 * <p>
 * This class extends {@link RestClientRequestBase} and adds Jackson-based JSON serialization
 * capabilities specifically for SMS service operations. It uses a shared {@link ObjectMapper}
 * to convert request body objects to JSON strings for HTTP transmission.
 * </p>
 *
 * <h3>Type Parameters</h3>
 * <ul>
 *   <li><b>T</b> - The request body type (typically a Java record or POJO)</li>
 *   <li><b>K</b> - The response type that must extend {@link RestClientResponseBase}</li>
 * </ul>
 *
 * <h3>Usage Pattern</h3>
 * Subclasses should:
 * <ol>
 *   <li>Define a request body type with appropriate JSON annotations</li>
 *   <li>Define a response type extending {@link RestClientResponseBase}</li>
 *   <li>Implement {@link #getBody()} to return the body instance</li>
 *   <li>Set resource path and media type in constructor</li>
 * </ol>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * public class EntityRequest extends SmsRestClientRequestBase<EntityRequest.Body, EntityResponse> {
 *     public static final String RESOURCE_PATH = "/mes/do";
 *     private final Body body;
 *
 *     @JsonInclude(JsonInclude.Include.NON_EMPTY)
 *     public record Body(
 *         @JsonProperty("id") String entityId,
 *         @JsonProperty("type") String entityType
 *     ) {}
 *
 *     private EntityRequest(Body body) {
 *         setResourcePath(RESOURCE_PATH);
 *         setMediaType(MediaType.APPLICATION_JSON_TYPE);
 *         this.body = body;
 *     }
 *
 *     @Override
 *     protected Body getBody() {
 *         return body;
 *     }
 * }
 * }</pre>
 *
 * @param <T> the type of the request body
 * @param <K> the type of the response, must extend {@link RestClientResponseBase}
 *
 * @see RestClientRequestBase
 * @see RestClientResponseBase
 */
public abstract class SmsRestClientRequestBase<T, K extends RestClientResponseBase>
        extends RestClientRequestBase<K> {

    /**
     * Shared Jackson JsonMapper instance for JSON serialization.
     * <p>
     * This mapper is shared across all SMS request types for efficient serialization
     * and consistent JSON formatting. ObjectMapper is thread-safe for read operations
     * (serialization/deserialization).
     * </p>
     */
    protected static final JsonMapper JSON_MAPPER =
            JsonMapper.builder()
                    .configure(JsonWriteFeature.WRITE_NUMBERS_AS_STRINGS, true)
                    .build();

    /**
     * Returns the request body object to be serialized.
     * <p>
     * Subclasses must implement this method to provide the actual request body
     * that will be converted to JSON by {@link #getContent()}.
     * </p>
     *
     * @return the request body of type T
     */
    protected abstract T getBody();

    /**
     * Converts the request body to a JSON string representation.
     * <p>
     * This method retrieves the body via {@link #getBody()} and uses the shared
     * {@link #JSON_MAPPER} to convert it to a JSON string for HTTP transmission.
     * The conversion respects all Jackson annotations (e.g., {@code @JsonProperty},
     * {@code @JsonInclude}) defined on the body type.
     * </p>
     *
     * @return JSON string representation of the request body
     * @throws IllegalArgumentException if the body cannot be converted to JSON
     */
    @Override
    public String getContent() {
        T body = getBody();
        try {
            return JSON_MAPPER.writeValueAsString(body);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Failed to serialize request body to JSON", e);
        }
    }
}
