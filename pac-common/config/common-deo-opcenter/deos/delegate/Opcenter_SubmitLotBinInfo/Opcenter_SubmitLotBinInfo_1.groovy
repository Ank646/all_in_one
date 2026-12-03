package delegate.Opcenter_SubmitLotBinInfo

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>Opcenter</b> outbound trigger for submitting lot bin info information
''',
        delegates = [
                @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_SUBMIT_LOT_REJECTS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
        ])

class Opcenter_SubmitLotBinInfo_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_OPCENTER")
    TiOutbound_OPCENTER tiOutbound

    @DeoExecute(input = ["TiContainer"])
    public void execute(TiContainer container)
    {
        tiOutbound.handleLotBinInProcess(container)
    }
}