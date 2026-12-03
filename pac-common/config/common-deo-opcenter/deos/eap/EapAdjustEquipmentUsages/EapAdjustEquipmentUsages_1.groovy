package eap.EapAdjustEquipmentUsages

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.domainobject.message.Message
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound_OPCENTER
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.ti.scenario.TiOutbound_EQUIPMENT

@CompileStatic
@Deo(description='''
Query the control state and update respective domain object.
''')
class EapAdjustEquipmentUsages_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutbound_equipment

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound_opcenter

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoBinding
    MessageManager messageManager

    @DeoExecute
    public void execute()
    {
        def chamberListMap = new HashMap<Integer,String>()
        def parameters = new LinkedHashMap<String, Object>()
        def variableNameList = new ArrayList<>()
        def usageReqListMap = new HashMap<Integer,String>()

        def count = 0
        equipment.getSubResources().each {chamber ->
            def logicalId = chamber.getPropertyContainer().getString("LogicalId","")
            def schemaComponent = mappingManager.getSchemaComponentByName("EquipmentUsage", logicalId)
            if (schemaComponent != null)
            {
                schemaComponent.getSchemaItems().each {
                    def usageReq = it.getName()
                    def svidName = it.getDescription()
                    variableNameList.add(svidName)
                    chamberListMap.put(count, chamber.getSystemId())
                    usageReqListMap.put(count, usageReq)
                    count++
                }
            }
        }

        parameters.put("VariableNameList", variableNameList)
        def result = tiOutbound_equipment.handleS1F3QueryVariableValue(equipment.getId(), parameters)
        List valueList = result.get("ValueList") as List

        for (int i = 0; i < valueList.size(); i++)
        {
            def equipmentUsage = valueList.get(i) as Double
            try
            {
                tiOutbound_opcenter.handleAdjustEquipmentUsage(chamberListMap.get(i), usageReqListMap.get(i), false, equipmentUsage)
            }
            catch (Exception e)
            {
                def message = "Failed to adjust usage for " + chamberListMap.get(i) + ": " + e.getCause().getMessage()
                messageManager.addMessage(messageManager.createMessage(Message.Level.Warn, message))
            }
        }
    }
}