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

package delegate.EMAP_GetLotStripMapInfo

import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.services.emap.operation.schema.BinCodes
import de.znt.services.emap.operation.schema.StripInfo
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EMAP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>eMap</b> outbound trigger for getting strip information associated with a lot
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EMAP.TRIGGER_GET_STRIP_MAP_INFO_BY_LOT, category = TiOutbound.CATEGORY_EMAP, provider = TiOutbound.PROVIDER)
    ])
class EMAP_GetLotStripMapInfo_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    TiOutbound_EMAP tiOutbound

    @DeoBinding(id = "LotId")
    String lotId = "PA1745E019"

    @DeoBinding(id = "MfgArea")
    String mfgArea = "DieAttach-4053"

    @DeoBinding(id = "IncludeBinCodes")
    boolean includeBinCodes = true

    @DeoBinding(id = "IncludeScrap")
    boolean includeScrap = false

    @DeoBinding(id = "ScrapOnly")
    boolean scrapOnly = false

    @DeoBinding(id = "CurrentPass")
    int currentPass = 1

    @DeoBinding(id = "TotalPass")
    int totalPass = 1

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>();
        parameters.put(TiEmapConstant.LOT_ID, lotId)
        parameters.put(TiEmapConstant.MFG_AREA, mfgArea)
        parameters.put(TiEmapConstant.INCLUDE_BIN_CODES, includeBinCodes)
        parameters.put(TiEmapConstant.INCLUDE_SCRAP, includeScrap)
        parameters.put(TiEmapConstant.SCRAP_ONLY, scrapOnly)
        parameters.put(TiEmapConstant.CURRENT_PASS, currentPass)
        parameters.put(TiEmapConstant.TOTAL_PASS, totalPass)

        def result = tiOutbound.handleGetLotStripMapInfo(parameters)
        def get = result.get(TiEmapConstant.MFG_AREA)
        if (get != null)
        {
            logger.info(get)
        }

        def binCodes = (BinCodes) result.get(TiEmapConstant.BIN_CODES)
        if (binCodes != null)
        {
            def count = binCodes.getTotalCount()
            count.each {it ->
                logger.info(it.getKey() + " : " + it.getValue())
            }
        }

        def strips = (List<Integer>) result.get(TiEmapConstant.STRIPS)
        if (strips != null && strips.size() > 0)
        {
            def get1 = strips.get(0) as StripInfo
            logger.info(get1.getSubstrateSide())
        }
    }
}