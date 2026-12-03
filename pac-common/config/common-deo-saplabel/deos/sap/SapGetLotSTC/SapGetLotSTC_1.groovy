package sap.SapGetLotSTC

import de.znt.services.base.ServiceException
import de.znt.services.sapLabel.SapLabelService
import de.znt.services.sapLabel.SapUtil
import de.znt.services.sapLabel.operation.schema.LotStcResponse
import de.znt.services.sapLabel.operation.schema.LotStc
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Get STC (Serial Tracking Code) list from SAP for a given Lot Number.
Handles SAP OData error responses and extracts error messages.
''')
class SapGetLotSTC_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    SapLabelService sapLabelService

    @DeoBinding(id = "LotSTC")
    LotStc lotStc

    @DeoExecute(result = "Result")
    public LotStcResponse execute()
    {
        String lotNumber = lotStc.getData().getLotNumber()
        def LotStcResponse lotStcResponse = new LotStcResponse()

        try {
            lotStcResponse = sapLabelService.GetSTCFromLot(lotStc)
            logger.info("Successfully retrieved STC for Lot: " + lotNumber)
        }
        catch (ServiceException e) {
            String errorMessage = SapUtil.extractSAPErrorMessage(e, logger)
            logger.error("SAP API Error for Lot " + lotNumber + ": " + errorMessage, e)
            throw new ServiceException("Failed to get STC from SAP: " + errorMessage, e)
        }
        catch (Exception e) {
            logger.error("Unexpected error while retrieving STC for Lot " + lotNumber, e)
            throw e
        }
        return lotStcResponse
    }
}