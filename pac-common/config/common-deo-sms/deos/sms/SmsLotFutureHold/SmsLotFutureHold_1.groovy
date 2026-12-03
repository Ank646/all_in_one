package sms.SmsLotFutureHold

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.FutureHoldRequest
import de.znt.services.sms.operation.SmsResponseBase
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Places a future hold on a lot in SMS Factory API.<br/>
<b>Input:</b> Lot ID from container, hold comment, logpoint and operation from container properties.<br/>
<b>Output:</b> Schedules a manufacturing hold at the specified logpoint/operation.
''')
class SmsLotFutureHold_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "HoldComment")
    String comment

    @DeoBinding(id = "Logpoint")
    String logpoint

    @DeoBinding(id = "Operation")
    String operation

    @DeoExecute()
    public void execute() {
        def lotId = container.getId()
        def request = new FutureHoldRequest(lotId, logpoint, operation, comment)
        request.setHoldtype("M")
        request.setHoldvalue("Y")
        request.setOper("AUTO")
        request.setNotify("001")
        request.setCheckLotLp("Y")

        def response = smsService.futureHold(request)

        checkSmsResponse(response)

        if (response.replyNG()) {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; " + response.getSmscomment()
            messageManager.error(errorDescription)
        } else {
            def message = TiUtils.createSuccessMessage(messageManager, response.getSmscomment(), container)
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