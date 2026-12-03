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

package secs.SecsS3F17ProceedWithCarrier

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S3F17CarrierActionRequest
import de.znt.zsecs.composite.SecsU1Item
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to perform a carrier action.<br/><br/>
It constructs an <b>S3F17CarrierActionRequest</b> with parameters such as the carrier action, carrier ID, and PTN.
''')
class SecsS3F17ProceedWithCarrier_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        
        def action = parameters.get("CarrierAction")
        def carrierId = parameters.get("CarrierId")
        def ptn = parameters.get("Ptn")

        def request = new S3F17CarrierActionRequest()
        request.getData().setCarrierAction(action as String)
        request.getData().setCarrierId(carrierId as String)
        request.getData().setPtn(new SecsU1Item(Short.parseShort(ptn as String)))
        //        def capacity = request.getData().getCarrierAttributes().initCarrierAttribute()
        //        capacity.setCarrierAttributeId("Capacity")
        //        capacity.setCarrierAttributeData()
        //
        //        def substrateCount = request.getData().getCarrierAttributes().initCarrierAttribute()
        //        substrateCount.setCarrierAttributeId("SubstrateCount")
        //        substrateCount.setCarrierAttributeData()
        //
        //        def usage = request.getData().getCarrierAttributes().initCarrierAttribute()
        //        usage.setCarrierAttributeId("Usage")
        //        usage.setCarrierAttributeData()
        //
        //        def slotMap = request.getData().getCarrierAttributes().initCarrierAttribute()
        //        slotMap.setCarrierAttributeId("SlotMap")
        //        slotMap.setCarrierAttributeData()
        //
        //        def contentMap = request.getData().getCarrierAttributes().initCarrierAttribute()
        //        contentMap.setCarrierAttributeId("ContentMap")
        //        contentMap.setCarrierAttributeData()
        secsGemService.sendS3F17CarrierActionRequest(request)
    }
}