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

package eap.EapTriggerTrackInOperationIfNoActionRequired

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.trigger.DeoEventDispatcher
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapTriggerTrackInOperationIfNoActionRequired_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "DeoEventDispatcher")
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding(id = "TiContainer")
    TiContainer tiContainer

    @DeoExecute
    public void execute()
    {
        boolean isWipMainTrackInIsRequired = false;
        String wipFlag = tiContainer.getWIPFlag();

        if (wipFlag.equalsIgnoreCase("TrackIn"))
        {
            isWipMainTrackInIsRequired = true;
        }

        logger.info("Checking isWipMainTrackInIsRequired, wipFlag = " + wipFlag + ", hence required = " + isWipMainTrackInIsRequired);

        //        eventDispatcher.
        //
        //            UI.AutoNavigate.Enable = false
    }
}