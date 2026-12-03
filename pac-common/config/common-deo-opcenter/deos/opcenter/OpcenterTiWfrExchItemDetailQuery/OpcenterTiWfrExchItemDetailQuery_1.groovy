package opcenter.OpcenterTiWfrExchItemDetailQuery

import de.znt.camstar.custom.service.TiWfrExchQueryRequest
import de.znt.discretemfg.domainobject.material.Item
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterTiWfrExchItemDetailQuery_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute(result="Result")
    public Map execute()
    {
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String
        def selectionType = parameters.get(DeoConstant.PARAM_SELECTION_TYPE) as String
        def scheduleDataId = parameters.get(DeoConstant.PARAM_SCHEDULE_DATA_ID) as String
        def scheduleParentNodeId = parameters.get(DeoConstant.PARAM_SCHEDULE_PARENT_NODE_ID) as String
        def scheduleParentNodeName = parameters.get(DeoConstant.PARAM_SCHEDULE_PARENT_NODE_NAME) as String
        def scheduleParentNodeLevel = parameters.get(DeoConstant.PARAM_SCHEDULE_PARENT_NODE_LEVEL) as String

        def request = new TiWfrExchQueryRequest()
        request.getInputData().setContainer(containerId)
        request.getInputData().setSelectionType(selectionType)
        if (scheduleDataId != null && scheduleDataId.length() > 0)
        {
            def splitDetail = request.getInputData().initSplitDetail()
            def splitDetailItem = splitDetail.addSplitDetailItem()
            splitDetailItem.getScheduleData().setId(scheduleDataId)
            splitDetailItem.getScheduleData().getParentNode().setId(scheduleParentNodeId)
            splitDetailItem.getScheduleData().getParentNode().setName(scheduleParentNodeName)
            splitDetailItem.getScheduleData().getParentNode().setLevel(scheduleParentNodeLevel)
        }

        request.removePerform()
        def itemDetail = request.getRequestData().initItemDetail()
        def response = cCamstarService.sendTiWfrExchQuery(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()

        def result = new HashMap<String, ArrayList<Item>>()
        def itemList = new ArrayList<Item>()
        def itemDetailItems = responseData.getItemDetail().getItemDetailItems()
        itemDetailItems.forEachRemaining {it ->
            def item = new Item(it.getWaferScribeNumber())
            item.setScribeId(it.getWaferScribeNumber())
            item.setItemNumber(it.getWaferNumber())
            item.getPropertyContainer().setString("GoodQty", it.getGoodQty())
            item.getPropertyContainer().setString("NDPW", it.getNDPW())
            item.getPropertyContainer().setString("SplitSequence", it.getSplitSequence())
            item.getPropertyContainer().setString("ToContainerName", it.getToContainerName())
            item.getPropertyContainer().setString("ToWaferScribeNumber", it.getToWaferScribeNumber())
            item.getPropertyContainer().setString("ToWaferSetID", it.getToWaferSetID())

            itemList.add(item)
        }

        result.put(DeoConstant.PARAM_ITEM_DETAIL, itemList)
        return result
    }
}