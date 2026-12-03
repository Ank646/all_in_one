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

package eap.EapSingleLotProcessing

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapSingleLotProcessing_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

    @DeoExecute
    public void execute()
    {
        if (TiConfig.isSingleLotProcessing() && !TiConfig.isBatchProcessingEnable())
        {
            if (tiProcessJobManager.getProcessJobs().size() > 0)
            {
                throw new DeoExecutionException("Only one lot can be processed at a time")
            }
        }
    }
}