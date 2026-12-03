package sap.SapGetLotSuffix

import de.znt.services.base.ServiceException
import de.znt.services.sapLabel.SapLabelService
import de.znt.services.sapLabel.SapUtil
import de.znt.services.sapLabel.operation.schema.LotSuffix
import de.znt.services.sapLabel.operation.schema.LotSuffixResponse
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
Get the suffix from a given lot
''')
class SapGetLotSuffix_1 {

    @DeoBinding
    Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    SapLabelService sapLabelService

    @DeoBinding(id = "LotSuffix")
    LotSuffix lotSuffix

    @DeoExecute(result = "Result")
    public LotSuffixResponse execute()
    {
        def LotSuffixResponse lotSuffixResponse = new LotSuffixResponse()

        try {
            lotSuffixResponse = sapLabelService.GetLotSuffix(lotSuffix)
        }
        catch (ServiceException e) {
            String errorMessage = SapUtil.extractSAPErrorMessage(e, logger)
            logger.error("SAP API Error for Lot Suffix : " + errorMessage, e)
            throw new ServiceException("Failed to get Lot Suffix from SAP: " + errorMessage, e)
        }
        catch (Exception e) {
            logger.error("Unexpected error while retrieving Lot Suffix ", e)
            throw e
        }
        return lotSuffixResponse
    }
}