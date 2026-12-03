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

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger

@DeoParameterRegistration(name = TiOutbound_MCMC.NAME, type = TiOutbound_MCMC.class)
public class TiOutbound_MCMC
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                               = "TI-Outbound_MCMC"
    public static final String TRIGGER_GET_DEVICE                 = "GetDevice"
    public static final String TRIGGER_GET_MCM_SEQUENCE           = "GetMcmSequence"

    public static final String BINDING_PARAMETERS = "Parameters"
    public static final String BINDING_RESULTS    = "Results"

    @DeoTrigger(id = TRIGGER_GET_DEVICE, category = CATEGORY_MCMC, sortSequence = 1000,
            description = "This DEO trigger should be used to get device information from MCMC",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetDevice(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MCMC, TRIGGER_GET_DEVICE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_MCM_SEQUENCE, category = CATEGORY_MCMC, sortSequence = 1001,
            description = "This DEO trigger should be used to get device information from MCMC",
            input = [
                    @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ])
    public void handleGetMcmSequence(TiContainer container, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MCMC, TRIGGER_GET_MCM_SEQUENCE, bindingMap)
    }
}