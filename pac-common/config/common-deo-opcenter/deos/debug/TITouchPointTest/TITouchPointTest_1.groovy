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

package debug.TITouchPointTest

import de.znt.camstar.custom.service.TiStartSchedulePlanRequest
import de.znt.camstar.custom.service.TiWfrExchStartRequest
import de.znt.camstar.custom.service.dto.TiStartSchedulePlanRequestDto
import de.znt.camstar.custom.service.dto.TiWfrExchStartRequestDto
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes API calls to the external Opcenter service to start a schedule plan and handle a wafer exchange start request.<br/><br/>
''')
class TITouchPointTest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CCamstarService")
    CCamstarService camstarService

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<>()
        parameters.put("QueryName", "TI_PackageGroupByLot")

        def params = new HashMap<>()
        params.put("Container", "2400036MLK")
        parameters.put("Parameters", params)
        def result = tiOutbound.handleOnlineQuery(parameters as Map<String, Object>)
        def entrySet = result.entrySet()
        entrySet.forEach {it -> {
            def rowNumber = it.getKey()
            def value = it.getValue() as HashMap
            value.keySet().forEach { k -> {
                def v = value.get(k) as String
                logger.info("$rowNumber - $k : $v")
            }}
            logger.info("Test")
        }}
    }

    void waferExchangerCallTest()
    {
        def selectedLotWafersItemList = new ArrayList<TiStartSchedulePlanRequestDto.InputData.SelectedLotWafers.SelectedLotWafersItem>()

        def selectedLotWafer1 = new TiStartSchedulePlanRequestDto.InputData.SelectedLotWafers()
        def selectedLotWaferItem1 = selectedLotWafer1.addSelectedLotWafersItem()
        selectedLotWaferItem1.setInventoryId("TESTMR-0013")
        selectedLotWaferItem1.setNDPW("1000-0013")
        selectedLotWaferItem1.setTIWaferIdentified("False")
        selectedLotWaferItem1.setWaferNumber("02")
        selectedLotWaferItem1.setWaferScribeNumber("TESTMR-0013-02")
        selectedLotWafersItemList.add(selectedLotWaferItem1)

        def summaryLotWafersItemList = new ArrayList<TiStartSchedulePlanRequestDto.InputData.SummaryLotWafers.SummaryLotWafersItem>()
        def summaryLotWafersItem = new TiStartSchedulePlanRequestDto.InputData.SummaryLotWafers.SummaryLotWafersItem()
        summaryLotWafersItem.setWaferNumber("TESTMR-0013")
        summaryLotWafersItem.setNDPW("1000")
        summaryLotWafersItemList.add(summaryLotWafersItem)

        def request = new TiStartSchedulePlanRequest("Test_1", selectedLotWafersItemList, summaryLotWafersItemList)

        def response = camstarService.sendTiStartSchedulePlan(request)
        if (!response.isSuccessful())
        {

        }

        def splitDetailItemList = new ArrayList<TiWfrExchStartRequestDto.InputData.SplitDetail.SplitDetailItem>()
        def splitDetailItem1 = new TiWfrExchStartRequestDto.InputData.SplitDetail.SplitDetailItem()
        splitDetailItem1.setScheduleData("48829a8000000002")
        splitDetailItem1.setSplitSequence("1")
        splitDetailItem1.setToCarrier("001ede8000000002")
        splitDetailItem1.setToContainerName("Tester01")
        splitDetailItemList.add(splitDetailItem1)

        def itemDetailItemList = new ArrayList<TiWfrExchStartRequestDto.InputData.ItemDetail.ItemDetailItem>()
        def ItemDetailItem = new TiWfrExchStartRequestDto.InputData.ItemDetail.ItemDetailItem()
        ItemDetailItem.setToContainerName("Tester01")
        ItemDetailItem.setWaferNumber("01")
        ItemDetailItem.setWaferScribeNumber("TEST001-01")
        ItemDetailItem.setToWaferSetID("000000")
        itemDetailItemList.add(ItemDetailItem)
        def request2 = new TiWfrExchStartRequest("TestComputer", splitDetailItemList, itemDetailItemList, "MNT001", "TEST001", "2", "001ede8000000002")

        def response2 = camstarService.sendTiWfrExchStart(request2)
        if (!response2.isSuccessful())
        {

        }
    }
}