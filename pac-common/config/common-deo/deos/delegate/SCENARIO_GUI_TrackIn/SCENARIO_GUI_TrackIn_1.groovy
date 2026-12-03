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

package delegate.SCENARIO_GUI_TrackIn

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.pac.uiflow.pages.TiWipBasePage
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Delegate to start machine scenario.
''',
    delegates = [
        @DeoTriggerReference(id = TiWipBasePage.DEO_TRIGGER_START_MACHINE, category = TiOperatorMainPage.DEO_TRIGGER_CATEGORY, provider = TiOperatorMainPage.DEO_TRIGGER_PROVIDER)
    ])
class SCENARIO_GUI_TrackIn_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "DeoEventDispatcher")
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob tiProcessJob

    @DeoExecute(input = ["TiContainer"])
    public void execute(TiContainer container)
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_CONTAINER, container)
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_PROCESSJOB, tiProcessJob)
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_EQUIPMENT, equipment)
        bindingMap.put(TiWipBasePage.DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, false)
        deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiWipBasePage.DEO_TRIGGER_CATEGORY, TiWipBasePage.DEO_TRIGGER_TRACK_IN, bindingMap)
    }
}