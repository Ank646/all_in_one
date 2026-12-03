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

package eap.EapValidateAndAddBatchMember

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapValidateAndAddBatchMember_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoBinding
    String lotId

    @DeoBinding
    Boolean wipOpByMainContainer

    @DeoExecute
    public void execute()
    {
        TiContainer container = new TiContainer(lotId)
        tiOutbound.handleQueryContainerDetails(container)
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
        //        tiOutbound.handleQueryWipDataSetupDetails(container) Query when user perform WIP operation

        boolean isWipMainValidationRequired = true;

        String wipFlag = container.getWIPFlag();

        if (wipFlag.equalsIgnoreCase("MoveIn"))
        {
            isWipMainValidationRequired = false;
        }

        logger.info("Checking isWipMainValidationRequired, wipFlag = " + wipFlag + ", hence required = " + isWipMainValidationRequired);

        if (isWipMainValidationRequired)
        {
            if (tiProcessJob == null)
            {
                tiProcessJob = container.getDOParent()
            }
            tiOutbound.handleWIPMainValidation(tiProcessJob, [container], wipOpByMainContainer, tiProcessJob.getChildEquipmentIds(), true)
        }

        tiProcessJob.addContainer(container)
        /*def persistContainer = tiProcessJob.getContainerById(container.getId())
        if (persistContainer.isPresent())
        {
            def tiContainer = persistContainer.get()
            tiContainer.notifyListeners()
        }*/
        tiProcessJob.notifyListeners()
    }
}