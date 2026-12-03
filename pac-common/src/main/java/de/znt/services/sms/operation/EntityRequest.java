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
package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import de.znt.services.sms.SmsRestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

/**
 * SMS REST client request for entity operations.
 * <p>
 * This request class is used to perform entity operations in the SMS (Semiconductor Manufacturing System).
 * It supports setting entity state, operator information, and up to five custom comment fields.
 * </p>
 *
 * <h3>Usage</h3>
 * Use the fluent builder API to construct requests:
 * <pre>{@code
 * EntityRequest request = EntityRequest.builder()
 *     .entityId("LOT12345")
 *     .entityType("LOT")
 *     .state("ACTIVE")
 *     .operator("OPERATOR001")
 *     .comment1("First comment")
 *     .facility("FAB1")
 *     .sitecode("SITE01")
 *     .build();
 * }</pre>
 *
 * @see EntityResponse
 * @see SmsRestClientRequestBase
 */
public class EntityRequest extends SmsRestClientRequestBase<EntityRequest.Body, EntityResponse> {
    private static final Log _logger = LogFactory.getLog(EntityRequest.class);

    /**
     * The SMS API resource path for entity operations.
     */
    public static final String RESOURCE_PATH = "/mes/do";

    /**
     * The request body for entity operations.
     * <p>
     * This record encapsulates all the data required for an SMS entity operation.
     * Fields are serialized to JSON with custom property names as specified by
     * {@link JsonProperty} annotations. Empty fields are excluded from the JSON
     * output due to {@link JsonInclude} configuration.
     * </p>
     *
     * @param entityId   the unique identifier of the entity (serialized as "id")
     * @param entityType the type of the entity, e.g., "720" for equipment (serialized as "type")
     * @param state      the state of the entity
     * @param operator   the operator performing the operation (serialized as "opr")
     * @param comment1   first custom comment field (serialized as "com.1")
     * @param comment2   second custom comment field (serialized as "com.2")
     * @param comment3   third custom comment field (serialized as "com.3")
     * @param comment4   fourth custom comment field (serialized as "com.4")
     * @param comment5   fifth custom comment field (serialized as "com.5")
     * @param facility   the facility code (serialized as "FACILITY")
     * @param sitecode   the site code (serialized as "SITECODE")
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public record Body(
            @JsonProperty("do")
            String action,
            @JsonProperty("id")
            String entityId,
            @JsonProperty("type")
            String entityType,
            String state,
            @JsonProperty("opr")
            String operator,
            @JsonProperty("com.1")
            String comment1,
            @JsonProperty("com.2")
            String comment2,
            @JsonProperty("com.3")
            String comment3,
            @JsonProperty("com.4")
            String comment4,
            @JsonProperty("com.5")
            String comment5,
            @JsonProperty("FACILITY")
            String facility,
            @JsonProperty("SITECODE")
            String sitecode
    ) {
    }

    /**
     * Builder class for constructing {@link EntityRequest} instances using a fluent API.
     * <p>
     * This builder provides a convenient way to construct entity requests with
     * optional fields. All fields are optional and can be set in any order.
     * </p>
     *
     * <h3>Example Usage</h3>
     * <pre>{@code
     * EntityRequest request = EntityRequest.builder()
     *     .entityId("LOT12345")
     *     .entityType("LOT")
     *     .state("ACTIVE")
     *     .operator("OPERATOR001")
     *     .comment1("Processing started")
     *     .facility("FAB1")
     *     .build();
     * }</pre>
     *
     * @see EntityRequest#builder()
     */
    public static class Builder {
        private String entityId;
        private String entityType;
        private String state;
        private String operator;
        private String comment1;
        private String comment2;
        private String comment3;
        private String comment4;
        private String comment5;
        private String facility;
        private String sitecode;

