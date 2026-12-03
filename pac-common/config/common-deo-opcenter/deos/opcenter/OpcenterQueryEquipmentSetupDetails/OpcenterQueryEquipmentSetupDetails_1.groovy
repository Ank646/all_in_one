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

package opcenter.OpcenterQueryEquipmentSetupDetails

import de.znt.camstar.dto.base.CsNode
import de.znt.camstar.dto.base.CsParameter
import de.znt.camstar.semisuite.service.dto.EquipmentSetupRequest
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to set up equipment.<br/><br/>
It constructs an <b>EquipmentSetupRequest</b> and sends the request to Opcenter. 
If the response is not successful, an error description is retrieved from the exception data, logged, and a <b>DeoExecutionException</b> is thrown. 
If the response is successful, the following steps are performed:
<ul>
    <li>Retrieve and set the current resource change count.</li>
    <li>Retrieve and set the recipe name and revision.</li>
    <li>Clear existing tools in use and required tools from the equipment wrapper.</li>
    <li>Update the tools in use based on the response data.</li>
    <li>Check for tool plan details and update the equipment wrapper if any tool plans are required.</li>
</ul>
The response from the Opcenter service is processed to update the equipment wrapper with the necessary details and tools required for the setup.
''')
class OpcenterQueryEquipmentSetupDetails_1
{

    public static final String TOOL_PLAN_PROCESS_TYPE = "ToolPlanProcessType"
    public static final String TOOL_PLAN              = "ToolPlan"
    public static final String TOOLS_IN_USE           = "ToolsInUse"
    public static final String TOOL_PLAN_DETAILS      = "ToolPlanDetails"
    public static final String RESOURCE_CHANGE_COUNT  = "ResourceChangeCount"
    public static final String ITEM_NAME              = "ItemName"
    public static final String DETAIL                 = "Detail"
    public static final String TOOL_FAMILY_QTY        = "ToolFamilyQty"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    /*@DeoBinding(id="Container")
    Container container*/

    @DeoExecute
    public void execute()
    {
        def request = new EquipmentSetupRequest()
        def shopFloor = TiConfig.getShopFloor()
        if (TiConfig.getCrossShopFloor())
        {
            request.setServiceType("EquipmentSetup")
        }
        else
        {
            request.setServiceType(shopFloor + "EquipmentSetup")
        }
        request.getInputData().setResource(equipment.getSystemId())
        /*def toolPlanLot = request.getInputData().initNameChildParameter("ToolPlanLot")
        toolPlanLot.setValue(container.getId())*/
        def toolPlanProcessType = request.getInputData().initNameChildParameter(TOOL_PLAN_PROCESS_TYPE)
        toolPlanProcessType.setValue("NORMAL")
        request.removeExecute()
        request.getRequestData().addCsNode(TOOL_PLAN)
        request.getRequestData().addCsNode(TOOLS_IN_USE)
        request.getRequestData().addCsNode(TOOL_PLAN_DETAILS)
        request.getRequestData().addCsNode(RESOURCE_CHANGE_COUNT)

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        equipmentWrapper.clearToolInUse()
        equipmentWrapper.clearRequiredTool()

        def response = camstarService.equipmentSetup(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        equipmentWrapper.setCurrResourceChangeCount(responseData.getResourceChangeCount())

        def recipe = responseData.getRecipe()
        def recipeName = recipe.getName()
        def recipeRev = recipe.getRev()
        equipmentWrapper.setRecipe(recipeName)
        equipmentWrapper.setRecipeRev(recipeRev)

        def toolsInUse = responseData.getToolsInUse()
        def toolsInUseItems = toolsInUse.getToolsInUseItems()
        def iterator = toolsInUseItems.iterator()
        while (iterator.hasNext())
        {
            def toolsInUseItem = iterator.next()
            def toolName = toolsInUseItem.getName()

            equipmentWrapper.addToolInUse(toolName)
        }

        def toolPlanDetails = responseData.getListNodes(TOOL_PLAN_DETAILS)
        if (toolPlanDetails.size() > 0)
        {
            //            def processJob = processJobManager.getProcessJobByContainerId(container.getId())
            //            if (processJob != null)
            //            {
            //                def job = processJob.get()
            //                def wrapper = new TiProcessJobWrapper(job)
            equipmentWrapper.setEquipmentSetupRequired(true)
            //            }
        }

        toolPlanDetails.each {it ->
            {
                CsNode toolPlanItem = it as CsNode
                CsParameter itemName = toolPlanItem.getChildParameter(ITEM_NAME)
                CsParameter detail = toolPlanItem.getChildParameter(DETAIL)
                CsParameter toolFamilyQty = toolPlanItem.getChildParameter(TOOL_FAMILY_QTY)

                equipmentWrapper.addRequiredTool(responseData.getToolPlan() + ":" + itemName.getValue() + ":" + detail.getValue() + ":" + toolFamilyQty.getValue())
            }
        }
    }
}