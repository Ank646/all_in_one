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

package de.znt.services;

import de.znt.pac.deo.RequiresDeoEventDispatcher;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.ti.scenario.TiScenario;
import org.springframework.beans.factory.annotation.Autowired;

@DeoProvider(id = "ThisNameWillBeOverrideBy_getName_Method", icon = TiScenario.ICON_SCENARIO, categories = {@DeoCategory(id = ConnectionDeoRegistration.DEO_CATEGORY_ID)})
public interface ConnectionDeoRegistration
    extends RequiresDeoEventDispatcher
{

    public static final String DEO_CATEGORY_ID             = "Connection";
    public static final String DEO_TRIGGER_ID_CONNECTED    = "Connected";
    public static final String DEO_TRIGGER_ID_DISCONNECTED = "Disconnected";

    @Autowired(required = true)
    DeoEventDispatcher deoEventDispatcher = null;

    public void dispatchConnectedTrigger()
        throws DeoExecutionException;

    public void dispatchDisconnectedTrigger()
        throws DeoExecutionException;

    public String getName();
}
