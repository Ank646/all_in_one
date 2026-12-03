package secs.EqpVerifyAndSelectRecipe

import de.znt.pac.DeoConstant
import de.znt.pac.PacAllConfig
import de.znt.pac.TiConfig
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.ti.scenario.TiOutbound_EQUIPMENT

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EqpVerifyAndSelectRecipe_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding
    Equipment equipment



    @DeoBinding
    TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "SelectProcessProgramCmd")
    private String selectProcessProgramCmd = "PP_SELECT"

    @DeoExecute(input=["TiContainer"])
    public void execute(TiContainer container)
    {
        def verifyRecipeList = TiConfig.doVerifyRecipeList()
        def selectRecipe = TiConfig.doSelectRecipe()
        def currentRecipe = container.getRecipe()
        if (verifyRecipeList) {
            def result = tiOutboundEQUIPMENT.handleS7F19RequestProcessProgramList(equipment.getId())
            List recipeList = result.get("PpidList") as List
            logger.info("Recipe List = $recipeList")
            String equipmentRecipeName = TiConfig.getRecipePrefix() + currentRecipe + TiConfig.getRecipeSuffix()
            if (!recipeList.contains(equipmentRecipeName)){
                throw new DeoExecutionException(PacAllI18n.localize(EqpVerifyAndSelectRecipe_1.class, "EqpLoadProcessProgram.RecipeNotAvailableOnEquipment.Message", currentRecipe, equipment.getSystemId()))
            }
        }

        if (selectRecipe) {
            def selectProcessProgramMap = new HashMap<String, Object>()
            def selectRecipeMap = new HashMap<String, Object>()
            selectRecipeMap.put(DeoConstant.PARAM_PPID, currentRecipe)
            selectProcessProgramMap.put(DeoConstant.PARAM_CMD, selectProcessProgramCmd)
            selectProcessProgramMap.put(DeoConstant.PARAM_CMD_PARAMETERS, selectRecipeMap)
            tiOutboundEQUIPMENT.handleS2F41SelectProcessProgram(equipment.getId(), selectProcessProgramMap)

            uiLogger.info("Selected recipe '" + currentRecipe + "' for processing.")
        }
    }
}