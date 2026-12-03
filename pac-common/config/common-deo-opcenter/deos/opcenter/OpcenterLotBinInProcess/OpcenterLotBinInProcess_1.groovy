package opcenter.OpcenterLotBinInProcess

import de.znt.camstar.custom.service.LotBinsInProcessRequest
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiLotBinProcess
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.services.camstar.CCamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterLotBinInProcess_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding
    MessageManager messageManager

    @DeoExecute
    public void execute()
    {
        List<TiLotBinProcess> lotBinProcessList = container.getLotBinProcess()
        def request = new LotBinsInProcessRequest()

        request.getInputData().getContainer().setName(container.getId())
        for (TiLotBinProcess lotBinProcess : lotBinProcessList)
        {
            def itemDetail =  request.getInputData().initDetails().addDetailsItem()
            itemDetail.setBin(lotBinProcess.getBin())
            itemDetail.setBinCategory(lotBinProcess.getBinCategory())
            def itemProduct = itemDetail.initBinProduct()
            itemProduct.setName(lotBinProcess.getBinProduct())
            itemProduct.setRev(lotBinProcess.getBinProductRev())
            itemDetail.setBinQty(lotBinProcess.getBinQty())
        }
        request.getInputData().initEquipment().setName(equipment.getSystemId())
        request.getInputData().initProcessType().setName("NORMAL")
        request.getInputData().setTIUnitLossQty(container.getTiUnitLossQty().toString())
        request.getInputData().setTIUnprocessedQty(container.getTiUnprocessedQty().toString())
        if (container.getTiResidueLot())
        {
            request.getInputData().setTIResidueLot(container.getTiResidueLot())
        }

        def response = camstarService.sendLotBinsInProcess(request)
        if (response.isSuccessful())
        {
            def responseData = response.getResponseData()
            def message = responseData.getCompletionMsg()
            messageManager.info(message)
        }
        else
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            messageManager.error(errorDescription)
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
    }
}