package opcenter.OpcenterGetLotWIPFlag

import de.znt.camstar.semisuite.service.dto.TiWIPMainRequest
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.job.TiProcessJobManager

@CompileStatic
@Deo(description='''
This DEO makes an API call to the external Opcenter service to query lot WIP flag details for a container.

''')
class OpcenterGetLotWIPFlag_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding
    TiProcessJobManager processJobManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def wipMainRequest = new TiWIPMainRequest()
        wipMainRequest.createWipMainForInsertion(container.getId())
        //wipMainRequest.getRequestData().setEquipmentSelection("")
        wipMainRequest.getRequestData().setWIPFlagSelection("")

        def response = camstarService.sendWipMain(wipMainRequest)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def wipFlagSelection = responseData.getWIPFlagSelection()
        container.setWIPFlagSelection(TiUtils.parseInteger(wipFlagSelection, 0))
    }
}