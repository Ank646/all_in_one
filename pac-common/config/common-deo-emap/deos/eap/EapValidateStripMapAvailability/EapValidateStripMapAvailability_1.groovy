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

package eap.EapValidateStripMapAvailability

import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiConfig
import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound_EMAP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO processes the items in the given container to retrieve the strip map for each wafer item.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Iterates through the wafer items in the container.</li>
    <li>For each wafer item, it constructs parameters with the strip ID, map format, current pass, and total pass.</li>
    <li>Delegates the request to the <b>eMap</b> outbound trigger to handle the strip map retrieval.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EMAP.TRIGGER_GET_STRIP_MAP, category = TiOutbound_EMAP.CATEGORY_EMAP, provider = TiOutbound_EMAP.PROVIDER),
    ])
class EapValidateStripMapAvailability_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    private TiOutbound_EMAP tiOutboundEMAP

    @DeoExecute(input = ["TiConatiner"])
    public void execute(TiContainer container)
    {
        def totalPass = container.getNoOfSourcePn()
        // Get from schedule target lot table
        if (totalPass.equals("0"))
        {
            totalPass = container.getTiNoOfSourcePn() // Get from lot attributes
        }
        container.setTotalDies(totalPass)

        def wipOperation = container.getStep()
        def currentPass = TiConfig.getCurrentPassByWipOperation(wipOperation)
        container.setCurrentDie(currentPass + "")

        def waferItemList = container.getItems()
        for (Item waferItem : waferItemList)
        {
            def waferItemId = waferItem.getId()
            def mapFormat = TiConfig.getEMapStripMapFormat()

            def parameters = new HashMap<String, Object>();
            parameters.put(TiEmapConstant.STRIP_ID, waferItemId)
            parameters.put(TiEmapConstant.MAP_FORMAT, mapFormat)
            parameters.put(TiEmapConstant.CURRENT_PASS, currentPass)
            parameters.put(TiEmapConstant.TOTAL_PASS, totalPass.toInteger())

            try
            {
                tiOutboundEMAP.handleGetStripMap(parameters)
            }
            catch (Exception e)
            {
                if (container.isAllowNoMap())
                {
                    // Do not throw error
                }
                else
                {
                    throw e
                }
            }
        }
    }
}