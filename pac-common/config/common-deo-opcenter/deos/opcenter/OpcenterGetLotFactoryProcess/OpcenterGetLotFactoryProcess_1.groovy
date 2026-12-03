package opcenter.OpcenterGetLotFactoryProcess

import de.znt.camstar.dto.base.CsNode
import de.znt.camstar.semisuite.service.dto.TiWIPMainRequest
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.material.TiContainer

@CompileStatic
@Deo(description='''
This DEO makes an API call to the external Opcenter service to query lot factory process details for a container.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterGetLotFactoryProcess_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    String lotId

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoExecute(result="Map")
    public LinkedHashMap execute()
    {
        def wipMainRequest = new TiWIPMainRequest()
        wipMainRequest.createWipMainForInsertion(lotId)
        wipMainRequest.getRequestData().initContainers().initChildNode("Factory").initChildNode("TI_FactoryProcess")

        def response = camstarService.sendWipMain(wipMainRequest)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def iterContainer = responseData.getContainers().getContainersItems()
        def results = new LinkedHashMap()
        if (iterContainer.hasNext())
        {
            def factory = ((CsNode) iterContainer.next()).getChildNode("Factory")
            def factoryProcess = ((CsNode) factory).getChildParameter("TI_FactoryProcess")

            results.put(TiContainer.TI_FACTORY_PROCESS, TiUtils.parseInteger(factoryProcess.getValue(), 0))
        }
        return results
    }
}