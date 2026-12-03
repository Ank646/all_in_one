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

package opcenter.OpcenterValidateCompleteLot

import de.znt.camstar.semisuite.service.dto.TiWIPMainRequest
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to validate the equipment selection and WIP flag for a given carrier or container ID.<br/><br/>
It constructs a <b>TiWIPMainRequest</b> and sends the request to Opcenter. 
Iterates through the equipment selection items in the response data to check if the equipment name matches the system ID of the equipment. 
At this point of time, the container should be at move-out state. 
If the equipment name matches and the carrier or container is in the track-out state, means the container still pending for track out, an exception is thrown with an appropriate error message.
''')
class OpcenterValidateCompleteLot_1
{

    public static final String EQUIPMENT_SELECTION = "EquipmentSelection"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    private CamstarService camstarService

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute(input = "CarrierOrContainerId")
    public void execute(String carrierOrContainerId)
    {
        def equipmentName = equipment.getSystemId()
        def isMatchEquipmentSelection = false;

        def wipMainRequest = new TiWIPMainRequest()
        wipMainRequest.createWipMainForQuery(carrierOrContainerId)
        wipMainRequest.getRequestData().addCsNode(EQUIPMENT_SELECTION)
        wipMainRequest.getRequestData().setWIPFlagSelection("")

        def wipMainResponse = camstarService.sendWipMain(wipMainRequest)
        def wipFlagSelection = wipMainResponse.getResponseData().getWIPFlagSelection()
        def wipFlagSelectionInt = TiUtils.parseInteger(wipFlagSelection, -1)

        def equipmentSelectionItemsIterator = wipMainResponse.getResponseData().getEquipmentSelection().getEquipmentSelectionItems()
        while (equipmentSelectionItemsIterator.hasNext())
        {
            def equipmentSelectionItem = equipmentSelectionItemsIterator.next();
            def selectionEqName = equipmentSelectionItem.getName()
            if (selectionEqName == equipmentName)
            {
                isMatchEquipmentSelection = true;
                break;
            }
        }

        if (isMatchEquipmentSelection)
        {
            //Carrier or lot in track out state
            if (wipFlagSelectionInt == 3)
            {
                throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.VALIDATECOMPLETELOT_FAILTOCOMPLETELOTERROR_MESSAGE, carrierOrContainerId, equipmentName))
            }
        }
    }
}