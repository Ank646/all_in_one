package opcenter.OpcenterQueryLotModifyWafers

import de.znt.camstar.custom.service.QueryLotModifyWafersRequest
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterQueryLotModifyWafers_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute(result = "Map")
    public Map execute()
    {
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String

        def request = new QueryLotModifyWafersRequest(containerId)

        def response = cCamstarService.queryLotModifyWafers(request)
        def responseData = response.getResponseData()

        def lotWafersItems = responseData.getLotWafers().getLotWafersItems()
        def result = new HashMap()
        result.put("LotWafers", lotWafersItems)
        return result
    }
}