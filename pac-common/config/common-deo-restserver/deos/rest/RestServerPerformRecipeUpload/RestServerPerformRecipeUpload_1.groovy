package rest.RestServerPerformRecipeUpload

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONObject

@CompileStatic
@Deo(description = '''
Handles a POST request to upload a recipe file from the equipment.<br/><br/>
Request body (JSON):<br/>
<ul>
  <li><b>toolId</b> (required) — the equipment system ID; must match the bound equipment</li>
  <li><b>recipeId</b> (required) — the recipe name/ID (PPID) to request from the equipment</li>
</ul>
Internally sends an <b>S7F5</b> SECS message to the equipment to request the process program.<br/><br/>
Response format:<br/>
<pre>
{
  "toolId": "...",
  "result": "Success | Failed",
  "recipeId": "...",
  "recipeBody": "&lt;base64-encoded recipe content&gt;",
  "message": "..." (only present on failure)
}
</pre>
The <b>recipeBody</b> in the response is always Base64-encoded, regardless of whether the recipe is ASCII or binary.<br/>
The client must decode it accordingly.
''')
class RestServerPerformRecipeUpload_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoBinding(id = "Request")
    private RestRequest request

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute
    public void execute() {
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

            String recipeId = reqInJson.optString("recipeId", "")
            if (recipeId.trim().isEmpty()) {
                map.put("result", "Failed")
                map.put("message", "Missing required field: recipeId")
                response.setBody(map as String)
                return
            }

            def parameters = new HashMap<String, Object>()
            parameters.put(DeoConstant.PARAM_PPID, recipeId)

            Map<String, Object> result = tiOutbound.handleS7F5UploadProcessProgram(equipment.getId(), parameters)
            byte[] recipeBodyBytes = result.get(recipeId) as byte[]

            map.put("result", "Success")
            map.put("recipeId", recipeId)
            map.put("recipeBody", Base64.getEncoder().encodeToString(recipeBodyBytes))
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