package sms.SmsSetMachineState

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.MachineChangeStatusRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Updates the machine state in SMS.<br/>
<b>Input:</b> Machine ID, entity type, state, and operator from parameters.<br/>
<b>Output:</b> Returns SMS response with status code, error, reply, command, and comment.
''')
class SmsSetMachineState_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute()
    public void execute() {
        def id = parameters.get(SmsConstant.ENTITY_ID).toString()
        def type = parameters.get(SmsConstant.ENTITY_TYPE).toString()
        def state = parameters.get(SmsConstant.ENTITY_STATE).toString()
        def operator = parameters.get(SmsConstant.OPERATOR)?.toString()
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new MachineChangeStatusRequest(id, type, state)
        request.setOperator(operator)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = smsService.setMachineState(request)

        smsService.checkSmsResponse(response)

    }
}