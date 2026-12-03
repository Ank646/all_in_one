package sms.SmsMachInfo

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.GetMachInfoRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Retrieves machine/equipment information from SMS Factory API.<br/>
<b>Input:</b> Lot ID from parameters, equipment ID from PAC service configuration.<br/>
<b>Output:</b> Returns equipment state, type, capacity, MTTR, MTBF, template info, PM state, and equipment group list.
''')
class SmsMachInfo_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Results")
    public Map execute() {
        def lotId = parameters.get(SmsConstant.LOT_ID).toString()
        def eq = TiConfig.getPacService()
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new GetMachInfoRequest(lotId, eq)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = smsService.getMachInfo(request)

        smsService.checkSmsResponse(response)

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(SmsConstant.SMS_CODE, response.getSmscode())
        result.put(SmsConstant.SMS_ERROR, response.getSmserr())
        result.put(SmsConstant.EQUIPMENT, response.getEq())
        result.put(SmsConstant.ENTITY_STATE, response.getState())
        result.put(SmsConstant.ENTITY_TYPE, response.getType())
        result.put(SmsConstant.CAPACITY, response.getCap())
        result.put(SmsConstant.TIME, response.getTime())
        result.put(SmsConstant.MIX_FLAG, response.getMixflag())
        result.put(SmsConstant.BELOW_LIMIT_FLAG, response.getBLWflag())
        result.put(SmsConstant.MEAN_TIME_TO_REPAIR, response.getMTTR())
        result.put(SmsConstant.MEAN_TIME_BETWEEN_FAILURES, response.getMTBF())
        result.put(SmsConstant.DUE_DATE, response.getDue())
        result.put(SmsConstant.DAILY_DATABASE_PM, response.getDDBPm())
        result.put(SmsConstant.TEMPLATE, response.getTemplate())
        result.put(SmsConstant.TEMPLATE_REVISION, response.getTemplaterev())
        result.put(SmsConstant.TEMPLATE_DATE, response.getTemplatedate())
        result.put(SmsConstant.NUMBER_OF_EQUIPMENT, response.getNumeq())
        result.put(SmsConstant.PM_STATE, response.getPMstate())
        result.put(SmsConstant.REPLY, response.getReply())
        result.put(SmsConstant.COMMAND, response.getCommand())
        result.put(SmsConstant.COMMENT, response.getComment())
        result.put("EqGroupList", response.getEqgrpList())

        return result
    }
}