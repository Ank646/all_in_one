package delegate.MFA_PortTransferState

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.ItemNotFoundException
import de.znt.pac.MFAConstant
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper
import de.znt.ti.scenario.TiOutbound_MFA
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This Delegation DEO delegates the request to the <b>MFA</b> 
outbound trigger for Port Transfer State
''')
class MFA_PortTransferState_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiOutbound_MFA tiOutbound_mfa

    @DeoBinding
    EquipmentEvent equipmentEvent

    @DeoExecute
    public void execute()
    {
        def portId = ""
        try
        {
            portId = equipmentEvent.getMatchingStringValueFromAssignedReports(".*PortID.*")
        }
        catch (ItemNotFoundException ignored)
        {
            portId = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*PortID.*") + ""
        }

        def portResource = equipment.getPort(portId as Integer)
        if (portResource.isPresent())
        {
            def mfaPortId = ""
            def mfaPortTransferState = ""
            def parameters = new HashMap<String, Object>()
            def port = portResource.get()
            mfaPortId = port.getPtn().toString()
            mfaPortTransferState = port.getPropertyContainer().getString(TiEquipmentResourceWrapper.EQUIPMENT_PORT_TRANSFER_STATE,"")

            parameters.put(MFAConstant.PORT_ID, mfaPortId)
            parameters.put(MFAConstant.MFA_PORT_TRANSFER_STATE, mfaPortTransferState)

            tiOutbound_mfa.handlePortTransferStateChanged(equipment, parameters)
        }
    }
}