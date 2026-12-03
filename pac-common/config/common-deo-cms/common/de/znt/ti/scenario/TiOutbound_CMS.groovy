/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

@DeoParameterRegistration(name = TiOutbound_CMS.NAME, type = TiOutbound_CMS.class)
public class TiOutbound_CMS
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                            = "TI-Outbound_CMS"
    public static final String TRIGGER_CARRIER_CHECK_IN        = "CarrierCheckIn"
    public static final String TRIGGER_ASSIGN_OUTGOING_CARRIER = "AssignOutgoingCarrier"

    public static final String BINDING_PARAMETERS = "Parameters"
    public static final String BINDING_RESULTS    = "Results"

    @DeoTrigger(id = TRIGGER_CARRIER_CHECK_IN, category = CATEGORY_CMS, sortSequence = 1000,
            description = "This DEO trigger should be used to check in a carrier via the CMS service",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleCarrierCheckIn(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_CMS, TRIGGER_CARRIER_CHECK_IN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_ASSIGN_OUTGOING_CARRIER, category = CATEGORY_CMS, sortSequence = 1100,
            description = "This DEO trigger should be used to assign outgoing carrier via the CMS service",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleAssignOutgoingCarrier(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_CMS, TRIGGER_ASSIGN_OUTGOING_CARRIER, bindingMap)
    }
}
