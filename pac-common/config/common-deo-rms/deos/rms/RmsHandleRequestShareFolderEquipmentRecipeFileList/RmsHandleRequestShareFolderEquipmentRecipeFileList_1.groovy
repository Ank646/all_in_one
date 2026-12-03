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

package rms.RmsHandleRequestShareFolderEquipmentRecipeFileList

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.mapping.MappingManager
import de.znt.rms.jmsparser.common.Recipe
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentRecipeListReply
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_FILE
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to retrieve a list of recipe files in share folder.<br/><br/>
It delegates the request to the file outbound and retrieves the recipe file name list.   
Upon successful retrieval, a <b>RequestEquipmentRecipeListReply</b> is constructed with the list of recipes and a successful message status, which is then returned to the RMS system.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_FILE.TRIGGER_LIST_FILES, category = TiOutbound.CATEGORY_FILE, provider = TiOutbound.PROVIDER)
    ])
class RmsHandleRequestShareFolderEquipmentRecipeFileList_1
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

    @DeoExecute(result = "Result")
    public RequestEquipmentRecipeListReply execute()
    {
        def reply = new RequestEquipmentRecipeListReply()
        try
        {
            def sourceSchemaComponent = mappingManager.getSchemaComponentByName(schemaName, sourceSchemaComponentName)
            def sourceDetails = sourceSchemaComponent == null ? null : sourceSchemaComponent.getSchemaItems().get(0)

            String remotePath = sourceDetails == null ? null : sourceDetails.getName()
            String username = sourceDetails == null ? null : sourceDetails.getUnit()
            String encryptedPassword = sourceDetails == null ? null : sourceDetails.getDescription()

            Map<String, Object> inParameters = new HashMap<>()
            inParameters.put(TiOutbound_FILE.BINDING_SOURCE, remotePath)
            inParameters.put(TiOutbound_FILE.BINDING_USER_NAME, username)
            inParameters.put(TiOutbound_FILE.BINDING_ENCRYPTED_PASSWORD, encryptedPassword)

            def outParameters = tiOutbound.handleListFiles(inParameters)
            def ppIds = outParameters.get(DeoConstant.PARAM_FILE_NAME_LIST)

            reply.setMessageStatus(true, 0, "Successful")
            def ppIdList = new ArrayList()
            ppIds.each {it ->
                {
                    def recipe = new Recipe()
                    recipe.setName(it as String)

                    ppIdList.add(recipe)
                }
            }
            reply.setRecipeList(ppIdList)
        }
        catch (Exception e)
        {
            reply.setMessageStatus(false, -1, e.getMessage())
        }
        return reply
    }
}