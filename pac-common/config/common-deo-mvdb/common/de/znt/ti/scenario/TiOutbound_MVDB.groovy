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

@DeoParameterRegistration(name = TiOutbound_MVDB.NAME, type = TiOutbound_MVDB.class)
public class TiOutbound_MVDB
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                               = "TI-Outbound_MVDB"
    public static final String TRIGGER_GET_MATERIAL_SETUP         = "GetMaterialSetup"
    public static final String TRIGGER_UPDATE_MATERIAL_SETUP      = "UpdateMaterialSetup"

    public static final String BINDING_PARAMETERS = "Parameters"
    public static final String BINDING_RESULTS    = "Results"

    @DeoTrigger(id = TRIGGER_GET_MATERIAL_SETUP, category = CATEGORY_MVDB, sortSequence = 1000,
            description = "This DEO trigger should be used to get a strip map",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetMaterialSetup(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MVDB, TRIGGER_GET_MATERIAL_SETUP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_UPDATE_MATERIAL_SETUP, category = CATEGORY_MVDB, sortSequence = 1001,
        description = "This DEO trigger should be used to upload a strip map",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleUpdateMaterialSetup(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MVDB, TRIGGER_UPDATE_MATERIAL_SETUP, bindingMap)
    }
}
