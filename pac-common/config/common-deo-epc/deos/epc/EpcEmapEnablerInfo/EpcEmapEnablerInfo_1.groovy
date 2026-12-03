package epc.EpcEmapEnablerInfo

import de.znt.ti.scenario.TiInbound_EPC
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.pac.EPCConstant
import de.znt.services.xmlrpc.xmlRpcService
import de.znt.services.xmlrpc.xmlRpcServiceImpl
import java.lang.String

@CompileStatic
@Deo(description='''
Check the emap flag status for a particular lot by querying ePC via XML-RPC service.<br/>
Retrieves the machine parameter and calls executeGenericAction to fetch eMap enabler information.
''')
class EpcEmapEnablerInfo_1 {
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

        // Call executeGenericAction with EMAPENABLERINFO command
        def result = xmlRpcServiceInstance.executeGenericAction(TiInbound_EPC.TRIGGER_EMAP_ENABLER_INFO + "|EM8888|" + machine.toString())
        logger.info("result -> " + result)
        return result
    }

}