        /**
         * Sets the entity ID.
         *
         * @param entityId the unique identifier of the entity
         * @return this builder instance for method chaining
         */
        public Builder entityId(String entityId) {
            this.entityId = entityId;
            return this;
        }

        /**
         * Sets the entity type.
         *
         * @param entityType the type of the entity (e.g., "LOT", "WAFER")
         * @return this builder instance for method chaining
         */
        public Builder entityType(String entityType) {
            this.entityType = entityType;
            return this;
        }

        /**
         * Sets the entity state.
         *
         * @param state the state of the entity
         * @return this builder instance for method chaining
         */
        public Builder state(String state) {
            this.state = state;
            return this;
        }

        /**
         * Sets the operator.
         *
         * @param operator the operator performing the operation
         * @return this builder instance for method chaining
         */
        public Builder operator(String operator) {
            this.operator = operator;
            return this;
        }

        /**
         * Sets the first comment field.
         *
         * @param comment1 the first custom comment
         * @return this builder instance for method chaining
         */
        public Builder comment1(String comment1) {
            this.comment1 = comment1;
            return this;
        }

        /**
         * Sets the second comment field.
         *
         * @param comment2 the second custom comment
         * @return this builder instance for method chaining
         */
        public Builder comment2(String comment2) {
            this.comment2 = comment2;
            return this;
        }

        /**
         * Sets the third comment field.
         *
         * @param comment3 the third custom comment
         * @return this builder instance for method chaining
         */
        public Builder comment3(String comment3) {
            this.comment3 = comment3;
            return this;
        }

        /**
         * Sets the fourth comment field.
         *
         * @param comment4 the fourth custom comment
         * @return this builder instance for method chaining
         */
        public Builder comment4(String comment4) {
            this.comment4 = comment4;
            return this;
        }

        /**
         * Sets the fifth comment field.
         *
         * @param comment5 the fifth custom comment
         * @return this builder instance for method chaining
         */
        public Builder comment5(String comment5) {
            this.comment5 = comment5;
            return this;
        }

        /**
         * Sets the facility code.
         *
         * @param facility the facility code
         * @return this builder instance for method chaining
         */
        public Builder facility(String facility) {
            this.facility = facility;
            return this;
        }

        /**
         * Sets the site code.
         *
         * @param sitecode the site code
         * @return this builder instance for method chaining
         */
        public Builder sitecode(String sitecode) {
            this.sitecode = sitecode;
            return this;
        }

        /**
         * Builds and returns a new {@link EntityRequest} instance.
         * <p>
         * Constructs the request body with all configured fields and creates
         * a new EntityRequest configured for JSON transmission to the SMS API.
         * </p>
         *
         * @return a new configured EntityRequest instance
         */
        public EntityRequest build() {
            Body body = new Body(
                    "entity",
                entityId,
                entityType,
                state,
                operator,
                comment1,
                comment2,
                comment3,
                comment4,
                comment5,
                facility,
                sitecode
            );
            return new EntityRequest(body);
        }
    }

    /**
     * The request body containing all entity operation data.
     */
    private final EntityRequest.Body body;

    /**
     * Returns the request body to be serialized.
     *
     * @return the entity request body
     */
    @Override
    protected EntityRequest.Body getBody() {
        return body;
    }

    /**
     * Private constructor used by {@link Builder}.
     * <p>
     * Initializes the request with the specified body, sets the resource path
     * to {@link #RESOURCE_PATH}, and configures the media type to JSON.
     * </p>
     *
     * @param body the request body containing entity operation data
     */
    private EntityRequest(Body body) {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
        this.body = body;
    }

    /**
     * Creates a new builder for constructing {@link EntityRequest} instances.
     * <p>
     * This is the recommended way to create EntityRequest instances. Use the
     * returned builder to set the desired fields and call {@link Builder#build()}
     * to construct the request.
     * </p>
     *
     * @return a new Builder instance
     * @see Builder
     */
    public static Builder builder() {
        return new Builder();
    }

}
