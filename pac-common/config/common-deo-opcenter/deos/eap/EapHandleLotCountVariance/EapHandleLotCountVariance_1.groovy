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

package eap.EapHandleLotCountVariance

import de.znt.camstar.custom.service.dto.QueryLotModifyWafersResponseDto
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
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
class EapHandleLotCountVariance_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    TiContainer container

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def containerId = container.getId()
        container.setQtyToConsume(container.getQty().intValue())
        def parameters = new HashMap()
        parameters.put(DeoConstant.PARAM_USER_QUERY_NAME, "DACountVarianceDetermination")

        def params = new HashMap<String, Object>()
        params.put("LotId", containerId)
        params.put("Equipment", equipment.getSystemId())
        parameters.put(DeoConstant.PARAM_QUERY_PARAMETERS, params)

        // Perform DA Count Variance query
        def results = tiOutbound.handleUserQuery(parameters)

        // Need clariy
        if (results.size() < 1)
        {
            logger.info("No lot count variance")
            return
        }

        def resultSet = results.get("1") as Map
        def requireCountVariance = resultSet.get("REQUIRECOUNTVARIANCE")
        def newLotQtyStr = resultSet.get("NEWLOTQTY") as String
        if (requireCountVariance.equals("1") && (newLotQtyStr != null && newLotQtyStr.length() > 0))
        {
            def newLotQty = Integer.parseInt(newLotQtyStr)

            parameters.put(DeoConstant.PARAM_CONTAINER_ID, containerId)

            // Query LotWafers object via lot modify items service
            def lotModifyItemResult = tiOutbound.handleQueryLotModifyItems(parameters)

             def lotWafersItems = lotModifyItemResult.get("LotWafers") as Iterator<QueryLotModifyWafersResponseDto.ResponseData.LotWafers.LotWafersItem>

            List<QueryLotModifyWafersResponseDto.ResponseData.LotWafers.LotWafersItem> lotWafersItemsList = []
            List<QueryLotModifyWafersResponseDto.ResponseData.LotWafers.LotWafersItem> adjustedLotWafersItemsList = []
            lotWafersItems.forEachRemaining {it -> lotWafersItemsList.add(it)}

            lotWafersItemsList.sort {a, b -> a.getWaferNumber() <=> b.getWaferNumber()}

            int totalExistingQty = lotWafersItemsList.sum {Integer.parseInt(it.getNDPW())} as int
            int adjustment = totalExistingQty - newLotQty
            if (adjustment > 0)
            {
                for (int i = lotWafersItemsList.size() - 1; i >= 0 && adjustment > 0; i--)
                {
                    QueryLotModifyWafersResponseDto.ResponseData.LotWafers.LotWafersItem item = lotWafersItemsList[i]
                    int qtyToAdjust = Math.min(Integer.parseInt(item.getNDPW()), adjustment)

                    def oldNDPW = Integer.parseInt(item.getNDPW())
                    def newNDPW = oldNDPW - qtyToAdjust
                    item.setNDPW(newNDPW + "")

                    adjustedLotWafersItemsList.add(item)

                    adjustment -= qtyToAdjust
                }
            }

            lotWafersItemsList.eachWithIndex {item, index ->
                println "Item ${item.getWaferNumber()} new qty: ${item.getNDPW()}"
            }

            container.setQtyToConsume(newLotQty)
/*            parameters = new HashMap()
            parameters.put(DeoConstant.PARAM_CONTAINER_ID, containerId)
            parameters.put("LotWafers", finalLotWafersItemsList)

            // Adjust LotWafersItem quantity
            tiOutbound.handleLotCountVariance(parameters)*/


//            List<QueryLotModifyWafersResponseDto.ResponseData.LotWafers.LotWafersItem> itemsWithQty = lotWafersItemsList.findAll {Integer.parseInt(it.getNDPW()) > 0}
            parameters = new HashMap()
            parameters.put(DeoConstant.PARAM_CONTAINER_ID, containerId)
//            parameters.put("LotWafers", itemsWithQty)
            parameters.put("LotWafers", adjustedLotWafersItemsList)
            parameters.put(DeoConstant.PARAM_ACTION, "UpdateItemQuantity")

            // Remove quantity 0 LotWafersItem
            tiOutbound.handleLotModifyWafers(parameters)
        }
    }
}