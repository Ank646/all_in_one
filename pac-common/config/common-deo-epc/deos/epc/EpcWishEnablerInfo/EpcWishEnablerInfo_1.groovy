package epc.EpcWishEnablerInfo

import de.znt.services.xmlrpc.xmlRpcService
import de.znt.services.xmlrpc.xmlRpcServiceImpl
import de.znt.ti.scenario.TiInbound_EPC
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.pac.EPCConstant

@CompileStatic
@Deo(description='''
Check the wish flag status for a particular lot by querying ePC via XML-RPC service.<br/>
<b>You can use HTML tags.</b>
''')
class EpcWishEnablerInfo_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map parameters

    private xmlRpcService xmlRpcServiceInstance = new xmlRpcServiceImpl()

    @DeoExecute(result = "Result")
    public String execute()
    {
        // Retrieve machine parameter from the parameters map
        def machine = parameters.get(EPCConstant.MACHINE)

        if (machine == null || machine.toString().isEmpty())
        {
            logger.error("Machine parameter not provided in parameters map")
            return "99|Machine parameter not configured"
        }

        // Retrieve ring ID parameter from the parameters map
        def ringId = parameters.get(EPCConstant.RING_ID)

        if (ringId == null || ringId.toString().isEmpty())
        {
            logger.error("Ring ID parameter not provided in parameters map")
            return "99|Ring ID parameter not configured"
        }

        // Call executeGenericAction with WISHENABLERINFO command
        def result = xmlRpcServiceInstance.executeGenericAction(TiInbound_EPC.TRIGGER_WISH_ENABLER_INFO + "|EM8888|" + ringId.toString() + "|" + machine.toString())
        logger.info("result -> " + result)
        return result
    }
}