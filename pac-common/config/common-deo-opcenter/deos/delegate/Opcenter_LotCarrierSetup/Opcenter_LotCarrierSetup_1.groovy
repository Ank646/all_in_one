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

package delegate.Opcenter_LotCarrierSetup

import de.znt.discretemfg.domainobject.material.Carrier
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>Opcenter</b> outbound trigger for lot and carrier association
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_LOT_CARRIER_SETUP, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class Opcenter_LotCarrierSetup_1
{
    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound")
    private TiOutbound_OPCENTER tiOutbound

    @DeoExecute(input = ["TiContainer", "MagazineList"])
    public void execute(TiContainer container, List<Carrier> maganizeList)
    {
//        if (!container.isAllowCarrierValidation())
//        {
        tiOutbound.handleLotCarrierSetup(container, maganizeList, true)
        if (maganizeList.size() > 0)
        {
            container.setCarrierAssociationCompleted()
        }
//        }
    }
}