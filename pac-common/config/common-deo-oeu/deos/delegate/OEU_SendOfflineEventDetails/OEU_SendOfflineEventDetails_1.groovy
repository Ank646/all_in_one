/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package delegate.OEU_SendOfflineEventDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OEU
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>OEU</b> outbound trigger for equipment offline events Kafka message publishing
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OEU.TRIGGER_SEND_OFFLINE_EVENT_DETAILS, category = TiOutbound.CATEGORY_OEU, provider = TiOutbound.PROVIDER)
    ])
class OEU_SendOfflineEventDetails_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OEU tiOutbound

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        tiOutbound.handleSendOfflineEventDetails(equipment)
    }
}