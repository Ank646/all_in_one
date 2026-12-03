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

package eap.EapTriggerLotWIPMainValidation

import de.znt.discretemfg.domainobject.job.TiProcessJob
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
This DEO delegates the request to the <b>Opcenter</b> outbound trigger for WIP main validation.<br/><br/>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_WIP_MAIN_VALIDATION, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapTriggerLotWIPMainValidation_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_OPCENTER")
    private TiOutbound_OPCENTER tiOutboundOPCENTER

    @DeoBinding
    private TiProcessJob processJob

    @DeoBinding
    private TiContainer container

    @DeoBinding
    Boolean wipOpByMainContainer

    @DeoExecute
    public void execute()
    {
        boolean isWipMainValidationRequired = true;

        String wipFlag = container.getWIPFlag();

        if (wipFlag.equalsIgnoreCase("MoveIn"))
        {
            isWipMainValidationRequired = false;
        }

        logger.info("Checking isWipMainValidationRequired, wipFlag = " + wipFlag + ", hence required = " + isWipMainValidationRequired);

        if (isWipMainValidationRequired)
        {
            if (processJob == null)
            {
                processJob = container.getDOParent()
            }
            tiOutboundOPCENTER.handleWIPMainValidation(processJob, [container], wipOpByMainContainer, processJob.getChildEquipmentIds(), true)
        }
    }
}