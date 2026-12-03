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

package eap.EapUpdateRecipeUsageCount

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_RMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to update the recipe usage to the <b>RMS</b> outbound trigger.<br/><br/>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_RMS.TRIGGER_UPDATE_RECIPE_USAGE, category = TiOutbound.CATEGORY_RMS, provider = TiOutbound.PROVIDER)
    ])
class EapUpdateRecipeUsageCount_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "ProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "TiOutbound_RMS")
    TiOutbound_RMS tiOutbound

    @DeoExecute
    public void execute()
    {
        def container = processJob.getMainContainer()
        if (container.isPresent())
        {
            def tiContainer = container.get()
            def recipe = tiContainer.getRecipeObjectFromProcessJob()
            def recipeState = recipe.getPropertyContainer().getString(DeoConstant.PARAM_RECIPE_STATE, "")
            if (recipeState.equals(DeoConstant.PARAM_ENGINEERING))
            {
                def recipeName = recipe.getId()

                tiOutbound.handleUpdateRecipeUsage(equipment.getSystemId(), recipeName)
            }
        }
    }
}