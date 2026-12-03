package epc.EpcInformRecipeDownload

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
Inform ePC about recipe download status via XML-RPC service.<br/>
Retrieves the machine, recipe, reply, and ePCReplyIP parameters and calls informRecipeDownload to inform about recipe download status.
''')
class EpcInformRecipeDownload_1 {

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

        // Retrieve recipe parameter from the parameters map
        def recipe = parameters.get(EPCConstant.RECIPE)

        if (recipe == null || recipe.toString().isEmpty())
        {
            logger.error("Recipe parameter not provided in parameters map")
            return "99|Recipe parameter not configured"
        }

        // Retrieve reply parameter from the parameters map
        def reply = parameters.get(EPCConstant.REPLY)

        if (reply == null || reply.toString().isEmpty())
        {
            logger.error("Reply parameter not provided in parameters map")
            return "99|Reply parameter not configured"
        }

        // Retrieve ePCReplyIP parameter from the parameters map
        def ePCReplyIP = parameters.get(EPCConstant.EPC_REPLY_IP)

        if (ePCReplyIP == null || ePCReplyIP.toString().isEmpty())
        {
            logger.error("ePCReplyIP parameter not provided in parameters map")
            return "99|ePCReplyIP parameter not configured"
        }

        def result = xmlRpcServiceInstance.informRecipeDownload(recipe.toString(),machine.toString(),reply.toString(),ePCReplyIP.toString());
        logger.info("result -> " + result)
        return result
    }

}