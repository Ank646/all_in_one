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

package eap.EapValidateRecipeParameter

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.ItemNotFoundException
import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.deo.triggerprovider.secs.SecsControl
import de.znt.pac.mapping.MappingManager
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.rms.jmsparser.common.RecipeParameter
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.ti.scenario.TiOutbound_RMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO validates the recipe parameters or uploads and validates the process program.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>If `queryVid` is true:
        <ul>
            <li>Retrieves the first recipe from the process job.</li>
            <li>Extracts recipe parameter keys and prepares equipment and RMS parameter maps.</li>
            <li>Delegates the request to query variable values to the <b>Equipment</b> outbound trigger.</li>
            <li>Populates the equipment and RMS parameter maps with queried and recipe values, respectively.</li>
            <li>Compares the equipment and RMS recipe parameters.</li>
        </ul>
    </li>
    <li>Else:
        <ul>
            <li>Retrieves the first recipe from the process job.</li>
            <li>Extracts the PPID and delegates the request to upload the process program to the <b>Equipment</b> outbound trigger.</li>
            <li>Delegates the request to validate the recipe to the <b>RMS</b> outbound trigger.</li>
        </ul>
    </li>
</ul>
''')
class EapValidateRecipeParameter_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "QueryVid")
    Boolean queryVid = true

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "TiOutbound_RMS")
    TiOutbound_RMS tiOutboundRms

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding
    Boolean useMapping = false

    List<String> ecNameList = new ArrayList<>()
    List<String> svNameList = new ArrayList<>()
    List<String> rmsEcNameList = new ArrayList<>()
    List<String> rmsSvNameList = new ArrayList<>()

    SecsControl secsControl

    @DeoExecute
    public void execute()
    {
        if (queryVid)
        {
            if (useMapping)
            {
                def schemaComponent = getMappingManager().getSchemaComponentByName("RMS", "RecipeParameter")
                schemaComponent.getSchemaItems().forEach {item -> {
                    if (item.getUnit().equalsIgnoreCase("EC"))
                    {
                        rmsEcNameList.add(item.getName())
                        ecNameList.add(item.getDescription())
                    }
                    if (item.getUnit().equalsIgnoreCase("SV") || item.getUnit().equalsIgnoreCase("DV"))
                    {
                        rmsSvNameList.add(item.getName())
                        svNameList.add(item.getDescription())
                    }
                }}

                List<RecipeParameter> rmsRecipeParameters = new ArrayList<>()

                Map<String, Object> parameters = new HashMap<>()
                parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, ecNameList.toArray(new String[ecNameList.size()]))

                def result = tiOutbound.handleS2F13EquipmentConstantRequest(equipment.getId(), parameters)
                def resultArray = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList<String>

                if (resultArray != null && rmsEcNameList.size() == resultArray.size())
                {
                    for (i in 0..< rmsEcNameList.size()) {
                        RecipeParameter recipeParameter = new RecipeParameter()
                        recipeParameter.setName(rmsEcNameList.get(i))
                        String value = resultArray.get(i) as String

                        value = formatString(value)
                        recipeParameter.setValue(value)

                        rmsRecipeParameters.add(recipeParameter)
                    }
                }

                parameters = new HashMap<>()
                parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, svNameList.toArray(new String[svNameList.size()]))

                result = tiOutbound.handleS1F3QueryVariableValue(equipment.getId(), parameters)
                resultArray = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList<String>

                if (resultArray != null && rmsSvNameList.size() == resultArray.size())
                {
                    for (i in 0..< rmsSvNameList.size()) {
                        RecipeParameter recipeParameter = new RecipeParameter()
                        recipeParameter.setName(rmsSvNameList.get(i))
                        String value = resultArray.get(i) as String

                        value = formatString(value)
                        recipeParameter.setValue(value)

                        rmsRecipeParameters.add(recipeParameter)
                    }
                }

                def recipe = processJob.getRecipes().get(0)

                tiOutboundRms.handleValidateRecipe(equipment.getSystemId(), recipe.getEquipmentRecipeName(), null, rmsRecipeParameters, new ArrayList(), new byte[0], new HashMap<String, String>())
            }
            else
            {
                def recipe = processJob.getRecipes().get(0)
                String[] recipeParameterKey = recipe.getPropertyContainer().getStringArray(DeoConstant.PARAM_RECIPE_PARAMETERS_KEY, "")

                if (recipeParameterKey != null)
                {
                    for (i in 0..<recipeParameterKey.length) {
                        def key = recipeParameterKey[i]
                        def variableType = findVariable(key)
                        if (variableType.equalsIgnoreCase("EC"))
                        {
                            rmsEcNameList.add(key)
                            ecNameList.add(key)
                        }
                        if (variableType.equalsIgnoreCase("SV") || variableType.equalsIgnoreCase("DV"))
                        {
                            rmsSvNameList.add(key)
                            svNameList.add(key)
                        }
                    }

                    List<RecipeParameter> rmsRecipeParameters = new ArrayList<>()

                    Map<String, Object> parameters = new HashMap<>()
                    parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, ecNameList.toArray(new String[ecNameList.size()]))

                    def result = tiOutbound.handleS2F13EquipmentConstantRequest(equipment.getId(), parameters)
                    def resultArray = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList<String>

                    if (resultArray != null && rmsEcNameList.size() == resultArray.size())
                    {
                        for (i in 0..< rmsEcNameList.size()) {
                            RecipeParameter recipeParameter = new RecipeParameter()
                            recipeParameter.setName(rmsEcNameList.get(i))
                            String value = resultArray.get(i) as String

                            value = formatString(value)
                            recipeParameter.setValue(value)

                            rmsRecipeParameters.add(recipeParameter)
                        }
                    }

                    parameters = new HashMap<>()
                    parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, svNameList.toArray(new String[svNameList.size()]))

                    result = tiOutbound.handleS1F3QueryVariableValue(equipment.getId(), parameters)
                    resultArray = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList<String>

                    if (resultArray != null && rmsSvNameList.size() == resultArray.size())
                    {
                        for (i in 0..< rmsSvNameList.size()) {
                            RecipeParameter recipeParameter = new RecipeParameter()
                            recipeParameter.setName(rmsSvNameList.get(i))
                            String value = resultArray.get(i) as String

                            value = formatString(value)
                            recipeParameter.setValue(value)

                            rmsRecipeParameters.add(recipeParameter)
                        }
                    }

                    tiOutboundRms.handleValidateRecipe(equipment.getSystemId(), recipe.getEquipmentRecipeName(), null, rmsRecipeParameters, new ArrayList(), new byte[0], new HashMap<String, String>())
                }
            }
        }
        else
        {
            def recipe = processJob.getRecipes().get(0)

            def ppid = recipe.getEquipmentRecipeName()
            def parameters = new HashMap<String, Object>()
            parameters.put(DeoConstant.PARAM_CMD, ppid)

            def result = tiOutbound.handleS7F5UploadProcessProgram(equipment.getId(), parameters)

            def recipeBody = result.get(ppid) as byte[]

            tiOutboundRms.handleValidateRecipe(equipment.getSystemId(), recipe.getEquipmentRecipeName(), recipeBody, new ArrayList<>(), new ArrayList(), new byte[0], new HashMap<String, String>())
        }
    }

    public void compareHashMap(Map<String, String> eqpPar, Map<String, String> rmsPar)
    {
        if (eqpPar.size() != rmsPar.size())
        {
            String errorDescription = PacAllI18n.localize(TiCommonI18n.EAPVALIDATERECIPEPARAMETER_ERROR_PARAMETERSIZEDIFFERENT)
            throw new DeoExecutionException(errorDescription)
        }

        for (Map.Entry<String, String> entry : eqpPar.entrySet())
        {
            String key = entry.getKey();
            String value = entry.getValue();

            // Check if the key exists in map2
            if (!rmsPar.containsKey(key))
            {
                String errorDescription = PacAllI18n.localize(TiCommonI18n.EAPVALIDATERECIPEPARAMETER_ERROR_PARAMETERNOTFOUND, key)

                throw new DeoExecutionException(errorDescription)
            }

            String rmsVal = rmsPar.get(key)

            // Check if the value for the key in map1 matches the value in map2
            if (rmsVal != value)
            {
                String errorDescription = PacAllI18n.localize(TiCommonI18n.EAPVALIDATERECIPEPARAMETER_ERROR_VALUEMISMATCH, key, value, rmsVal)

                throw new DeoExecutionException(errorDescription)
            }
        }
    }

    MappingManager getMappingManager()
    {
        return ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(MappingManager.class)
    }

    String findVariable(String s)
    {
        secsControl = TiUtils.getSecsControl(equipment.getId())
        try
        {
            secsControl.translateEcVid(s)
            return "EC"
        }
        catch (ItemNotFoundException e)
        {
            try
            {
                secsControl.translateDvVid(s)
                return "DV"
            }
            catch (ItemNotFoundException e1)
            {
                secsControl.translateDvVid(s)
                return "SV"
            }
        }
    }

    private String formatString(String value)
    {
        if (value.equalsIgnoreCase("true"))
        {
            value = "True"
        }
        if (value.equalsIgnoreCase("false"))
        {
            value = "False"
        }
        return value
    }
}