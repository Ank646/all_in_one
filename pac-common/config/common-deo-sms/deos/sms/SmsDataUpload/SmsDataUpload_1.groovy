package sms.SmsDataUpload

import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.DataUploadRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Uploads collected data from a Data Collection Plan to SMS Factory API.<br/>
<b>Input:</b> Container with logpoint/operation, DataCollectionPlan with parameter values.<br/>
<b>Output:</b> Submits parameter data to SMS and updates CurrentValue on each collection item.
''')
class SmsDataUpload_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "DataCollectionPlan")
    DataCollectionPlan dataCollectionPlan

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "TiContainer")
    TiContainer container

    public static final String AUTO_WIP_DATA_VALUE = "AutoWipDataValue"
    public static final String WIP_DATA_VALUE = "WipDataValue"
    public static final String CURRENT_VALUE = "CurrentValue"

    @DeoExecute
    public void execute() {

        if (container == null) {
            def errorMessage = "SmsDataUpload.Error.ContainerIsNull"
            throw new DeoExecutionException(errorMessage)
        }

        if (dataCollectionPlan == null) {
            def errorMessage = "SmsDataUpload.Error.DataCollectionPlanIsNull"
            throw new DeoExecutionException(errorMessage)
        }

        def propertyContainer = container.getPropertyContainer()
        def lotId = container.getId()
        def logpoint = propertyContainer.getString("Logpoint", null)
        def operation = propertyContainer.getString("Operation", null)
        def operator = container.getOperatorId()
        def eq = TiConfig.getPacService()
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def parmMap = new LinkedHashMap()

        def dataCollectionItems = dataCollectionPlan.getDataCollectionItems()
        for (DataCollectionItem collectionItem : dataCollectionItems) {
            def parmId = collectionItem.getPropertyContainer().getString("ParmId", "")
            def attr = collectionItem.getPropertyContainer().getString("Attr", "")
            def dtype = collectionItem.getPropertyContainer().getString("TranslatedDataType", "")
            int occurrence = collectionItem.getPropertyContainer().getNumber("Occurrence", 1).intValue()
            boolean upload = collectionItem.getPropertyContainer().getBoolean("UploadToSMS", true)

            boolean hasAttr = false
            for (int i = 1; i <= occurrence; i++) {
                String autoKey = i == 1 ? AUTO_WIP_DATA_VALUE : AUTO_WIP_DATA_VALUE + "_" + i
                String wipKey  = i == 1 ? WIP_DATA_VALUE       : WIP_DATA_VALUE       + "_" + i
                String dataValue = collectionItem.getPropertyContainer().getString(autoKey, "")
                if (dataValue.isEmpty()) dataValue = collectionItem.getPropertyContainer().getString(wipKey, "")

                if (!dataValue.isEmpty() && upload) {
                    if (!hasAttr) {
                        parmMap.put("attr." + parmId, attr)
                        hasAttr = true
                    }
                    if (occurrence == 1 && dataValue.startsWith("[") && dataValue.endsWith("]")) {
                        String cleanedString = dataValue.substring(1, dataValue.length() - 1)
                        def valueArray = cleanedString.split(",")
                        for (int j = 0; j < valueArray.length; j++) {
                            parmMap.put(dtype + "." + parmId + "." + (j + 1), valueArray[j])
                        }
                    } else {
                        parmMap.put(dtype + "." + parmId + "." + i, dataValue)
                    }
                }
            }
        }

        def request = new DataUploadRequest(lotId, logpoint, operation, parmMap)
        request.setEq(eq)
        request.setOperator(operator)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = smsService.dataUpload(request)

        if (response.hasBadField()) {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; Bad Field : " + response.getBad_field() + " , Comment : " + response.getComment()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        if (response.hasSmsError() && response.getSmscode() != "0") {
            String errorDescription = response.getSmserr()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        } else if (response.getReply() != "0") {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; " + response.getComment()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        for (DataCollectionItem collectionItem : dataCollectionItems) {
            int occurrence = collectionItem.getPropertyContainer().getNumber("Occurrence", 1).intValue()
            for (int i = 1; i <= occurrence; i++) {
                String autoKey    = i == 1 ? AUTO_WIP_DATA_VALUE : AUTO_WIP_DATA_VALUE + "_" + i
                String wipKey     = i == 1 ? WIP_DATA_VALUE       : WIP_DATA_VALUE       + "_" + i
                String currentKey = i == 1 ? CURRENT_VALUE         : CURRENT_VALUE         + "_" + i
                String wipDataValue = collectionItem.getPropertyContainer().getString(autoKey, "")
                if (wipDataValue.isEmpty()) wipDataValue = collectionItem.getPropertyContainer().getString(wipKey, "")
                collectionItem.getPropertyContainer().setString(currentKey, wipDataValue)
            }
        }

        def message = TiUtils.createSuccessMessage(messageManager, "Data collection uploaded successfully", container)
        messageManager.addMessage(message)
    }
}