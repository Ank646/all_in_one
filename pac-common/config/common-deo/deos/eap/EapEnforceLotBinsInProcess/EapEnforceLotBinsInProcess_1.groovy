package eap.EapEnforceLotBinsInProcess

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.pac.TiConfig
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.discretemfg.domainobject.material.TiContainer
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapEnforceLotBinsInProcess_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoBinding
    TiContainer tiContainer

    @DeoBinding(id = "WipOpByMainContainer")
    Boolean wipOpByMainContainer

    @DeoExecute
    public void execute()
    {
        if (wipOpByMainContainer) {
            def containers = processJob.getContainers()
            containers.each { container ->
                {
                    def wipFlag = container.getWIPFlag()
                    if (TiConfig.enforceTNRResidualPage(wipFlag) || TiConfig.enforceLotBinsInProcess(wipFlag))
                    {
                        def lotBinsInProcessCompleted = container.getTNRResidualCompleted() || container.getLotBinsInProcessCompleted()
                        if (!lotBinsInProcessCompleted)
                        {
                            throw new DeoExecutionException("Lot Bins In Process is enforced but not completed. Please complete the TNR Residual page before proceeding.")
                        }
                    }
                }
            }
        }
        else {
            def wipFlag = tiContainer.getWIPFlag()
            if (TiConfig.enforceTNRResidualPage(wipFlag) || TiConfig.enforceLotBinsInProcess(wipFlag))
            {
                def lotBinsInProcessCompleted = tiContainer.getTNRResidualCompleted() || tiContainer.getLotBinsInProcessCompleted()
                if (!lotBinsInProcessCompleted)
                {
                    throw new DeoExecutionException("Lot Bins In Process is enforced but not completed. Please complete the TNR Residual page before proceeding.")
                }
            }
        }
    }
}
