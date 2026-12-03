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
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.router.Route;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.tester.TiTriggerListComponent;
import de.znt.pac.uiflow.UIModelProvider;
import de.znt.pac.uiflow.component.MessageGridComponent;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.tester.model.TesterModel;

@NavigationItem(icon = VaadinIcon.WRENCH, title = "Tester")
@Route(value = "tester", layout = TiNavigationLayout.class, registerAtStartup = false)
public class TiTesterTriggerList
    extends TiViewFrame
    implements UIModelProvider, TiPageSessionCleanupMixin
{
    public TiTesterTriggerList()
    {
        setId("tester-ui");
        setViewContent(createContent());
    }

    /**
     * Create the view's content
     * @return view content
     */
    private Component createContent()
    {
        MessageGridComponent messageGridComponent = new MessageGridComponent(getDomainObjectManager());
        messageGridComponent.setHeight("26%");

        TesterModel testerModel = new TesterModel(getUIModel().getTriggerSchemaInitializer().getTesterProvider());
        TiTriggerListComponent triggerListComponent = new TiTriggerListComponent(testerModel);

        FlexBoxLayout topContent = new FlexBoxLayout(triggerListComponent);
        topContent.setFlexDirection(FlexLayout.FlexDirection.ROW);
        topContent.setWidthFull();
        topContent.setHeight("74%");

        triggerListComponent.getReloadButton().addClickListener(event -> reInitTriggerList(topContent));

        FlexBoxLayout content = new FlexBoxLayout(topContent, messageGridComponent);
        content.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        content.setSizeFull();
        return content;
    }

    private void reInitTriggerList(FlexBoxLayout topContent)
    {
        getUIModel().getTriggerSchemaInitializer().reinitialize();
        TiTriggerListComponent newTriggerListComponent = new TiTriggerListComponent(new TesterModel(getUIModel().getTriggerSchemaInitializer().getTesterProvider()));
        topContent.removeAll();
        topContent.add(newTriggerListComponent);
        newTriggerListComponent.getReloadButton().addClickListener(event -> reInitTriggerList(topContent));
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.Tester.Label");
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
