package rest.RestServerAddUiLog

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONObject

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class RestServerAddUiLog_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding(id = "Request")
    private RestRequest request

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute
    public void execute()
    {
        def toolId = equipment.getSystemId()
        JSONObject map = new JSONObject()
        map.put("toolId", toolId)

        JSONObject reqInJson
        try {
            String body = request.getBody()
            if (body == null || body.trim().isEmpty()) {
                response.setBody(createResponse("Request body is empty", false) as String)
                return
            }
            reqInJson = new JSONObject(body)
        } catch (Exception x) {
            logger.error("Failed to parse request JSON: ${x.message}", x)
            response.setBody(createResponse("Invalid JSON format: ${x.message}", false) as String)
            return
        }

        try {
            String toolIdFromReq = reqInJson.optString("toolId", "")
            if (toolIdFromReq.trim().isEmpty()) {
                map.put("result", "Failed")
                map.put("message", "Missing required field: toolId")
                response.setBody(map as String)
                return
            }
            if (!toolIdFromReq.equalsIgnoreCase(equipment.getSystemId())) {
                map.put("result", "Failed")
                map.put("message", "toolId '$toolIdFromReq' does not match this equipment '${equipment.getSystemId()}'")
                response.setBody(map as String)
                return
            }

            String logMessage = reqInJson.optString("message", "")
            if (logMessage.trim().isEmpty()) {
                map.put("result", "Failed")
                map.put("message", "Missing required field: message")
                response.setBody(map as String)
                return
            }

            String logLevel = reqInJson.optString("logLevel", "")
            if (logLevel.trim().isEmpty()) {
                map.put("result", "Failed")
                map.put("message", "Missing required field: logLevel (INFO|WARN|ERROR)")
                response.setBody(map as String)
                return
            }

            switch (logLevel) {
                case "WARN": uiLogger.warn(logMessage)
                    break
                case "ERROR": uiLogger.error(logMessage)
                    break
                case "INFO": uiLogger.info(logMessage)
                    break
                default: uiLogger.info(logMessage)
            }

            map.put("result", "Success")

        } catch (Exception x) {
            map.put("result", "Failed")
            map.put("message", x.message)
        }
        response.setBody(map as String)
    }

    private static JSONObject createResponse(String message, boolean success) {
        JSONObject map = new JSONObject()
        def resultCode = success ? "Success" : "Failed"
        map.put("result", resultCode)
        map.put("message", message)
        return map
    }
}