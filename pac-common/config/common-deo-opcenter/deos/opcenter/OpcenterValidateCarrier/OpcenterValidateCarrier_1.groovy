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

package opcenter.OpcenterValidateCarrier

import de.znt.camstar.custom.service.TiLotCarriersSetupRequest
import de.znt.camstar.custom.service.ValidateCarrierRequest
import de.znt.discretemfg.domainobject.material.Carrier
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.uiflow.components.popup.PacUIPopup
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to set up lot carriers for a given container.<br/><br/>
It constructs a <b>TiLotCarriersSetupRequest</b> and sends the request to Opcenter. 
If the response is unsuccessful, it logs the error and throws a <b>DeoExecutionException</b> with the error description. 
If successful, it updates the process job by removing all existing carriers and adding the new carriers from the magazine list.
''')
class OpcenterValidateCarrier_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CCamstarService")
    private CCamstarService camstarService

    @DeoBinding
    PacUIPopup pacUiPopup

    @DeoExecute(input = ["TiContainer", "MagazineList", "WaferRingList", "WipMainTxn", "PopupOnUI"])
    public void execute(TiContainer container, List<Carrier> magazineList, List<Carrier> waferRingList, Integer wipMainTxn, Boolean popupOnUI)
    {
        def magazineIdList = new ArrayList<String>();
        for (def magazine : magazineList)
        {
            magazineIdList.add(magazine.getId())
        }
        def waferRingIdList = new ArrayList<String>();
        for (def waferRing : waferRingList)
        {
            waferRingIdList.add(waferRing.getId())
        }

        def request = new ValidateCarrierRequest(container.getId(), magazineIdList, waferRingIdList, wipMainTxn)
        def response = camstarService.validateCarrier(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), container)
        messageManager.addMessage(message)

        if (popupOnUI)
        {
            pacUiPopup.setPopupMessage("Validate Carrier", message.toString(), PacUIPopup.MessageType.SUCCESS)
        }
    }
}