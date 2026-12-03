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

package rms.RmsReleaseRecipe

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.rms.jmsparser.parserclass.inbound.request.ReleaseRecipeRequest
import de.znt.services.rms.TiRmsService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external RMS service to release a recipe.<br/><br/>
It constructs a <b>ReleaseRecipeRequest</b> with parameters such as equipment name, recipe name, and reason. 
If the status indicates a failure, an error is logged and an exception is thrown. 
If successful, an information message is displayed on PAC UI indicating the successful release of the RMS recipe.
''')
class RmsReleaseRecipe_1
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

    @DeoBinding(id = "Reason")
    String reason

    @DeoExecute
    public void execute()
    {
        def request = new ReleaseRecipeRequest()
        request.setEquipmentName(equipment)
        request.setRecipeName(recipeName)
        request.setReason(reason)

        def reply = tiRmsService.releaseRecipe(request)
        def messageStatus = reply.getMessageStatus()
        def code = messageStatus.getCode()
        def message = messageStatus.getMessage()
        if (!messageStatus.getStatus())
        {
            logger.error("RMS error " + code + ": " + message)
            throw new DeoExecutionException("RMS error " + code + ": " + message)
        }

        uiLogger.info("RMS release recipe success:" + message)
    }
}