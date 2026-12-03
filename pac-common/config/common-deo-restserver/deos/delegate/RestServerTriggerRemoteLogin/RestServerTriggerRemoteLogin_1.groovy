package delegate.RestServerTriggerRemoteLogin

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.domainobject.DomainObjects
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.services.restserver.RestRequest
import de.znt.services.restserver.RestResponse
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONArray
import org.json.JSONObject

@CompileStatic
@Deo(description = '''
Handles a remote login request from an external system via REST.<br/><br/>
Expects a JSON request body with the following fields:<br/>
<ul>
  <li><b>eq</b> (required) — equipment ID to match against the current PAC service</li>
  <li><b>lots</b> (required) — list of lot IDs to log in</li>
  <li><b>port</b> (optional) — port number (PTN) to associate each container with</li>
  <li><b>carrier</b> (optional) — carrier ID to associate with the port and container</li>
</ul>
For each lot, a <b>TiProcessJob</b> is created and the <b>CreateJobClicked</b> DEO trigger is fired.<br/>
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
class RestServerTriggerRemoteLogin_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Request")
    private RestRequest request

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoBinding(id = "DeoEventDispatcher")
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding
    Equipment equipment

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
        def portIdFromReq = reqInJson.has("port") ? reqInJson.getInt("port") : null
        def carrierIdFromReq = reqInJson.optString("carrier", "")

        if (lotIdsFromReq != null && lotIdsFromReq.size() > 0 && toolIdFromReq.equalsIgnoreCase(TiConfig.getPacService())) {
            EquipmentPortResource activePort = portIdFromReq != null ? findPort(portIdFromReq as int) : null
            def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
            operatorId = operatorId.isEmpty() ? "AUTO" : operatorId

            JSONArray lotResults = new JSONArray()
            boolean allSuccess = true

            for (String lot : lotIdsFromReq) {
                JSONObject lotResult = new JSONObject()
                lotResult.put("lot", lot)
                try {
//                    def lot = resolveLotId(carrierIdFromReq)
                    TiProcessJob tiProcessJob = new TiProcessJob(lot)
                    createJob(operatorId, carrierIdFromReq, lot, activePort, tiProcessJob)
                    lotResult.put("result", "Success")
                    lotResult.put("message", "Successfully logged in")
                } catch (Exception x) {
                    logger.error("Failed to login lot $lot: ${x.message}", x)
                    lotResult.put("result", "Failed")
                    lotResult.put("message", x.message)
                    allSuccess = false
                }
                lotResults.put(lotResult)
            }

            JSONObject finalResponse = new JSONObject()
            finalResponse.put("result", allSuccess ? "Success" : "Failed")
            finalResponse.put("message", allSuccess
                ? "Successfully triggered remote login for lots ${lotIdsFromReq.toListString()} at tool $toolIdFromReq"
                : "One or more lots failed to login at tool $toolIdFromReq")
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

    String resolveLotId(def carrierId) {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_USER_INPUT, carrierId)
        def trigger = TiConfig.isSmsIntegrationEnabled() ? TiOperatorMainPage.DEO_TRIGGER_RESOLVE_SMS_LOT_ID : TiOperatorMainPage.DEO_TRIGGER_RESOLVE_LOT_ID
        return (String) deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiOperatorMainPage.DEO_TRIGGER_CATEGORY, trigger, bindingMap)
    }

    void createJob(String operatorId, String carrierId, String lotId, EquipmentPortResource portResource, TiProcessJob tiProcessJob) {
        TiContainer tiContainer = tiProcessJob.addContainer(lotId)
        tiContainer.setOperatorId(operatorId)
        if (portResource != null) {
            int ptn = portResource.getPtn()
            tiContainer.setPtn(ptn)
        }

        if (portResource != null) {
            DomainObjects.access(() -> {
                portResource.setCurrentContainerId(tiContainer.getId())
                portResource.setCurrentCarrierId(carrierId)
            })
        }

        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_USER_INPUT, carrierId)
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_OPERATOR_ID, operatorId)
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_LOT_ID, lotId)
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_PORT_RESOURCE, portResource)
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_PROCESS_JOB, tiProcessJob)
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_CONTAINER, tiContainer)
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiOperatorMainPage.DEO_TRIGGER_CATEGORY, TiOperatorMainPage.DEO_TRIGGER_CREATE_JOB_CLICKED, bindingMap)
    }

    EquipmentPortResource findPort(int ptn) {
        for (EquipmentPortResource portResource : equipment.getPortResources()) {
            if (portResource.getPtn() == ptn) {
                return portResource
            }
        }

        return null
    }
}