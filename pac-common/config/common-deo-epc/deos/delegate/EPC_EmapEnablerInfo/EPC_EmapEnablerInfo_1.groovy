package delegate.EPC_EmapEnablerInfo

import de.znt.pac.EPCConstant
import de.znt.pac.MFAConstant
import de.znt.ti.scenario.TiInbound_EPC
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.resource.Equipment

@CompileStatic
@Deo(description='''
Delegate DEO for EPC EmapEnablerInfo.<br/>
<b></b>
''')
class EPC_EmapEnablerInfo_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiInbound_EPC tiInbound_epc

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>()

        parameters.put(EPCConstant.MACHINE, equipment.getSystemId())
        tiInbound_epc.handleEmapEnablerInfo(parameters)
    }
}