package delegate.Sms_UpdateMachineState

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.services.sms.SmsConstant
import de.znt.ti.scenario.TiOutbound_SMS
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class Sms_UpdateMachineState_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MachineState")
    private String state = "PROD"

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiOutbound_SMS")
    private TiOutbound_SMS tiOutbound

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap()
        parameters.put(SmsConstant.ENTITY_ID, TiConfig.getPacService())
        parameters.put(SmsConstant.ENTITY_TYPE, "720")
        parameters.put(SmsConstant.ENTITY_STATE, state)
        parameters.put(SmsConstant.OPERATOR, "AUTO")

        tiOutbound.handleUpdateMachineState(equipment, parameters)
    }
}