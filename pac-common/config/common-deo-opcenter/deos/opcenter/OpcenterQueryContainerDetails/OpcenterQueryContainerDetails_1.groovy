/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package opcenter.OpcenterQueryContainerDetails

import de.znt.camstar.semisuite.service.dto.ViewContainerStatusRequest
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.DomainObjectState
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to view the status of a container.<br/><br/>
It constructs a <b>ViewContainerStatusRequest</b> and sends the request to Opcenter. 
If the response is not successful, an error description is retrieved from the exception data, logged, and a <b>DeoExecutionException</b> is thrown. 
If the response is successful, the completion message is logged, and various attributes of the container are updated with the response data. 
These attributes include:
<ul>
    <li>Quantity (Qty)</li>
    <li>Quantity 2 (Qty2)</li>
    <li>Step</li>
    <li>Next Step</li>
    <li>Process Specification</li>
    <li>Process Specification Revision</li>
    <li>Product</li>
    <li>Product Line</li>
    <li>Product Revision</li>
    <li>Start Reason</li>
    <li>WIP Status</li>
    <li>Workflow</li>
    <li>WIP Type</li>
    <li>WIP Yield Result</li>
    <li>On Hold Status</li>
</ul>
''')
class OpcenterQueryContainerDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoExecute
    public void execute()
    {
        def request = new ViewContainerStatusRequest(container.getId())
        def response = camstarService.viewContainerStatus(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
//        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), container)
//        messageManager.addMessage(message)

        container.setQty(TiUtils.parseInteger(responseData.getQty(), -1))
        container.setQty2(TiUtils.parseInteger(responseData.getQty2(), -1))
        container.setStep(responseData.getStep())
        container.setNextStep(responseData.getNextStep())
        container.setProcessSpec(responseData.getProcessSpec())
        container.setProcessSpecRevision(responseData.getProcessSpecRevision())
        container.setProduct(responseData.getProduct())
        container.setProductLine(responseData.getProductLine())
        container.setProductRevision(responseData.getProductRevision())
        container.setStartReason(responseData.getStartReason())
        container.setWIPStatus(responseData.getWIPStatus())
        container.setWorkflow(responseData.getWorkflow())
        container.setWIPType(responseData.getWIPType())
        container.setWIPYieldResult(responseData.getWIPYieldResult())
        container.setOnHold(responseData.getLotStatus().equalsIgnoreCase("HOLD"))
        container.setLotStatus(responseData.getLotStatus())

        if (container.isOnHold())
        {
            if(!container.isState(TiContainerState.ONHOLD))
            {
                def prevContainerState = container.getDOState().toString()
                container.getPropertyContainer().setString("PreviousContainerState", prevContainerState)
            }
            container.setState(TiContainerState.ONHOLD)
            container.setWIPFlagSelection(99)
            container.setState(TiContainerState.ONHOLD)
        }
        else
        {
            if(container.isState(TiContainerState.ONHOLD))
            {
                def prevContainerState = container.getPropertyContainer().getString("PreviousContainerState", "")
                if (prevContainerState.length() > 0)
                {
                    def containerState = new TiContainerState(prevContainerState)
                    container.setState(containerState)
                }
            }
        }

        //        def containerStatusDetails = responseData.getContainerStatusDetails()
        //
        //        def propertyContainer = container.getPropertyContainer();
        //        propertyContainer.setString("WorkflowRev", containerStatusDetails.getWorkflowRev())
    }
}