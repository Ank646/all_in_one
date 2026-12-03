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

package opcenter.OpcenterQueryItemRejectsLossReason

import de.znt.camstar.custom.service.dto.TiLotRejectsInProcessRequest
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to retrieve the list of loss reasons for a specific lot ID.<br/><br/>
It constructs a <b>TiLotRejectsInProcessRequest</b> and sends the request to Opcenter. 
If the response is not successful, an empty list of loss reasons is returned. 
Otherwise, the loss reason record set from the response is returned for further use.
''')
class OpcenterQueryItemRejectsLossReason_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "CCamstarService")
    CCamstarService cCamstarService

    @DeoExecute(input = ["LotId"], result = "LossReasonList")
    public List<String> execute(String lotId)
    {
        def reqeust = new TiLotRejectsInProcessRequest(lotId, equipment.getSystemId(), false);
        def response = cCamstarService.tiLotRejectsInProcessResponse(reqeust)

        if (!response.isSuccessful())
        {
            List<String> emptyLossReason = new ArrayList<>();
            return emptyLossReason;
        }

        return response.getLossReasonRecordSets()
    }
}