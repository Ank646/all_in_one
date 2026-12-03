package sms.SmsLotHold

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.LotHoldRequest
import de.znt.services.sms.operation.SmsResponseBase
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Places an immediate hold on a lot in SMS Factory API.<br/>
<b>Input:</b> Lot ID, operator, comment, manufacturing flag, and reason from parameters.<br/>
''')
class SmsLotHold_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoExecute()
    public void execute() {

        def lotId = parameters.get(SmsConstant.LOT_ID).toString()
        def operator = parameters.get(SmsConstant.OPERATOR)?.toString()
        def comment = parameters.get(SmsConstant.COMMENT).toString()
        def mfgFlag = parameters.get(SmsConstant.MANUFACTURING_FLAG)?.toString()
        def mreason = parameters.get(SmsConstant.MANUFACTURING_REASON)?.toString()

        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new LotHoldRequest(lotId, comment)
        request.setFacility(facility)
        request.setSitecode(sitecode)
        request.setOperator(operator)
        request.setMfg(mfgFlag)
        request.setMreason(mreason)

        def response = smsService.holdLot(request)

        checkSmsResponse(response)

        if (response.replyNG()) {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; " + response.getComment()
            messageManager.error(errorDescription)
        } else {
            def message = TiUtils.createSuccessMessage(messageManager, "Lot Hold Success", lotId)
            messageManager.addMessage(message)
        }
    }

    private void checkSmsResponse(SmsResponseBase response) {
        if (!response.isSuccessful()) {
            String msg = response.getErrorMessage()
            logger.error(msg)
            throw new DeoExecutionException(msg)
        }
        if (response.hasBadField()) {
            String msg = "Failed to execute SMS " + response.getCommand() + "; Bad Field : " + response.getBad_field() + " , Comment : " + response.getComment()
            logger.error(msg)
            throw new DeoExecutionException(msg)
        }
        if (response.hasSmsError()) {
            String msg = response.getSmserr()
            logger.error(msg)
            throw new DeoExecutionException(msg)
        }
    }
}