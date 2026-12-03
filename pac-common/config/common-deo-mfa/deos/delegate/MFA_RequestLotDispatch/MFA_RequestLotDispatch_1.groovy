package delegate.MFA_RequestLotDispatch

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.ItemNotFoundException
import de.znt.pac.MFAConstant
import de.znt.pac.TiConfig
import de.znt.pac.TiEquipmentConstant
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.util.TiUtils
import de.znt.services.kafka.KafkaService
import de.znt.ti.scenario.TiOutbound_MFA
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This Delegation DEO delegates the request to the <b>MFA</b> outbound trigger for request lot dispatch
''')
class MFA_RequestLotDispatch_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    EquipmentEvent equipmentEvent = new EquipmentEvent("NULL")

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiOutbound_MFA tiOutbound_mfa

    @DeoExecute
    public void execute()
    {
        if (equipmentEvent.getId() != "NULL")
        {
            def portId = ""
            try
            {
                portId = equipmentEvent.getMatchingStringValueFromAssignedReports(".*PortID.*")
            }
            catch (ItemNotFoundException e)
            {
                portId = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*PortID.*") + ""
            }

            def portTransferState
            try
            {
                portTransferState = equipmentEvent.getMatchingNumberValueFromAssignedReports("^PortTransferState\$")
            } catch (Exception e)
            {
                portTransferState = equipmentEvent.getMatchingNumberValueFromAssignedReports(".*PortTransferState.*")
            }
            if (TiConfig.getConfigSecsPortTransferStateReadyToUnload() == portTransferState.toString())
            {
                def mfaWipSpec = ""
                def mfaWipLot = ""
                def parameters = new HashMap<String, Object>()
                def next_load_port = ""
                equipment.getPortResources().each {
                    //def logicalId = it.getPropertyContainer().getString("LogicalId", "")
                    def ptn = it.getPtn()
                    if (ptn == portId.toInteger())
                    {
                        def unload_port = TiUtils.getMFAPortId(equipment.getSystemId(), portId)
                        mfaWipSpec = it.getPropertyContainer().getString(MFAConstant.MFA_WIP_SPEC,"")
                        mfaWipLot = it.getPropertyContainer().getString(MFAConstant.MFA_WIP_LOT,"")
                        parameters.put(MFAConstant.MFA_WIP_SPEC,mfaWipSpec)
                        parameters.put(MFAConstant.MFA_WIP_LOT,mfaWipLot)
                        parameters.put(MFAConstant.MFA_UNLOAD_PORT, unload_port)
                    }
                    if (it.getPropertyContainer().getBoolean("Availability", false))
                    {
                        if (next_load_port == "")
                        {
                            //UL= Unload and Unload, U is Unload only, L is Load only.
                            def portType = TiConfig.getStringProperty("MFA.PortTransfer.PortType" + ptn.toString(),"UL")
                            if (portType == "UL" || portType == "L")
                            {
                                next_load_port = TiUtils.getMFAPortId(equipment.getSystemId(), ptn.toString())
                            }
                        }
                    }
                }
                parameters.put(MFAConstant.MFA_NEXT_LOAD_PORT, next_load_port)
                tiOutbound_mfa.handleRequestLotDispatch(equipment, parameters)
            }
        }
        else
        {
            //For AT
            def mfaWipSpec = equipment.getPropertyContainer().getString (MFAConstant.MFA_WIP_SPEC,"")
            def mfaWipLot = equipment.getPropertyContainer().getString (MFAConstant.MFA_WIP_LOT,"")
            def unload_port = ""
            def next_load_port = ""
            def parameters = new HashMap<String, Object>()
            parameters.put(MFAConstant.MFA_WIP_SPEC,mfaWipSpec)
            parameters.put(MFAConstant.MFA_WIP_LOT,mfaWipLot)

            def portType = TiConfig.getStringProperty("MFA.PortTransfer.PortType" + "1","UL")
            if (portType == "UL" || portType == "L")
            {
                next_load_port = TiUtils.getMFAPortId(equipment.getSystemId(), "1")
            }

            unload_port = next_load_port
            parameters.put(MFAConstant.MFA_UNLOAD_PORT, unload_port)
            parameters.put(MFAConstant.MFA_NEXT_LOAD_PORT, next_load_port)
            tiOutbound_mfa.handleRequestLotDispatch(equipment, parameters)
        }
    }
}