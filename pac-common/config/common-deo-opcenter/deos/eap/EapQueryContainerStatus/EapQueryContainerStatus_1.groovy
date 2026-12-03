package eap.EapQueryContainerStatus

import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.util.TiUtils
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.ti.scenario.TiOutbound_OPCENTER

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapQueryContainerStatus_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiContainer tiContainer

    @DeoBinding
    TiOutbound_OPCENTER tiOutboundOPCENTER

    @DeoExecute
    public void execute()
    {
        tiOutboundOPCENTER.handleQueryContainerDetails(tiContainer)
        if (tiContainer.isOnHold())
        {
            tiContainer.setWIPFlagSelection(99)
            tiContainer.setState(TiContainerState.ONHOLD)
        }
        else
        {
            if (TiUtils.isLotActive(tiContainer.getLotStatus()))
            {
                try
                {
                    tiOutboundOPCENTER.handleGetLotData(tiContainer)
                }
                catch (Exception e)
                {
                    // Lot not in WIP
                    if (e.getMessage().contains("WIPMain_E0021"))
                    {
                        tiContainer.setWIPFlagSelection(98)
                    }
                    else
                    {
                        throw e
                    }
                }
            }
        }
    }
}