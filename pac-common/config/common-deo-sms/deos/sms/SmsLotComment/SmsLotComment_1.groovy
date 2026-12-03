package sms.SmsLotComment

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.SMSCommentRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Adds a comment to a lot in SMS Factory API.<br/>
<b>Input:</b> Lot ID, operator, comment text, logpoint, and operation from parameters.<br/>
<b>Output:</b> Returns SMS response with status code, error, reply, command, and comment.
''')
class SmsLotComment_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Results")
    public Map execute() {
        def lotId = parameters.get(SmsConstant.LOT_ID).toString()
        def operator = parameters.get(SmsConstant.OPERATOR).toString()
        def comment = parameters.get(SmsConstant.COMMENT).toString()
        def logpoint = parameters.get(SmsConstant.LOGPOINT).toString()
        def operation = parameters.get(SmsConstant.OPERATION).toString()

        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new SMSCommentRequest(lotId, logpoint, operation, operator, comment)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = smsService.lotComment(request)

        smsService.checkSmsResponse(response)

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(SmsConstant.SMS_CODE, response.getSmscode())
        result.put(SmsConstant.SMS_ERROR, response.getSmserr())
        result.put(SmsConstant.REPLY, response.getReply())
        result.put(SmsConstant.COMMAND, response.getCommand())
        result.put(SmsConstant.COMMENT, response.getComment())

        return result
    }
}