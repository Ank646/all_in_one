package opcenter.OpcenterGetLotDocumentSets

import de.znt.camstar.custom.service.DocumentSetsRequest
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TIDocumentSet
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.services.camstar.CCamstarService
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Get the lot document sets and add it to container.<br/>
<b></b>
''')
class OpcenterGetLotDocumentSets_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "CamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "TiContainer")
    TiContainer tiContainer

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoExecute
    public void execute()
    {
        def request = new DocumentSetsRequest(tiContainer.getId())
        request.requestData.initDocumentSets()
        def response = camstarService.queryDocumentSets(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
//        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), tiContainer)
//        messageManager.addMessage(message)

        def processJob = processJobManager.getProcessJobByContainerId(this.tiContainer.getId())
        def processJobContainer = processJob.get().getContainerById(this.tiContainer.getId())

        def documentSetItems = responseData.getDocumentSets().getDocumentSetsItems()
        processJobContainer.get().removeAllDocumentSet()
        documentSetItems.forEachRemaining {it ->
            def docId = it.getDocument().getName()
            def identifier = it.getIdentifier()

            TIDocumentSet doc = new TIDocumentSet(docId)
            doc.setIdentifier(identifier)
            processJobContainer.get().addDocumentSet(doc)
        }
    }
}