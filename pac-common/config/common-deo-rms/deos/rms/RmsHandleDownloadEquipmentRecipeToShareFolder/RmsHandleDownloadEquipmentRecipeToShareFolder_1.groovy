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

package rms.RmsHandleDownloadEquipmentRecipeToShareFolder

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.mapping.MappingManager
import de.znt.rms.jmsparser.parserclass.outbound.reply.DownloadEquipmentRecipeReply
import de.znt.rms.jmsparser.parserclass.outbound.request.DownloadEquipmentRecipeRequest
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_FILE
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to download a recipe file to share folder.<br/><br/>
It extracts the recipe name and recipe body from the incoming request and constructs a parameter map with these values.   
The DEO then delegvates the download of the recipe file to the file outbound with the parameters.   
Upon successful download, a <b>DownloadEquipmentRecipeReply</b> is constructed with a successful message status and returned to the RMS system.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_FILE.TRIGGER_SAVE_FILE, category = TiOutbound.CATEGORY_FILE, provider = TiOutbound.PROVIDER)
    ])
class RmsHandleDownloadEquipmentRecipeToShareFolder_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    MappingManager mappingManager

    @DeoBinding
    TiOutbound_FILE tiOutbound

    @DeoBinding
    String schemaName

    @DeoBinding
    String sourceSchemaComponentName

    @DeoBinding
    String fileExtension = null

    @DeoBinding
    DownloadEquipmentRecipeRequest request

    @DeoExecute(result = "Result")
    public DownloadEquipmentRecipeReply execute()
    {
        def reply = new DownloadEquipmentRecipeReply()
        try
        {
            def sourceSchemaComponent = mappingManager.getSchemaComponentByName(schemaName, sourceSchemaComponentName)
            def sourceDetails = sourceSchemaComponent == null ? null : sourceSchemaComponent.getSchemaItems().get(0)

            String remotePath = sourceDetails == null ? null : sourceDetails.getName()
            String username = sourceDetails == null ? null : sourceDetails.getUnit()
            String encryptedPassword = sourceDetails == null ? null : sourceDetails.getDescription()

            def fileName = request.getRecipeName()
            if (fileExtension != null && fileExtension.length() > 0)
            {
                fileName = fileName + fileExtension
            }

            def fileContent = request.getRecipeBody()

            Map<String, Object> inParameters = new HashMap<>()
            inParameters.put(TiOutbound_FILE.BINDING_SOURCE, remotePath)
            inParameters.put(TiOutbound_FILE.BINDING_FILE_NAME, fileName)
            inParameters.put(TiOutbound_FILE.BINDING_FILE_CONTENT, fileContent)
            inParameters.put(TiOutbound_FILE.BINDING_USER_NAME, username)
            inParameters.put(TiOutbound_FILE.BINDING_ENCRYPTED_PASSWORD, encryptedPassword)

            tiOutbound.handleSaveFile(inParameters)

            reply.setMessageStatus(true, 0, "Successful")
        }
        catch (Exception e)
        {
            reply.setMessageStatus(false, -1, e.getMessage())
        }

        return reply
    }
}