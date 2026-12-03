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

package oeu.OeuSendIntervalEventDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.pac.mapping.data.Schema
import de.znt.pac.mapping.data.SchemaComponent
import de.znt.pac.mapping.data.SchemaItem
import de.znt.services.oeu.OeuService
import de.znt.services.oeu.operation.OeuSendEventRequest
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Sending OEU event in interval
''')
class OeuSendIntervalEventDetails_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding
    OeuService oeuService

    @DeoBinding
    Equipment equipment

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoExecute
    public void execute()
    {
        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def controlState = equipmentWrapper.getControlState()

        if (controlState.isOnline())
        {
            def parameters = new HashMap<String, Object>()
            def variableNameList = new ArrayList<String>()
            def additionalFields = new LinkedHashMap<String, String>()

            variableNameList.add("PreviousProcessState")
            variableNameList.add("ProcessState")

            additionalFields = getMappingAdditionalFields(TiMappingConstant.SCHEMA_NAME_OEU, "AdditionalEventFields")
            additionalFields.forEach((key, value) -> {variableNameList.add(value)})

            parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, variableNameList)
            def result = tiOutbound.handleS1F3QueryVariableValue(equipment.getId(), parameters)
            def resultArray = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList<String>
            if (!resultArray.isEmpty())
            {
                String msgType = "State"

                Date eventDate = new Date()
                def previousProcessState = resultArray.get(0)
                def processState = ""
                if (resultArray.size() > 1)
                {
                    processState = resultArray.get(1)
                }
                OeuSendEventRequest request = new OeuSendEventRequest(msgType, equipment.getSystemId(),
                                                                      TiConfig.getMachineModel(), processState, previousProcessState,
                                                                      eventDate.getTime())

                for (int index = 2; index < resultArray.size(); index++)
                {
                    Map.Entry<String, String> entry = (Map.Entry<String, String>) additionalFields.entrySet().toArray()[index - 2];
                    request.getContent().put(entry.getKey(), resultArray.get(index))
                }
                String topic = TiConfig.getOeuServiceTopic()
                oeuService.sendEvent(topic, request)
            }
        }
    }

    private Map<String, String> getMappingAdditionalFields(String schemaName,
                                                           String schemaComponentName)
    {
        Map finalMap = new LinkedHashMap<String, String>()
        Schema schema = mappingManager.getSchemaByName(schemaName);
        if (schema != null)
        {
            for (SchemaComponent schemaComponent : schema.getSchemaComponents())
            {
                if (schemaComponent.getName().equals(schemaComponentName))
                {
                    for (SchemaItem schemaItem : schemaComponent.getSchemaItems())
                    {
                        String name = schemaItem.getName()
                        String propertyKey = schemaItem.getUnit()
                        finalMap.put(name, propertyKey);
                    }
                }
            }
        }
        return finalMap
    }
}