package delegate.MFA_PortAccessModeChange

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.ItemNotFoundException
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper
import de.znt.ti.scenario.TiOutbound_MFA
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This Delegation DEO delegates the portAccessModeChanged 
<b>MFA</b> outbound trigger to notify MFA on tool state
''')
class MFA_PortAccessModeChange_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiOutbound_MFA tiOutbound_mfa

    @DeoBinding
    EquipmentEvent equipmentEvent

    @DeoBinding
    Boolean getAccessModeFromEventName = false

    @DeoExecute
    public void execute()
    {
        def portId = ""
        def accessMode = ""
        try
        {
            portId = equipmentEvent.getMatchingStringValueFromAssignedReports(".*PortID.*")
        }
        catch (ItemNotFoundException ignored)
        {
            portId = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*PortID.*") + ""
        }

        if (getAccessModeFromEventName)
        {
            def containsAutoText = equipmentEvent.getName().containsIgnoreCase("Auto")
            accessMode = containsAutoText ? "Auto" : "Manual"
        }
        else
        {
            try
            {
                accessMode = equipmentEvent.getMatchingStringValueFromAssignedReports(".*AccessMode.*")
            }
            catch (ItemNotFoundException ignored)
            {
                accessMode = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*AccessMode.*") + ""
            }
        }

        def portResource = equipment.getPort(portId as Integer)
        if (portResource.isPresent()) {
            def mfaPortId = ""
            def parameters = new HashMap<String, Object>()
            def port = portResource.get()
            mfaPortId = port.getPtn().toString()

            if (getAccessModeFromEventName)
            {
                accessMode = accessMode.toUpperCase()
            }
            else
            {
                accessMode = TiConfig.getConfigSecsAccessMode(equipment.getId(), accessMode as int).toString().toUpperCase()
            }
            parameters.put(MFAConstant.PORT_ID, mfaPortId)
            parameters.put(MFAConstant.MFA_ACCESS_MODE, accessMode)

            tiOutbound_mfa.handleAccessModeChanged(equipment,parameters)
        }
    }
}