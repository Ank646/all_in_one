/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package secs.SecsRequestLoadedProcessProgram

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO retrieves the currently loaded process program from the equipment through the <b>Equipment</b> outbound trigger.<br/><br/>
It performs the following steps:
<ul>
<li>Obtains the SVID (Status Variable ID) for the loaded PPID (process program identifier) from the configuration.</li>
<li>Creates a parameter map and adds the SVID to a list of variable names.</li>
<li>Calls the <b>handleS1F3QueryVariableValue</b> method of the <b>Equipment</b> outbound trigger to query the variable value.</li>
<li>Checks if the value list returned by the query is empty. If it is, an error message is thrown.</li>
<li>Extracts the loaded process program identifier from the value list.</li>
<li>Cache the previously loaded process recipe.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S1F3_QUERY_VARIABLE_VALUE, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER)
    ])
class SecsRequestLoadedProcessProgram_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute
    public void execute()
    {
        def loadedPpidSvid = TiConfig.getLoadedPpidSvid()
        if (loadedPpidSvid != null && loadedPpidSvid.length() > 0)
        {
            Map<String, Object> parameters = new HashMap<>();
            List<String> variableNameList = new ArrayList<>();
            variableNameList.add(loadedPpidSvid)
            parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, variableNameList)
            def variableValueResult = tiOutboundEQUIPMENT.handleS1F3QueryVariableValue(equipment.getId(), parameters)
            def valueList = variableValueResult.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList

            if (valueList.size() == 0)
            {
                def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSREQUESTLOADEDPROCESSPROGRAM_FAILTOQUERYVARIABLEVALUEERROR_MESSAGE, loadedPpidSvid)
                throw new DeoExecutionException(errorMessage)
            }

            def processPPID = valueList.get(0) as String
            def equipmentWrapper = new TiEquipmentWrapper(equipment)
            equipmentWrapper.setPrevProcessRecipe(processPPID)
        }
    }
}