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

package ui.EapResolveLotId

import de.znt.camstar.custom.service.QueryWaferCarrierSlotMapResponse
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO creates a job and container based on the provided user input.<br/><br/>
It queries the lot ID using the <b>queryByCarrierId</b> method with the user input. 
If the lot ID is not found, an exception is thrown. 
It also checks if a container with the queried lot ID already exists and throws an exception if it does. 
If all checks pass, the lot ID is returned. 
The <b>queryByCarrierId</b> method delegates to <b>Opcenter</b> outbound trigger to get the lot ID for the given carrier ID.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_GET_LOT_FOR_CARRIER, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapResolveLotId_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_OPCENTER")
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager tiProcessJobManager

    @DeoBinding(id = "UserInput")
    String userInput

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute(result = "LotId")
    public String execute()
    {
        if (TiConfig.lot2DBarcodeInput() && userInput.startsWith(TiConfig.lot2DBarcodeInputDetector()))
        {
            def delim = TiConfig.lot2DBarcodeInputDelim()
            def userInputFields = userInput.split(delim)
            for (int x = 0; x < userInputFields.length; x++)
            {
                if (userInputFields[x].startsWith(TiConfig.lot2DBarcodeInputPrefix()))
                {
                    return userInputFields[x].substring(TiConfig.lot2DBarcodeInputPrefix().length())
                }
            }
        }

        logger.info("Creating Job and Container with id '$userInput'")

        String lotId = queryByCarrierId(userInput)

        if (lotId == null)
        {
            if (!TiConfig.inputCarrierRequired())
            {
                return userInput
            }
            else
            {
                if (TiConfig.getCrossShopFloor())
                {
                    def outbound_opcenter = ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiOutbound_OPCENTER.class)
                    def result = outbound_opcenter.handleQueryWaferCarrierSlotMap(userInput)
                    QueryWaferCarrierSlotMapResponse response = result.get("response") as QueryWaferCarrierSlotMapResponse
                    if (response.isSuccessful())
                    {
                        def containerList = response.getContainerList()
                        containerList.any {
                            lotId = it
                            return true
                        }
                    }
                }
                if (lotId == null)
                {
                    def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPRESOLVELOTID_ERROR_LOTNOTFOUND, userInput)
                    throw new DeoExecutionException(errorMessage)
                }
            }
        }

        def optional = tiProcessJobManager.getContainerByContainerId(lotId)
        if (optional.isPresent())
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPRESOLVELOTID_ERROR_LOTEXIST, userInput)
            throw new DeoExecutionException(errorMessage)
        }

        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
        /*
            Store userInput if user input is a carrier
         */
        if (TiConfig.storeParentCarrier() && !lotId.equalsIgnoreCase(userInput))
        {
            tiEquipmentWrapper.setParentCarrier(userInput)
        }
        else
        {
            tiEquipmentWrapper.setParentCarrier("")
        }
        return lotId
    }

    String queryByCarrierId(String carrierId)
    {
        return tiOutbound.handleGetLotForCarrier(carrierId)
    }
}