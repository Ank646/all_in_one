package sms.SmsUnLog

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.uiflow.components.popup.PacUIPopup
import de.znt.pac.util.TiUtils
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.UnlogRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Cancels (unlogs) a lot login from the SMS Factory API.<br/>
<b>Input:</b> Lot ID from the container.<br/>
<b>Output:</b> Resets WIP flag, sets container state to MOVED_OUT, and notifies process job listeners.
''')
class SmsUnLog_1 {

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

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding
    PacUIPopup pacUiPopup

    @DeoExecute
    public void execute() {

        def lotId = container.getId()
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def lotList = new ArrayList()
        lotList.add(lotId)

        def request = new UnlogRequest(lotList)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = smsService.unlogLot(request)

        if (!response.isSuccessful()) {
            String errorDescription = response.getErrorMessage()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        if (response.hasBadField())
        {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; Bad Field : " + response.getBad_field() + " , Comment : " + response.getComment()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        for (int i = 0; i < lotList.size(); i++) {
//            "smscode.0": "29",
//            "smserr.0": "Lot not login"
            // Ignore is lot is not logged in, straightaway delete processjob
            if (response.getSmscodeForLot(i) != "29" && response.getSmscodeForLot(i) != "0") {
                String errorDescription = response.getSmserrForLot(i)
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }
        }

        container.setWIPFlagSelection(0)
        container.setState(TiContainerState.MOVED_OUT)
        processJob.notifyListeners()

        def message = TiUtils.createSuccessMessage(messageManager, "Cancelled lot login successfully", processJob)
        messageManager.addMessage(message)
    }
}