package sms.SmsDeviceInfo_SMF05

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.DeviceInfoRequest_SMF05
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Retrieves device information from SMS Factory API using SMF05 request.<br/>
<b>Input:</b> Lot ID, item ID, request type, and optional copy/revision parameters.<br/>
<b>Output:</b> Sets container workflow and updates properties with device alias, status, tech, and market alias.
''')
class SmsDeviceInfo_SMF05_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute()
    public void execute() {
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

        def request = new DeviceInfoRequest_SMF05(lotId, itemId, requestVar)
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

        container.setWorkflow(response.getDeviceRouting())
        def propertyContainer = container.getPropertyContainer()
        propertyContainer.setString(SmsConstant.DEVICE_ALIAS, response.getALIAS())
        propertyContainer.setString(SmsConstant.DEVICE_STATUS, response.getSTATUS())
        propertyContainer.setString("Tech", response.getTech())
        propertyContainer.setString("MfgGrp", response.getMfg_grp())
        propertyContainer.setString("MKTALIAS", response.getMKTALIAS())

    }
}