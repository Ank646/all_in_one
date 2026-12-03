package rest.RestServerExecuteRcmd

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import de.znt.services.secs.SecsGemService
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.zsecs.composite.*
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONObject

@CompileStatic
@Deo(description = '''
Executes a Remote Command (RCMD) on the equipment via SECS S2F41 (Host Command Send).<br/>
Request body must contain a <b>Command</b> field and an optional <b>Params</b> object.<br/>
Each parameter value may be a plain string (defaults to ASCII type) or an object with <b>value</b> and optional <b>type</b> fields.<br/>
SECS data type falls back to the <code>RestSFC.DataType.&lt;key&gt;</code> property, then defaults to <code>A</code> (ASCII).<br/>
Returns the HCAck byte from the equipment: 0 = Success, non-zero = Failed.
''')
class RestServerExecuteRcmd_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SecsService")
    private SecsGemService secsService

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "Request")
    private RestRequest request

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute
    public void execute() {
        JSONObject reqInJson
        try {
            String body = request.getBody()
            if (body == null || body.trim().isEmpty()) {
                response.setBody(errorResponse("Request body is empty") as String)
                return
            }
            reqInJson = new JSONObject(body)
        } catch (Exception x) {
            logger.error("Failed to parse request JSON: ${x.message}", x)
            response.setBody(errorResponse("Invalid JSON format: ${x.message}") as String)
            return
        }

        // Validate required "Command" field
        if (!reqInJson.has("Command")) {
            response.setBody(errorResponse("Missing required field: Command") as String)
            return
        }

        String command = reqInJson.getString("Command")
        if (command == null || command.trim().isEmpty()) {
            response.setBody(errorResponse("Command cannot be empty") as String)
            return
        }

        JSONObject params = reqInJson.optJSONObject("Params")

        def parameters = new LinkedHashMap<String, Object>()
        parameters.put(DeoConstant.PARAM_CMD, command)
        def parameter = new LinkedHashMap<SecsComponent, SecsComponent>()

        if (params != null) {
            try {
                // Use names() to preserve parameter order from request body
                def paramNames = params.names()
                if (paramNames != null) {
                    for (int i = 0; i < paramNames.length(); i++) {
                        String key = paramNames.getString(i)
                        Object paramObj = params.get(key)
                        String paramValue
                        String dataType

                        // Check if param is an object with "value" and "type" fields
                        if (paramObj instanceof JSONObject) {
                            JSONObject paramJson = (JSONObject) paramObj
                            if (!paramJson.has("value")) {
                                response.setBody(errorResponse("Parameter '$key' object must have 'value' field") as String)
                                return
                            }
                            paramValue = paramJson.getString("value")
                            // Use client-specified type, fall back to properties, then default "A"
                            dataType = paramJson.optString("type", TiConfig.getStringProperty("RestSFC.DataType.$key", "A"))
                        } else {
                            // Plain string value - use properties config with default "A"
                            paramValue = paramObj.toString()
                            dataType = TiConfig.getStringProperty("RestSFC.DataType.$key", "A")
                        }

                        SecsComponent secsComponent = createSecsComponent(dataType, paramValue)
                        if (secsComponent == null) {
                            response.setBody(errorResponse("Unsupported data type '$dataType' for parameter '$key'") as String)
                            return
                        }
                        parameter.put(new SecsAsciiItem(key), secsComponent)
                    }
                }
            } catch (Exception x) {
                logger.error("Failed to parse parameters: ${x.message}", x)
                response.setBody(errorResponse("Invalid parameter format: ${x.message}") as String)
                return
            }
        }
        parameters.put(DeoConstant.PARAM_CMD_PARAMETERS, parameter)

        // Check if SECS service is connected
        if (!secsService.isConnected()) {
            logger.error("SECS connection is not established")
            response.setBody(errorResponse("SECS connection failed") as String)
            return
        }

        try {
            def hCAck = tiOutbound.handleS2F41GeneralHostCommandWithReturnAck(equipment.getId(), parameters)
            response.setBody(responseMap(hCAck as byte) as String)
        } catch (Exception x) {
            logger.error("Failed to execute SECS command: ${x.message}", x)
            response.setBody(errorResponse("SECS command failed: ${x.message}") as String)
        }
    }

    private static JSONObject responseMap(byte ack) {
        JSONObject map = new JSONObject()
        ack == 0 ? map.put("Result", "Success") : map.put("Result", "Failed")
        map.put("hCAck", ack)
        return map
    }

    private static JSONObject errorResponse(String message) {
        JSONObject map = new JSONObject()
        map.put("Result", "Error")
        map.put("Message", message)
        return map
    }

    private static SecsComponent createSecsComponent(String dataType, String value) {
        switch (dataType.toUpperCase()) {
            case 'A': return new SecsAsciiItem(value)
            case 'U1': return new SecsU1Item(value as byte)
            case 'U2': return new SecsU2Item(value as byte)
            case 'U4': return new SecsU4Item(value.toInteger())
            case 'U8': return new SecsU8Item(value.toInteger())
            case 'F4': return new SecsF4Item(value.toFloat())
            case 'F8': return new SecsF8Item(value.toDouble())
            case 'I1': return new SecsI1Item(value as byte)
            case 'I2': return new SecsI2Item(value as byte)
            case 'I4': return new SecsI4Item(value as short)
            case 'I8': return new SecsI8Item(value.toInteger())
            case 'BINARY': return new SecsBinary(value as byte)
            case 'BOOLEAN': return new SecsBoolean(value.toBoolean())
            default: return null
        }
    }

}