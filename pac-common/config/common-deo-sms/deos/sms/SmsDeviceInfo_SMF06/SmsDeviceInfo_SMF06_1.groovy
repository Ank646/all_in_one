package sms.SmsDeviceInfo_SMF06

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.DeviceInfoRequest_SMF06
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Retrieves device information from SMS Factory API using SMF06 request.<br/>
<b>Input:</b> Lot ID, item ID, request type, and optional copy/revision parameters.<br/>
<b>Output:</b> Returns device alias, market alias, routing, and normalized device info.
''')
class SmsDeviceInfo_SMF06_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Results")
    public Map execute() {
        def lotId = parameters.get(SmsConstant.LOT_ID).toString()
        def itemId = parameters.get(SmsConstant.ITEM_ID).toString()
        def requestVar = parameters.get(SmsConstant.REQUEST).toString()
        def itemType = parameters.get(SmsConstant.ENTITY_TYPE)?.toString()
        def revision = parameters.get(SmsConstant.REVISION_FULL)?.toString()
        def ecNumber = parameters.get(SmsConstant.EC_NUMBER)?.toString()
        def password = parameters.get(SmsConstant.PASSWORD)?.toString()
        def copyfac = parameters.get(SmsConstant.COPY_FACTORY)?.toString()
        def copydev = parameters.get(SmsConstant.COPY_DEVICE)?.toString()
        def copyrev = parameters.get(SmsConstant.COPY_REVISION)?.toString()
        def copypln = parameters.get(SmsConstant.COPY_PLAN)?.toString()
        def copyfin = parameters.get(SmsConstant.COPY_FINAL)?.toString()
        def findactive = parameters.get(SmsConstant.FIND_ACTIVE)?.toString()
        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new DeviceInfoRequest_SMF06(lotId, itemId, requestVar)
        request.setItemtype(itemType)
        request.setRevision(revision)
        request.setEcnumber(ecNumber)
        request.setPassword(password)
        request.setCopyfac(copyfac)
        request.setCopydev(copydev)
        request.setCopyrev(copyrev)
        request.setCopypln(copypln)
        request.setCopyfin(copyfin)
        request.setFindactive(findactive)
        request.setFacility(facility)
        request.setSitecode(sitecode)

        def response = smsService.getDeviceInfo(request)

        smsService.checkSmsResponse(response)

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(SmsConstant.SMS_CODE, response.getSmscode())
        result.put(SmsConstant.SMS_ERROR, response.getSmserr())
        result.put(SmsConstant.REPLY, response.getReply())
        result.put(SmsConstant.COMMAND, response.getCommand())
        result.put(SmsConstant.COMMENT, response.getComment())
        result.put(SmsConstant.DEVICE_ALIAS, response.getAlias())
        result.put(SmsConstant.MKT_ALIAS, response.getMktalias())
        result.put(SmsConstant.ROUTING, response.getRtgid())
        result.put("NormalizedDeviceInfo", response.getMappedInfo())

        return result
    }
}