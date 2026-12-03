package sms.SmsEntityInfo

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.GetEntityInfoRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Retrieves entity information from SMS Factory API.<br/>
<b>Input:</b> Lot ID, entity ID, and entity type from parameters.<br/>
<b>Output:</b> Returns entity state, state type, template info, and SMS response details.
''')
class SmsEntityInfo_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Results")
    public Map execute()
    {
        def lotId = parameters.get(SmsConstant.LOT_ID).toString()
        def entityId = parameters.get(SmsConstant.ENTITY_ID).toString()
        def entityType = parameters.get(SmsConstant.ENTITY_TYPE).toString()
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new GetEntityInfoRequest(lotId, entityId, entityType)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = smsService.getEntityInfo(request)

        smsService.checkSmsResponse(response)

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(SmsConstant.SMS_CODE, response.getSmscode())
        result.put(SmsConstant.SMS_ERROR, response.getSmserr())
        result.put(SmsConstant.ENTITY_ID, response.getId())
        result.put(SmsConstant.ENTITY_TYPE, response.getType())
        result.put(SmsConstant.ENTITY_STATE, response.getState())
        result.put(SmsConstant.ENTITY_STATE_TYPE, response.getStatetype())
        result.put(SmsConstant.TEMPLATE, response.getTemplate())
        result.put(SmsConstant.TEMPLATE_REVISION, response.getTemplaterev())
        result.put(SmsConstant.TEMPLATE_DATE_TIME, response.getTemplatedate())
        result.put(SmsConstant.REPLY, response.getReply())
        result.put(SmsConstant.COMMAND, response.getCommand())
        result.put(SmsConstant.COMMENT, response.getComment())

        return result
    }
}