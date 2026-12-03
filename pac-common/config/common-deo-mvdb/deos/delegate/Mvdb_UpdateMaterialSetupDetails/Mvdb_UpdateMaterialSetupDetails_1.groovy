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

package delegate.Mvdb_UpdateMaterialSetupDetails

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_MVDB
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>Mvdb</b> outbound trigger for querying material setup details
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_MVDB.TRIGGER_GET_MATERIAL_SETUP, category = TiOutbound.CATEGORY_MVDB, provider = TiOutbound.PROVIDER)
    ])
class Mvdb_UpdateMaterialSetupDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_MVDB")
    private TiOutbound_MVDB tiOutbound_mvdb

    @DeoBinding(id = "ToolId")
    private String toolId

    @DeoBinding(id = "Area")
    private String area

    @DeoBinding(id = "MaterialSetupDetails")
    private List materialSetupDetails

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap()
        parameters.put("toolId", toolId)
        parameters.put("area", area)
        parameters.put("materialSetups", materialSetupDetails)

        tiOutbound_mvdb.handleUpdateMaterialSetup(parameters)
    }
}