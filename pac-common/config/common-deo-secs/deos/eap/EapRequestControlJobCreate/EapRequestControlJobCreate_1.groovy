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

package eap.EapRequestControlJobCreate

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>Equipment</b> outbound trigger to handle the control job creation.<br/><br/>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S14F9_CREATE_CONTROL_JOB, category = TiOutbound_EQUIPMENT.CATEGORY_EQUIPMENT, provider = TiOutbound_EQUIPMENT.PROVIDER),
    ])
class EapRequestControlJobCreate_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding
    Equipment equipment

    @DeoExecute(input = ["TiContainer"])
    public void execute(TiContainer container)
    {
        def carrierList = container.getProcessJob().getCarriers()
        if (carrierList.size() == 0)
        {
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.EAPREQUESTCONTROLJOBCREATE_MESSAGE_ERROR, container.getProcessJob().getId()))
        }
        def carrierId = carrierList.get(0).getId()

        def parameters = new HashMap<String, Object>();
        parameters.put(DeoConstant.PARAM_CONTAINER_ID, container.getId())
        parameters.put(DeoConstant.PARAM_CARRIER_ID, carrierId)
        tiOutboundEQUIPMENT.handleS14F9createControlJob(equipment.getId(), parameters);
    }
}