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

package delegate.SCENARIO_S14F1_GetCalibrationData

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiScenario
import de.znt.zsecs.SecsMessage
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to get attribute data as per the S14F1 specification in Equipment scenario
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound.TRIGGER_S14F1_GET_ATTRIBUTES_EVENT, category = TiScenario.CATEGORY_EQUIPMENT, provider = "TI-<Area>-Scenario")
    ])
class SCENARIO_S14F1_GetCalibrationData_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiScenario")
    private TiScenario scenario

    @DeoExecute(input = ["SecsMessage"], result = "Result")
    public SecsMessage execute(SecsMessage secsMessage)
    {
        return scenario.handleS14F1_GetAttributes(secsMessage)
    }
}