/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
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

package secs.SecsPerformProcessProgramSelectionMultiEqp

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentResourceManager
import de.znt.pac.DeoConstant
import de.znt.pac.PacConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComponent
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
class SecsPerformProcessProgramSelectionMultiEqp_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "EquipmentResourceManager")
    private EquipmentResourceManager equipmentResourceManager

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager tiProcessJobManager

    @DeoExecute(input = ["TiContainer"])
    public void execute(TiContainer container)
    {
        def currentProcessJob = container.getProcessJob()

        equipmentResourceManager.getAllEquipments().each { equipment ->
            def recipeId = equipment.getId() == "SECS" ? container.getRecipe() : container.getPropertyContainer().getString(equipment.getId() + "_Recipe", "")
            def sameRecipe = false

            tiProcessJobManager.getProcessJobs().each {tiProcessJob ->
                if (tiProcessJob != currentProcessJob && (tiProcessJob.getDOState() == TiContainerState.TRACKED_IN || tiProcessJob.getDOState() == TiContainerState.PROCESSING || tiProcessJob.getDOState() == TiContainerState.START_READY))
                {
                    tiProcessJob.getContainers().each {otherContainer ->
                        def otherRecipeId = equipment.getId() == "SECS" ? otherContainer.getRecipe() : otherContainer.getPropertyContainer().getString(equipment.getId() + "_Recipe", "")
                        if (otherRecipeId == recipeId)
                        {
                            sameRecipe = true
                        }
                    }
                }
            }
            if (sameRecipe)
            {
                currentProcessJob.getPropertyContainer().setBoolean(equipment.getId() + "_RecipeLoaded", true)
            }
            else
            {
                executeRecipeManagement(equipment, currentProcessJob, container)
                currentProcessJob.getPropertyContainer().setBoolean(equipment.getId() + "_RecipeLoaded", PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".RecipeLoadedOnDownload", false))
            }
        }

        equipmentResourceManager.getAllEquipments().each { equipment ->
            if (currentProcessJob.getPropertyContainer().getBoolean(equipment.getId() + "_RecipeLoaded", false))
            {
                executeRecipeSelection(equipment, currentProcessJob, container)
            }
        }
    }

    private void executeRecipeManagement(Equipment equipment, TiProcessJob currentProcessJob, TiContainer container)
    {
        def isPPDeleteRequired = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".DeleteRecipe", false)
        def isPPDownloadRequired = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".DownloadRecipe", false)
        def isPPLoadInquireRequired = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".RecipeLoadInquire", false)

        if (isPPDeleteRequired)
        {
            def deletePpidParameter = new HashMap<String, Object>()
            tiOutboundEQUIPMENT.handleS7F17DeleteProcessProgram(equipment.getId(), deletePpidParameter)
        }

        if (isPPDownloadRequired)
        {
            def recipeId = equipment.getId() == "SECS" ? container.getRecipe() : container.getPropertyContainer().getString(equipment.getId() + "_Recipe", "")

            def directoryList = PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".RecipeDirectory", "").split(",")
            def directorySeparator = PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".RecipeDirectorySeparator", "")
            def rmsIncludeRecipeDir = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".RmsIncludeDir", false)
            def toolRecipeIncludeRecipeDir = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".ToolRecipeIncludeDir", false)

            for (int i = 0; i < directoryList.length; i++)
            {
                def eqpRecipeName = toolRecipeIncludeRecipeDir && directoryList[i].length() > 0 ? directoryList[i] + directorySeparator + recipeId : recipeId
                def rmsRecipeName = rmsIncludeRecipeDir && directoryList[i].length() > 0 ? directoryList[i] + directorySeparator + recipeId : recipeId
                def rmsRecipe = equipment.getId() + "_" + rmsRecipeName
                def recipe = currentProcessJob.getRecipe(rmsRecipe)
                def recipeBody = recipe.getRecipeBody()
                if (recipeBody.length == 0)
                {
                    def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSPERFORMPROCESSPROGRAMSELECTION_FAILTOGETRECIPEBODYFROMJOBERROR_MESSAGE, recipe.getId(), currentProcessJob.getId())
                    throw new DeoExecutionException(errorMessage)
                }

                if (isPPLoadInquireRequired)
                {
                    def loadInquireMap = new HashMap<String, Object>()
                    loadInquireMap.put(DeoConstant.PARAM_PPID, eqpRecipeName)
                    loadInquireMap.put(DeoConstant.PARAM_LENGTH, recipeBody.length)

                    tiOutboundEQUIPMENT.handleS7F1ProcessProgramLoadInquire(equipment.getId(), loadInquireMap)
                }

                def downloadProcessProgramMap = new HashMap<String, Object>()
                downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_ID, eqpRecipeName)
                downloadProcessProgramMap.put(DeoConstant.PARAM_RECIPE_BODY, recipeBody)
                tiOutboundEQUIPMENT.handleS7F3DownloadProcessProgram(equipment.getId(), downloadProcessProgramMap)
            }
            def message = TiUtils.createSuccessMessage(messageManager, "Downloaded recipe " + recipeId + " for " + equipment.getSystemId(), currentProcessJob)
            messageManager.addMessage(message)
        }
    }

    private void executeRecipeSelection(Equipment equipment, TiProcessJob currentProcessJob, TiContainer container)
    {
        def isPPSelectRequired = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".SelectRecipe", false)

        if (isPPSelectRequired)
        {
            def selectProcessProgramCmd = PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".SelectRecipeCmd", "PP_SELECT")
            def selectProcessProgramRecipeField = PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".SelectRecipeField", "RECIPEID")
            def recipeId = equipment.getId() == "SECS" ? container.getRecipe() : container.getPropertyContainer().getString(equipment.getId() + "_Recipe", "")

            def selectProcessProgramMap = new HashMap<String, Object>()
            def selectRecipeMap = new HashMap<SecsComponent, SecsComponent>()
            selectRecipeMap.put(new SecsAsciiItem(selectProcessProgramRecipeField), new SecsAsciiItem(recipeId))
            selectProcessProgramMap.put(DeoConstant.PARAM_CMD, selectProcessProgramCmd)
            selectProcessProgramMap.put(DeoConstant.PARAM_CMD_PARAMETERS, selectRecipeMap)
            def recipeSelectAck = tiOutboundEQUIPMENT.handleS2F41GeneralHostCommandWithReturnAck(equipment.getId(), selectProcessProgramMap)
            if (recipeSelectAck != 0x00 as byte && recipeSelectAck != 0x04 as byte)
            {
                def recipeAlreadySelectedAck = Arrays.asList(PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".RecipeAlreadyRunningAck", "").split(","))
                def stopAndReSelectAck = Arrays.asList(PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".StopAndReSelectAck", "").split(","))

                if (recipeAlreadySelectedAck.contains(recipeSelectAck.toString()))
                {
                    currentProcessJob.getPropertyContainer().setBoolean(equipment.getId() + "_RecipeLoaded", true)
                    def message = TiUtils.createSuccessMessage(messageManager, "Recipe " + recipeId + " already running for " + equipment.getSystemId(), currentProcessJob)
                    messageManager.addMessage(message)
                }
                else if (stopAndReSelectAck.contains(recipeSelectAck.toString()))
                {
                    def stopProcessProgramCmd = PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".StopRecipeCmd", "STOP")

                    def stopParameters = new HashMap<String, Object>()
                    stopParameters.put(DeoConstant.PARAM_CMD, stopProcessProgramCmd)

                    tiOutboundEQUIPMENT.handleS2F41GeneralHostCommand(equipment.getId(), stopParameters)

                    recipeSelectAck = tiOutboundEQUIPMENT.handleS2F41GeneralHostCommandWithReturnAck(equipment.getId(), selectProcessProgramMap)
                    if (recipeSelectAck != 0x00 as byte && recipeSelectAck != 0x04 as byte)
                    {
                        def errorMessage = "Unable to select recipe for " + equipment.getSystemId()
                        throw new DeoExecutionException(errorMessage)
                    }
                }
                else
                {
                    def errorMessage = "Unable to select recipe for " + equipment.getSystemId()
                    throw new DeoExecutionException(errorMessage)
                }

                def waitForRecipeSelectedEvent = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".WaitForRecipeSelectedEvent", false)
                if (!waitForRecipeSelectedEvent)
                {
                    currentProcessJob.getPropertyContainer().setBoolean(equipment.getId() + "_RecipeLoaded", true)
                }
            }
            else
            {
                def message = TiUtils.createSuccessMessage(messageManager, "Selected recipe " + recipeId + " for " + equipment.getSystemId(), currentProcessJob)
                messageManager.addMessage(message)
            }

            def equipmentWrapper = new TiEquipmentWrapper(equipment)
            equipmentWrapper.setPrevProcessRecipe(recipeId)
        }
        else
        {
            currentProcessJob.getPropertyContainer().setBoolean(equipment.getId() + "_RecipeLoaded", true)
        }
    }
}