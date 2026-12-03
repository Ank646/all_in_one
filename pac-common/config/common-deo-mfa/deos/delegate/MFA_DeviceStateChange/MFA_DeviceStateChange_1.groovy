package delegate.MFA_DeviceStateChange

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.ti.scenario.TiOutbound_MFA
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This Delegation DEO delegates the deviceStateChanged 
<b>MFA</b> outbound trigger to notify MFA on tool state
''')
class MFA_DeviceStateChange_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiOutbound_MFA tiOutbound_mfa

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>()
        tiOutbound_mfa.handleDeviceStateChanged(equipment, parameters)
    }
}