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

package rms.RmsHandleRequestEquipmentRecipeList

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.rms.jmsparser.common.Recipe
import de.znt.rms.jmsparser.parserclass.outbound.reply.RequestEquipmentRecipeListReply
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to retrieve a list of equipment recipes.<br/><br/>
It delegates the request to the equipment outbound by invoking <b>handleS7F19RequestProcessProgramList</b> and retrieves the process program IDs (PPIDs).   
Upon successful retrieval, a <b>RequestEquipmentRecipeListReply</b> is constructed with the list of recipes and a successful message status, which is then returned to the RMS system.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S7F19_REQUEST_PROCESS_PROGRAM_LIST, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class RmsHandleRequestEquipmentRecipeList_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding
    Equipment equipment

    @DeoExecute(result = "Result")
    public RequestEquipmentRecipeListReply execute()
    {
        def reply = new RequestEquipmentRecipeListReply()
        try
        {
            def parameters = tiOutbound.handleS7F19RequestProcessProgramList(equipment.getId())
            def ppIds = parameters.get(DeoConstant.PARAM_PPID_LIST)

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