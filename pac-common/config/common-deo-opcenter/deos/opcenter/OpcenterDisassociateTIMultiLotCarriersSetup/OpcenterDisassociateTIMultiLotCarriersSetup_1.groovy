package opcenter.OpcenterDisassociateTIMultiLotCarriersSetup

import de.znt.camstar.custom.service.TIMultiLotCarriersSetupRequest
import de.znt.pac.DeoConstant
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.services.camstar.CCamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.camstar.custom.service.dto.TIMultiLotCarriersSetupRequestDto

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterDisassociateTIMultiLotCarriersSetup_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    MessageManager messageManager

    @DeoBinding(id = "Parameters")
    LinkedHashMap<String, Object> parameters

    @DeoExecute(result="Map")
    public LinkedHashMap execute()
    {
        def request = new TIMultiLotCarriersSetupRequest()
        request.removePerform()
        def containers = parameters.get(DeoConstant.PARAM_CONTAINERS)
        def containersDetails = request.getInputData().initContainers()
        if (containers != null) {
            String[] containerArray = (String[]) containers;
            // Loop through the array strings
            for (String item : containerArray) {
                if (item != null) { // Optional: Check for null items inside the array
                    containersDetails.addContainersItem().setName(item)
                }
            }
        }
        def batchingCarrier = parameters.get(DeoConstant.PARAM_BATCHING_CARRIER)
        if (batchingCarrier != null)
        {
            request.getInputData().initBatchingCarrier().setName((String) batchingCarrier)
        }

        def response = cCamstarService.sendMultiLotCarrierSetup(request)
        def results = new LinkedHashMap()
        if (response.isSuccessful())
        {
            def responseData = response.getResponseData()
            def message = responseData.getCompletionMsg()
            messageManager.info(message)
            results.put(DeoConstant.PARAM_RESPONSE, "PASS")
        }
        else
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            results.put(DeoConstant.PARAM_RESPONSE, "FAIL")
            throw new DeoExecutionException(errorDescription)
        }
        return results
    }
}