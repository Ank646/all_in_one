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

package de.znt.camstar.custom.service;

import de.znt.camstar.custom.service.dto.TiEquipmentMaterialSetupRequestDto;

public class TiEquipmentMaterialSetupRequest
    extends TiEquipmentMaterialSetupRequestDto<TiEquipmentMaterialSetupResponse>
{

    public TiEquipmentMaterialSetupRequest()
    {

    }

    public TiEquipmentMaterialSetupRequest(String materialLot)
    {
        getInputData().setMaterialLotName(materialLot);
        removeExecute();
        getInputData().removeChildNode("Resource");
        getInputData().removeChildNode("AutoCombineInventory");
        getInputData().removeChildNode("AutoCombineInventory");
        getInputData().removeChildNode("Details");
    }

    //    public TiEquipmentMaterialSetupRequest(List<CMaterial> materialList, String equipmentId)
    //    {
    //        getInputData().removeChildNode("MaterialLotName");
    //        getInputData().removeChildNode("AutoCombineInventory");
    //        getInputData().removeChildNode("AutoCombineInventory");
    //
    //        getInputData().setResource(equipmentId);
    //
    //        for (CMaterial material : materialList)
    //        {
    //            if (material != null)
    //            {
    //                DetailsItem detailsItem = getInputData().getDetails().addDetailsItem();
    //                detailsItem.setManufacturerExpiryDate(material.getPropertyContainer().getString(MbuConstant.MATERIAL_ATTR_MANUFACTURER_EXPIRY_DATE, ""));
    //                detailsItem.setWithdrawalTimestamp(material.getPropertyContainer().getString(MbuConstant.MATERIAL_ATTR_WITHDRAWAL_TIMESTAMP, ""));
    //                detailsItem.setMaterialLotName(material.getId());
    //
    //                if (material.getMaterialPart() != null)
    //                {
    //                    detailsItem.getMaterialPart().setName(material.getMaterialPart());
    //                    detailsItem.getMaterialPart().removeParameter("__rev");
    //                    detailsItem.getMaterialPart().setUseROR("true");
    //                }
    //
    //                if (material.getMaterialQuantity() != null)
    //                {
    //                    detailsItem.setQty(material.getMaterialQuantity().toString());
    //                }
    //
    //                if (material.getMaterialQuantity2() != null)
    //                {
    //                    detailsItem.setQty2(material.getMaterialQuantity2().toString());
    //                }
    //
    //            }
    //        }
    //    }

    public void setResourceName(String equipmentId)
    {
        getInputData().setResource(equipmentId);
    }

    public void removeUnusedInputDataWithoutEquipmentId()
    {
        removeExecute();
        getInputData().removeChildNode("MaterialLotName");
        getInputData().removeChildNode("AutoCombineInventory");
        getInputData().removeChildNode("Details");
    }
}
