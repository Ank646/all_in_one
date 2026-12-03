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

package secs.SecsPerformProcessProgramSelection

import de.znt.discretemfg.domainobject.job.ProcessJobState
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the selection and execution of a process program for a given container.<br/><br/>
It first retrieves the current process job, the recipe ID from the container, and the previous process recipe from the equipment.
If the previous process recipe is null, it directly executes the process program.
If the recipe ID from the container differs from the previous process recipe, it checks for any running process jobs with conflicting recipes.
If a conflict is found, an error message is thrown. Otherwise, it proceeds to execute the process program.

The <b>executeProcessProgram</b> method is responsible for:<br/>

<ul>
<li>Deleting the existing process program through the <b>Equipment</b> outbound trigger using the <b>handleS7F17DeleteProcessProgram</b> method.</li>
<li>Downloading the new process program through the <b>Equipment</b> outbound trigger using the <b>handleS7F3DownloadProcessProgram</b> method.</li>
<li>Selecting the process program through the <b>Equipment</b> outbound trigger using the <b>handleS2F41SelectProcessProgram</b> method.</li>
<li>Updating the equipment's property container with the new recipe ID.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S7F17_DELETE_PROCESS_PROGRAM, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S7F3_DOWNLOAD_PROCESS_PROGRAM, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S2F41_SELECT_PROCESS_PROGRAM, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class SecsPerformProcessProgramSelection_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "SelectProcessProgramCmd")
    private String selectProcessProgramCmd = "PP_SELECT"

    @DeoBinding
    boolean isS7f1Required = false

    @DeoBinding
    boolean isPPSelectRequired = true

    @DeoBinding
    boolean isPPDeleteRequired = true

    @DeoExecute(input = ["TiContainer"])
    public void execute(TiContainer container)
    {
        def currentProcessJob = container.getProcessJob()
        def recipeIdContainer = container.getRecipe()
        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def prevProcessRecipe = equipmentWrapper.getPrevProcessRecipe()

        if (prevProcessRecipe == null)
        {
            executeProcessProgram(currentProcessJob, true, true)
        }
        else if (recipeIdContainer != prevProcessRecipe)
        {
            def deleteRecipe = true
            def downloadRecipe = true
            def currentProcessJobId = container.getProcessJob().getId()
            def processJobList = processJobManager.getProcessJobs()
            for (def processJob : processJobList)
            {
                if (processJob.getId() != currentProcessJobId && (processJob.getDOState() == ProcessJobState.PROCESSING || processJob.getDOState() == TiContainerState.TRACKED_IN || processJob.getDOState() == TiContainerState.START_READY || processJob.getDOState() == ProcessJobState.INIT))
                {
                    Optional<TiContainer> mainContainer = processJob.getMainContainer()
                    if (mainContainer.isPresent()) {
                        def runningContainer = mainContainer.get()
                        def runningRecipe = runningContainer.getRecipe()

                        if (recipeIdContainer == runningRecipe && TiConfig.doSkipRunningRecipeDownload())
                        {
                            deleteRecipe = false
                            downloadRecipe = false
                        }
                        else if (recipeIdContainer != runningRecipe && TiConfig.doSkipRecipeDeleteOnJobProcessing())
                        {
                            deleteRecipe = false
                        }
                        else
                        {
                            def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSPERFORMPROCESSPROGRAMSELECTION_NOTALLOWDELETEPROCESSPROGRAMERROR_MESSAGE, processJob.getId(), runningRecipe)
                            throw new DeoExecutionException(errorMessage)
                        }
                    }
                    else
                    {
                        def errorMessage = PacAllI18n.localize(TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, processJob.getId())
                        throw new DeoExecutionException(errorMessage)
                    }
                }
            }

            executeProcessProgram(currentProcessJob, deleteRecipe, downloadRecipe)
        }
    }

    private void sendS7F1ProcessProgramInquire(TiProcessJob currentProcessJob)
    {
        def mainContainer = currentProcessJob.getMainContainer()
        if (mainContainer.isPresent())
        {
            def container = mainContainer.get()

            def recipeSuffix = TiConfig.getRecipeSuffix()
            def recipe = container.getRecipe() + recipeSuffix
            def recipeBodyLength = container.getRecipeBodyLength()

            def parameters = new HashMap<String, Object>()
            parameters.put(DeoConstant.PARAM_PPID, recipe)
            parameters.put(DeoConstant.PARAM_LENGTH, recipeBodyLength)

            tiOutboundEQUIPMENT.handleS7F1ProcessProgramLoadInquire(equipment.getId(), parameters)
        }
    }

    private void executeProcessProgram(TiProcessJob currentProcessJob, Boolean deleteRecipe, Boolean downloadRecipe)
    {

        if (isPPDeleteRequired && deleteRecipe)
        {
            def deletePpidParameter = new HashMap<String, Object>()
            try
            {
                tiOutboundEQUIPMENT.handleS7F17DeleteProcessProgram(equipment.getId(), deletePpidParameter)
            }
            // Do not error out as recipe deletion failure likely indicate there is no recipe to delete on the equipment
            catch (Exception ignored) {}
        }

        if (isS7f1Required && downloadRecipe)
        {
            sendS7F1ProcessProgramInquire(currentProcessJob)
        }

        def recipes = currentProcessJob.getRecipes()
        if (recipes.size() > 0)
        {
            def recipe = recipes.get(0)
            def recipeBody = recipe.getRecipeBody()
            if (recipeBody.length == 0)
            {
                def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSPERFORMPROCESSPROGRAMSELECTION_FAILTOGETRECIPEBODYFROMJOBERROR_MESSAGE, recipe.getId(), currentProcessJob.getId())
                throw new DeoExecutionException(errorMessage)
            }
            def recipePrefix = TiConfig.getRecipePrefix()
            def recipeSuffix = TiConfig.getRecipeSuffix()
            if (downloadRecipe)
            {
                def handlingThruFormattedRecipe = TiConfig.isRecipeHandlingThruFormattedRecipe()
                def s7F3Supported = TiConfig.isRecipeDownloadThruS7F3Supported()
                if (!handlingThruFormattedRecipe && s7F3Supported)
                {
                    def downloadProcessProgramMap = new HashMap<String, Object>()
                    downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_ID, recipePrefix + recipe.getId() + recipeSuffix)
                    downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_BODY, recipeBody)
                    tiOutboundEQUIPMENT.handleS7F3DownloadProcessProgram(equipment.getId(), downloadProcessProgramMap)
                }
                else
                {
                    def recipeBodyInString = new String(recipeBody)
                    def downloadProcessProgramMap = new LinkedHashMap<String, Object>()
                    downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_ID, recipePrefix + recipe.getId() + recipeSuffix)
                    downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_BODY, recipeBodyInString)
                    tiOutboundEQUIPMENT.handleS7F23FormattedProcessProgramSend(equipment.getId(), downloadProcessProgramMap)
                }
            }

            if (isPPSelectRequired)
            {
                def selectProcessProgramMap = new HashMap<String, Object>()
                def selectRecipeMap = new HashMap<String, Object>()
                selectRecipeMap.put(DeoConstant.PARAM_PPID, recipe.getId() + recipeSuffix)
                selectProcessProgramMap.put(DeoConstant.PARAM_CMD, selectProcessProgramCmd)
                selectProcessProgramMap.put(DeoConstant.PARAM_CMD_PARAMETERS, selectRecipeMap)
                tiOutboundEQUIPMENT.handleS2F41SelectProcessProgram(equipment.getId(), selectProcessProgramMap)

                def equipmentWrapper = new TiEquipmentWrapper(equipment)
                equipmentWrapper.setPrevProcessRecipe(recipe.getId())

                def infoMessage = PacAllI18n.localize(TiCommonI18n.SECSPERFORMPROCESSPROGRAMSELECTION_RECIPELOADTOEQPINFO_MESSAGE, recipe.getId(), equipment.getSystemId())
                logger.info(infoMessage)
            }
        }
        else
        {
            def errorMessage = "Recipe object not found for ${currentProcessJob.getId()}"
            throw new DeoExecutionException(errorMessage)
        }
    }
}