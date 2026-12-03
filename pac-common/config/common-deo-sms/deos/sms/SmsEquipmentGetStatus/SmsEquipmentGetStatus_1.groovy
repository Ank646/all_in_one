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

package sms.SmsEquipmentGetStatus

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.GetEquipmentStatusRequest
import de.znt.services.sms.operation.GetEquipmentStatusResponse
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Factory API service to get the status of equipment.<br/><br/>
It constructs an <b>GetEquipmentStatusRequest</b>.
The DEO processes the response to:
<ul>
    <li>Retrieve the status code and equipment availability</li>
    <li>Set the equipment resource state to the retrieved status code</li>
    <li>Set the equipment availability using the <b>TiEquipmentWrapper</b> class</li>
</ul>
If the response is unsuccessful, an error message is localized, and a <b>DeoExecutionException</b> is thrown.
''')
class SmsEquipmentGetStatus_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        GetEquipmentStatusRequest request = new GetEquipmentStatusRequest()
        GetEquipmentStatusResponse response = smsService.getEquipmentStatus(request)

        if (response.isSuccessful())
        {
            String statusCode = response.getState()
//            Boolean available = response.isEquipmentAvailable()
            Boolean available = statusCode == "PROD"

            equipment.setResourceState(statusCode)

            TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
            tiEquipmentWrapper.setAvailability(available)
        }
        else
        {
            throw new DeoExecutionException(PacAllI18n.localize("SmsEquipmentGetStatus.Error.Response", response.getComment()))
        }
    }
}