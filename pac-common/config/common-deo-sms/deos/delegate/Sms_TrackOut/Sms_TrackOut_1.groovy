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

package delegate.Sms_TrackOut

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.ti.scenario.TiOutbound_SMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
''')
class Sms_TrackOut_1 {

    public static final String NORMAL = "NORMAL"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJobManager processJobManager

    @DeoBinding
    private TiProcessJob processJob

    @DeoBinding
    private TiContainer tiContainer

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiOutbound_SMS")
    private TiOutbound_SMS tiOutbound

    public static final String KEY_ON_HOLD = "On Hold"
    public static final String REASON_ON_HOLD = "Reason On Hold"

    @DeoExecute
    public void execute() {

        tiOutbound.handleLotLogout(equipment, processJob, tiContainer)

        if (tiContainer.isOnHold()) {
            tiContainer.setWIPFlagSelection(99)
            tiContainer.setState(TiContainerState.ONHOLD)
        }

        if (tiContainer.getWIPFlag().equals("TrackIn") && tiContainer.getTrackInQty() == 0) {
            def optional = processJobManager.getProcessJobByContainerId(tiContainer.getId())
            if (optional.isPresent()) {
                tiContainer.setState(TiContainerState.REMOVED)

                def pj = optional.get()
                processJobManager.removeProcessJob(pj)
            }
        }

        if (tiContainer.isState(TiContainerState.TRACKED_OUT)) {
            // When lot track out partially, WIP flag will become track-in
            if (tiContainer.getWIPDataServiceNameByWipFlag().equals("TrackInLot")) {
                tiContainer.setState(TiContainerState.MOVED_IN)
            }
        }

    }
}