package opcenter.OpcenterLotWaferRingSetup

import de.znt.camstar.custom.service.TILotWaferRingsSetupRequest
import de.znt.camstar.custom.service.dto.TILotWaferRingsSetupRequestDto
import de.znt.pac.DeoConstant
import de.znt.pac.deo.error.DeoExecutionException
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.camstar.CCamstarService
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.domainobject.message.MessageManager

@CompileStatic
@Deo(description='''
This DEO is used to assign the lot wafer to ring.<br/>
<b></b>
''')
class OpcenterLotWaferRingSetup_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Equipment equipment

    @DeoBinding
    MessageManager messageManager

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        def request = new TILotWaferRingsSetupRequest()
        request.getInputData().getContainer().setName(parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String)
        request.getInputData().setSelectionId(parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String)
        def details = request.getInputData().getDetails()
        TILotWaferRingsSetupRequestDto.InputData.Details detailMap = new TILotWaferRingsSetupRequestDto.InputData.Details()
        detailMap = (TILotWaferRingsSetupRequestDto.InputData.Details) parameters.get( DeoConstant.PARAM_DETAIL)

        def detailItem = detailMap.getDetailsItems()
        while (detailItem.hasNext())
        {
            TILotWaferRingsSetupRequestDto.InputData.Details.DetailsItem item = detailItem.next()
            TILotWaferRingsSetupRequestDto.InputData.Details.DetailsItem newItem =  details.addDetailsItem()
            //newItem.setTICarrier(item.getTICarrier())
            newItem.getTICarrier().setName( item.getTICarrier().getName() )
            newItem.setWaferNumber(item.getWaferNumber())
            newItem.setWaferScribeNumber(item.getWaferScribeNumber())
        }

        def response = cCamstarService.sendLotWaferRingSetupRequest(request)
        if (response.isSuccessful())
        {
            def responseData = response.getResponseData()
            def message = responseData.getCompletionMsg()
            messageManager.info(message)
        }
        else
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            if (!errorDescription.contains("TI_LotWaferRingsSetup_E0009"))
            {
                messageManager.error(errorDescription)
            }
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
    }
}