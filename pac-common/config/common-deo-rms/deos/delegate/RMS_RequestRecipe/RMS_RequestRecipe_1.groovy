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

package delegate.RMS_RequestRecipe

import de.znt.discretemfg.domainobject.resource.Equipment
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
This Delegation DEO delegates the request to the <b>RMS</b> outbound trigger for requesting a specific recipe
''',
        delegates = [
                @DeoTriggerReference(id = TiOutbound_RMS.TRIGGER_REQUEST_RECIPE, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
        ])
class RMS_RequestRecipe_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_RMS")
    TiOutbound_RMS tiOutbound

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "RecipeName")
    String recipeName

    @DeoBinding(id = "IsRecipeBodyRequired")
    boolean isRecipeBodyRequired

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def resultMap = tiOutbound.handleRequestRecipe(equipment.getSystemId(), recipeName, isRecipeBodyRequired)
        return resultMap
    }
}