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

package eap.EapSetItemState

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO updates the state of item.<br/><br/>
''')
class EapSetItemState_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "Item")
    Item item

    @DeoBinding(id = "TiContainerState")
    TiContainerState tiContainerState

    @DeoBinding(id = "TiContainer")
    TiContainer tiContainer

    @DeoExecute
    public void execute()
    {
        item.setDOState(tiContainerState)

        if (tiContainerState.equals(TiContainerState.PROCESSING))
        {
            tiContainer.increaseItemProcessCount()
        }
        else if (tiContainerState.equals(TiContainerState.COMPLETED))
        {
            TiItemWrapper tiItemWrapper = new TiItemWrapper(item)
            tiItemWrapper.setCurrentChamber("")
            Integer currentStripProcessGoodCount = tiItemWrapper.getStripCellStatusGoodCount()
            Integer currentStripProcessUnknownCount = tiItemWrapper.getStripCellStatusUnknownCount()
            Integer currentStripProcessDefectCount = tiItemWrapper.getStripCellStatusDefectCount()
            Integer currentStripProcessCount = tiItemWrapper.getTotalStripCount()
            tiContainer.updateTotalStripProcessCount(currentStripProcessGoodCount, currentStripProcessUnknownCount, currentStripProcessDefectCount, currentStripProcessCount)
        }
    }

}