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

package de.znt.pac.uiflow.registration;

import com.vaadin.flow.component.Component;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Extends VaadinUserInterfaceRegistration so that setDeoRegistrationPackageToScan
 * REPLACES the package list instead of prepending to it.
 *
 * The base class constructor always appends the parent package of each navigationTarget
 * (e.g. de.znt.pac.uiflow for a class in de.znt.pac.uiflow.pages), which causes the
 * entire de.znt.pac.uiflow tree — including all unused page classes — to be scanned.
 * By clearing the list in the setter, the property controls exactly which packages
 * are scanned.  Comma-separated values are supported.
 *
 * Property example (in common-fe/be.properties):
 *   VaadinUserInterfaceRegistration.OperatorUI.DeoRegistrationPackageToScan=de.znt.pac.uiflow.components
 *   VaadinUserInterfaceRegistration.OperatorUI.DeoRegistrationPackageToScan=de.znt.pac.uiflow.components,de.znt.pac.uiflow.pages
 */
public class TiVaadinUserInterfaceRegistration extends VaadinUserInterfaceRegistration
{
    @SafeVarargs
    public TiVaadinUserInterfaceRegistration(Object userInterfaceModel,
                                              Class<? extends Component>... navigationTargets)
    {
        super(userInterfaceModel, navigationTargets);
    }

    /**
     * Replaces the packages-to-scan list with the supplied value(s).
     * Accepts a comma-separated list of package names.
     */
    @SuppressWarnings("unchecked")
    @Override
    public void setDeoRegistrationPackageToScan(String packageToScan)
    {
        try
        {
            Field field = VaadinUserInterfaceRegistration.class.getDeclaredField("_packagesToScan");
            field.setAccessible(true);
            List<String> packages = (List<String>) field.get(this);
            packages.clear();
            for (String pkg : packageToScan.split(","))
            {
                String trimmed = pkg.trim();
                if (!trimmed.isEmpty())
                {
                    packages.add(trimmed);
                }
            }
        }
        catch (Exception e)
        {
            super.setDeoRegistrationPackageToScan(packageToScan);
        }
    }
}
