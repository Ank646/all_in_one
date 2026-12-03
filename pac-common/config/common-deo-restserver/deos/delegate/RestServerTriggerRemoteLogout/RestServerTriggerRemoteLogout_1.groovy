package delegate.RestServerTriggerRemoteLogout

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.pac.uiflow.pages.TiWipBasePage
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONArray
import org.json.JSONObject

@CompileStatic
@Deo(description = '''
Handles a remote logout request from an external system via REST.<br/><br/>
Expects a JSON request body with the following fields:<br/>
<ul>
  <li><b>eq</b> (required) — equipment ID to match against the current PAC service</li>
  <li><b>lots</b> (required) — list of lot IDs to log out</li>
</ul>
For each lot, the active container is resolved via <b>TiProcessJobManager</b> and the <b>TrackOut</b> DEO trigger is fired.<br/>
The loop continues even if individual lots fail — all per-lot results are returned in the response.<br/><br/>
Response format:<br/>
<pre>
{
  "result": "Success | Failed",
  "message": "...",
  "lots": [
    { "lot": "...", "result": "Success | Failed", "message": "..." }
  ]
}
</pre>
''')
class RestServerTriggerRemoteLogout_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Request")
    private RestRequest request

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoBinding(id = "DeoEventDispatcher")
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager tiProcessJobManager

    @DeoExecute
    public void execute() {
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

        def toolIdFromReq = reqInJson.get("eq").toString()
        def lotIdsFromReq = reqInJson.get("lots") as ArrayList<String>

        if (lotIdsFromReq != null && lotIdsFromReq.size() > 0 && toolIdFromReq.equalsIgnoreCase(TiConfig.getPacService())) {
            JSONArray lotResults = new JSONArray()
            boolean allSuccess = true

            for (String lot : lotIdsFromReq) {
                JSONObject lotResult = new JSONObject()
                lotResult.put("lot", lot)
                try {
                    def tiContainerOpt = tiProcessJobManager.getContainerByContainerId(lot)
                    if (tiContainerOpt.isPresent()) {
                        def tiContainer = tiContainerOpt.get()
                        def tiProcessJob = tiProcessJobManager.getProcessJobByContainerId(tiContainer.getId()).get()
                        Map<String, Object> bindingMap = new HashMap<>()
                        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_CONTAINER, tiContainer)
                        bindingMap.put(TiWipBasePage.DEO_PARAMETER_PROCESSJOB, tiProcessJob)
                        deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiWipBasePage.DEO_TRIGGER_CATEGORY, TiWipBasePage.DEO_TRIGGER_TRACK_OUT, bindingMap)
                        lotResult.put("result", "Success")
                        lotResult.put("message", "Successfully logged out")
                    } else {
                        lotResult.put("result", "Failed")
                        lotResult.put("message", "Lot $lot not found at tool $toolIdFromReq")
                        allSuccess = false
                    }
                } catch (Exception x) {
                    logger.error("Failed to logout lot $lot: ${x.message}", x)
                    lotResult.put("result", "Failed")
                    lotResult.put("message", x.message)
                    allSuccess = false
                }
                lotResults.put(lotResult)
            }

            JSONObject finalResponse = new JSONObject()
            finalResponse.put("result", allSuccess ? "Success" : "Failed")
            finalResponse.put("message", allSuccess
                ? "Successfully triggered remote logout for lots ${lotIdsFromReq.toListString()} at tool $toolIdFromReq"
                : "One or more lots failed to logout at tool $toolIdFromReq")
            finalResponse.put("lots", lotResults)
            response.setBody(finalResponse.toString())
        } else {
            response.setBody(createResponse("Invalid request", false) as String)
        }
    }

    private static JSONObject createResponse(String message, boolean success) {
        JSONObject map = new JSONObject()
        def resultCode = success ? "Success" : "Failed"
        map.put("result", resultCode)
        map.put("message", message)
        return map
    }

}