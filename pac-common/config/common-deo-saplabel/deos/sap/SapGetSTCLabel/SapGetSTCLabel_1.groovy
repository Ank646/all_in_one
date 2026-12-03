package sap.SapGetSTCLabel

import de.znt.services.base.ServiceException
import de.znt.services.sapLabel.SapLabelService
import de.znt.services.sapLabel.SapUtil
import de.znt.services.sapLabel.operation.schema.StcLabel
import de.znt.services.sapLabel.operation.schema.StcLabelResponse
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
Get a list of STC from SAP for a given Lot Number.
''')
class SapGetSTCLabel_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    SapLabelService sapLabelService

    @DeoBinding(id = "STCLabel")
    StcLabel stcLabel

    @DeoExecute(result = "Result")
    public StcLabelResponse execute()
    {
        def StcLabelResponse stcLabelResponse = new StcLabelResponse()

        try {
            stcLabelResponse = sapLabelService.GetSTCLabel(stcLabel)
        }
        catch (ServiceException e) {
            String errorMessage = SapUtil.extractSAPErrorMessage(e, logger)
            logger.error("SAP API Error for STC label : " + errorMessage, e)
            throw new ServiceException("Failed to get STC label from SAP: " + errorMessage, e)
        }
        catch (Exception e) {
            logger.error("Unexpected error while retrieving STC label ", e)
            throw e
        }
        return stcLabelResponse
    }
}