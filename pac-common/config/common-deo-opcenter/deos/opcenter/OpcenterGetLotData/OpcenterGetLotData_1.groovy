/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package opcenter.OpcenterGetLotData

import de.znt.camstar.dto.base.CsNode
import de.znt.camstar.dto.base.CsParameter
import de.znt.camstar.semisuite.service.dto.TiWIPMainRequest
import de.znt.camstar.semisuite.service.dto.WIPMainResponseDto
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TIDocumentSet
import de.znt.discretemfg.domainobject.material.TIParamNameInfo
import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.material.TiSubRecipe
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.PacAllConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to query lot details for a container.<br/><br/>
It constructs a <b>TiWIPMainRequest</b> and sends the request to Opcenter and processes the response to extract necessary details, such as WIP flag selection, recipe name, and revision.  
Retrieves and sets required materials for the equipment. 
The response is processed to extract various details, including WIP flag selection, recipe details, and required materials.  
These values are then stored in the container and equipment wrapper for further use.
''')
class OpcenterGetLotData_1
{

    public static final String REQUIRED_RECIPE           = "RequiredRecipe"
    public static final String SUB_RECIPES               = "SubRecipes"
    public static final String REQUIRED_TOOL_PLAN        = "RequiredToolPlan"
    public static final String ITEMS                     = "Items"
    public static final String MATERIALS_REQUIRED        = "MaterialsRequired"
    public static final String MATERIALS_REQUIRED_FLAG   = "MaterialsRequiredFlag"
    public static final String MATERIAL_PART             = "MaterialPart"
    public static final String WIPDATASETUP              = "WIPDataSetup"
    public static final String __NAME                    = "__name"
    public static final String __REV                     = "__rev"
    public static final String CONSUME_FACTOR            = "ConsumeFactor"
    public static final String ALTERNATE_MATERIALS_COUNT = "AlternateMaterialsCount"
    public static final String __PARENT                  = "__parent"
    public static final String ITEM_NAME                 = "ItemName"
    public static final String DETAILS                   = "Details"
    public static final String TOOL_FAMILY               = "ToolFamily"
    public static final String TOOL_FAMILY_QTY           = "ToolFamilyQty"
    public static final String WIPMAININFO_REQUESTNODE   = "WipMainInfo.requestNode"
    public static final String FACTORY                   = "Factory"
    public static final String TI_FACTORY_PROCESS        = "TI_FactoryProcess"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding(id = "MaterialManager")
    MaterialManager materialManager

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "Equipment")
    Equipment equipment

    String wipFlagSelection = "-1"

    @DeoBinding(id = "TiOutbound")
    private TiOutbound_OPCENTER tiOutbound

    @DeoExecute
    public void execute()
    {
        def wipMainRequest = new TiWIPMainRequest()

        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
        String parentCarrier = tiEquipmentWrapper.getParentCarrier()
        if (parentCarrier.isEmpty())
        {
            wipMainRequest.createWipMainForInsertion(container.getId())
        }
        else
        {
            wipMainRequest.createWipMainForInsertion(parentCarrier)
        }

        wipMainRequest.getRequestData().setEquipmentSelection("")
        wipMainRequest.getRequestData().setWIPFlagSelection("")
        wipMainRequest.getRequestData().initContainers() //Target lot

        def response = camstarService.sendWipMain(wipMainRequest)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def wipFlagSelection = responseData.getWIPFlagSelection()

        TiContainer runningContainer = null

        def containersItemList = responseData.getContainers().getContainersItems()
        TiProcessJob tiProcessJob = container.getProcessJob()
        containersItemList.forEachRemaining {containersItem ->
            {
                def containerName = containersItem.getName()

                if (container.getId().equalsIgnoreCase(containerName))
                {
                    runningContainer = container
                }
                else if (tiProcessJob.getContainerById(containerName).isPresent())
                {
                    runningContainer = tiProcessJob.getContainerById(containerName).get()
                    tiOutbound.handleQueryContainerDetails(runningContainer)
                }
                else
                {
                    runningContainer = tiProcessJob.addContainer(containerName)
                    tiOutbound.handleQueryContainerDetails(runningContainer)
                }
                executeQueryLotData(runningContainer, wipFlagSelection, responseData)
            }
        }


        // Clear this flag in case after using it as parent carrier query, subsequent transaction should use individual lot to perform WIP operation instead of using parent carrier
        tiEquipmentWrapper.setParentCarrier("")

    }

    private void executeQueryLotData(TiContainer runningContainer, String wipFlagSelection, WIPMainResponseDto.ResponseData responseData)
    {
        runningContainer.setWIPFlagSelection(TiUtils.parseInteger(wipFlagSelection, 0))
        if (runningContainer.getWIPFlag().equals("TrackOut"))
        {
            def equipmentSelectionItem = responseData.getEquipmentSelection().getEquipmentSelectionItems()
            boolean foundCurrentEqp = false
            while (equipmentSelectionItem.hasNext())
            {
                def equipmentSelection = equipmentSelectionItem.next()
                if (equipmentSelection.getName().equals(equipment.getSystemId()))
                {
                    foundCurrentEqp = true
                }
            }

            if (foundCurrentEqp)
            {
                runningContainer.setProcessingEquipment(equipment.getSystemId())
                // Will be use for blocking track in if PAC detect lot already tracked in to same equipment
                queryLotData("TrackOut", runningContainer)
            }
            else
            {
                queryLotData("TrackIn", runningContainer)
                // Not current processing equipment, make a query for TrackIn operation
            }
        }
        else if (runningContainer.getWIPFlag().equals("MoveIn"))
        {
            queryLotData("MoveIn", runningContainer)
        }
        else if (runningContainer.getWIPFlag().equals("MoveOut"))
        {
            queryLotData("MoveOut", runningContainer)
        }
        else
        {
            queryLotData("TrackIn", runningContainer)
        }
    }

    void queryLotData(String wipOperation, TiContainer container)
    {
        def wipMainRequest = new TiWIPMainRequest(container.getId())
        def containers = wipMainRequest.getInputData().initContainers()
        containers.addContainersItem().setName(container.getId())

        wipMainRequest.getInputData().setProcessType("NORMAL")
        def isEquipment = TiConfig.getIsEquipmentPAC()
        if (isEquipment)
        {
            wipMainRequest.getInputData().setEquipment(equipment.getSystemId())
        }
        else
        {
            wipMainRequest.getInputData().setEquipment("")
        }

        wipMainRequest.removePerform()
        wipMainRequest.removeExecute()

        if (wipOperation.equals("TrackIn"))
        {
            def wipFlagParam = wipMainRequest.getInputData().initChildParameter("WIPFlag")
            wipFlagParam.setValue("1")
        }
        else if (wipOperation.equals("TrackOut"))
        {
            def wipFlagParam = wipMainRequest.getInputData().initChildParameter("WIPFlag")
            wipFlagParam.setValue("2")
        }
        else
        {
            // Skip setting WIPFlag
        }

//        wipMainRequest.getRequestData().setRequiredRecipe("")
        wipMainRequest.getRequestData().initChildNode(REQUIRED_RECIPE).initChildNode(SUB_RECIPES)
        wipMainRequest.getRequestData().setWIPFlagSelection("")
        wipMainRequest.getRequestData().setWIPDataExists("")
        wipMainRequest.getRequestData().setIsWaferProcessing("")
        wipMainRequest.getRequestData().setNextSteps("")
        wipMainRequest.getRequestData().setEquipmentSelection("")
        wipMainRequest.getRequestData().setMaxTrackInQty("")
        wipMainRequest.getRequestData().setMaxTrackOutQty("")
        wipMainRequest.getRequestData().setAllowCarrierValidation("")
        wipMainRequest.getRequestData().setWIPInstruction("")
        wipMainRequest.getRequestData().initWafersDetailsSelectionAll()
        wipMainRequest.getRequestData().initContainers().initChildNode(FACTORY).initChildNode(TI_FACTORY_PROCESS)
        wipMainRequest.getRequestData().setAllowRejectsInProcess("")
        wipMainRequest.getRequestData().setAllowBinsInProcess("")

        if (isEquipment)
        {
            wipMainRequest.getRequestData().initChildNode("ProcessSpecParamInfo")
        }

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

        if (isEquipment)
        {
            def requiredTool = wipMainRequest.getRequestData().addCsNode(REQUIRED_TOOL_PLAN)
            requiredTool.addCsNode(ITEMS)
            wipMainRequest.getRequestData().addCsNode(MATERIALS_REQUIRED)
            wipMainRequest.getRequestData().addCsNode(MATERIALS_REQUIRED_FLAG)
        }

        def response = camstarService.sendWipMain(wipMainRequest)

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

        if (TiConfig.isCustomTNRRecipe())
        {
            recipeName = ""
            recipeRev = ""
            def parameters = new HashMap<String, Object>()
            parameters.put(DeoConstant.PARAM_USER_QUERY_NAME, "TI_GetPostTestRecipeName")

            def params = new HashMap<String, Object>()
            params.put("ContainerName", container.getId())
            params.put("EquipmentName", equipment.getSystemId())
            parameters.put(DeoConstant.PARAM_QUERY_PARAMETERS, params)

            def result = tiOutbound.handleUserQuery(parameters)
            result.entrySet().forEach {it ->
                {
                    def key = it.getKey() as String
                    def record = it.getValue() as HashMap
                    record.entrySet().forEach {rec ->
                        {
                            recipeName = (String) rec.getValue()
                        }
                    }
                }
            }
        }

        def subRecipesNodeList = responseData.getChildNode(REQUIRED_RECIPE).getChildNodeList(SUB_RECIPES)
        subRecipesNodeList.each {it ->
            {
                ((CsNode) it).getNodes("__listItem").each(anotherIt -> {
                    def subRecipeNode = ((CsNode) anotherIt).getChildNode("SubRecipe")
                    def subRecipe = subRecipeNode.initChildParameter("__name", false)
                    def subRecipeRev = subRecipeNode.initChildParameter("__rev", false)
                    def logicalId = ((CsNode) anotherIt).getChildParameter("SubEquipmentLogicalID")
                    def recipeSeq = ((CsNode) anotherIt).getChildParameter("RecipeSequence")

                    if (subRecipe != null)
                    {
                        def opt = container.getSubRecipeById(subRecipe.getValue())
                        def tiSubRecipe = opt.isEmpty() ? new TiSubRecipe(subRecipe.getValue()) : opt.get()
                        tiSubRecipe.setLogicalId(logicalId != null ? logicalId.getValue() : "")
                        tiSubRecipe.setRecipeSeq(recipeSeq != null ? recipeSeq.getValue() : "")
                        container.addSubRecipe(tiSubRecipe)
                    }
                })
            }
        }

        def maxTrackInQty = responseData.getMaxTrackInQty()
        def maxTrackOutQty = responseData.getMaxTrackOutQty()
        def isItemProcessing = responseData.getIsWaferProcessing()
        def allowCarrierValidation = responseData.getAllowCarrierValidation()
        def wipInstruction = responseData.getWIPInstruction()
        def waferDetailSelectionAll = responseData.getWafersDetailsSelectionAll()
        def waferDetailSelectionAllIterator = waferDetailSelectionAll.getWafersDetailsSelectionAllItems()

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
        def wipDataSetup = wipDataSetupName != null ? wipDataSetupName.getValue() : ""

        if (isEquipment)
        {
            def childNodeList = responseData.getChildNodeList("ProcessSpecParamInfo")
            childNodeList.each {it ->
                {
                    ((CsNode) it).getNodes("__listItem").each(anotherIt -> {
                        def key = ((CsNode) anotherIt).getChildParameter("ParamName")
                        def value = ((CsNode) anotherIt).getChildParameter("ParamValue")
                        if (key != null && value != null)
                        {
                            def paramName = container.getParamNameInfoById(key.getValue())
                            if (paramName.isEmpty())
                            {
                                TIParamNameInfo paramNameInfo = new TIParamNameInfo(key.getValue())
                                paramNameInfo.setParamName(key.getValue())
                                paramNameInfo.setParamValue(value.getValue())

                                container.addParamNameInfo (paramNameInfo)
                            }

                            //container.getPropertyContainer().setString(key.getValue(), value.getValue())
                        }
                    })
                }
            }
        }

        /*def requiredToolPlanNodeList = responseData.getNodes("RequiredToolPlan")
        requiredToolPlanNodeList.each { it ->
            def name = ((CsNode) it).getChildParameter("__name")
            logger.info(name.getValue());
        }*/

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        setToolPlanDetails(responseData, equipmentWrapper)

        container.setRecipe(recipeName)
        container.setRecipeRevision(recipeRev)

        equipmentWrapper.setRecipe(recipeName)
        equipmentWrapper.setRecipeRev(recipeRev)

        def oldPlanName = container.getDataCollectionPlan()
        def oldWIPFlagSelection = container.getWIPFlagSelection()
        def newWIPFlagSelection = TiUtils.parseInteger(wipFlagSelection, 0)
        // The WIP flag (TrackOut/MoveOut/...) selects the Opcenter service name used to fetch/submit
        // data collection items, so the same plan name can still carry different items across a WIP
        // flag change. Only skip the removal when neither the plan name nor the WIP flag actually changed,
        // to avoid needlessly invalidating the plan on every same-state background status poll.
        if (oldPlanName != null && !oldPlanName.isEmpty() && (oldPlanName != wipDataSetup || oldWIPFlagSelection != newWIPFlagSelection)) {
            def oldPlanOpt = materialManager.getDataCollectionPlan(container.getId() + "_" + oldPlanName)
            if (oldPlanOpt.isPresent()) {
                materialManager.removeDataCollectionPlan(oldPlanOpt.get())
            }
        }
        container.setDataCollectionPlan(wipDataSetup)

        container.setWIPFlagSelection(TiUtils.parseInteger(wipFlagSelection, 0))

        container.setItemProcessing(isItemProcessing)
        container.setAllowCarrierValidation(allowCarrierValidation)
        container.setOperatorInstruction(wipInstruction)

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

        //        def items = container.getItems()
        //        if (items != null && items.size() > 0)
        //        {
        //            container.removeAllItems()
        //        }
        waferDetailSelectionAllIterator.forEachRemaining {
            it ->
                def waferScribeNumber = it.getWaferScribeNumber()
                def itemNumber = it.getWaferNumber()
                def itemOpcenterId = it.getLotWafersItem().getId()

                def item = container.getItemById(waferScribeNumber)
                if (item.isEmpty())
                {
                    item = new Item(waferScribeNumber)
                    item.setScribeId(waferScribeNumber)
                    item.setItemNumber(itemNumber)
                    item.getPropertyContainer().setString("OpcenterId", itemOpcenterId)
                    new TiItemWrapper(item).setTrackInSelected(true)

                    container.addItem(item)
                }
        }

        def iterContainer = responseData.getContainers().getContainersItems()
        if (iterContainer.hasNext())
        {
            def factory = ((CsNode) iterContainer.next()).getChildNode(FACTORY)
            def factoryProcess = ((CsNode) factory).getChildParameter(TI_FACTORY_PROCESS)

            container.setFactoryProcess(TiUtils.parseInteger(factoryProcess.getValue(), 0))
        }

        def isPendingTrackIn = container.getWIPFlag().equals("TrackIn")
        if (isPendingTrackIn && container.requiredTrackInQty && container.getTrackInQty() == 0)
        {
            return
        }

        if (!container.getWIPFlag().equals("TrackOut")) //TiUtils.parseInteger(wipFlagSelection, 0) == 3)
        {
            def equipmentSelectionItem = responseData.getEquipmentSelection().getEquipmentSelectionItems()
            def equipmentSelection = ""
            def equipmentSelections = equipmentSelectionItem.iterator()
            while (equipmentSelections.hasNext())
            {
                def next = equipmentSelections.next()
                if (equipmentSelection.length() > 0)
                {
                    equipmentSelection += ", "
                }
                equipmentSelection += next.getName()
            }
            container.setEquipmentSelection(equipmentSelection)

            if (equipmentSelection.size() > 0)
            {
                if (!equipmentSelection.contains(equipment.getSystemId()))
                {
                    if (!container.isState(TiContainerState.ABORTED, TiContainerState.TRACKED_OUT, TiContainerState.MOVED_OUT)) //this mimics the case where the operator perform a move out from PAC, and then PAC queries the next step info
                    {
                        def localize = PacAllI18n.localize(TiCommonI18n.OPCENTERGETLOTDATA_ERROR_MESSAGE, equipmentSelection)
                        throw new DeoExecutionException(localize)
                    }
                }
                else
                {
                    if (container.isState(TiContainerState.INIT))
                    {
                        if (isPendingTrackIn)
                        {
                            container.setState(TiContainerState.MOVED_IN)
                        }
                    }
                }
            }
            else
            {
                if (container.isState(TiContainerState.INIT))
                {
                    if (container.getWIPFlag().equals("MoveOut"))
                    {
                        container.setState(TiContainerState.TRACKED_OUT)
                    }
                }
            }
        }

        equipmentWrapper.clearRequiredMaterial()

        if (isEquipment)
        {
            def materialRequiredList = responseData.getListNodes(MATERIALS_REQUIRED)

            materialRequiredList.each {it ->
                {
                    CsNode materialRequiredItemNode = it as CsNode
                    CsNode materialPart = materialRequiredItemNode.getChildNode(MATERIAL_PART)
                    CsParameter materialPartName = materialPart.getChildParameter(__NAME)
                    CsParameter materialPartRev = materialPart.getChildParameter(__REV)

                    CsParameter consumeFactor = materialRequiredItemNode.getChildParameter(CONSUME_FACTOR)
                    CsParameter alternateMaterialsCount = materialRequiredItemNode.getChildParameter(ALTERNATE_MATERIALS_COUNT)

                    equipmentWrapper.addRequiredMaterial(materialPartName.getValue() + ":" + materialPartRev.getValue() + ":" + consumeFactor.getValue() + ":" + alternateMaterialsCount.getValue())
                }
            }
        }
        container.setAllowRejectsInProcess(responseData.getAllowRejectsInProcess())
        container.setAllowBinsInProcess(responseData.getAllowBinsInProcess())
    }

    private void setToolPlanDetails(WIPMainResponseDto.ResponseData responseData, TiEquipmentWrapper equipmentWrapper)
    {
        def requiredToolPlan = responseData.getChildNode(REQUIRED_TOOL_PLAN)

        if (requiredToolPlan == null)
        {
            return
        }

        equipmentWrapper.clearRequiredTool()

        def toolPlanDetails = requiredToolPlan.getListNodes(ITEMS)
        if (toolPlanDetails.size() > 0)
        {
            equipmentWrapper.setEquipmentSetupRequired(true)
        }

        toolPlanDetails.each {it ->
            {
                CsNode toolPlanItem = it as CsNode

                CsNode toolPlanNode = toolPlanItem.getChildNode(__PARENT)
                CsParameter toolPlan = toolPlanNode.getChildParameter(__NAME)
                CsParameter itemName = toolPlanItem.getChildParameter(ITEM_NAME)
                def details = toolPlanItem.getListNodes(DETAILS)

                details.each {it2 ->
                    {
                        CsNode toolPlanItemDetails = it2 as CsNode
                        def toolFamily = toolPlanItemDetails.getChildNode(TOOL_FAMILY)
                        CsParameter toolFamilyName = toolFamily.getChildParameter(__NAME)
                        CsParameter toolFamilyQty = toolPlanItemDetails.getChildParameter(TOOL_FAMILY_QTY)
                        equipmentWrapper.addRequiredTool(toolPlan.getValue() + ":" + itemName.getValue() + ":" + toolFamilyName.getValue() + ":" + toolFamilyQty.getValue())
                    }
                }
            }
        }
    }
}