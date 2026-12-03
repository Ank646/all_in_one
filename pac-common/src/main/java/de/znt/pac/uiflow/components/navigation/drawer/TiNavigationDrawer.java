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
package de.znt.pac.uiflow.components.navigation.drawer;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import de.znt.pac.PacConfig;
import de.znt.pac.uiflow.UIModel;
import de.znt.pac.uiflow.util.UIUtils;
import elemental.json.JsonObject;

@CssImport("./styles/components/navi-drawer.css")
@JsModule("./swipe-away.js")
public class TiNavigationDrawer
    extends Div
    implements AfterNavigationObserver
{
    private final String CLASS_NAME = "navi-drawer";
    private final String RAIL = "rail";
    private final String OPEN = "open";
    private Div scrim;
    private Div mainContent;
    private TextField search;
    private Div scrollableArea;
    private Button railButton;
    private NavigationMenu menu;
    private final boolean collapsedNavigation;

    public TiNavigationDrawer(UIModel uiModel)
    {
        setClassName(CLASS_NAME);
        initScrim();
        initMainContent();
        initHeader(uiModel.getBrandName(), uiModel.getLogoIcon());
        initHome();
        initScrollableArea();
        initMenu();
        collapsedNavigation = uiModel.isCollapsedNavigation();
        mainContent.add(uiModel.getPlaceholderContainerComponent());

        initFooter();
    }

    @Override
    protected void onAttach(AttachEvent attachEvent)
    {
        super.onAttach(attachEvent);
        UI ui = attachEvent.getUI();
        ui.getPage().executeJs("window.addSwipeAway($0,$1,$2,$3)", mainContent.getElement(), this, "onSwipeAway", scrim.getElement());
        if (collapsedNavigation)
        {
            collapseMenu();
        }
        else
        {
            expandMenu();
        }
    }

    @ClientCallable
    public void onSwipeAway(JsonObject data)
    {
        close();
    }

    /**
     * Initializes the scrim
     */
    private void initScrim()
    {
        // Backdrop on small viewports
        scrim = new Div();
        scrim.addClassName(CLASS_NAME + "__scrim");
        scrim.addClickListener(event -> close());
        add(scrim);
    }

    /**
     * Initializes the main content layout
     */
    private void initMainContent()
    {
        mainContent = new Div();
        mainContent.addClassName(CLASS_NAME + "__content");
        add(mainContent);
    }

    /**
     * Initializes the brandExpression
     */
    private void initHeader(String brandName, String logoIcon)
    {
        if (brandName == null || brandName.isEmpty())
        {
            brandName = PacConfig.getStringProperty("MainLayout.Brand", "");
        }
        if (logoIcon == null || logoIcon.isEmpty())
        {
            logoIcon = PacConfig.getStringProperty("MainLayout.Logo", "zntlogo.png");
        }
        mainContent.add(new BrandExpression(brandName, logoIcon));
    }

    /**
     * Initializes the search text field
     */
    private void initSearch()
    {
        search = new TextField();
        search.addValueChangeListener(e -> menu.filter(search.getValue()));
        search.setClearButtonVisible(true);
        search.setPlaceholder("Search");
        search.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        mainContent.add(search);
    }

    /**
     * Initializes the home screen button
     */
    private void initHome()
    {
        Icon icon = VaadinIcon.HOME.create();
        Button homeButton = new Button("", icon);
        homeButton.setClassName(CLASS_NAME + "__avatar");

        homeButton.addClickListener(e -> {
            UI.getCurrent().navigate("ui/operatorMainPage");
        });

        mainContent.add(homeButton);
    }

    /**
     * Initializes a scrollable area
     */
    private void initScrollableArea()
    {
        scrollableArea = new Div();
        scrollableArea.addClassName(CLASS_NAME + "__scroll-area");
        mainContent.add(scrollableArea);
    }

    /**
     * Initializes the NavigationMenu
     */
    private void initMenu()
    {
        menu = new NavigationMenu();
        scrollableArea.add(menu);
    }

    /**
     * Initializes the railButton
     */
    private void initFooter()
    {
        railButton = UIUtils.createSmallButton("Collapse", VaadinIcon.CHEVRON_LEFT_SMALL);
        railButton.addClassName(CLASS_NAME + "__footer");
        railButton.addClickListener(event -> toggleRailMode());
        railButton.getElement().setAttribute("aria-label", "Collapse menu");
        mainContent.add(railButton);
    }

    /**
     * Toggles regular and rail mode
     */
    private void toggleRailMode()
    {
        if (getElement().hasAttribute(RAIL))
        {
            expandMenu();
        }
        else
        {
            collapseMenu();
        }
    }

    private void expandMenu()
    {
        //setting the value to false is a shorthand for removing the attribute
        getElement().setAttribute(RAIL, false);
        railButton.setIcon(new Icon(VaadinIcon.CHEVRON_LEFT_SMALL));
        railButton.setText("Collapse");
        UIUtils.setAriaLabel("Collapse menu", railButton);
    }

    private void collapseMenu()
    {
        getElement().setAttribute(RAIL, true);
        railButton.setIcon(new Icon(VaadinIcon.CHEVRON_RIGHT_SMALL));
        railButton.setText("Expand");
        UIUtils.setAriaLabel("Expand menu", railButton);
        if (getUI().isPresent())
        {
            getUI().get().getPage().executeJs("var originalStyle = getComputedStyle($0).pointerEvents;" //
                                              + "$0.style.pointerEvents='none';" //
                                              + "var newStyle = (originalStyle == 'none') ? 'auto' : originalStyle;" //
                                              + "setTimeout(function() {$0.style.pointerEvents = newStyle;}, 170);", getElement());
        }
    }

    /**
     * Toggles the OPEN attribute
     */
    public void toggle()
    {
        if (getElement().hasAttribute(OPEN))
        {
            close();
        }
        else
        {
            open();
        }
    }

    /**
     * sets OPEN attribute to true
     */
    private void open()
    {
        getElement().setAttribute(OPEN, true);
    }

    /**
     * sets OPEN attribute to true
     */
    private void close()
    {
        getElement().setAttribute(OPEN, false);
    }

    /**
     * @return menu
     */
    public NavigationMenu getMenu()
    {
        return menu;
    }

    @Override
    public void afterNavigation(AfterNavigationEvent afterNavigationEvent)
    {
        close();
    }

}
