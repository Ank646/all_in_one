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

package eap.EapValidateRMSRecipeAvailabilityMultiEqp

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.recipe.Recipe
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.PacConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.rms.jmsparser.common.ParserEnum
import de.znt.rms.jmsparser.common.RecipeParameter
import de.znt.ti.scenario.TiOutbound_RMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO validates the recipe availability for a given container.<br/><br/>
If the WIP flag is "TrackIn" and the recipe name is available, it delegates the request to the <b>RMS</b> outbound trigger to query the recipe details. 
The DEO retrieves various recipe details such as:
<ul>
  <li>Recipe name</li>
  <li>Description</li>
  <li>Revision</li>
  <li>Equipment recipe name</li>
  <li>File name</li>
  <li>Golden recipe flag</li>
  <li>Recipe body</li>
  <li>Format</li>
  <li>Parameters</li>
  <li>Sequence</li>
  <li>Software version</li>
  <li>State</li>
</ul>
If the retrieved recipe body is empty, it throws an error indicating failure to get the recipe body. 
The DEO constructs a Recipe domain object with the retrieved details and adds it to the process job.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_RMS.TRIGGER_REQUEST_RECIPE, category = TiOutbound_RMS.CATEGORY_OPCENTER, provider = TiOutbound_RMS.PROVIDER),
    ])
class EapValidateRMSRecipeAvailabilityMultiEqp_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Ti-Outbound_RMS")
    TiOutbound_RMS tiOutbound

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute(input = "TiContainer")
    public void execute(TiContainer container)
    {
        def processJob = container.getProcessJob()

        def recipeName = ""

        if (equipment.getId() == "SECS")
        {
            recipeName = container.getRecipe()
        }
        else
        {
            recipeName = container.getPropertyContainer().getString(equipment.getId() + "_Recipe","")
        }

        def wipFlag = container.getWIPFlag()

        if (wipFlag.equals("TrackIn") && (recipeName == null || recipeName.length() <= 0))
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPVALIDATERMSRECIPEAVAILABILITY_ERROR_FAILTOGETRECIPE, container.getId())
            throw new DeoExecutionException(errorMessage)
        }
        else if (wipFlag.equals("TrackIn"))
        {
            def directoryList = PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".RecipeDirectory", "").split(",")
            def directorySeparator = PacConfig.getStringProperty("RmsScenario." + equipment.getId() + ".RecipeDirectorySeparator", "")
            def rmsIncludeRecipeDir = PacConfig.getBooleanProperty("RmsScenario." + equipment.getId() + ".RmsIncludeDir", false)

            for (int i = 0; i < directoryList.length; i++)
            {
                def queryRecipeName = rmsIncludeRecipeDir && directoryList[i].length() > 0 ? directoryList[i] + directorySeparator + recipeName : recipeName
                def resultMap = tiOutbound.handleRequestRecipe(equipment.getSystemId(), queryRecipeName, true)

                String rmsRecipeName = resultMap.get(DeoConstant.PARAM_RECIPE_NAME)
                String rmsDescription = resultMap.get(DeoConstant.PARAM_DESCRIPTION)
                String rmsRevision = resultMap.get(DeoConstant.PARAM_REVISION) as String
                String rmsEqpRecipeName = resultMap.get(DeoConstant.PARAM_EQP_RECIPE_NAME)
                String rmsFileName = resultMap.get(DeoConstant.PARAM_FILE_NAME)
                boolean rmsIsGoldenRecipeFlag = resultMap.get(DeoConstant.PARAM_GOLDEN_RECIPE_FLAG)
                byte[] rmsRecipeBody = resultMap.get(DeoConstant.PARAM_RECIPE_BODY) as byte[]
                ParserEnum.RecipeFormat rmsRecipeFormat = resultMap.get(DeoConstant.PARAM_FORMAT) as ParserEnum.RecipeFormat
                String rmsRecipeFormatStr = rmsRecipeFormat == null ? null : rmsRecipeFormat.toString()
                List<RecipeParameter> rmsRecipeParameterList = resultMap.get(DeoConstant.PARAM_PARAMETERS) as List<RecipeParameter>
                String rmsSequence = resultMap.get(DeoConstant.PARAM_SEQUENCE)
                String rmsSoftwareVersion = resultMap.get(DeoConstant.PARAM_SOFTWARE_VERSION)
                ParserEnum.RecipeState rmsRecipeState = resultMap.get(DeoConstant.PARAM_STATE) as ParserEnum.RecipeState
                String rmsRecipeStateStr = rmsRecipeState == null ? null : rmsRecipeState.toString()
                String rmsSourceName = resultMap.get(DeoConstant.PARAM_SOURCE_NAME)

                if (rmsRecipeBody.length == 0)
                {
                    def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPVALIDATERMSRECIPEAVAILABILITY_ERROR_FAILTOGETRECIPEBODY, recipeName)
                    throw new DeoExecutionException(errorMessage)
                }

                def recipeParametersKeyArrayList = new ArrayList<String>()
                def recipe = new Recipe(equipment.getId() + "_" + rmsRecipeName)
                recipe.getPropertyContainer().setString(DeoConstant.PARAM_DESCRIPTION, rmsDescription)
                recipe.setRevision(rmsRevision)
                recipe.setEquipmentRecipeName(rmsEqpRecipeName)
                recipe.getPropertyContainer().setString(DeoConstant.PARAM_FILE_NAME, rmsFileName)
                recipe.getPropertyContainer().setBoolean(DeoConstant.PARAM_GOLDEN_RECIPE_FLAG, rmsIsGoldenRecipeFlag)
                recipe.setRecipeBody(rmsRecipeBody)
                recipe.getPropertyContainer().setString(DeoConstant.PARAM_RECIPE_FORMAT, rmsRecipeFormatStr)

                for (RecipeParameter recipeParameter : rmsRecipeParameterList)
                {
                    recipeParameter.getValidationType()
                    def recipeParameterName = recipeParameter.getName()
                    def recipeParameterValue = recipeParameter.getValue()
                    recipe.setRecipeParameter(recipeParameterName, recipeParameterValue)
                    recipeParametersKeyArrayList.add(recipeParameterName)
                }

                String[] recipeParametersKeyArray = recipeParametersKeyArrayList.toArray(new String[recipeParametersKeyArrayList.size()])
                recipe.getPropertyContainer().setStringArray(DeoConstant.PARAM_RECIPE_PARAMETERS_KEY, recipeParametersKeyArray)
                recipe.getPropertyContainer().setString(DeoConstant.PARAM_SEQUENCE, rmsSequence)
                recipe.getPropertyContainer().setString(DeoConstant.PARAM_SOFTWARE_VERSION, rmsSoftwareVersion)
                recipe.getPropertyContainer().setString(DeoConstant.PARAM_RECIPE_STATE, rmsRecipeStateStr)
                recipe.getPropertyContainer().setString(DeoConstant.PARAM_SOURCE_NAME, rmsSourceName)

                processJob.addRecipe(recipe)
            }
        }
    }
}