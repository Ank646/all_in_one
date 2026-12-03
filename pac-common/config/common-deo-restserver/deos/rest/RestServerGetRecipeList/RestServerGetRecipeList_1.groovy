package rest.RestServerGetRecipeList

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.restserver.RestResponse
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONObject

@CompileStatic
@Deo(description = '''
Handles a GET request to retrieve the list of recipes available on the equipment.<br/><br/>
No request body required. The equipment context is resolved from the DEO binding.<br/><br/>
Internally sends an <b>S7F19</b> SECS message to the equipment to request the process program list.<br/><br/>
Response format:<br/>
<pre>
{
  "toolId": "...",
  "result": "Success | Failed",
  "recipes": [ "recipe1", "recipe2", ... ],
  "message": "..." (only present on failure)
}
</pre>
''')
class RestServerGetRecipeList_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "Response")
    private RestResponse response

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute
    public void execute() {
        JSONObject map = new JSONObject()
        map.put("toolId", equipment.getSystemId())
        try {
            def result = tiOutbound.handleS7F19RequestProcessProgramList(equipment.getId())
            List recipeList = result.get("PpidList") as List
            map.put("result", "Success")
            map.put("recipes", recipeList)
        } catch (Exception x) {
            map.put("result", "Failed")
            map.put("message", x.message)
        }
        response.setBody(map as String)
    }
}