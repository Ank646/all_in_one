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

package tools.UtilityCreateContainerForTesting

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class UtilityCreateContainerForTesting_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

    @DeoBinding
    String lotId

    @DeoBinding
    String carrierId

    @DeoBinding
    Integer numOfChilds

    @DeoBinding
    String isItemProcessing

    @DeoBinding
    String previousStep

    @DeoBinding
    String cancelWIPTracking

    @DeoExecute
    public void execute()
    {
        def processJob = tiProcessJobManager.getProcessJob(lotId)
        if (processJob.isPresent())
        {
            tiProcessJobManager.removeProcessJob(processJob.get())
        }

        def tiProcessJob = tiProcessJobManager.createProcessJob(lotId)
        def container = tiProcessJob.addContainer(lotId)
        container.setPreviousStep(previousStep)
        container.getPropertyContainer().setString("CancelWIPTracking", cancelWIPTracking)
        container.setWIPFlagSelection(1)
        container.setItemProcessing(isItemProcessing)
        tiProcessJob.addCarrier(carrierId)

        for (int i = 0; i < numOfChilds; i++)
        {
            def childContainer = tiProcessJob.addContainer(lotId + "-" + (i + 1))
            childContainer.setWIPFlagSelection(1)
            childContainer.setItemProcessing(isItemProcessing)
            tiProcessJob.addCarrier(carrierId + "-" + (i + 1))
        }

        tiProcessJobManager.addProcessJob(tiProcessJob)
    }
}