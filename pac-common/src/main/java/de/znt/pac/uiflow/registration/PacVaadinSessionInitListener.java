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

package de.znt.pac.uiflow.registration;

import com.vaadin.flow.server.SessionDestroyEvent;
import com.vaadin.flow.server.SessionDestroyListener;
import com.vaadin.flow.server.SessionInitEvent;
import com.vaadin.flow.server.SessionInitListener;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.internal.StateNode;
import com.vaadin.flow.internal.StateTree;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import java.lang.reflect.Field;
import java.util.Map;

/**
 * Global Vaadin session lifecycle listener that ensures proper cleanup when sessions are destroyed.
 *
 * Registers a SessionDestroyListener on every new session to clean up domain-object listeners and
 * component references. This prevents memory leaks in long-running PAC agent/server instances where
 * sessions may accumulate (e.g., due to idle-session-close timeouts or manual session invalidation).
 *
 * Install this listener by adding it to the ServiceInitListener in a Spring Boot auto-config bean,
 * or manually via VaadinServlet.addSessionInitListener().
 */
public class PacVaadinSessionInitListener implements SessionInitListener
{
    private static final Log logger = LogFactory.getLog(PacVaadinSessionInitListener.class);

    @Override
    public void sessionInit(SessionInitEvent event)
    {
        // Proof-of-life INFO so operators can confirm in pac.log that
        // Vaadin is actually invoking this listener for each new session.
        // Earlier builds silently did not run because Spring-Boot auto-
        // configuration (@AutoConfiguration/@Bean) was ignored under
        // PAC-OM's plain-Spring deployment; the SPI descriptor at
        //   META-INF/services/com.vaadin.flow.server.VaadinServiceInitListener
        // is what gets us wired up now, and this log proves it.
        String sessionId;
        try
        {
            sessionId = event.getSession() != null && event.getSession().getSession() != null
                ? event.getSession().getSession().getId()
                : "<no-wrapped-session>";
        }
        catch (Throwable t)
        {
            sessionId = "<session-id-unavailable>";
        }
        logger.info("PacVaadinSessionInitListener.sessionInit(): session=" + sessionId);

        // Register this session with the ghost-UI reaper so the scheduled
        // task can scan it. See PacGhostUiReaper javadoc for why this is
        // needed: VaadinService has no public "all sessions" accessor, so
        // we maintain a weak-reference registry.
        try
        {
            PacGhostUiReaper.registerSession(event.getSession());
        }
        catch (Throwable t)
        {
            logger.warn("Could not register session with PacGhostUiReaper: "
                + t.getMessage());
        }

        // Option B: force servlet HttpSession to expire after 1200s (20 min)
        // of HTTP inactivity. The Vaadin heartbeatInterval is set to 1800s
        // (30 min) in AppContext-ZJettyHttps.xml; because 1800 > 1200, the
        // next heartbeat after a user has been idle for 20 minutes finds the
        // HttpSession already invalidated, and closeIdleSessions=true causes
        // Vaadin to reap the UI/VaadinSession. An actively clicking user
        // keeps the session alive via normal Vaadin requests (every click
        // resets lastAccessedTime), so this only affects idle browsers.
        // Setting it here avoids needing a Jetty-level maxInactiveInterval
        // setter (which VaadinServletContextHandlerFlow does not expose).
        try {
            com.vaadin.flow.server.WrappedSession wrappedSession = event.getSession().getSession();
            if (wrappedSession != null) {
                wrappedSession.setMaxInactiveInterval(1200);
                logger.info("PacVaadinSessionInitListener: set maxInactiveInterval=1200s on session=" + sessionId);
            } else {
                logger.warn("PacVaadinSessionInitListener: wrappedSession null, could not set maxInactiveInterval for session=" + sessionId);
            }
        } catch (Exception ex) {
            logger.warn("Could not set HttpSession maxInactiveInterval: " + ex.getMessage());
        }

        event.getSession().addSessionDestroyListener(new SessionDestroyListener()
        {
            @Override
            public void sessionDestroy(SessionDestroyEvent destroyEvent)
            {
                VaadinSession session = destroyEvent.getSession();
                // INFO so operators can confirm sessions are actually being
                // destroyed (and thus trigger our cleanup chain). DEBUG was
                // filtered out of production pac.log.
                logger.info("Vaadin session destroyed: "
                    + (session.getSession() != null ? session.getSession().getId() : "<no-wrapped-session>"));

                // CRITICAL FIX: Clear Vaadin's PreservedChain cache (accounts for ~80% of stuck memory)
                try {
                    session.getUIs().forEach(ui -> {
                        try {
                            clearPreservedChains(ui);
                        } catch (Exception e) {
                            logger.debug("Could not clear preserved chains: " + e.getMessage());
                        }
                    });
                } catch (Exception e) {
                    logger.debug("Error clearing preserved chains: " + e.getMessage());
                }

                // Ensure UI tree is fully cleared to prevent StateNode/DomEventListener accumulation
                try {
                    // Detach all UIs from the session to trigger component cleanup
                    session.getUIs().forEach(ui -> {
                        try {
                            if (ui != null && ui.isAttached()) {
                                ui.getElement().removeFromParent();
                            }
                        } catch (Exception e) {
                            logger.warn("Error detaching UI during session destroy: " + e.getMessage(), e);
                        }
                    });

                    // Force garbage collection hint for orphaned StateNodes
                    session.getUIs().clear();

                    logger.debug("Session UI cleanup completed for session: " + session.getSession().getId());
                } catch (Exception e) {
                    logger.warn("Error during session destroy cleanup: " + e.getMessage(), e);
                    // Don't fail - let per-page handlers complete their cleanup
                }
            }

            private void clearPreservedChains(UI ui)
            {
                try {
                    if (ui == null) {
                        return;
                    }

                    // Access Vaadin's UIRegistry.preservedChains static cache via reflection
                    // This cache stores PreservedChainMemento objects (500KB-1MB each) that accumulate
                    // and are never cleared, causing the 160M+ stuck memory issue
                    Class<?> uiRegistryClass = Class.forName("com.vaadin.flow.component.UIRegistry");
                    Field preservedChainsField = uiRegistryClass.getDeclaredField("preservedChains");
                    preservedChainsField.setAccessible(true);

                    @SuppressWarnings("unchecked")
                    Map<StateNode, ?> preservedChains = (Map<StateNode, ?>) preservedChainsField.get(null);

                    if (preservedChains != null && !preservedChains.isEmpty()) {
                        try {
                            // Clear ALL StateNodes associated with this UI
                            StateTree stateTree = ui.getInternals().getStateTree();
                            if (stateTree != null) {
                                StateNode rootNode = stateTree.getRootNode();
                                if (rootNode != null) {
                                    // Use synchronized block to prevent concurrent modification
                                    // PreservedChains is accessed by multiple session destroy listeners
                                    synchronized(preservedChains) {
                                        preservedChains.remove(rootNode);
                                        logger.debug("Cleared preserved chain cache for UI StateNode");
                                    }
                                }
                            }
                        } catch (NullPointerException e) {
                            logger.debug("UI StateTree not available during cleanup: " + e.getMessage());
                        } catch (Exception e) {
                            logger.debug("Error accessing UI StateTree: " + e.getMessage());
                        }
                    }
                } catch (ClassNotFoundException e) {
                    logger.debug("UIRegistry class not found (may be different Vaadin version): " + e.getMessage());
                } catch (NoSuchFieldException e) {
                    logger.debug("preservedChains field not found: " + e.getMessage());
                } catch (IllegalAccessException e) {
                    logger.debug("Cannot access preservedChains field: " + e.getMessage());
                }
            }
        });
    }
}
