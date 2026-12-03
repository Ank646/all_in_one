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

package secs.SecsS2F3xSyncEquipment

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.triggerprovider.secs.SecsControl
import de.znt.pac.util.TiUtils
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends a request directly to the SECS/GEM service to download the SECS configuration.<br/><br/>
It retrieves the parameters <b>AtOnce</b> and <b>DeleteAllReport</b> from the provided input and invokes the <b>downloadSecsConfiguration</b> method on the SECS control. 
The configuration download is then processed based on the provided parameters.
''')
class SecsS2F3xSyncEquipment_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsControl secsControl

    @DeoExecute
    public void execute()
    {
        secsControl = TiUtils.getSecsControl(serviceName)

        def atOnce = parameters.get(DeoConstant.PARAM_AT_ONCE) as boolean
        def deleteAllReports = parameters.get(DeoConstant.PARAM_DELETE_ALL_REPORT) as boolean

        secsControl.downloadSecsConfiguration(atOnce, deleteAllReports)
    }
}