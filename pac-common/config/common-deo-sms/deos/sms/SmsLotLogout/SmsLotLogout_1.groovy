package sms.SmsLotLogout

import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.GetLotLogoutRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Logs out a lot from a logpoint/operation in SMS Factory API.<br/>
<b>Input:</b> Lot ID, logpoint, and operation from container properties.<br/>
<b>Output:</b> Resets WIP flag to 0, sets container state to TRACKED_OUT, and notifies process job.
''')
class SmsLotLogout_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding
    TiProcessJob processJob

    @DeoBinding
    TiContainer container

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "MaterialManager")
    MaterialManager materialManager

    public static final String AUTO_WIP_DATA_VALUE = "AutoWipDataValue"
    public static final String WIP_DATA_VALUE = "WipDataValue"
    public static final String CURRENT_VALUE = "CurrentValue"

    @DeoExecute
    public void execute() {

        def propertyContainer = container.getPropertyContainer()
        def lotId = container.getId()
        def lotQty = container.getQty()
        def lotTrackOutQty = container.getTrackOutQty()
        def logpoint = propertyContainer.getString("Logpoint", null)
        def operation = propertyContainer.getString("Operation", null)

        def operator = container.getOperatorId()
        def eq = TiConfig.getPacService()
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def parmMap = new LinkedHashMap()

        //Get Data Collection Plan for loss template
        def dataCollectionPlanId = container.getId() + "_" + container.getLossDataCollectionPlan()
        DataCollectionPlan dataCollectionPlan = materialManager.getDataCollectionPlan(dataCollectionPlanId).get()

        def dataCollectionItems = dataCollectionPlan.getDataCollectionItems()
        for (DataCollectionItem collectionItem : dataCollectionItems) {
            def parmId = collectionItem.getPropertyContainer().getString("ParmId", "")
            def attr = collectionItem.getPropertyContainer().getString("Attr", "")
            def dtype = collectionItem.getPropertyContainer().getString("TranslatedDataType", "")

            def dataValue = ""
            if (collectionItem.getPropertyContainer().getString(AUTO_WIP_DATA_VALUE, "").length() > 0) {
                dataValue = collectionItem.getPropertyContainer().getString(AUTO_WIP_DATA_VALUE, "")
            } else {
                dataValue = collectionItem.getPropertyContainer().getString(WIP_DATA_VALUE, "")
            }

            if (!dataValue.isEmpty()) {
                parmMap.put("attr2." + parmId, attr)
                if (dataValue.startsWith("[") && dataValue.endsWith("]")) {
                    String cleanedString = dataValue.substring(1, dataValue.length() - 1);
                    def valueArray = cleanedString.split(",")
                    for (int i = 0; i < valueArray.length; i++) {
                        parmMap.put(dtype + "2." + parmId + "." + (i + 1), valueArray[i])
                    }
                } else {
                    parmMap.put(dtype + "2." + parmId + ".1", dataValue)
                }
            }
        }

        def request = new GetLotLogoutRequest(lotId, logpoint, operation)
        request.setToolId(eq)
        request.setOperator(operator)
        request.setFacility(facility)
        request.setSitecode(sitecode)
        if (!parmMap.isEmpty() || lotQty != lotTrackOutQty){
            request.setSlused(lotQty.toString())
            request.setSlpassed(lotTrackOutQty.toString())
            request.setLossDataMap(parmMap)
        }
        def response = smsService.lotLogout(request)

        smsService.checkSmsResponse(response)

        materialManager.removeDataCollectionPlan(dataCollectionPlan)
        def wipPlanId = container.getId() + "_" + container.getDataCollectionPlan()
        def wipPlanOpt = materialManager.getDataCollectionPlan(wipPlanId)
        if (wipPlanOpt.isPresent()) {
            materialManager.removeDataCollectionPlan(wipPlanOpt.get())
        }

        container.setWIPFlagSelection(0)
        container.setState(TiContainerState.TRACKED_OUT)
        processJob.notifyListeners()

        def message = TiUtils.createSuccessMessage(messageManager, "Logout completed successfully", processJob)
        messageManager.addMessage(message)
    }
}