package eap.EapEnforceCarrierAssociation

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.pac.TiConfig
import de.znt.pac.deo.error.DeoExecutionException
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.material.TiContainer

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapEnforceCarrierAssociation_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiContainer tiContainer

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "WipOpByMainContainer")
    Boolean wipOpByMainContainer

    @DeoExecute
    public void execute()
    {

        if (wipOpByMainContainer) {
            def containers = processJob.getContainers()
            containers.each { container ->
                {
                    def enforceCarrierAssociation = TiConfig.enforceCarrierAssociation(tiContainer.getWIPFlag())
                    if (enforceCarrierAssociation)
                    {
                        def associationCompleted = container.isCarrierAssociationCompleted()
                        if (!associationCompleted)
                        {
                            throw new DeoExecutionException("Carrier association is enforced but not completed. Please complete the carrier association before proceeding.")
                        }
                    }
                }
            }
        }
        else {
            def enforceCarrierAssociation = TiConfig.enforceCarrierAssociation(tiContainer.getWIPFlag())
            if (enforceCarrierAssociation)
            {
                def associationCompleted = tiContainer.isCarrierAssociationCompleted()
                if (!associationCompleted)
                {
                    throw new DeoExecutionException("Carrier association is enforced but not completed. Please complete the carrier association before proceeding.")
                }
            }
        }
    }
}