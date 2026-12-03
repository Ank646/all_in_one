package opcenter.OpcenterSubmitConsumeMaterials

import de.znt.camstar.semisuite.service.dto.ConsumeMaterialsRequest
import de.znt.camstar.semisuite.service.dto.ConsumeMaterialsRequestDto
import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.material.TiMaterial
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterSubmitConsumeMaterials_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService camstarService

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding
    TiContainer tiContainer

    @DeoBinding
    Item item

    @DeoBinding
    TiMaterial tiMaterial

    @DeoExecute
    public void execute()
    {
        String materialLot = tiMaterial.getMaterialName()
        String materialPart = tiMaterial.getMaterialPart()
        Integer materialPartRev = Integer.parseInt(tiMaterial.getMaterialPartRevision())
        Integer consumeFactor = Integer.parseInt(tiMaterial.getConsumeFactor())

        TiItemWrapper tiItemWrapper = new TiItemWrapper(item)
        Integer goodBinCount = tiItemWrapper.getGoodBinCount()
        Integer qtyToConsume = consumeFactor * goodBinCount

        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)

        def request = new ConsumeMaterialsRequest(tiContainer.getId(), equipment.getSystemId())
        request.getInputData().setProcessType("NORMAL")
        def serviceDetailsItem = request.addMaterial(materialLot, materialPart, materialPartRev, 0)
        addMaterialWafer(request, serviceDetailsItem, tiEquipmentWrapper.getCurrentRingWafer().get(1), item.getId(), qtyToConsume)

        def operatorId = tiEquipmentWrapper.getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERSUBMITCONSUMEMATERIALS_ERROR_OPERATORIDNOTSET)
            throw new DeoExecutionException(errorMessage)
        }
        request.getInputData().setEmployee(operatorId)

        def response = camstarService.consumeMaterials(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), tiContainer)
        messageManager.addMessage(message)
    }

    private ConsumeMaterialsRequestDto.InputData.ServiceDetails.ServiceDetailsItem.Wafers.WafersItem addMaterialWafer(ConsumeMaterialsRequest consumeMaterialsRequest, ConsumeMaterialsRequestDto.InputData.ServiceDetails.ServiceDetailsItem detailsItem, String fromWaferScribeNumber, String fromItemId, int qtyToConsume)
    {
        ConsumeMaterialsRequestDto.InputData.ServiceDetails.ServiceDetailsItem.Wafers.WafersItem wafersItem = detailsItem.getWafers().addWafersItem();
        wafersItem.setFromWaferScribeNumber(fromWaferScribeNumber)
        def waferItemParent = wafersItem.initLotWafersItem().initParent()
        waferItemParent.setName(consumeMaterialsRequest.getInputData().getContainer());
        waferItemParent.setLevel("LOT")
        wafersItem.setQtyToConsume("" + qtyToConsume);
        wafersItem.setWaferScribeNumber(fromItemId);
        return wafersItem;
    }
}