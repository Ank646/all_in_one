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

package eap.EapSetLotCommentForSelectedRecipe

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>Opcenter</b> outbound trigger to handle setting the lot comment.<br/><br/>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_SET_LOT_COMMENT, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapSetLotCommentForSelectedRecipe_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_OPCENTER")
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager processJobManager

    @DeoExecute
    public void execute()
    {
        def tiProcessJob = processJobManager.getProcessJobs().get(0)

        if (tiProcessJob != null)
        {
            //def recipeState = tiProcessJob.getRecipes().get(0).getDOState()
            Optional<TiContainer> mainContainer = tiProcessJob.getMainContainer()
            if (mainContainer.isPresent())
            {
                def tiContainer = mainContainer.get()
                Map<String, Object> parameters = new HashMap<>()
                //parameters.put("RecipeName", tiProcessJob.getRecipes().get(0))
                parameters.put(DeoConstant.PARAM_RECIPE_NAME, tiContainer.getRecipe())
                parameters.put(DeoConstant.PARAM_EQUIPMENT_ID, equipment.getSystemId())
                parameters.put(DeoConstant.PARAM_CONTAINER_ID, tiContainer.getId())
                parameters.put(DeoConstant.PARAM_STATE, tiContainer.getDOState().toString())

                tiOutbound.handleSetLotComment(parameters)
            }
            else
            {
                String localizedMessage = PacAllI18n.localize(TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, tiProcessJob.getId())
                throw new DeoExecutionException(localizedMessage)
            }
        }
    }
}