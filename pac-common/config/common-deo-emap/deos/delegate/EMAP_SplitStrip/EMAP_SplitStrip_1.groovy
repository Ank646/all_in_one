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

package delegate.EMAP_SplitStrip

import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.services.emap.operation.schema.LotInfo
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EMAP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>eMap</b> outbound trigger for splitting stripmap(s) from a parent to a child lot
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EMAP.TRIGGER_SPLIT_STRIP_MAP, category = TiOutbound.CATEGORY_EMAP, provider = TiOutbound.PROVIDER)
    ])
class EMAP_SplitStrip_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    TiOutbound_EMAP tiOutbound

    @DeoBinding(id = "Action")
    String action = "splitlot"

    @DeoBinding(id = "SrcLot")
    String srcLot = "dummy01"

    @DeoBinding(id = "DestLot")
    String destLot = "dummy02"

    @DeoBinding(id = "AreaLogpt")
    String areaLogpt = "Buffer-400"

    @DeoBinding(id = "Sender")
    String sender = "DA01automation"

    @DeoBinding(id = "Debug")
    boolean debug = false

    @DeoBinding(id = "StripList")
    String[] stripList = new String[0]
    //        finalList.add("DUMMYSTRIP0000011")
    //        finalList.add("DUMMYSTRIP0000012")

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>();
        parameters.put(TiEmapConstant.ACTION, action)
        parameters.put(TiEmapConstant.SRC_LOT, srcLot)
        parameters.put(TiEmapConstant.DEST_LOT, destLot)
        parameters.put(TiEmapConstant.AREA_LOGPT, areaLogpt)
        parameters.put(TiEmapConstant.SENDER, sender)
        parameters.put(TiEmapConstant.DEBUG, debug)
        parameters.put(TiEmapConstant.STRIP_LIST, stripList)

        def finalList = new ArrayList<String>()
        for (i in 0..<stripList.length)
        {
            finalList.add(stripList[i])
        }
        def result = tiOutbound.handleSplitStripMap(parameters)
        def get = result.get(TiEmapConstant.SRC_LOT) as LotInfo
        if (get != null)
        {
            logger.info(get.getStrips().get(0).getReason())
        }
        get = result.get(TiEmapConstant.DEST_LOT) as LotInfo
        if (get != null)
        {
            logger.info(get.getStrips().get(0).getReason())
        }
    }
}