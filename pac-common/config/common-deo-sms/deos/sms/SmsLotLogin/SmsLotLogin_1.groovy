package sms.SmsLotLogin

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.GetLotLoginRequest
import de.znt.services.sms.operation.GetLotLoginResponse
import groovy.transform.CompileStatic
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

@CompileStatic
@Deo(description = '''
Logs in a lot at a logpoint/operation in SMS Factory API.<br/>
<b>Input:</b> Lot ID, logpoint, and operation from container properties. Requires operator ID.<br/>
<b>Output:</b> Sets next step, WIP flag to 3, container state to TRACKED_IN, and notifies process job.
''')
class SmsLotLogin_1 {

    public static final String ALLOW_ALREADY_LOGIN_LOT_SAME_EQ_PROP_KEY = "SmsConfig.AllowAlreadyLoginLotSameEq"
    public static final boolean ALLOW_ALREADY_LOGIN_LOT_SAME_EQ_PROP_KEY_DEFAULT = false

    private Logger logger = LogManager.getLogger(SmsLotLogin_1.class)

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding
    TiProcessJob processJob

    @DeoBinding
    TiContainer container

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoExecute
    public void execute(){

        def propertyContainer = container.getPropertyContainer()
        String lotId = container.getId()
        String logpoint = propertyContainer.getString("Logpoint", null)
        String operation = propertyContainer.getString("Operation", null)

        def request = new GetLotLoginRequest(lotId, logpoint, operation)
        def eq = TiConfig.getPacService()

        String operatorId = container.getOperatorId()
        if (operatorId.isBlank())
        {
            def errorMessage = PacAllI18n.localize("Missing Operator ID. Login Failed")
            throw new DeoExecutionException(errorMessage)
        }
        request.setOperator(operatorId)
        request.setToolId(eq)

        GetLotLoginResponse response = smsService.lotLogin(request)

        // Can't use below to allow logged in lot to continue. Change using custom checks
        //smsService.checkSmsResponse(response)
        boolean isAllowedAlreadyLoginInSameEq = TiConfig.getBooleanProperty(
                ALLOW_ALREADY_LOGIN_LOT_SAME_EQ_PROP_KEY,
                ALLOW_ALREADY_LOGIN_LOT_SAME_EQ_PROP_KEY_DEFAULT)

        if (response.getReply() == "0" || response.getSmscode() == "0") {
            if (response.getSmscode() != "0") {
                if (isAllowedAlreadyLoginInSameEq
                    && response.getSmserr() == "Lot is already logged into an opn"
                    && response.getEq() == eq) {
                    logger.info("Lot was logged in same equipment. Allow to continue")
                } else {
                    String error = "SMS response smscode: " + response.getSmscode() + " smserr: " + response.getSmserr()
                    logger.error(error)
                    throw new DeoExecutionException(error)
                }
            }
        } else {
            String error = "SMS response reply: " + response.getReply() + " smscode: " + response.getSmscode() +
                    " smserr: " + response.getSmserr()
            logger.error(error)
            throw new DeoExecutionException(error)
        }

        container.setNextStep(response.getNxtlogpt())
        container.setTrackInQty(container.getQty().intValue())
        if (TiConfig.isForceKeyInTrackOutQty()) {
            container.setTrackOutQty(-1);
            logger.info("GUI.isForceKeyInTrackOutQty == true. Setting container TrackOutQty to -1 to force key-in during logout.")
        } else {
            container.setTrackOutQty(container.getQty().intValue())
        }

        container.setWIPFlagSelection(3)
        container.setState(TiContainerState.TRACKED_IN)
        processJob.notifyListeners()

        def message = TiUtils.createSuccessMessage(messageManager, "Login completed successfully",
                processJob)
        messageManager.addMessage(message)
    }
}