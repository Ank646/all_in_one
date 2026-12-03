package mfa.MfaSetPortOperation

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.ItemNotFoundException
import de.znt.pac.MFAConstant
import de.znt.pac.ProcessAutomationController
import de.znt.pac.domainobject.DomainObjects
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.discretemfg.domainobject.resource.Equipment

@CompileStatic
@Deo(description='''
Set WIP name as operation for MFA use.<br/>
<b></b>
''')
class MfaSetPortOperation_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    EquipmentEvent equipmentEvent = new EquipmentEvent("NULL")

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiContainer tiContainer = new TiContainer("NULL")

    @DeoExecute
    public void execute()
    {
        def processJobManager = ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(TiProcessJobManager.class)
        if (equipmentEvent.getId() != "NULL") {
            def portId = ""
            try
            {
                portId = equipmentEvent.getMatchingStringValueFromAssignedReports(".*PortID.*")
            }
            catch (ItemNotFoundException e)
            {
                portId = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*PortID.*") + ""
            }
            if (processJobManager != null) {
                equipment.getPortResources().each {
                    def logicalId = it.getPropertyContainer().getString("LogicalId", "")
                    if (logicalId.isInteger() && portId.toString().isInteger() && logicalId.toInteger() == portId.toInteger()) {
                        def optContainer = processJobManager.getContainerByContainerId(it.getCurrentContainerId())
                        if (optContainer.isPresent()) {
                            def container = optContainer.get()
                            DomainObjects.access(() -> {
                                it.getPropertyContainer().setString(MFAConstant.MFA_WIP_SPEC, container.getStep())
                                it.getPropertyContainer().setString(MFAConstant.MFA_WIP_LOT, container.getId())
                            })
                        }
                    }
                }
            }
        }
        else
        {
            if (tiContainer.getId() != "NULL")
            {
                equipment.getPropertyContainer().setString(MFAConstant.MFA_WIP_SPEC, tiContainer.getStep())
                equipment.getPropertyContainer().setString(MFAConstant.MFA_WIP_LOT, tiContainer.getId())
            }
        }
    }
}