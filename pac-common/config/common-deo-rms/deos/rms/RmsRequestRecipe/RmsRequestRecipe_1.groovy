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

package rms.RmsRequestRecipe

import de.znt.pac.RMSRecipeConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.rms.jmsparser.parserclass.inbound.request.RequestRecipeRequest
import de.znt.services.rms.TiRmsService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external RMS service to request a recipe.<br/><br/>
It constructs a <b>RequestRecipeRequest</b> with parameters such as equipment name, recipe name, and an optional flag indicating if the recipe body is required.  
If the status indicates a failure, an error is logged and an exception is thrown.  
If successful, various details about the recipe, such as name, description, revision, equipment recipe name, file name, golden recipe flag, recipe body, files, zip file, format, parameters, type, sequence, software version, state, and upload source name, are stored in a result map and returned for further use.
''')
class RmsRequestRecipe_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding(id = "TiRmsService")
    TiRmsService tiRmsService

    @DeoBinding(id = "Equipment")
    String equipment

    @DeoBinding(id = "RecipeName")
    String recipeName

    @DeoBinding(id = "IsRecipeBodyRequired")
    Boolean isRecipeBodyRequired

    @DeoExecute(result = "ResultMap")
    public Map execute()
    {
        def request = new RequestRecipeRequest()
        request.setEquipmentName(equipment)
        request.setRecipeName(recipeName)
        if (isRecipeBodyRequired != null)
        {
            request.setIsBodyRequired(isRecipeBodyRequired)
        }
        def reply = null

        try
        {
            reply = tiRmsService.requestRecipe(request)
        }
        catch (NullPointerException e)
        {
            e.printStackTrace()
            throw new DeoExecutionException("Unable to get a valid response from RMS")
        }

        def messageStatus = reply.getMessageStatus()
        def code = messageStatus.getCode()
        def message = messageStatus.getMessage()
        if (!messageStatus.getStatus())
        {
            logger.error("RMS error " + code + ": " + message)
            throw new DeoExecutionException("RMS error " + code + ": " + message)
        }

        uiLogger.info("[RMS] Request Recipe ${recipeName}: " + message)

        def recipe = reply.getRecipe()
        def name = recipe.getName()
        def description = recipe.getDescription()
        def revision = reply.getRevision()
        def eqpRecipeName = reply.getEquipmentFileName()
        def fileName = reply.getFileName()
        def flag = reply.getGoldenRecipeFlag()
        def body = reply.getRecipeBody()
        def files = reply.getRecipeFiles()
        def zip = reply.getRecipeFilesZip()
        def format = reply.getRecipeFormat()
        def parameters = reply.getRecipeParameters()
        def type = reply.getRecipeType()
        def sequence = reply.getSequence()
        def version = reply.getSoftwareVersion()
        def state = reply.getState()
        def sourceName = reply.getUploadSourceName()

        Map<String, Object> resultMap = new HashMap<>()
        resultMap.put(RMSRecipeConstant.RECIPE_NAME, name)
        resultMap.put(RMSRecipeConstant.DESCRIPTION, description)
        resultMap.put(RMSRecipeConstant.REVISION, revision)
        resultMap.put(RMSRecipeConstant.EQP_RECIPE_NAME, eqpRecipeName)
        resultMap.put(RMSRecipeConstant.FILE_NAME, fileName)
        resultMap.put(RMSRecipeConstant.GOLDEN_RECIPE_FLAG, flag)
        resultMap.put(RMSRecipeConstant.RECIPE_BODY, body)
        resultMap.put(RMSRecipeConstant.FILES, files)
        resultMap.put(RMSRecipeConstant.ZIP_FILE, zip)
        resultMap.put(RMSRecipeConstant.FORMAT, format)
        resultMap.put(RMSRecipeConstant.PARAMETERS, parameters)
        resultMap.put(RMSRecipeConstant.TYPE, type)
        resultMap.put(RMSRecipeConstant.SEQUENCE, sequence)
        resultMap.put(RMSRecipeConstant.SOFTWARE_VERSION, version)
        resultMap.put(RMSRecipeConstant.STATE, state)
        resultMap.put(RMSRecipeConstant.SOURCE_NAME, sourceName)

        return resultMap
    }
}