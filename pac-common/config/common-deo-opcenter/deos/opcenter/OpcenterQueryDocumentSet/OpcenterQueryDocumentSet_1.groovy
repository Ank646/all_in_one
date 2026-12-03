package opcenter.OpcenterQueryDocumentSet

import de.znt.camstar.custom.service.DocumentSetsRequest
import de.znt.camstar.custom.service.dto.DocumentSetsResponseDto
import de.znt.services.camstar.CCamstarService
import de.znt.services.camstar.CCamstarServiceImpl
import de.znt.ti.scenario.TiOutbound_OPCENTER
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.material.TiContainer
import java.util.Map

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>Query Document Set</b>
''')
class OpcenterQueryDocumentSet_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    TiContainer tiContainer

    @DeoExecute(result="Map")
    public Map execute()
    {
        def request = new DocumentSetsRequest(tiContainer.getId())
        request.requestData.initDocumentSets()
        def response = cCamstarService.queryDocumentSets(request)
        def responseData = response.getResponseData()

        //Iterator<DocumentSetsResponseDto.ResponseData.DocumentSets.DocumentSetsItem>
        def documentSetItems = responseData.getDocumentSets().getDocumentSetsItems()
        def result = new HashMap()
        result.put(TiOutbound_OPCENTER.TRIGGER_QUERY_DOCUMENT_SET, documentSetItems)
        return result
    }
}