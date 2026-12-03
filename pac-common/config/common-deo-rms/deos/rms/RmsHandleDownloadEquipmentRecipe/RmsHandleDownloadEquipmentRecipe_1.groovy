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

package rms.RmsHandleDownloadEquipmentRecipe

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.rms.jmsparser.parserclass.outbound.reply.DownloadEquipmentRecipeReply
import de.znt.rms.jmsparser.parserclass.outbound.request.DownloadEquipmentRecipeRequest
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to download an equipment recipe.<br/><br/>
It extracts the recipe name and recipe body from the incoming request and constructs a parameter map with these values.   
The DEO then delegates the download of the process program to the equipment outbound by invoking <b>handleS7F3DownloadProcessProgram</b> with the parameters.   
Upon successful download, a <b>DownloadEquipmentRecipeReply</b> is constructed with a successful message status and returned to the RMS system.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S7F3_DOWNLOAD_PROCESS_PROGRAM, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class RmsHandleDownloadEquipmentRecipe_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "DownloadEquipmentRecipeRequest")
    DownloadEquipmentRecipeRequest request

    @DeoBinding
    Equipment equipment

    @DeoExecute(result = "Result")
    public DownloadEquipmentRecipeReply execute()
    {
        def reply = new DownloadEquipmentRecipeReply()
        try
        {
            def recipePrefix = TiConfig.getRecipePrefix()
            def recipeSuffix = TiConfig.getRecipeSuffix()
            def ppid = recipePrefix + request.getRecipeName() + recipeSuffix
            def body = request.getRecipeBody()

            reply.setMessageStatus(false, -1, "Not executed")

            def handlingThruFormattedRecipe = TiConfig.isRecipeHandlingThruFormattedRecipe()
            def s7F3Supported = TiConfig.isRecipeDownloadThruS7F3Supported()
            if (!handlingThruFormattedRecipe && s7F3Supported)
            {
                def parameters = new HashMap<String, Object>()
                parameters.put(DeoConstant.PARAM_RECIPE_ID, ppid)
                parameters.put(DeoConstant.PARAM_RECIPE_BODY, body)
                tiOutbound.handleS7F3DownloadProcessProgram(equipment.getId(), parameters)

                reply.setMessageStatus(true, 0, "Successful")
            }
            else
            {
                def recipeBodyInString = new String(body)
                def parameters = new LinkedHashMap<String, Object>()
                parameters.put(DeoConstant.PARAM_RECIPE_ID, ppid)
                parameters.put(DeoConstant.PARAM_RECIPE_BODY, recipeBodyInString)
                tiOutbound.handleS7F23FormattedProcessProgramSend(equipment.getId(), parameters)

                reply.setMessageStatus(true, 0, "Successful")
            }
        }
        catch (Exception e)
        {
            reply.setMessageStatus(false, -1, e.getMessage())
        }
        return reply
    }
}