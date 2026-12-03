package sms.SmsLotInfo

import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.message.MessageManager
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.GetLotInfoRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Retrieves lot information from SMS Factory API and updates container properties.<br/>
<b>Input:</b> Container ID (lot ID).<br/>
<b>Output:</b> Updates container with step, spec, product, qty, and properties like logpoint, operation, template, recipe, and flags.
''')
class SmsLotInfo_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "MaterialManager")
    MaterialManager materialManager

    @DeoExecute
    public void execute() {
        def facility = TiConfig.getSmsFacility()
        def request = new GetLotInfoRequest(container.getId())
        request.setFacility(facility)

        def response = smsService.getLotInfo(request)

        smsService.checkSmsResponse(response)

        container.setStep(response.getLogptdesc())
        container.setProcessSpec(response.getSpecid())
        container.setProcessSpecRevision(response.getSpecrev())
        container.setProduct(response.getDevid())
        container.setQty(response.getNumslice().toInteger())
        container.setProcessingEquipment(TiConfig.getPacService())

        def propertyContainer = container.getPropertyContainer()
        propertyContainer.setString("Logpoint", response.getLogpt())
        propertyContainer.setString("Logpoint Description", response.getLogptdesc())
        propertyContainer.setString("Operation", response.getOpn())
        propertyContainer.setString("Operation Description", response.getOpndesc())
        propertyContainer.setString("SpecID", response.getSpecid())
        propertyContainer.setString("SpecRevision", response.getSpecrev())
        propertyContainer.setString("Template", response.getTemplate())
        propertyContainer.setString("TemplateRevision", response.getTemplaterev())
        propertyContainer.setString("LotInfoRecipe", response.getRecipe())
        propertyContainer.setString("LotInfoRecipeRevision", response.getReciperev())
        propertyContainer.setString("LossTemplate", response.getLossid())
        propertyContainer.setString("LossTemplateRevision", response.getLossrev())
        propertyContainer.setString("Hold Flag", response.getHflg())
        propertyContainer.setString("SWR Flag", response.getSwrflg())
        propertyContainer.setString("Priority Flag", response.getPriorityflg())
        propertyContainer.setString("Trace Flag", response.getTraceflg())
        propertyContainer.setString("Login Flag", response.getLoginflg())
        propertyContainer.setString("Sublot", response.getSublot())
        propertyContainer.setString("LotSize", response.getNumslice())
        propertyContainer.setString(TiContainer.REQUIRE_TRACK_IN_QTY, "true")

        def templateId = response.getTemplate()
        def templateRev = response.getTemplaterev()
        def dataCollectionPlanName = "${templateId}.${templateRev}"
        def oldPlanName = container.getDataCollectionPlan()
        if (oldPlanName != null && !oldPlanName.isEmpty()) {
            def oldPlanOpt = materialManager.getDataCollectionPlan(container.getId() + "_" + oldPlanName)
            if (oldPlanOpt.isPresent()) {
                materialManager.removeDataCollectionPlan(oldPlanOpt.get())
            }
        }
        container.setDataCollectionPlan(dataCollectionPlanName)

        def lossTemplateId = response.getLossid()
        def lossTemplateRev = response.getLossrev()
        def lossDataCollectionPlanName = "${lossTemplateId}.${lossTemplateRev}"
        container.setLossDataCollectionPlan(lossDataCollectionPlanName)

    }
}