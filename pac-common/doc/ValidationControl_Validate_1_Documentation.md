# ValidationControl_Validate_1.groovy Technical Documentation

## Overview

**Class Name:** `ValidationControl_Validate_1`
**Package:** `sfc_bridge.ValidationControl_Validate`
**Purpose:** Executes validation control validation functions by communicating with a REST API endpoint

## Description

ValidationControl_Validate_1 is a Groovy Data Extraction Object (DEO) designed to validate configuration parameters and send validation requests to a REST service. The class orchestrates the collection of production data and triggers validation operations through an HTTP POST call.

## Class Dependencies

### Imports
- `org.apache.commons.logging.*` - Apache Commons Logging framework
- `de.znt.pac.deo.annotations.*` - PAC DEO annotation framework
- `de.znt.services.restclient.TiRestClientService` - REST client service for HTTP communication
- `groovy.json.JsonOutput` - JSON serialization utility

## Bindings

The class uses DEO bindings to receive data from the framework. All bindings use the `@DeoBinding` annotation:

| Binding ID | Type | Description |
|-----------|------|-------------|
| **Logger** | `Log` | Apache Commons Logger instance for logging validation operations |
| **Lots** | `List<String>` | List of lot identifiers to be validated. Defaults to ["LOT001", "LOT002", "LOT003"] if not provided |
| **LogPoint** | `String` | Identifier for the log point where validation occurs |
| **Operation** | `String` | Operation identifier or name |
| **Opn** | `String` | Additional operation parameter (imported but currently unused) |
| **Tool** | `String` | Tool identifier used in the operation |
| **OperatorId** | `String` | ID of the operator performing the validation |
| **RtdArea** | `String` | Real-time data area identifier (imported but currently unused in payload) |
| **Scope** | `String` | Scope of the validation operation |
| **RestService** | `TiRestClientService` | REST client service for making HTTP requests |

## Methods

### validateConfiguration()

**Annotation:** `@DeoExecute()`
**Access Modifier:** `public`
**Return Type:** `void`
**Parameters:** None

#### Description
Executes the validation workflow by building a JSON payload with validation parameters and sending it to the REST validation endpoint.

#### Workflow

1. **Input Validation**: Checks if the `lots` list is empty or null
2. **Default Assignment**: If lots are not provided, assigns default lot values: ["LOT001", "LOT002", "LOT003"]
3. **Payload Construction**: Creates a JSON object containing:
   - `lots` - List of lot identifiers
   - `logpoint` - Log point identifier
   - `operation` - Operation identifier
   - `tool` - Tool identifier
   - `operatorId` - Operator identifier
   - `scope` - Validation scope
4. **JSON Serialization**: Converts the payload to a JSON string using `JsonOutput.toJson()`
5. **REST Call**: Sends a POST request to `/validation_control/validate` endpoint with the JSON payload
6. **Logging**: Logs the validation response
7. **Error Handling**: Catches any exceptions, logs them as errors with full stack trace, and re-throws

#### Exception Handling
- Catches all `Exception` types
- Logs error message with full exception details
- Re-throws the exception for higher-level handling

## API Endpoint

**Method:** POST
**Endpoint:** `/validation_control/validate`
**Payload Format:** JSON

### Request Payload Structure
```json
{
  "lots": ["LOT001", "LOT002", "LOT003"],
  "logpoint": "string",
  "operation": "string",
  "tool": "string",
  "operatorId": "string",
  "scope": "string"
}
```

## Execution Flow

1. DEO framework invokes `validateConfiguration()` method
2. Framework injects all `@DeoBinding` dependencies
3. Method validates/populates lots list
4. Constructs validation payload with required parameters
5. Sends POST request to REST service
6. Processes response and logs result
7. Returns control to framework (void method)

## Notes

- **Unused Bindings**: The `Opn` and `RtdArea` bindings are declared but not used in the `validateConfiguration()` method or payload construction
- **Default Values**: The lots list has hardcoded default values; consider if these defaults are appropriate for production use
- **Error Propagation**: Exceptions are re-thrown after logging, allowing the calling framework to handle failures
- **Logging**: Both successful responses and errors are logged using the Commons Logging framework

## Configuration Requirements

The class requires the following to be properly configured in the framework:
- A valid `TiRestClientService` implementation must be available
- The REST endpoint `/validation_control/validate` must be accessible
- All DEO bindings must be provided by the calling framework
