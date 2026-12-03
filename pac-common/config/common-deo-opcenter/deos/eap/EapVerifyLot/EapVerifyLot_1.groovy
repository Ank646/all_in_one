package eap.EapVerifyLot

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.domainobject.message.MessageManager
import de.znt.ti.scenario.TiOutbound_OPCENTER
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapVerifyLot_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutboundOPCENTER

    @DeoBinding
    String container

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoExecute(result = DeoConstant.PARAM_CONTAINER)
    public TiContainer execute()
    {
        try
        {
            TiContainer tiContainer = new TiContainer(container)
            tiOutboundOPCENTER.handleQueryContainerDetails(tiContainer)
            return tiContainer
            //logger.info(tiContainer.getQty().toString())
            //tiOutboundOPCENTER.handleGetLotData(tiContainer)
        }
        catch (Exception e)
        {
            throw e
        }
    }
}