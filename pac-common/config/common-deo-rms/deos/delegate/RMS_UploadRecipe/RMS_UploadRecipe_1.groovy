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

package delegate.RMS_UploadRecipe

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.rms.jmsparser.common.ParserEnum
import de.znt.rms.jmsparser.common.RecipeParameter
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_RMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>RMS</b> outbound trigger for uploading a recipe
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_RMS.TRIGGER_UPLOAD_RECIPE, category = TiOutbound.CATEGORY_RMS, provider = TiOutbound.PROVIDER)
    ])
class RMS_UploadRecipe_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_RMS")
    TiOutbound_RMS tiOutbound

    @DeoBinding(id = "Equipment")
    String equipment

    @DeoBinding(id = "RecipeFileName")
    String recipeFileName

    @DeoBinding(id = "RecipeBody")
    Object recipeBody

    @DeoBinding(id = "RecipeParameter_Name")
    String[] recipeParameter_Name

    @DeoBinding(id = "RecipeParameter_Description")
    String[] recipeParameter_Desc

    @DeoBinding(id = "RecipeParameter_Value")
    String[] recipeParameter_Value

    @DeoBinding(id = "RecipeParameter_Max")
    String[] recipeParameter_Max

    @DeoBinding(id = "RecipeParameter_Min")
    String[] recipeParameter_Min

    @DeoBinding(id = "RecipeParameter_UOM")
    String[] recipeParameter_UOM

    @DeoBinding(id = "RecipeParameter_ValidationType")
    String[] recipeParameter_ValidationType

    @DeoBinding(id = "RecipeParameter_ValidValues")
    String[] recipeParameter_ValidValues

    @DeoBinding(id = "RecipeType")
    String recipeType

    @DeoBinding(id = "IsEquipmentSpecific")
    Boolean isEquipmentSpecific

    @DeoBinding(id = "IsEngineering")
    Boolean isEngineering

    @DeoExecute
    public void execute()
    {
        List<RecipeParameter> recipeParameterList = new ArrayList<>()
        for (i in 0..<recipeParameter_Name.length)
        {
            RecipeParameter param = new RecipeParameter()
            param.setName(recipeParameter_Name[i])
            param.setDescription(recipeParameter_Desc[i])
            param.setValue(recipeParameter_Value[i])
            param.setMax(Double.parseDouble(recipeParameter_Max[i]))
            param.setMin(Double.parseDouble(recipeParameter_Min[i]))
            param.setUOM(recipeParameter_UOM[i])
            def validationType = ParserEnum.ValidationType.valueOf(ParserEnum.ValidationType.class, recipeParameter_ValidationType[i])
            param.setValidationType(validationType)
            param.setValidValues(recipeParameter_ValidValues[i])

            recipeParameterList.add(param)
        }

        def rcpType = ParserEnum.RecipeType.valueOf(ParserEnum.RecipeType.class, recipeType)
        tiOutbound.handleUploadRecipe(equipment, recipeFileName, recipeFileName, (byte[]) recipeBody, recipeParameterList, rcpType, new ArrayList(), new byte[0], isEquipmentSpecific, isEngineering)
    }
}