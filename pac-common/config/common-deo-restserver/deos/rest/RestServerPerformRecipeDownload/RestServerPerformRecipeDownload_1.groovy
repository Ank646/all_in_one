package rest.RestServerPerformRecipeDownload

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
Handles a POST request to download a recipe file to the equipment.<br/><br/>
Request body (JSON):<br/>
<ul>
  <li><b>recipeId</b> (required) — the recipe name/ID to download</li>
  <li><b>recipeBody</b> (required) — the recipe file content</li>
</ul>
<b>recipeBody</b> must always be Base64-encoded, regardless of whether the recipe is ASCII or binary.<br/>
Internally sends an <b>S7F3</b> SECS message to the equipment with the recipe ID and file content.<br/><br/>
Response format:<br/>
<pre>
{
  "toolId": "...",
  "result": "Success | Failed",
  "message": "..."
}
</pre>
''')
class RestServerPerformRecipeDownload_1 {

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

    @DeoBinding
    boolean isS7f1Required = false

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
            String recipeId = reqInJson.get("recipeId")
            if (recipeId == null || recipeId.trim().isEmpty()) {
                map.put("result", "Failed")
                map.put("message", "Missing required query parameter: recipeId")
                response.setBody(map as String)
                return
            }

            String recipeBodyRaw = reqInJson.optString("recipeBody", "")
            if (recipeBodyRaw.trim().isEmpty()) {
                map.put("result", "Failed")
                map.put("message", "Missing required field: recipeBody")
                response.setBody(map as String)
                return
            }

            byte[] recipeBody = Base64.getDecoder().decode(recipeBodyRaw)

            def parameters = new HashMap<String, Object>()
            parameters.put(DeoConstant.PARAM_RECIPE_ID, recipeId)
            parameters.put(DeoConstant.PARAM_RECIPE_BODY, recipeBody)

            if (isS7f1Required) {
                sendS7F1ProcessProgramInquire(recipeId, recipeBody)
            }

            tiOutbound.handleS7F3DownloadProcessProgram(equipment.getId(), parameters)
            map.put("result", "Success")
            map.put("message", "Recipe $recipeId downloaded to tool $toolId")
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

    private void sendS7F1ProcessProgramInquire(String ppid, byte[] recipeBody) {
        def recipeBodyLength = recipeBody.length

        def parameters = new HashMap<String, Object>()
        parameters.put(DeoConstant.PARAM_PPID, ppid)
        parameters.put(DeoConstant.PARAM_LENGTH, recipeBodyLength)

        tiOutbound.handleS7F1ProcessProgramLoadInquire(equipment.getId(), parameters)
    }
}