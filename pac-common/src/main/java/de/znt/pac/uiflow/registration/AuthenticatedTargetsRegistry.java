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
package de.znt.pac.uiflow.registration;

import com.vaadin.flow.component.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Holds the set of navigation target classes that require authentication.
 * Configured via Spring XML as a companion bean to VaadinUserInterfaceRegistration.
 */
public class AuthenticatedTargetsRegistry
{
    private static final Set<Class<? extends Component>> AUTHENTICATED_TARGETS = new HashSet<>();

    @SafeVarargs
    public AuthenticatedTargetsRegistry(Class<? extends Component>... authenticatedTargets)
    {
        AUTHENTICATED_TARGETS.addAll(Arrays.asList(authenticatedTargets));
    }

    public static Collection<Class<? extends Component>> getAuthenticatedTargets()
    {
        return Collections.unmodifiableSet(AUTHENTICATED_TARGETS);
    }

    public static boolean requiresAuthentication(Class<?> navigationTarget)
    {
        return AUTHENTICATED_TARGETS.contains(navigationTarget);
    }
}
