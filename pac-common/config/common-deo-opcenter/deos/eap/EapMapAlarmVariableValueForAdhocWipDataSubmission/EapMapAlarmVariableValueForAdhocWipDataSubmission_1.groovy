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

package eap.EapMapAlarmVariableValueForAdhocWipDataSubmission

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.PacConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.triggerprovider.secs.SecsAlarm
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO based on alarm configuration to delegates requests to handle specific operations related to querying variable values from equipment and submitting ad-hoc WIP data to Opcenter.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Retrieves the alarm ID from the configuration.</li>
    <li>Retrieves the schema component based on the `wipDataSetupName` using the mapping manager.</li>
    <li>Extracts the WIP data list from the schema component.</li>
    <li>Collects variable names from the WIP data list.</li>
    <li>Delegates the request to query variable values to the <b>Equipment</b> outbound trigger.</li>
    <li>Constructs a map of WIP data items using the retrieved variable values.</li>
    <li>Delegates the request to submit the ad-hoc WIP data to the <b>Opcenter</b> outbound trigger with the WIP data setup name and items.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S1F3_QUERY_VARIABLE_VALUE, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_SUBMIT_ADHOC_WIP_DATA, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapMapAlarmVariableValueForAdhocWipDataSubmission_1
{
    public static final String ADHOC_WIP_DATA_ALARM_KEY = "AdhocWIPData.AlarmID"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "WipDataSetupName")
    private String wipDataSetupName

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "TiOutbound_OPCENTER")
    TiOutbound_OPCENTER tiOutbound_opcenter

    @DeoBinding(id = "SecsAlarm")
    private SecsAlarm secsAlarm

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def getAlarmId = PacConfig.getStringArrayProperty(ADHOC_WIP_DATA_ALARM_KEY, "", ",")

        for (int i = 0; i < getAlarmId.length; i++)
        {
            if (getAlarmId[i] == String.valueOf(secsAlarm.getIdAsLong()))
            {
                def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_ADHOC_WIP_DATA, wipDataSetupName)
                if (schemaComponent != null)
                {
                    if (schemaComponent.getDescription() != null)
                    {
                        def wipDataList = schemaComponent.getSchemaItems()

                        Map<String, Object> parameters = new HashMap<>()

                        def variableNameList = new ArrayList<>()

                        if (wipDataList != null && wipDataList.size() > 0)
                        {
                            for (def wipData : wipDataList)
                            {
                                variableNameList.add(wipData.getName().toString())
                            }

                            parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, variableNameList)

                            def result = tiOutbound.handleS1F3QueryVariableValue(equipment.getId(), parameters)
                            def resultArray = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList<String>

                            Map<String, Object> params = new HashMap<>()

                            int count = 0
                            for (def name : variableNameList)
                            {
                                params.put(name.toString(), resultArray.get(count).toString())
                                count++
                            }

                            def parameters2 = new HashMap<String, Object>()
                            parameters2.put(DeoConstant.PARAM_WIP_DATA_SETUP_NAME, schemaComponent.getDescription())
                            parameters2.put(DeoConstant.PARAM_WIP_DATA_ITEM, params)

                            tiOutbound_opcenter.handleSubmitAdhocWipData(parameters2)
                        }
                    }
                }
            }
        }
    }
}