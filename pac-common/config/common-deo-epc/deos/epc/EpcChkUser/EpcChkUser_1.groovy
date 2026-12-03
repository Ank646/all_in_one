package epc.EpcChkUser

import de.znt.pac.EPCConstant
import de.znt.services.xmlrpc.xmlRpcService
import de.znt.services.xmlrpc.xmlRpcServiceImpl
import de.znt.ti.scenario.TiInbound_EPC
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import java.util.Map

@CompileStatic
@Deo(description='''
ePC User validation<br/>
<b></b>
''')
class EpcChkUser_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map parameters

    private xmlRpcService xmlRpcServiceInstance = new xmlRpcServiceImpl()

    @DeoExecute(result = "Result")
    public String execute()
    {
        // Retrieve machine parameter from the parameters map
        def user = parameters.get(EPCConstant.USER)

        if (user == null || user.toString().isEmpty())
        {
            logger.error("User parameter not provided in parameters map")
            return "99|User parameter not configured"
        }

        def result = xmlRpcServiceInstance.executeGenericAction(TiInbound_EPC.TRIGGER_CHK_USER + "|EM8888|" + user.toString())
        logger.info("result -> " + result)
        return result
    }
}