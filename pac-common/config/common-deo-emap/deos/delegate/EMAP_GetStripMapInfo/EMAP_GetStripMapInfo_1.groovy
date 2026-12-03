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

package delegate.EMAP_GetStripMapInfo

import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.services.emap.operation.schema.BinCodeInfo
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EMAP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>eMap</b> outbound trigger for getting stripmap information for a stripId
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EMAP.TRIGGER_GET_STRIP_MAP_INFO, category = TiOutbound.CATEGORY_EMAP, provider = TiOutbound.PROVIDER)
    ])
class EMAP_GetStripMapInfo_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    TiOutbound_EMAP tiOutbound

    @DeoBinding(id = "StripId")
    String stripId = "BAGFCPC203300514"

    @DeoBinding(id = "MfgArea")
    String mfgArea = "DieAttach-4053"

    @DeoBinding(id = "IncludeBinCodes")
    boolean includeBinCodes = true

    @DeoBinding(id = "CurrentPass")
    int currentPass = 1

    @DeoBinding(id = "TotalPass")
    int totalPass = 1

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>();
        parameters.put(TiEmapConstant.STRIP_ID, stripId)
        parameters.put(TiEmapConstant.MFG_AREA, mfgArea)
        parameters.put(TiEmapConstant.INCLUDE_BIN_CODES, includeBinCodes)
        parameters.put(TiEmapConstant.CURRENT_PASS, currentPass)
        parameters.put(TiEmapConstant.TOTAL_PASS, totalPass)

        def result = tiOutbound.handleGetStripMapInfo(parameters)
        def get = result.get(TiEmapConstant.MFG_AREA)
        if (get != null)
        {
            logger.info(get)
        }

        def binCodes = (List<BinCodeInfo>) result.get(TiEmapConstant.BIN_CODES)
        if (binCodes != null && binCodes.size() > 0)
        {
            logger.info(binCodes.get(0).getBinQuality())
        }

        def inBinCodes = (List<Integer>) result.get(TiEmapConstant.IN_BIN_CODES)
        if (inBinCodes != null && inBinCodes.size() > 0)
        {
            logger.info(inBinCodes.get(0))
        }
    }
}