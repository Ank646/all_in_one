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
package de.znt.pac.uiflow.components.layout;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.ElementFactory;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.ErrorHandler;
import com.vaadin.flow.server.VaadinSession;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.DeoManager;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.UIModelProvider;
import de.znt.pac.uiflow.components.navigation.bar.TiTitleBar;
import de.znt.pac.uiflow.components.navigation.drawer.NavigationItem;
import de.znt.pac.uiflow.components.navigation.drawer.TiNavigationDrawer;
import de.znt.pac.uiflow.navigation.NavigationItemProvider;
import de.znt.pac.uiflow.pages.DefaultRedirect;
import de.znt.pac.uiflow.registration.AuthenticatedTargetsRegistry;
import de.znt.pac.uiflow.registration.VaadinUserInterfaceRegistration;
import de.znt.pac.uiflow.session.LoginScreen;
import de.znt.pac.uiflow.session.PermissionChecker;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.css.Overflow;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@CssImport("./styles/zTheme.css")
@CssImport("./styles/lumo/border-radius.css")
@CssImport("./styles/lumo/icon-size.css")
@CssImport("./styles/lumo/margin.css")
@CssImport("./styles/lumo/padding.css")
@CssImport("./styles/lumo/shadow.css")
@CssImport("./styles/lumo/spacing.css")
@CssImport("./styles/lumo/typography.css")
@CssImport("./styles/misc/box-shadow-borders.css")
@CssImport(value = "./styles/styles.css", include = "lumo-badge")
@CssImport(value = "./styles/ti-navigation-layout.css")
@JsModule("@vaadin/vaadin-lumo-styles/badge")
@RoutePrefix("ui")
public class TiNavigationLayout
    extends FlexBoxLayout
    implements RouterLayout, AfterNavigationObserver, UIModelProvider, BeforeEnterObserver
{

    private static final Log    log        = LogFactory.getLog(TiNavigationLayout.class);
    private static final String CLASS_NAME = "root";

    private TiNavigationDrawer naviDrawer;
    private FlexBoxLayout      column;
    private Div                appHeaderInner;
    private FlexBoxLayout      viewContainer;
    private TiTitleBar         titleBar;

    public TiNavigationLayout()
    {
        VaadinSession.getCurrent().setErrorHandler((ErrorHandler) errorEvent -> {
            log.error("Uncaught UI exception", errorEvent.getThrowable());
            Notification.show(PacAllI18n.localize(TiNavigationLayout.class, "CommonUiPage.ErrorOccured.Error"));
        });

        addClassName(CLASS_NAME);
        setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        setSizeFull();

        initStructure();
        initHeadersAndFooters();
    }

    /**
     * Initialize the required components and containers.
     */
    private void initStructure()
    {
        naviDrawer = new TiNavigationDrawer(getUIModel());

        viewContainer = new FlexBoxLayout();
        viewContainer.addClassName(CLASS_NAME + "__view-container");
        viewContainer.setOverflow(Overflow.HIDDEN);

        column = new FlexBoxLayout(viewContainer);
        column.addClassName(CLASS_NAME + "__column");
        column.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        column.setFlexGrow(1, viewContainer);
        column.setOverflow(Overflow.HIDDEN);

        FlexBoxLayout row = new FlexBoxLayout(naviDrawer, column);
        row.addClassName(CLASS_NAME + "__row");
        row.setFlexGrow(1, column);
        row.setOverflow(Overflow.HIDDEN);
        add(row);
        setFlexGrow(1, row);
    }

    /**
     * Configure the inner and outer headers and footers.
     */
    private void initHeadersAndFooters()
    {
        DeoManager deoManager = getUIModel().getDeoManager();
        if (titleBar != null)
        {
            titleBar = null;
        }
        titleBar = new TiTitleBar("", deoManager);
        UIUtils.setTheme("zTheme", titleBar);
        setAppHeaderInner(titleBar);
    }

    /**
     * Sets the AppHeader
     *
     * @param components to add
     */
    private void setAppHeaderInner(Component... components)
    {
        if (appHeaderInner == null)
        {
            appHeaderInner = new Div();
            appHeaderInner.addClassName("app-header-inner");
            column.getElement().insertChild(0, appHeaderInner.getElement());
        }
        appHeaderInner.removeAll();
        appHeaderInner.add(components);
    }

    /**
     * Customize navigation item text during runtime, the icon has to match with the icon defined in TiOperatorMainPage class @NavigationItem tag
     *
     * @param rootElement the root element <div></div>
     * @param pacService  the pac service name to be replaced
     */
    public void customizeHomeButton(Element rootElement, String pacService)
    {
        Element element = new Element("vaadin-label");
        //        element.setAttribute("router-link", "");
        //        element.setAttribute("href", "ui/operatorMainPage");
        element.setAttribute("class", "navi-item__disabled");
        element.setAttribute("style", "flex-direction: column; display: flex; flex-grow: 1;");

        //        Element element_child1 = new Element("vaadin-icon");
        //        element_child1.setAttribute("icon", "vaadin:home");

        Element element_child2 = ElementFactory.createSpan(pacService);

        //        element.setChild(0, element_child1);
        element.setChild(0, element_child2);

        rootElement.setChild(0, element);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event)
    {
        NavigationItemProvider naviItemProvider = new NavigationItemProvider(VaadinUserInterfaceRegistration.getNavigationTargetsToRegister(), RouteConfiguration.forSessionScope().getAvailableRoutes());
        List<NavigationItem> navigationItemsForSession = naviItemProvider.getNavigationItemsForSession();
        for (NavigationItem navigationItem : navigationItemsForSession)
        {
            if (navigationItem.getText().equalsIgnoreCase("Main Page"))
            {
                String pacService = TiConfig.getPacService();
                Element element = navigationItem.getElement();
                customizeHomeButton(element, pacService);
            }
        }

        naviDrawer.getMenu().addAll(navigationItemsForSession);

        boolean authenticatedTargetsDefined = !AuthenticatedTargetsRegistry.getAuthenticatedTargets().isEmpty();
        if (authenticatedTargetsDefined)
        {
            // authenticatedTargets bean is configured — only protect listed pages
            if (!AuthenticatedTargetsRegistry.requiresAuthentication(event.getNavigationTarget()))
            {
                return;
            }
        }
        else if (getUIModel().getRequiredPermission() == null)
        {
            // neither authenticatedTargets nor requiredPermission defined — no auth required
            return;
        }
        // else: no authenticatedTargets but requiredPermission is set — protect all pages

        if (LoginScreen.rerouteToLoginIfMissingPermission(event, getUIModel().getRequiredPermission()))
        {
            // goto login, no further check
            return;
        }
        if (PermissionChecker.checkPermissions(event.getNavigationTarget()))
        {
            // permissions for the target are ok
            return;
        }
        Optional<Class<? extends Component>> firstFoundClass =
            VaadinUserInterfaceRegistration.getNavigationTargetsToRegister().stream().
                                           filter(PermissionChecker::checkPermissions).findFirst();
        if (firstFoundClass.isPresent())
        {
            log.info("Missing required permissions for the navigation target " + event.getNavigationTarget() + ". Reroute to " + firstFoundClass.get());
            event.rerouteTo(firstFoundClass.get());
        }
        else
        {
            log.info("Missing required permissions for the navigation target " + event.getNavigationTarget() + ". Reroute to " + DefaultRedirect.class);
            event.rerouteTo(DefaultRedirect.class);
        }
        UI.getCurrent().navigate(event.getRerouteUrl());
    }

    @Override
    public void showRouterLayoutContent(HasElement content)
    {
        // CRITICAL FIX: Clear data providers from previous component before detaching
        // This prevents data accumulation in memory during page navigation.
        // Vaadin's removeAll() will trigger onDetach() lifecycle calls automatically,
        // which removes domain object listeners via TiJobListItemComponent.onDetach() etc.
        try {
            if (viewContainer.getComponentCount() > 0) {
                Component previousComponent = viewContainer.getComponentAt(0);
                if (previousComponent != null) {
                    // Clear grid data providers to free memory immediately
                    clearGridDataProviders(previousComponent);
                }
            }
        } catch (Exception e) {
            log.warn("Error clearing data providers during page navigation: " + e.getMessage(), e);
        }

        // Remove old component from UI
        // Vaadin automatically fires DetachEvent and calls onDetach() on all components,
        // which triggers removal of domain object listeners (e.g., _portResource.removeListener())
        this.viewContainer.removeAll();

        // Add new component
        if (content != null)
        {
            this.viewContainer.getElement().appendChild(content.getElement());
        }
    }

    /**
     * Recursively clear all Grid data providers to free memory.
     * This prevents data accumulation when navigating between pages.
     *
     * CRITICAL FIX: Clear old provider's items BEFORE setting new provider
     * This ensures listeners are properly removed and memory is freed.
     *
     * @param component The component to clear (typically the previous page)
     */
    private void clearGridDataProviders(Component component) {
        try {
            // If this component is a Grid, clear its data provider
            if (component instanceof Grid) {
                Grid<?> grid = (Grid<?>) component;
                // CRITICAL FIX: Properly detach old data provider before setting new one
                // Clear items first to trigger listener cleanup in DomainObjectListDataProvider
                try {
                    var oldProvider = grid.getDataProvider();
                    if (oldProvider != null) {
                        clearDataProviderItems(oldProvider);
                    }
                } catch (Exception e) {
                    log.info("Could not clear old data provider items: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                }
                // Now set empty provider to replace the old one
                grid.setDataProvider(new ListDataProvider<>(List.of()));
            }

            // Recursively clear any child components' data providers
            component.getChildren().forEach(this::clearGridDataProviders);
        } catch (Exception e) {
            // Don't fail page navigation if cleanup has issues
            log.info("Non-critical error clearing grid data provider: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    private void clearDataProviderItems(Object provider) throws Exception {
        if (provider == null) {
            return;
        }

        // Try direct cast for ListDataProvider (most common case)
        if (provider instanceof ListDataProvider) {
            try {
                ((ListDataProvider<?>) provider).getItems().clear();
                log.debug("Cleared ListDataProvider items via direct cast");
                return;
            } catch (Exception e) {
                log.debug("Failed to clear ListDataProvider via direct cast: " + e.getMessage());
            }
        }

        // Try reflection-based approach for wrapped or other provider types
        try {
            Method getItemsMethod = provider.getClass().getMethod("getItems");
            Object items = getItemsMethod.invoke(provider);
            if (items instanceof Collection) {
                ((Collection<?>) items).clear();
                log.debug("Cleared items via reflection for provider type: " + provider.getClass().getSimpleName());
                return;
            }
        } catch (NoSuchMethodException e) {
            log.debug("Provider " + provider.getClass().getSimpleName() + " does not have getItems() method");
        } catch (Exception e) {
            log.debug("Failed to clear items via reflection: " + e.getMessage());
        }

        // Try to unwrap ConfigurableFilterDataProvider or other decorator patterns
        try {
            Method getWrappedMethod = provider.getClass().getMethod("getDataProvider");
            Object wrappedProvider = getWrappedMethod.invoke(provider);
            if (wrappedProvider != null && wrappedProvider != provider) {
                log.debug("Unwrapping decorated provider, attempting to clear wrapped provider");
                clearDataProviderItems(wrappedProvider);
                return;
            }
        } catch (NoSuchMethodException e) {
            // Not a decorator provider, this is expected for most providers
        } catch (Exception e) {
            log.debug("Failed to unwrap decorated provider: " + e.getMessage());
        }

        // If we get here, log what provider type we couldn't clear
        log.debug("Could not clear items for provider type: " + provider.getClass().getSimpleName() +
                  " (available methods: " + String.join(", ",
                  java.util.Arrays.stream(provider.getClass().getMethods())
                      .map(Method::getName)
                      .filter(name -> name.toLowerCase().contains("item") || name.toLowerCase().contains("clear"))
                      .toArray(String[]::new)) + ")");
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event)
    {
        NavigationItem active = getActiveItem(event);
        if (active != null)
        {
            initHeadersAndFooters();
            getTitleBar().setTitle(TiConfig.getPacService());
        }
    }

    /**
     * Returns the highlighted navigationItem
     *
     * @param e the AfterNavigationEvent
     * @return the NavigationItem
     */
    private NavigationItem getActiveItem(AfterNavigationEvent e)
    {
        for (NavigationItem item : naviDrawer.getMenu().getNavigationItems())
        {
            if (item.isHighlighted(e))
            {
                return item;
            }
        }
        return null;
    }

    /**
     * @return NavigationDrawer
     */
    public TiNavigationDrawer getNaviDrawer()
    {
        return naviDrawer;
    }

    /**
     * @return NavigationLayout
     */
    public static TiNavigationLayout get()
    {
        return (TiNavigationLayout) UI.getCurrent().getChildren()
                                      .filter(component -> component instanceof TiNavigationLayout)
                                      .findFirst().get();
    }

    /**
     * @return titleBar
     */
    public TiTitleBar getTitleBar()
    {
        return titleBar;
    }
}
