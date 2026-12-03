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

package opcenter.OpcenterAddMaterialSetup

import de.znt.camstar.custom.service.TiEquipmentMaterialSetupRequest
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.material.TiMaterial
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to retrieve material setup information for a specific material lot ID.<br/><br/>
It constructs a <b>TiEquipmentMaterialSetupRequest</b> with the material lot ID parameter. 
The response is processed to extract material lot details, including material part name, material part revision, material lot name, quantity, and additional quantity. 
If the material lot ID does not exist, a message is logged, and an empty list is returned. 
If successful, a list of <b>TiMaterial</b> domain objects is created and returned for further use.
''')
class OpcenterAddMaterialSetup_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CCamstarService")
    CCamstarService camstarService

    @DeoExecute(input = ["MaterialLotId"], result = "MaterialList")
    public List<TiMaterial> execute(String materialLotId)
    {
        def materialListResult = new ArrayList<TiMaterial>()
        def request = new TiEquipmentMaterialSetupRequest(materialLotId)

        def response = camstarService.sendTiEquipmentMaterialSetup(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()

        def materialLotDetailsItem = responseData.getMaterialLotDetails().getMaterialLotDetailsItems()

        if (!materialLotDetailsItem.hasNext())
        {
            logger.info("Material lot id '${materialLotId}' no exist!")
            return materialListResult;
        }

        materialLotDetailsItem.forEachRemaining {it ->
            def materialPart = it.getMaterialPart()
            def materialPartName = materialPart.getName()
            def materialPartRev = materialPart.getRev()
            def materialName = it.getMaterialLotName();
            def qty = it.getQty()
            def qty2 = it.getQty2()

            if (materialName == null || materialName == "" || materialPartName == null || materialPartName == "")
            {
                logger.info("Material lot id '${materialLotId}' no exist!")
                return;
            }

            def tiMaterial = new TiMaterial(materialPartName, materialPartRev);
            tiMaterial.setMaterialName(materialName);
            tiMaterial.setQty(qty)
            tiMaterial.setQty2(qty2)
            materialListResult.add(tiMaterial)
            //            tiMaterial.set
            //
            //            _materialInUseList.add(tiMaterial);
            //            current.setItems(_materialInUseList);
        }

        return materialListResult;
    }
}