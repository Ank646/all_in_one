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

package opcenter.OpcenterQueryMaterialSetupDetails

import de.znt.camstar.dto.base.CsNode
import de.znt.camstar.dto.base.CsParameter
import de.znt.camstar.semisuite.service.dto.SetMaterialsRequest
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to query and set up material details for the equipment.<br/><br/>
The DEO constructs a <b>SetMaterialsRequest</b> and sends the request to Opcenter. 
The response data is processed to update the materials in use and required materials in the equipment wrapper. 
If all required materials are present, the material setup required flag is set to false; otherwise, it is set to true.
''')
class OpcenterQueryMaterialSetupDetails_1
{

    public static final String EQUIPMENT_MATERIALS = "EquipmentMaterials"
    public static final String MATERIAL_LOT_NAME   = "MaterialLotName"
    public static final String QTY                 = "Qty"
    public static final String QTY2                = "Qty2"
    public static final String MATERIAL_PART       = "MaterialPart"
    public static final String __NAME              = "__name"
    public static final String __REV               = "__rev"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    /*    @DeoBinding(id="Container")
        Container container*/

    @DeoExecute
    public void execute()
    {
        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERQUERYMATERIALSETUPDETAILS_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }

        SetMaterialsRequest request = new SetMaterialsRequest(equipment.getSystemId())
        request.getRequestData().addCsNode(EQUIPMENT_MATERIALS)
        request.removeExecute()
        request.getInputData().setEmployee(operatorId)
        def response = camstarService.setMaterials(request)
        def responseData = response.getResponseData()

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def requiredMaterialArray = equipmentWrapper.getRequiredMaterial()
        ArrayList<String> requiredMaterialList = new ArrayList<>(Arrays.asList(requiredMaterialArray));

        equipmentWrapper.clearMaterialInUse()

        def equipmentMaterialList = responseData.getListNodes(EQUIPMENT_MATERIALS)
        equipmentMaterialList.each {it ->
            {
                CsNode materialItem = it as CsNode
                CsParameter materialLotName = materialItem.getChildParameter(MATERIAL_LOT_NAME)
                CsParameter qty = materialItem.getChildParameter(QTY)
                CsParameter qty2 = materialItem.getChildParameter(QTY2)
                CsNode materialPart = materialItem.getChildNode(MATERIAL_PART)
                CsParameter materialPartName = materialPart.getChildParameter(__NAME)
                CsParameter materialPartRev = materialPart.getChildParameter(__REV)

                requiredMaterialList.removeIf(s -> s.contains(materialPartName.getValue() + ":" + materialPartRev.getValue()));

                equipmentWrapper.addMaterialInUse(materialLotName.getValue() + ":" + qty.getValue() + ":" + qty2.getValue() + ":" + materialPartName.getValue() + ":" + materialPartRev.getValue())
            }
        }

        if (requiredMaterialList.size() == 0)
        {
            equipmentWrapper.setMaterialSetupRequired(false)
        }
        else
        {
            equipmentWrapper.setMaterialSetupRequired(true)
        }
    }
}