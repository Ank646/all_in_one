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

package delegate.SCENARIO_StartProcessJob

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.ti.scenario.TiScenario
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the handling of start a process job in PrepareAndStartLot scenario
''',
    delegates = [
        @DeoTriggerReference(id = TiScenario.TRIGGER_START_PROCESS_JOB, category = TiScenario.CATEGORY_PREPARE_AND_START_LOT, provider = "TI-<Area>-Scenario")
    ])
class SCENARIO_StartProcessJob_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TI-Scenario")
    private TiScenario tiScenario

    @DeoBinding(id = "TiProcessJob")
    private TiProcessJob processJob

    @DeoBinding(id = "TiContainer")
    private TiContainer container

    @DeoExecute()
    public void execute()
    {
        if (processJob != null && !processJob.getPropertyContainer().getBoolean("SkipStartProcessJob", false))
        {
            try
            {
                tiScenario.handleStartProcessJob(equipment, processJob, container)
            }
            catch (DeoExecutionException e)
            {
                e.printStackTrace()
                container.setDOState(TiContainerState.ERROR)
                throw e
            }
        }
    }
}