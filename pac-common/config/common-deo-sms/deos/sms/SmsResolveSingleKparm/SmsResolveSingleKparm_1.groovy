package sms.SmsResolveSingleKparm

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.ResolveKparmRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Resolves kparm values from SMS Factory API.<br/>
<b>Input:</b> Container ID, item type, and kparm ID.<br/>
<b>Output:</b> Resolved kparm values in a List.
''')
class SmsResolveSingleKparm_1 {
    private static final String SUCCESS_CODE = "0"
    private static final String PARAM_STATUS_GOOD = "Good"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService SmsService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "ItemType")
    String itemType

    @DeoBinding(id = "Kparm")
    String kparm

    @DeoExecute(result = "Result")
    public List execute() {
        ArrayList<String> kparmList = new ArrayList<>()
        kparmList.add(kparm)
        def request = new ResolveKparmRequest(container.getId(), container.getId(), itemType)
        request.setKparmList(kparmList)

        def response = SmsService.resolveKparm(request)
        final String containerId = container.getId()

        if (!response.isSuccessful()) {
            logAndThrowError(response.getErrorMessage(), containerId)
        }

        if (response.hasBadField()) {
            String errorDescription = "Error executing " + response.getCommand() + "; Bad Field : " + response.getBad_field() + " , Comment : " + response.getComment()
            logAndThrowError(errorDescription, containerId)
        }

        if (response.hasSmsError() && response.getSmscode() != SUCCESS_CODE) {
            logAndThrowError(response.getSmserr(), containerId)
        }

        return response.getParms(kparm)

    }

    private void logAndThrowError(String errorDescription, String containerId) {
        logger.error(errorDescription)
        throw new DeoExecutionException(PacAllI18n.localize(errorDescription, containerId))
    }
}