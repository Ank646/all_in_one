package opcenter.OpcenterGetLotTotalDies

import de.znt.camstar.dto.base.CsParameter
import de.znt.camstar.semisuite.service.dto.TiWIPMainRequest
import de.znt.discretemfg.domainobject.material.Item
import de.znt.pac.DeoConstant
import de.znt.pac.deo.error.DeoExecutionException
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.camstar.CCamstarService
import de.znt.discretemfg.domainobject.material.TiContainer
import java.util.Map

@CompileStatic
@Deo(description='''
Get the lot total dies.
''')
class OpcenterGetLotTotalDies_1 {

    public static final String CONTAINER_CS_NODE            = "Container"
    public static final String SPEC_CS_NODE                 = "Spec"
    public static final String LOT_ATTRIBUTES_CS_NODE       = "LotAttributes"
    public static final String NO_OF_SOURCE_PN_CHILD_NODE   = "TI_NoOfSourcePN"
    public static final String TI_PROCESS_AREA_CHILD_NODE   = "TI_ProcessArea"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService camstarService

    @DeoBinding
    TiContainer container

    @DeoExecute(result="Map")
    public Map execute()
    {
        def wipMainRequest = new TiWIPMainRequest(container.getId())
        def containers = wipMainRequest.getInputData().initContainers()

        wipMainRequest.getInputData().setProcessType("NORMAL")
        wipMainRequest.removePerform()
        wipMainRequest.removeExecute()

        wipMainRequest.requestData.addCsNode(CONTAINER_CS_NODE).addCsNode(LOT_ATTRIBUTES_CS_NODE)
                .initChildNode(NO_OF_SOURCE_PN_CHILD_NODE)
        wipMainRequest.requestData.getChildNode(CONTAINER_CS_NODE).addCsNode(SPEC_CS_NODE)
                .initChildNode(TI_PROCESS_AREA_CHILD_NODE)

        def response = camstarService.sendWipMain(wipMainRequest)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def containerNode = responseData.getChildNode(CONTAINER_CS_NODE)
        def lotAttributes= containerNode.getChildNode(LOT_ATTRIBUTES_CS_NODE)
        def noOfSourcePN = lotAttributes.getChildParameter(NO_OF_SOURCE_PN_CHILD_NODE)
        def processSpecNode = containerNode.getChildNode(SPEC_CS_NODE)
        def processSpec = processSpecNode.getChildParameter("__name")
        def tiprocessArea = processSpecNode.getChildParameter(TI_PROCESS_AREA_CHILD_NODE)

        def result = new HashMap()
        result.put(TiContainer.TI_NO_OF_SOURCE_PN, noOfSourcePN.getValue())
        result.put(TiContainer.ATTR_PROCESS_SPEC, processSpec.getValue())
        result.put(TiContainer.PROCESS_AREA, tiprocessArea.getValue())

        return result
    }
}