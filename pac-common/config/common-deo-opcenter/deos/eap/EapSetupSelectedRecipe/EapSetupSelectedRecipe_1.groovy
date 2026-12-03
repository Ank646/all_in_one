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

package eap.EapSetupSelectedRecipe

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>Opcenter</b> outbound trigger for equipment setup.<br/><br/>
It performs the following steps:
<ul>
    <li>Retrieves the equipment selection from the container using <b>tiContainer.getEquipmentSelection()</b>.</li>
    <li>Checks if the equipment is valid to process.</li>
    <li>If the equipment is valid:
        <ul>
            <li>Retrieves the tools in use from the equipment domain object and converts them into a list of strings.</li>
            <li>Delegates the equipment setup to the <b>handleEquipmentSetup</b> method of the <b>tiOutboundOPCENTER</b> class, passing the list of tools.</li>
        </ul>
    </li>    
</ul>
If the equipment is not valid, throws a <b>DeoExecutionException</b> with the error description. 
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_EQUIPMENT_SETUP, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapSetupSelectedRecipe_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_OPCENTER")
    private TiOutbound_OPCENTER tiOutboundOPCENTER

    @DeoBinding(id = "TiContainer")
    TiContainer tiContainer

    @DeoExecute(input = ["equipment"])
    public void execute(Equipment equipment)
    {
        def equipmentSelection = tiContainer.getEquipmentSelection()
        if (equipmentSelection.contains(equipment.getSystemId()))
        {
            def equipmentWrapper = new TiEquipmentWrapper(equipment)
            def toolArray = equipmentWrapper.getToolInUse()
            List<String> toolList = new ArrayList<>(Arrays.asList(toolArray));
            tiOutboundOPCENTER.handleEquipmentSetup(toolList)
        }
        else
        {
            def localize = PacAllI18n.localize(TiCommonI18n.EAPSETUPSELECTEDRECIPE, equipment.getSystemId(), equipmentSelection)
            throw new DeoExecutionException(localize)
        }
    }
}