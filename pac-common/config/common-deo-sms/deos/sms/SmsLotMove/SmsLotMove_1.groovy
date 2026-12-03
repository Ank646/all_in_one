package sms.SmsLotMove

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.LotMoveRequest
import de.znt.services.sms.operation.SmsResponseBase
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Performs a lot move operation via the SMS Factory API.<br/>
<b>Input:</b> Lot ID from the bound TiContainer; facility and sitecode from TiConfig.<br/>
<b>Output:</b> On success, displays the current lot position extracted from the DLINE response (falls back to SMS comment). On failure, logs the error message via UILogger.
''')
class SmsLotMove_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService SmsService

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoExecute()
    public void execute() {
        def lotId = container.getId()
        def operator = "AUTO"
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new LotMoveRequest(lotId)
        request.setOperator(operator)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = SmsService.performLotMove(request)

        checkSmsResponse(response)

        List<String> dLines = response.getDlines()
        String currentLotPosition = null
        if (dLines != null && !dLines.isEmpty()) {
            for (String line : dLines) {
                if (line != null && line.contains("CURRENT LOT POSITION:")) {
                    currentLotPosition = line.replaceAll("-----> ", "")
                    break
                }
            }
        }

        if (response.replyNG()) {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; " + response.getErmsg()
            messageManager.error(errorDescription)
        } else {
            def message = TiUtils.createSuccessMessage(messageManager, currentLotPosition ?: response.getSmscomment(), container)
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
    }
}