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

package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger

@DeoParameterRegistration(name = TiOutbound_ATWISH.NAME, type = TiOutbound_ATWISH.class)
public class TiOutbound_ATWISH
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                  = "TI-Outbound_ATWISH"
    public static final String CATEGORY_ATWISH       = "ATWISH"
    public static final String TRIGGER_GET_FRAME_IDS = "GetFrameIds"

    public static final String BINDING_WAFER_IDS = "WaferIds"
    public static final String BINDING_RESULTS   = "Results"

    @DeoTrigger(id = TRIGGER_GET_FRAME_IDS, category = CATEGORY_ATWISH, sortSequence = 1001,
        description = "This DEO trigger should be used to retrieve frame IDs for given wafer IDs",
        input = [
            @DeoParameter(id = BINDING_WAFER_IDS, type = List.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetFrameIds(List<String> waferIds)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_WAFER_IDS, waferIds)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_ATWISH, TRIGGER_GET_FRAME_IDS, bindingMap)
    }
}
