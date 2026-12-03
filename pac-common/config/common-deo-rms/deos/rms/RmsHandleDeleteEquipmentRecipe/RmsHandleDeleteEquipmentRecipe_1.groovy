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

package rms.RmsHandleDeleteEquipmentRecipe

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.RMSRecipeConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.rms.jmsparser.base.RequestBase
import de.znt.rms.jmsparser.parserclass.outbound.reply.DeleteEquipmentRecipeReply
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the request from the RMS system to delete an equipment recipe.<br/><br/>
It extracts the recipe name from the incoming request and constructs a parameter map with the recipe name.  
The DEO then delegates the deletion of the process program to the equipment outbound by invoking <b>>handleS7F17DeleteProcessProgram</b> with the parameters.  
Upon successful deletion, a <b>DeleteEquipmentRecipeReply</b> is constructed with a successful message status and returned to the RMS system.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S7F17_DELETE_PROCESS_PROGRAM, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class RmsHandleDeleteEquipmentRecipe_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "Request")
    RequestBase requestBase

    @DeoBinding
    Equipment equipment

    @DeoExecute(result = "Result")
    public DeleteEquipmentRecipeReply execute()
    {
        def reply = new DeleteEquipmentRecipeReply()
        try
        {
            def recipeSuffix = TiConfig.getRecipeSuffix()
            def ppid = requestBase.getRecipeName() + recipeSuffix
            def parameters = new HashMap<String, Object>()
            parameters.put(RMSRecipeConstant.PPID, ppid)
            tiOutbound.handleS7F17DeleteProcessProgram(equipment.getId(), parameters)
            reply.setMessageStatus(true, 0, "Successful")
        }
        catch (Exception e)
        {
            reply.setMessageStatus(false, -1, e.getMessage())
        }
        return reply
    }
}