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

package delegate.SCENARIO_S7F5_UploadProcessProgram

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiScenario
import de.znt.zsecs.SecsMessage
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to upload a process program as per the S7F5 specification in Equipment scenario
''',
    delegates = [
        @DeoTriggerReference(id = TiScenario.TRIGGER_S7F5_DOWNLOAD_RECIPE_EVENT, category = TiScenario.CATEGORY_EQUIPMENT, provider = "TI-<Area>-Scenario")
    ])
class SCENARIO_S7F5_UploadProcessProgram_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiScenario")
    private TiScenario scenario

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "SecsMessage")
    private SecsMessage secsMessage

    @DeoExecute(result = "Result")
    public SecsMessage execute()
    {
        return scenario.handleS7F5_DownloadRecipe(secsMessage)
    }
}