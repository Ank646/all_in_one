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

package de.znt.ti.scenario

import de.znt.pac.dataobject.RMSRecipe
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.rms.jmsparser.common.ParserEnum
import de.znt.rms.jmsparser.common.RecipeParameter

@DeoParameterRegistration(name = TiOutbound_RMS.NAME, type = TiOutbound_RMS.class)
class TiOutbound_RMS
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                                          = "TI-Outbound_RMS"
    public static final String TRIGGER_HOLD_RECIPE                           = "HoldRecipe"
    public static final String TRIGGER_RELEASE_RECIPE                        = "ReleaseRecipe"
    public static final String TRIGGER_REQUEST_RECIPE                        = "RequestRecipe"
    public static final String TRIGGER_REQUEST_RMS_STATUS                    = "RequestRMSStatus"
    public static final String TRIGGER_UPDATE_RECIPE_USAGE                   = "UpdateRecipeUsage"
    public static final String TRIGGER_UPLOAD_RECIPE                         = "UploadRecipe"
    public static final String TRIGGER_VALIDATE_RECIPE                       = "ValidateRecipe"
    public static final String TRIGGER_REQUEST_RECIPE_LIST                   = "RequestRecipeList"
    public static final String TRIGGER_REQUEST_BATCH_UPDATE_RECIPE_BODY_LIST = "RequestBatchUpdateRecipeBodyList"

    public static final String BINDING_REASON                  = "Reason"
    public static final String BINDING_IS_RECIPE_BODY_REQUIRED = "IsRecipeBodyRequired"
    public static final String BINDING_RECIPE_FILE_NAME        = "RecipeFileName"
    public static final String BINDING_RECIPE_BODY             = "RecipeBody"
    public static final String BINDING_RECIPE_FILES            = "RecipeFiles"
    public static final String BINDING_RECIPE_FILES_ZIP        = "RecipeFilesZip"
    public static final String BINDING_RECIPE_PARAMETER        = "RecipeParameters"
    public static final String BINDING_RECIPE_TYPE             = "RecipeType"
    public static final String BINDING_IS_EQUIPMENT_SPECIFIC   = "IsEquipmentSpecific"
    public static final String BINDING_IS_ENGINEERING          = "IsEngineering"
    public static final String BINDING_RESULT_MAP              = "ResultMap"
    public static final String BINDING_RMS_RECIPE_LIST         = "RMSRecipeList"
    public static final String BINDING_RECIPE_CONTEXT_KEY      = "ContextKey"

    @DeoTrigger(id = TRIGGER_HOLD_RECIPE, category = CATEGORY_RMS, sortSequence = 1000,
        description = "This DEO trigger should be used to hold a recipe in RMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_RECIPE, type = String.class),
            @DeoParameter(id = BINDING_REASON, type = String.class)
        ])
    public void handleHoldRecipe(String equipment, String recipeName, String reason)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment, (BINDING_RECIPE): recipeName, (BINDING_REASON): reason]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_HOLD_RECIPE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_RELEASE_RECIPE, category = CATEGORY_RMS, sortSequence = 1001,
        description = "This DEO trigger should be used to release a recipe in RMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_RECIPE, type = String.class),
            @DeoParameter(id = BINDING_REASON, type = String.class)
        ])
    public void handleReleaseRecipe(String equipment, String recipeName, String reason)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment, (BINDING_RECIPE): recipeName, (BINDING_REASON): reason]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_RELEASE_RECIPE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_REQUEST_RECIPE, category = CATEGORY_RMS, sortSequence = 1002,
        description = "This DEO trigger should be used to request a recipe from RMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_RECIPE, type = String.class),
            @DeoParameter(id = BINDING_IS_RECIPE_BODY_REQUIRED, type = Boolean.class)
        ], result = @DeoParameter(id = BINDING_RESULT_MAP, type = Map.class))
    public Map<String, Object> handleRequestRecipe(String equipment, String recipeName, Boolean isRecipeBodyRequired)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment, (BINDING_RECIPE): recipeName, (BINDING_IS_RECIPE_BODY_REQUIRED): isRecipeBodyRequired]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_REQUEST_RECIPE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_REQUEST_RMS_STATUS, category = CATEGORY_RMS, sortSequence = 1003,
        description = "This DEO trigger should be used to request the RMS status",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_RECIPE, type = String.class)
        ])
    public void handleRequestRMSStatus(String equipment, String recipeName)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment, (BINDING_RECIPE): recipeName]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_REQUEST_RMS_STATUS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_UPDATE_RECIPE_USAGE, category = CATEGORY_RMS, sortSequence = 1004,
        description = "This DEO trigger should be used to update the usage of a recipe in RMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_RECIPE, type = String.class)
        ])
    public void handleUpdateRecipeUsage(String equipment, String recipeName)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment, (BINDING_RECIPE): recipeName]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_UPDATE_RECIPE_USAGE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_UPLOAD_RECIPE, category = CATEGORY_RMS, sortSequence = 1005,
        description = "This DEO trigger should be used to upload a recipe to RMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_RECIPE, type = String.class),
            @DeoParameter(id = BINDING_RECIPE_FILE_NAME, type = String.class),
            @DeoParameter(id = BINDING_RECIPE_BODY, type = Object.class),
            @DeoParameter(id = BINDING_RECIPE_PARAMETER, type = List.class),
            @DeoParameter(id = BINDING_RECIPE_TYPE, type = ParserEnum.RecipeType.class),
            @DeoParameter(id = BINDING_RECIPE_FILES, type = List.class),
            @DeoParameter(id = BINDING_RECIPE_FILES_ZIP, type = Object.class),
            @DeoParameter(id = BINDING_IS_EQUIPMENT_SPECIFIC, type = Boolean.class),
            @DeoParameter(id = BINDING_IS_ENGINEERING, type = Boolean.class)
        ])
    public void handleUploadRecipe(String equipment, String recipeName, String recipeFileName, byte[] recipeBody, List<RecipeParameter> recipeParameters, ParserEnum.RecipeType recipeType, List<Map<String, byte[]>> recipeFiles,
                                   byte[] recipeFilesZip,
                                   Boolean isEquipmentSpecific, Boolean isEngineering)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)            : equipment,
                                               (BINDING_RECIPE)               : recipeName,
                                               (BINDING_RECIPE_FILE_NAME)     : recipeFileName,
                                               (BINDING_RECIPE_BODY)          : recipeBody,
                                               (BINDING_RECIPE_PARAMETER)     : recipeParameters,
                                               (BINDING_RECIPE_TYPE)          : recipeType,
                                               (BINDING_RECIPE_FILES)         : recipeFiles,
                                               (BINDING_RECIPE_FILES_ZIP)     : recipeFilesZip,
                                               (BINDING_IS_EQUIPMENT_SPECIFIC): isEquipmentSpecific,
                                               (BINDING_IS_ENGINEERING)       : isEngineering]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_UPLOAD_RECIPE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_VALIDATE_RECIPE, category = CATEGORY_RMS, sortSequence = 1006,
        description = "This DEO trigger should be used to validate a recipe in RMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_RECIPE, type = String.class),
            @DeoParameter(id = BINDING_RECIPE_BODY, type = Object.class),
            @DeoParameter(id = BINDING_RECIPE_PARAMETER, type = List.class),
            @DeoParameter(id = BINDING_RECIPE_FILES, type = List.class),
            @DeoParameter(id = BINDING_RECIPE_FILES_ZIP, type = Object.class),
            @DeoParameter(id = BINDING_RECIPE_CONTEXT_KEY, type = Map.class)
        ])
    public void handleValidateRecipe(String equipment, String recipeName, byte[] recipeBody, List<RecipeParameter> recipeParameters, List<Map<String, byte[]>> recipeFiles, byte[] recipeFilesZip, Map<String, String> contextKey)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)         : equipment,
                                               (BINDING_RECIPE)            : recipeName,
                                               (BINDING_RECIPE_BODY)       : recipeBody,
                                               (BINDING_RECIPE_PARAMETER)  : recipeParameters,
                                               (BINDING_RECIPE_FILES)      : recipeFiles,
                                               (BINDING_RECIPE_FILES_ZIP)  : recipeFilesZip,
                                               (BINDING_RECIPE_CONTEXT_KEY): contextKey]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_VALIDATE_RECIPE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_REQUEST_RECIPE_LIST, category = CATEGORY_RMS, sortSequence = 1007,
        description = "This DEO trigger should be used to request the list of recipes from RMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class)
        ], result = @DeoParameter(id = BINDING_RMS_RECIPE_LIST, type = List.class))
    public List<RMSRecipe> handleRequestRecipeList(String equipment)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_REQUEST_RECIPE_LIST, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_REQUEST_BATCH_UPDATE_RECIPE_BODY_LIST, category = CATEGORY_RMS, sortSequence = 1008,
        description = "This DEO trigger should be used to execute a batch update of recipe bodies in RMS",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleRequestBatchUpdateRecipeBodyList(HashMap<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_RMS, TRIGGER_REQUEST_BATCH_UPDATE_RECIPE_BODY_LIST, bindingMap)
    }
}
