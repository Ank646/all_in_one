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

package eap.EapQueryJobDetailsWithOptions

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainerState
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
This DEO queries container details and performs multiple delegations to the <b>Opcenter</b> outbound trigger for various data retrievals.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Delegates the request to query container details to the <b>Opcenter</b> outbound trigger.</li>
    <li>Delegates the request to query equipment setup details to the <b>Opcenter</b> outbound trigger.</li>
    <li>Delegates the request to get lot data to the <b>Opcenter</b> outbound trigger.</li>
    <li>Delegates the request to query material setup details to the <b>Opcenter</b> outbound trigger.</li>
    <li>Delegates the request to query WIP data setup details to the <b>Opcenter</b> outbound trigger.</li>
</ul>
The DEO also checks the container status:
<ul>
    <li>If the container is on hold, it throws a `DeoExecutionException` with error message.</li>
    <li>If the container is in process, it throws a `DeoExecutionException` with error message.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_CONTAINER_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_EQUIPMENT_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_GET_LOT_DATA, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_MATERIAL_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_WIP_DATA_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapQueryJobDetailsWithOptions_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound")
    private TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    Boolean queryEquipmentSetup

    @DeoBinding
    Boolean queryMaterialSetup

    @DeoExecute(input = ["TiProcessJob"])
    public void execute(TiProcessJob processJob)
    {
        processJob.getContainers().each {container ->
            def lotId = container.getId()
            tiOutbound.handleQueryContainerDetails(container)
            def isEquipment = TiConfig.getIsEquipmentPAC()
            if (queryEquipmentSetup && isEquipment) {
                tiOutbound.handleQueryEquipmentSetupDetails()
            }
            if (container.isOnHold())
            {
                container.setWIPFlagSelection(99)
                container.setState(TiContainerState.ONHOLD)
            }
            else
            {
                try
                {
                    tiOutbound.handleGetLotData(container)
                }
                catch (Exception e)
                {
                    // Lot not in WIP
                    if (e.getMessage().contains("WIPMain_E0021"))
                    {
                        container.setWIPFlagSelection(98)
                    }
                    else
                    {
                        throw e
                    }
                }
                tiOutbound.handleQueryWipDataSetupDetails(container)
            }
            if (queryMaterialSetup && isEquipment) {
                tiOutbound.handleQueryMaterialSetupDetails()
            }
//        tiOutbound.handleQueryWipDataSetupDetails(container) Query when user perform WIP operation
            //tiOutbound.handleGetLotWafers(container)

            if (container.isOnHold())
            {
                def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPQUERYCONTAINERDETAILS_ERROR_LOTONHOLD, lotId)
                throw new DeoExecutionException(errorMessage)
            }
            def processingEquipment = container.getCurrentProcessingEquipment()
            if (processingEquipment != null && processingEquipment == TiConfig.getPacService())
            {
                def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPQUERYCONTAINERDETAILS_ERROR_LOTINPROCESS, lotId, processingEquipment)
                throw new DeoExecutionException(errorMessage)
            }
        }
    }
}