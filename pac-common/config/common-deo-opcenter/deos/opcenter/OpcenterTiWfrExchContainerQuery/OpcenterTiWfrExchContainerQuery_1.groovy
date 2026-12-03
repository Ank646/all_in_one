package opcenter.OpcenterTiWfrExchContainerQuery

import de.znt.camstar.dto.base.CsNode
import de.znt.camstar.semisuite.service.dto.TiWIPMainRequest
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.PacAllConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterTiWfrExchContainerQuery_1 {

    public static final String WIPDATASETUP              = "WIPDataSetup"
    public static final String __NAME                    = "__name"
    public static final String WIPMAININFO_REQUESTNODE   = "WipMainInfo.requestNode"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    TiProcessJobManager processJobManager

    @DeoBinding
    Map parameters

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def container = parameters.get(DeoConstant.PARAM_CONTAINER) as TiContainer

//        def request = new TiWfrExchQueryRequest()
//        request.getPerform().setEventName("ResolveSelectionId")
//        request.getInputData().setSelectionId(containerId)
//        def response = cCamstarService.sendTiWfrExchQuery(request)
//        if (!response.isSuccessful())
//        {
//            String errorDescription = response.getExceptionData().getErrorDescription()
//            logger.error(errorDescription)
//            throw new DeoExecutionException(errorDescription)
//        }
//
//        def responseData = response.getResponseData()
//        def carrier = responseData.getCarrier()
//        def selectionValuesEx = carrier.getSelectionValuesEx()
//        def recordSet = selectionValuesEx.getRecordSet()

        def wipMainRequest = new TiWIPMainRequest(container.getId())
        def containers = wipMainRequest.getInputData().initContainers()
        containers.addContainersItem().setName(container.getId())
        wipMainRequest.getInputData().setProcessType("NORMAL")
        wipMainRequest.getInputData().setEquipment(equipment.getSystemId())
        wipMainRequest.removePerform()
        wipMainRequest.removeExecute()

        wipMainRequest.getRequestData().setStepLogicName("")
        wipMainRequest.getRequestData().setRequiredRecipe("")
        wipMainRequest.getRequestData().setWIPFlagSelection("")
        wipMainRequest.getRequestData().setWIPDataExists("")
        wipMainRequest.getRequestData().setIsWaferProcessing("")
        wipMainRequest.getRequestData().setNextSteps("")
        wipMainRequest.getRequestData().setEquipmentSelection("")
        wipMainRequest.getRequestData().setMaxTrackInQty("")
        wipMainRequest.getRequestData().setMaxTrackOutQty("")
        wipMainRequest.getRequestData().initWafersDetailsSelectionAll()

        def requestNodeMap = new HashMap<String, CsNode>()
        def wipMainRequestNodes = PacAllConfig.getStringProperty(WIPMAININFO_REQUESTNODE, null)
        if (wipMainRequestNodes)
        {
            def wipMainRequestNodeList = wipMainRequestNodes.split(",")
            for (int i = 0; i < wipMainRequestNodeList.length; i++)
            {
                def requestNodeList = wipMainRequestNodeList[i].split("\\.")
                def configPath = WIPMAININFO_REQUESTNODE
                def requestNode = wipMainRequest.getRequestData()
                for (int j = 0; j < requestNodeList.length; j++)
                {
                    configPath = configPath + "." + requestNodeList[j]
                    if (requestNodeList.length == 1 && PacAllConfig.getStringProperty(configPath, null) == null)
                    {
                        requestNode.initChildNode(requestNodeList[j])
                    }
                    else
                    {
                        if (requestNodeMap.containsKey(configPath))
                        {
                            requestNode = requestNodeMap.get(configPath)
                        }
                        else
                        {
                            requestNode = requestNode.addCsNode(requestNodeList[j])
                            requestNodeMap.put(configPath, requestNode)
                        }
                        def requestFields = (j == (requestNodeList.length - 1)) ? PacAllConfig.getStringProperty(configPath, null) : null
                        if (requestFields)
                        {
                            def requestFieldList = requestFields.split(",")
                            for (int k = 0; k < requestFieldList.length; k++)
                            {
                                requestNode.initChildNode(requestFieldList[k])
                            }
                        }
                    }
                }
            }
        }
        if (!requestNodeMap.containsKey(WIPMAININFO_REQUESTNODE + "." + WIPDATASETUP))
        {
            wipMainRequest.getRequestData().setWIPDataSetup("")
        }

        def response = cCamstarService.sendWipMain(wipMainRequest)

        //        def request = new GetLotDataRequest(container.getId())
        //        def response = camstarService.getLotData(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def wipFlagSelection = responseData.getWIPFlagSelection()
        def recipeName = responseData.getRequiredRecipe().getName()
        def recipeRev = responseData.getRequiredRecipe().getRev()
        def maxTrackInQty = responseData.getMaxTrackInQty()
        def maxTrackOutQty = responseData.getMaxTrackOutQty()
        def isItemProcessing = responseData.getIsWaferProcessing()
        def step = responseData.getStepLogicName()

        def responseNodeMap = new HashMap<String, CsNode>()
        if (wipMainRequestNodes)
        {
            def wipMainRequestNodeList = wipMainRequestNodes.split(",")
            for (int i = 0; i < wipMainRequestNodeList.length; i++)
            {
                def requestNodeList = wipMainRequestNodeList[i].split("\\.")
                def configPath = WIPMAININFO_REQUESTNODE
                def responseNode = responseData
                for (int j = 0; j < requestNodeList.length; j++)
                {
                    configPath = configPath + "." + requestNodeList[j]
                    if (requestNodeList.length == 1 && PacAllConfig.getStringProperty(configPath, null) == null)
                    {
                        def responseValue = responseNode.getChildParameter(requestNodeList[j])
                        if (container.getPropertyContainer().getString(requestNodeList[j], null))
                        {
                            container.getPropertyContainer().setString(wipMainRequestNodeList[i] + "." + requestNodeList[j], responseValue.getValue())
                        }
                        else
                        {
                            container.getPropertyContainer().setString(requestNodeList[j], responseValue.getValue())
                        }
                    }
                    else
                    {
                        if (responseNodeMap.containsKey(configPath))
                        {
                            responseNode = responseNodeMap.get(configPath)
                        }
                        else
                        {
                            responseNode = responseNode.initChildNode(requestNodeList[j])
                            responseNodeMap.put(configPath, responseNode)
                        }
                        def requestFields = (j == (requestNodeList.length - 1)) ? PacAllConfig.getStringProperty(configPath, null) : null
                        if (requestFields)
                        {
                            def requestFieldList = requestFields.split(",")
                            for (int k = 0; k < requestFieldList.length; k++)
                            {
                                def responseValue = responseNode.getChildParameter(requestFieldList[k])
                                if (responseValue != null)
                                {
                                    if (container.getPropertyContainer().getString(requestFieldList[k], null))
                                    {
                                        container.getPropertyContainer().setString(wipMainRequestNodeList[i] + "." + requestFieldList[k], responseValue.getValue())
                                    }
                                    else
                                    {
                                        container.getPropertyContainer().setString(requestFieldList[k], responseValue.getValue())
                                    }
                                }
                                else
                                {
                                    responseValue = responseNode.getChildNode(requestFieldList[k])
                                    if (responseValue != null)
                                    {
                                        if (container.getPropertyContainer().getString(requestFieldList[k], null))
                                        {
                                            def parameter = responseValue.getChildParameter("__name")
                                            container.getPropertyContainer().setString(wipMainRequestNodeList[i] + "." + requestFieldList[k], parameter.getValue())
                                        }
                                        else
                                        {
                                            def parameter = responseValue.getChildParameter("__name")
                                            container.getPropertyContainer().setString(requestFieldList[k], parameter.getValue())
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        def wipDataSetupNode = responseNodeMap.containsKey(WIPMAININFO_REQUESTNODE + "." + WIPDATASETUP) ? responseNodeMap.get(WIPMAININFO_REQUESTNODE + "." + WIPDATASETUP) : responseData.initChildNode(WIPDATASETUP)
        def wipDataSetupName = wipDataSetupNode.getChildParameter(__NAME)
        def wipDataSetup = wipDataSetupName.getValue()

        def equipmentWrapper = new TiEquipmentWrapper(equipment)

//        container.setRecipe(recipeName)
//        container.setRecipeRevision(recipeRev)
//
//        equipmentWrapper.setRecipe(recipeName)
//        equipmentWrapper.setRecipeRev(recipeRev)
//
//        container.setDataCollectionPlan(wipDataSetup)

        container.setStep(step)
        container.setWIPFlagSelection(TiUtils.parseInteger(wipFlagSelection, 0))

        container.getPropertyContainer().setString("IsItemProcessing", isItemProcessing)

        container.setTrackInQty(0)
        if (maxTrackInQty.length() > 0)
        {
            container.setTrackInQty(Integer.parseInt(maxTrackInQty))
        }

        container.setTrackOutQty(0)
        if (maxTrackOutQty.length() > 0)
        {
            container.setTrackOutQty(Integer.parseInt(maxTrackOutQty))
        }

        def waferDetailSelectionAll = responseData.getWafersDetailsSelectionAll()
        def waferDetailSelectionAllIterator = waferDetailSelectionAll.getWafersDetailsSelectionAllItems()
        waferDetailSelectionAllIterator.forEachRemaining {
            it ->
                def waferScribeNumber = it.getWaferScribeNumber()
                def itemNumber = it.getWaferNumber()

                def item = container.getItemById(waferScribeNumber)
                if (!item.isEmpty())
                {
                    def item1 = item.get()
                    new TiItemWrapper(item1).setTrackInSelected(true)
                }
        }
    }
}