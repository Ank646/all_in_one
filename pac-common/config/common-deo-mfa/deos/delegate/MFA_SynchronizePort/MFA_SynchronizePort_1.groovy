package delegate.MFA_SynchronizePort

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.MFAConstant
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper
import de.znt.ti.scenario.TiOutbound_MFA
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This Delegation DEO delegates the port synchronize 
<b>MFA</b> outbound trigger to notify MFA on tool state
''')
class MFA_SynchronizePort_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiOutbound_MFA tiOutbound_mfa

    @DeoExecute
    public void execute()
    {
        def portResource = equipment.getPortResources()
        portResource.each {
            def portId = it.getPtn()
            def accessMode = it.getPropertyContainer().getString(TiEquipmentResourceWrapper.ACCESS_MODE,"").toUpperCase()
            def parameters = new HashMap<String, Object>()

            parameters.put(MFAConstant.PORT_ID, portId.toString())
            parameters.put(MFAConstant.MFA_ACCESS_MODE, accessMode)

            tiOutbound_mfa.handleAccessModeChanged(equipment,parameters)

            def portTransferState = it.getPropertyContainer().getString(TiEquipmentResourceWrapper.EQUIPMENT_PORT_TRANSFER_STATE,"")

            parameters = new HashMap<String, Object>()
            parameters.put(MFAConstant.PORT_ID, portId.toString())
            parameters.put(MFAConstant.MFA_PORT_TRANSFER_STATE, portTransferState)
            tiOutbound_mfa.handlePortTransferStateChanged(equipment, parameters)
        }
    }
}