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

package eap.EapAddProcessJob

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.uiflow.components.popup.PacUIPopup
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO adds a process job to the process job manager.<br/><br/>
''')
class EapAddProcessJob_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processsJobManager

    @DeoBinding
    PacUIPopup pacUIPopup

    @DeoExecute(input = ["TiProcessJob"])
    public void execute(TiProcessJob processJob)
    {
        def mainContainer = processJob.getMainContainer()
        if (mainContainer.isPresent())
        {
            def container = mainContainer.get()
            if (container.requiredTrackInQty && container.getWIPFlag().equals("TrackIn") && container.getTrackInQty() == 0)
            {
                pacUIPopup.setPopupMessage("Insufficient process quantity", "There is no item or 0 quantity to be processed.", PacUIPopup.MessageType.WARNING)
            }
            else
            {
                processsJobManager.addProcessJob(processJob)
            }
        }
    }
}