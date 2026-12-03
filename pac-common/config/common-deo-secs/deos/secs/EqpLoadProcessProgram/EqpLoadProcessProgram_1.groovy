package secs.EqpLoadProcessProgram

import de.znt.pac.DeoConstant
import de.znt.pac.PacAllConfig
import de.znt.pac.TiConfig
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.ti.scenario.TiOutbound_EQUIPMENT

@CompileStatic
@Deo(description='''
Set up recipe on equipment.
Includes:
1. Delete Recipe
2. Download Recipe
3. Verify Recipe Listing
4. Select Recipe (PP-SELECT)
''')
class EqpLoadProcessProgram_1 {

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "SelectProcessProgramCmd")
    private String selectProcessProgramCmd = "PP_SELECT"

    @DeoExecute(input=["TiContainer"])
    public void execute(TiContainer container)
    {
        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def currentProcessJob = container.getProcessJob()
        def recipe = currentProcessJob.getRecipes().get(0)
        def recipeBody = recipe.getRecipeBody()
        def compareRecipe = TiConfig.doCompareRecipe()
        def deleteRecipe = TiConfig.doDeleteRecipe()
        def downloadRecipe = TiConfig.doDownloadRecipe()
        def verifyRecipeList = TiConfig.doVerifyRecipeList()
        def selectRecipe = TiConfig.doSelectRecipe()
        if (recipeBody.length == 0)
        {
            throw new DeoExecutionException(PacAllI18n.localize(EqpLoadProcessProgram_1.class, "EqpLoadProcessProgram.FailToGetRecipeBodyFromJobError.Message", recipe.getId(), currentProcessJob.getId()))
        }

        if (compareRecipe) {
            def uploadProcessProgramMap = new HashMap<String, Object>()
            uploadProcessProgramMap.put(DeoConstant.PARAM_PPID,recipe.getId())
            def result = tiOutboundEQUIPMENT.handleS7F5UploadProcessProgram(equipment.getId(), uploadProcessProgramMap)
            byte[] currentRecipeBody = result.get(recipe.getId()) as byte[]
            downloadRecipe = currentRecipeBody != recipeBody
            uiLogger.info("Existing recipe '" + recipe.getId() + "' " + (downloadRecipe ? "does not match" : "matches") + " recipe in RMS")
        }

        if (downloadRecipe && deleteRecipe) {
            def deletePpidParameter = new HashMap<String, Object>()
            tiOutboundEQUIPMENT.handleS7F17DeleteProcessProgram(equipment.getId(), deletePpidParameter)
            downloadRecipe = true
            uiLogger.info("Deleted existing recipe '" + recipe.getId() + "' on equipment")
        }

        if (downloadRecipe) {
            def downloadProcessProgramMap = new HashMap<String, Object>()
            downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_ID, recipe.getId())
            downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_BODY, recipeBody)
            tiOutboundEQUIPMENT.handleS7F3DownloadProcessProgram(equipment.getId(), downloadProcessProgramMap)

            equipment.getPropertyContainer().setString("PrevProcessRecipe", recipe.getId())
            logger.info(PacAllI18n.localize(EqpLoadProcessProgram_1.class, "EqpLoadProcessProgram.RecipeLoadToEqpInfo.Message", recipe.getId(), equipment.getSystemId()))

            uiLogger.info("Downloaded recipe '" + recipe.getId() + "' to equipment")
        }

        if (verifyRecipeList) {
            def result = tiOutboundEQUIPMENT.handleS7F19RequestProcessProgramList(equipment.getId())
            List recipeList = result.get("PpidList") as List
            logger.info("Recipe List = $recipeList")
            String equipmentRecipeName = TiConfig.getRecipePrefix() + recipe.getId() + TiConfig.getRecipeSuffix()
            if (!recipeList.contains(equipmentRecipeName)){
                throw new DeoExecutionException(PacAllI18n.localize(EqpLoadProcessProgram_1.class, "EqpLoadProcessProgram.RecipeNotAvailableOnEquipment.Message", recipe.getId(), equipment.getSystemId()))
            }
        }

        if (selectRecipe) {
            def selectProcessProgramMap = new HashMap<String, Object>()
            def selectRecipeMap = new HashMap<String, Object>()
            selectRecipeMap.put(DeoConstant.PARAM_PPID, recipe.getId())
            selectProcessProgramMap.put(DeoConstant.PARAM_CMD, selectProcessProgramCmd)
            selectProcessProgramMap.put(DeoConstant.PARAM_CMD_PARAMETERS, selectRecipeMap)
            tiOutboundEQUIPMENT.handleS2F41SelectProcessProgram(equipment.getId(), selectProcessProgramMap)

            uiLogger.info("Selected recipe '" + recipe.getId() + "' for processing.")
        }
    }
}