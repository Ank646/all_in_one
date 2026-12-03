package opcenter.OpcenterQueryLotBinInProcess

import de.znt.camstar.custom.service.LotBinsInProcessRequest
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiLotBinProcess
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.camstar.CCamstarService
import de.znt.services.camstar.semisuite.CamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterQueryLotBinInProcess_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def request = new LotBinsInProcessRequest()
        request.getInputData().getContainer().setName(container.getId())
        request.getInputData().initEquipment().setName(equipment.getSystemId())
        request.getInputData().initProcessType().setName("NORMAL")
        request.requestData.initBinsSelection()
        request.requestData.setTIUnitLossQty("")
        request.requestData.setTIUnprocessedQty("")
        request.removeExecute()

        def response = camstarService.sendQueryLotBinsInProcess(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        container.removeAllLotBinProcess()

        //responseData.getNodes()
        def lotAllBinProcess = responseData.getBinsSelection().getBinsSelectionItems()
        lotAllBinProcess.forEachRemaining {
            it ->
                TiLotBinProcess lotBinProcessItem = new TiLotBinProcess(it.getBin())
                lotBinProcessItem.setBin(it.getBin())
                lotBinProcessItem.setBinCategory(it.getBinCategory())
                lotBinProcessItem.setBinProduct(it.getBinProduct().getName())
                lotBinProcessItem.setBinProductRev(it.getBinProduct().getRev())
                lotBinProcessItem.setRejectType(it.getTIRejectType().getName())
                container.addLotBinProcess(lotBinProcessItem)
        }
    }
}