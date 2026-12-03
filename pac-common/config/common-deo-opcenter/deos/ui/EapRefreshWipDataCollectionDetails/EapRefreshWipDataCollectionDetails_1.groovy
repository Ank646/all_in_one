package ui.EapRefreshWipDataCollectionDetails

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
class EapRefreshWipDataCollectionDetails_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiContainer tiContainer

    @DeoBinding
    TiOutbound_OPCENTER tiOutboundOPCENTER

    @DeoExecute
    public void execute()
    {
        if (tiContainer.getDataCollectionPlan() == null || tiContainer.getDataCollectionPlan().isEmpty())
        {
            return
        }
        tiOutboundOPCENTER.handleQueryWipDataSetupDetails(tiContainer)
    }
}