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

package rms.RmsHandleRequestEquipmentRecipeUpload

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.RMSRecipeConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.rms.jmsparser.common.ParserEnum
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentRecipeUploadReply
import de.znt.rms.jmsparser.parserclass.outbound.request.RequestEquipmentRecipeUploadRequest
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to upload an equipment recipe.<br/><br/>
It extracts the recipe name from the incoming request and constructs a parameter map with the recipe name.  
The DEO then delegates the upload of the process program to the equipment outbound by invoking <b>handleS7F5UploadProcessProgram</b> with the parameters.   
Upon successful upload, a <b>RequestEquipmentRecipeUploadReply</b> is constructed with the recipe body, recipe file name, recipe type, and a successful message status, which is then returned to the RMS system.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S7F5_UPLOAD_PROCESS_PROGRAM, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class RmsHandleRequestEquipmentRecipeUpload_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "RequestEquipmentRecipeUploadRequest")
    RequestEquipmentRecipeUploadRequest requestBase

    @DeoBinding
    Equipment equipment

    @DeoExecute(result = "Result")
    public RequestEquipmentRecipeUploadReply execute()
    {
        def reply = new RequestEquipmentRecipeUploadReply()
        try
        {
            def recipePrefix = TiConfig.getRecipePrefix()
            def recipeSuffix = TiConfig.getRecipeSuffix()
            def ppid = recipePrefix + requestBase.getRecipeName() + recipeSuffix

            reply.setMessageStatus(false, -1, "Not executed")

            def handlingThruFormattedRecipe = TiConfig.isRecipeHandlingThruFormattedRecipe()
            def s7F5Supported = TiConfig.isRecipeUploadThruS7F5Supported()
            if (!handlingThruFormattedRecipe && s7F5Supported)
            {
                def parameters = new HashMap<String, Object>()
                parameters.put(RMSRecipeConstant.PPID, ppid)

                def result = tiOutbound.handleS7F5UploadProcessProgram(equipment.getId(), parameters)

                def body = result.get(ppid)

                reply.setMessageStatus(true, 0, "Successful")
                reply.setRecipeBody(body as byte[])
                reply.setRecipeFileName(ppid)
                reply.setRecipeType(ParserEnum.RecipeType.Standard)
            }
            else
            {
                def parameters = new LinkedHashMap<String, Object>()
                parameters.put(RMSRecipeConstant.PPID, ppid)

                def result = tiOutbound.handleS7F25FormattedProcessProgramRequest(equipment.getId(), parameters)

                def body = result.get(ppid)

                reply.setMessageStatus(true, 0, "Successful")
                reply.setRecipeBody(body as byte[])
                reply.setRecipeFileName(ppid)
                reply.setRecipeType(ParserEnum.RecipeType.Standard)
            }
        }
        catch (Exception e)
        {
            reply.setMessageStatus(false, -1, e.getMessage())
        }
        return reply
    }
}