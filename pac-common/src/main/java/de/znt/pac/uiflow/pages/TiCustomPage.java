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

package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.Route;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.uiflow.UIModelProvider;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.ti.scenario.TiScenario;

import java.util.HashMap;
import java.util.Map;

@NavigationItem(icon = VaadinIcon.WRENCH, title = "Custom")
@Route(value = "custom", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = "GUI", icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = "CustomPage", sortSequence = 99)
    })
public class TiCustomPage
    extends TiViewFrame
    implements UIModelProvider, TiPageSessionCleanupMixin
{

    Map parameters;

    public TiCustomPage()
    {
        setId("custom-ui");
        setViewContent(createContent());
    }

    public TiCustomPage(String id)
    {
        setId(id);
        //setViewContent(createContent());
    }

    @DeoTrigger(category = "CustomPage", id = "Initialize", sortSequence = 0,
        result = @DeoParameter(id = "Page", type = Component.class))
    public Component createContent()
    {
        Map<String, Object> bindingMap = new HashMap<>();
        try
        {
            return (Component) getDeoEventDispatcher().notifyEvent("GUI", "CustomPage", "Initialize", bindingMap);
        }
        catch (DeoExecutionException e)
        {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String getTabLabelText()
    {
        return "Custom";
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
