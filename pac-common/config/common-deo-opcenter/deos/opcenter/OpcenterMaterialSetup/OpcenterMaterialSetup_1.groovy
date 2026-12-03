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

package opcenter.OpcenterMaterialSetup

import de.znt.camstar.semisuite.service.dto.SetMaterialsRequest
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.material.TiMaterial
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to set up materials for a specific equipment system ID.<br/><br/>
It constructs a <b>SetMaterialsRequest</b> and sends the request to Opcenter. 
For each material in the material list, the following details are set in the request:
<ul>
    <li>Material lot name</li>
    <li>Material part name</li>
    <li>Material part revision (if not using ROR)</li>
    <li>Use ROR flag</li>
</ul>
If the response is not successful, an error message is logged, and a <b>DeoExecutionException</b> is thrown.
''')
class OpcenterMaterialSetup_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "Equipment")
    Equipment equipment

    //    @DeoBinding(id="Container")
    //    Container container

    @DeoBinding(id = "MaterialList")
    List<TiMaterial> materialList

    @DeoExecute
    public void execute()
    {
        SetMaterialsRequest request = new SetMaterialsRequest(equipment.getSystemId())

        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def operatorId = equipmentWrapper.getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERMATERIALSETUP_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }

        request.getInputData().setEmployee(operatorId)
        for (i in 0..<materialList.size())
        {
            def item = request.getInputData().getDetails().addDetailsItem()
            def material = materialList.get(i)
            item.setMaterialLotName(material.getMaterialName())
            item.getMaterialPart().setName(material.getMaterialPart())

            if (material.isUseRor().equalsIgnoreCase("false"))
            {
                def revision = material.getMaterialPartRevision()
                item.getMaterialPart().setRev(revision)
            }
            item.getMaterialPart().setUseROR(material.isUseRor())
        }

        def materialInUse = equipmentWrapper.getMaterialInUse()
        def parseMaterialInUse = TiUtils.parseMaterialInUse(materialInUse)
        def allMatch = true
        parseMaterialInUse.each {persistedMat -> {
            for (i in 0..<materialList.size())
            {
                def material = materialList.get(i)
                if (persistedMat.getMaterialPart().equals(material.getMaterialPart()))
                {
                    allMatch = persistedMat.getMaterialName().equals(material.getMaterialName())
                }
            }
        }}
        equipmentWrapper.setMaterialChanged(allMatch)

        def response = camstarService.setMaterials(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg())
        messageManager.addMessage(message)
    }
}