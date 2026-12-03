package sms.SmsEntity

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.EntityRequest
import de.znt.services.sms.operation.EntityRequest.Builder
import de.znt.services.sms.operation.EntityResponse
import de.znt.ti.scenario.TiOutbound_SMS
import groovy.transform.CompileStatic

@CompileStatic
@Deo(description = '''
Updates an entity state in SMS Factory API.<br/>
<b>Input:</b> Lot ID, entity ID, entity type, entity state, and operator from parameters.<br/>
<b>Output:</b> Returns SMS response with status code, error, reply, command, and comment.
''')
class SmsEntity_1 {

    @DeoBinding(id = TiOutbound_SMS.BINDING_SMS_SERVICE)
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Results")
    public Map execute() {
        String entityId = parameters.get(SmsConstant.ENTITY_ID).toString()
        String entityType = parameters.get(SmsConstant.ENTITY_TYPE).toString()
        String entityState = parameters.get(SmsConstant.ENTITY_STATE).toString()
        String operator = parameters.get(SmsConstant.OPERATOR)?.toString()
        String comment1 = parameters.get(SmsConstant.COMMENT1)?.toString()
        String comment2 = parameters.get(SmsConstant.COMMENT2)?.toString()
        String comment3 = parameters.get(SmsConstant.COMMENT3)?.toString()
        String comment4 = parameters.get(SmsConstant.COMMENT4)?.toString()
        String comment5 = parameters.get(SmsConstant.COMMENT5)?.toString()
        String facility = TiConfig.getSmsFacility()
        String sitecode = TiConfig.getSmsSitecode()

        Builder builder = EntityRequest.builder()
        EntityRequest request = builder
                .entityId(entityId)
                .entityType(entityType)
                .state(entityState)
                .operator(operator)
                .facility(facility)
                .sitecode(sitecode)
                .comment1(comment1)
                .comment2(comment2)
                .comment3(comment3)
                .comment4(comment4)
                .comment5(comment5)
                .build()

        EntityResponse response = smsService.updateEntity(request)

        smsService.checkSmsResponse(response)

        def result = [
                (SmsConstant.SMS_CODE): response.getSmscode(),
                (SmsConstant.SMS_ERROR): response.getSmserr(),
                (SmsConstant.REPLY): response.getReply(),
                (SmsConstant.COMMAND): response.getCommand(),
                (SmsConstant.COMMENT): response.getComment()]
        as Map<String, Object>

        return result
    }
}