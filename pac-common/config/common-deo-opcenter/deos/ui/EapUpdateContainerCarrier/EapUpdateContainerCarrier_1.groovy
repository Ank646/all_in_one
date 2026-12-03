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

package ui.EapUpdateContainerCarrier

import de.znt.camstar.custom.service.QueryWaferCarrierSlotMapResponse
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.Carrier
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO creates a job and updates the container by retrieving carrier items and adding them to the process job.<br/><br/>
It delegates to <b>Opcenter</b> outbound trigger to get an iterator of carrier items for the specified container. 
For each carrier item, it retrieves the carrier name. 
If the carrier name is null, an error message is localized and an exception is thrown. 
If the carrier name is valid, it is added to the process job.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_GET_LOT_FOR_CARRIER, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
    ])
class EapUpdateContainerCarrier_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound")
    private TiOutbound_OPCENTER tiOutbound

    @DeoBinding(id = "ProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoExecute()
    public void execute()
    {
        try
        {
            def carrierItemsIterator = tiOutbound.handleGetLotCarrier(container)

            carrierItemsIterator.forEachRemaining {it ->
                def carrierName = it.getName()
                if (carrierName == null)
                {
                    def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPCREATEJOBANDUPDATECONTAINER_CARRIERIDNULLERROR_MESSAGE)
                    throw new DeoExecutionException(errorMessage)
                }
                Carrier carrier = new Carrier(carrierName);
                carrier.getPropertyContainer().setString("ContainerId", processJob.getId())
                processJob.addCarrier(carrier)
            }
        }
        catch (Exception ignored)
        {
            if (TiConfig.getCrossShopFloor())
            {
                def result = tiOutbound.handleQueryWaferCarrierSlotMap(container.getId())
                QueryWaferCarrierSlotMapResponse response = result.get("response") as QueryWaferCarrierSlotMapResponse
                if (response.isSuccessful())
                {
                    def carrierName = response.getCarrierId()
                    Carrier carrier = new Carrier(carrierName);
                    carrier.getPropertyContainer().setString("ContainerId", processJob.getId())
                    processJob.addCarrier(carrier)
                }
            }
            else
            {
                throw ignored
            }
        }
    }
}