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

package opcenter.OpcenterQueryItemRejectsType

import de.znt.camstar.custom.service.TiLotRejectsTxnRequest
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to retrieve the list of wafer reject types.<br/><br/>
It constructs a <b>TiLotRejectsTxnRequest</b> and sends the request to Opcenter. 
If the response is not successful, an empty list of reject categories is returned. 
Otherwise, the wafer reject type list from the response is returned for further use.
''')
class OpcenterQueryItemRejectsType_1
{

    public static final String WAFER_REJECTS_TYPE = "WaferRejectsType"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CCamstarService")
    CCamstarService cCamstarService

    @DeoExecute(result = "RejectTypeList")
    public List<String> execute()
    {
        def request = new TiLotRejectsTxnRequest()
        request.setTiLotRejectsTxnReqeust(WAFER_REJECTS_TYPE)
        def response = cCamstarService.sendTiLotRejectTxnRequest(request)

        if (!response.isSuccessful())
        {
            List<String> emptyRejectCatergoryList = new ArrayList<>();
            return emptyRejectCatergoryList;
        }

        return response.getWaferRejectTypeList();
    }
}