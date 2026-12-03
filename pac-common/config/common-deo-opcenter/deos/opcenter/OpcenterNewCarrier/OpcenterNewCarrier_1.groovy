package opcenter.OpcenterNewCarrier

import de.znt.camstar.custom.service.CarrierMaintRequest
import de.znt.pac.DeoConstant
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.camstar.CCamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.domainobject.message.MessageManager

@CompileStatic
@Deo(description='''
Trigger new carrier outbound.<br/>
<b></b>
''')
class OpcenterNewCarrier_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Equipment equipment

    @DeoBinding
    MessageManager messageManager

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        def request = new CarrierMaintRequest()
        def objectChanges = request.getInputData().initObjectChanges()
        objectChanges.setName(parameters.get(DeoConstant.PARAM_CARRIER_ID) as String) as Object
        objectChanges.getResourceFamily().setName( parameters.get(DeoConstant.PARAM_CARRIER_FAMILY) as String)
        request.getPerform().setEventName("New")
        def response = cCamstarService.sendCarrierRequest(request)
        if (response.isSuccessful())
        {
            def responseData = response.getResponseData()
            def message = responseData.getCompletionMsg()
            messageManager.info(message)
        }
        else
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            messageManager.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
    }
}