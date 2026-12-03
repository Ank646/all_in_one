package opcenter.OpcenterTiWfrExchSplitDetailQuery

import de.znt.camstar.custom.service.TiWfrExchQueryRequest
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.uiflow.model.SplitItem
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterTiWfrExchSplitDetailQuery_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute(result="Map")
    public Map execute()
    {
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String
        def selectionType = parameters.get(DeoConstant.PARAM_SELECTION_TYPE) as String

        def request = new TiWfrExchQueryRequest()
        request.getInputData().setContainer(containerId)
        request.getInputData().setSelectionType(selectionType)
        request.removePerform()
        request.getRequestData().initSplitDetailsTemp()
        def response = cCamstarService.sendTiWfrExchQuery(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()

        def result = new HashMap<String, ArrayList<SplitItem>>()
        def splitDetailList = new ArrayList<SplitItem>()
        def splitDetailItems = responseData.getSplitDetailsTemp().getSplitDetailsTempItems()
        splitDetailItems.forEachRemaining {it ->
            def item = new SplitItem()
            item.setToLotId(it.getToContainerName())
            item.setToCarrier(it.getToCarrier())
            item.setSplitSequence(it.getSplitSequence())
//            it.getToWaferSetID()
            item.setScheduleData(it.getScheduleData().getId())
            def node = it.getScheduleData().getParentNode()
            item.setParentNodeId(node.getId())
            item.setParentNodeName(node.getName())
            item.setParentNodeLevel(node.getLevel())

            splitDetailList.add(item)
        }
        result.put(DeoConstant.PARAM_SPLIT_DETAIL, splitDetailList)
        return result
    }
}