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

package secs.SecsHandleS7F5DownloadProcessProgramRequest

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.secs.dto.S7F6ProcessProgramData
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_RMS
import de.znt.zsecs.SecsMessage
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsBinary
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles S7F5 requests from equipment through the external SECS/GEM service.<br/><br/>
It retrieves the PPID (process program identifier) from the incoming SECS message. If the PPID is invalid, an exception is thrown. 
The DEO then delegates the request to the external <b>RMS</b> system using the <b>handleRequestRecipe</b> method to obtain the recipe body. 
The recipe body is included in the response message, which is built and returned as an <b>S7F6ProcessProgramData</b> message. 
Depending on the configuration, the recipe body can be set in either ASCII or binary format.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_RMS.TRIGGER_REQUEST_RECIPE, category = TiOutbound.CATEGORY_RMS, provider = TiOutbound.PROVIDER)
    ])
class SecsHandleS7F5DownloadProcessProgramRequest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_RMS")
    private TiOutbound_RMS tiOutbound_RMS

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute(input = ["SecsMessage"], result = "Result")
    public SecsMessage execute(SecsMessage secsMessage)
    {
        String ppid = secsMessage.getData().getValueList().get(0);
        if (ppid == null || ppid == "")
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSHANDLES7F5DOWNLOADPROCESSPROGRAMREQUEST_ERROR_MESSAGE, ppid)
            throw new DeoExecutionException(errorMessage)
        }

        def resultMap = tiOutbound_RMS.handleRequestRecipe(equipment.getSystemId(), ppid, true)
        byte[] recipeBody = resultMap.get(DeoConstant.PARAM_RECIPE_BODY) as byte[]

        def response = new S7F6ProcessProgramData()
        response.getData().setPPID(new SecsAsciiItem(ppid as String))
        if (TiConfig.useAsciiForRecipeDownload(equipment.getId()))
        {
            response.getData().setPPBODY(new SecsAsciiItem(new String(recipeBody as byte[])))
        }
        else
        {
            response.getData().setPPBODY(new SecsBinary(recipeBody as byte[]))
        }

        return response.buildMessage();
    }
}