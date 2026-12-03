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

package rms.RmsHandleRequestShareFolderEquipmentRecipeUpload

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.mapping.MappingManager
import de.znt.rms.jmsparser.common.ParserEnum
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentRecipeUploadReply
import de.znt.rms.jmsparser.parserclass.outbound.request.RequestEquipmentRecipeUploadRequest
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_FILE
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to upload a recipe file in share folder.<br/><br/>
It extracts the recipe name from the incoming request and constructs a parameter map with the recipe name.  
The DEO then delegates the upload of the file content to the file outbound with the parameters.   
Upon successful upload, a <b>RequestEquipmentRecipeUploadReply</b> is constructed with the recipe body, recipe file name, recipe type, and a successful message status, which is then returned to the RMS system.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_FILE.TRIGGER_READ_FILE, category = TiOutbound.CATEGORY_FILE, provider = TiOutbound.PROVIDER)
    ])
class RmsHandleRequestShareFolderEquipmentRecipeUpload_1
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
    RequestEquipmentRecipeUploadRequest requestBase

    @DeoExecute(result = "Result")
    public RequestEquipmentRecipeUploadReply execute()
    {
        def reply = new RequestEquipmentRecipeUploadReply()
        try
        {
            def sourceSchemaComponent = mappingManager.getSchemaComponentByName(schemaName, sourceSchemaComponentName)
            def sourceDetails = sourceSchemaComponent == null ? null : sourceSchemaComponent.getSchemaItems().get(0)

            String remotePath = sourceDetails == null ? null : sourceDetails.getName()
            String username = sourceDetails == null ? null : sourceDetails.getUnit()
            String encryptedPassword = sourceDetails == null ? null : sourceDetails.getDescription()

            def ppid = requestBase.getRecipeName()

            Map<String, Object> inParameters = new HashMap<>()
            inParameters.put(TiOutbound_FILE.BINDING_SOURCE, remotePath)
            inParameters.put(TiOutbound_FILE.BINDING_FILE_NAME, ppid)
            inParameters.put(TiOutbound_FILE.BINDING_USER_NAME, username)
            inParameters.put(TiOutbound_FILE.BINDING_ENCRYPTED_PASSWORD, encryptedPassword)

            def outParameters = tiOutbound.handleReadFile(inParameters)

            def body = outParameters.get(DeoConstant.PARAM_FILE_CONTENT)

            reply.setMessageStatus(true, 0, "Successful")
            reply.setRecipeBody(body as byte[])
            reply.setRecipeFileName(ppid)
            reply.setRecipeType(ParserEnum.RecipeType.Standard)
        }
        catch (Exception e)
        {
            reply.setMessageStatus(false, -1, e.getMessage())
        }
        return reply
    }
}