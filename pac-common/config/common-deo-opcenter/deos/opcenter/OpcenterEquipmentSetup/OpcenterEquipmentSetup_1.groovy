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

package opcenter.OpcenterEquipmentSetup

import de.znt.camstar.semisuite.service.dto.EquipmentSetupRequest
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.material.TiTool
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.util.CamstarUtils
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to set up equipment.<br/><br/>
It constructs an <b>EquipmentSetupRequest</b> with the following parameters:
<ul>
    <li>Current resource change count</li>
    <li>Recipe name and revision</li>
    <li>Tool list</li>
    <li>Tool plan</li>
</ul>
The response is processed to check for errors. 
If the response is unsuccessful and the error is not a "no change" error, the error message is logged, and an exception is thrown. 
If successful, a success message is created and added to the message manager with the completion message from Opcenter.
''')
class OpcenterEquipmentSetup_1
{

    public static final String TOOL_PLAN = "ToolPlan"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    /*    @DeoBinding(id="Container")
        Container container*/

    @DeoBinding(id = "ToolList")
    List<String> toolList

    @DeoBinding(id = "ProcessJobManager")
    TiProcessJobManager processJobManager

    @DeoExecute
    public void execute()
    {
        if (TiConfig.isSkipEquipmentSetup())
        {
            for (TiContainer container : processJobManager.getProcessJobs().get(0).getContainers() )
            {
                if (container.isDOState(TiContainerState.TRACKED_IN, TiContainerState.PROCESSING, TiContainerState.COMPLETED, TiContainerState.MOVED_OUT, TiContainerState.START_READY, TiContainerState.TRACKED_OUT))
                {
                    return
                }
            }
        }

        EquipmentSetupRequest request = new EquipmentSetupRequest(equipment.getSystemId())
        def shopFloor = TiConfig.getShopFloor()
        if (TiConfig.getCrossShopFloor())
        {
            request.setServiceType("EquipmentSetup")
        }
        else
        {
            request.setServiceType(shopFloor + "EquipmentSetup")
        }

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def currResourceChangeCount = equipmentWrapper.getCurrResourceChangeCount()
        request.getInputData().setResourceChangeCount(currResourceChangeCount)

        def recipe = request.getInputData().getRecipe()
        recipe.setName(equipmentWrapper.getRecipe())
        recipe.setRev(equipmentWrapper.getRecipeRevision())
        for (i in 0..<toolList.size())
        {
            def item = request.getInputData().getTools().addToolsItem()
            item.setName(toolList.get(i))
        }

        // Update ToolPlan
        def toolPlanNode = request.getInputData().initNameChildParameter(TOOL_PLAN)
        List<TiTool> requiredToolList = TiUtils.parseRequiredTool(equipmentWrapper.getRequiredTool())
        if (requiredToolList != null && requiredToolList.size() > 0)
        {
            def requiredTool = requiredToolList.get(0)
            toolPlanNode.setValue(requiredTool.getToolPlan())
        }

        def response = camstarService.equipmentSetup(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            if (!CamstarUtils.isNoChangeError(response))
            {
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }
            else
            {
                if (!errorDescription.contains("EquipmentSetup_E0003"))
                {
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
                else
                {
                    response.getResponseData().setCompletionMsg("No change detected")
                }
            }
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg())
        messageManager.addMessage(message)
    }
}