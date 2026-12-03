package opcenter.OpcenterQueryEmployee

import de.znt.camstar.custom.service.EmployeeMaintRequest
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.CCamstarService
import de.znt.ti.scenario.TiOutbound_OPCENTER
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Query the employee setup.<br/>
<b></b>
''')
class OpcenterQueryEmployee_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoExecute(result="Map")
    public Map execute()
    {
        def request = new EmployeeMaintRequest()
        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        request.getInputData().getObjectToChange().setName(operatorId)
        request.getPerform().setEventName("Load")
        request.requestData.initObjectChanges()
        def response = cCamstarService.queryEmployeeId(request)
        if (response.isSuccessful())
        {
            def responseData = response.getResponseData()
            def employee = responseData.getObjectChanges()
            def result = new HashMap()
            result.put(TiOutbound_OPCENTER.TRIGGER_QUERY_EMPLOYEE, employee)
            return result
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