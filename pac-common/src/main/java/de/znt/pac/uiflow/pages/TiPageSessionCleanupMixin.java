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

package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.shared.Registration;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

/**
 * Mixin interface for TiPage components requiring session cleanup.
 * Automatically registers destroy listeners and coordinates per-page resource cleanup.
 */
public interface TiPageSessionCleanupMixin {

    Log LOGGER = LogFactory.getLog(TiPageSessionCleanupMixin.class);

    /**
     * Register session cleanup listener for this page.
     * Call from onAttach() to ensure cleanup on session destroy.
     */
    default void registerSessionCleanup(AttachEvent attachEvent, Component component) {
        try {
            VaadinSession session = attachEvent.getUI().getSession();
            final Registration[] holder = new Registration[1];
            holder[0] = session.addSessionDestroyListener(e -> {
                if (e.getSession() == session) {
                    try {
                        if (component instanceof TiPageSessionCleanupMixin) {
                            ((TiPageSessionCleanupMixin) component).cleanupPageResources();
                        }
                        LOGGER.debug("Session cleanup completed for: " + component.getClass().getSimpleName());
                    } catch (Exception ex) {
                        LOGGER.warn("Error during page cleanup for " + component.getClass().getSimpleName() + ": " + ex.getMessage(), ex);
                    } finally {
                        if (holder[0] != null) {
                            holder[0].remove();
                            holder[0] = null;
                        }
                    }
                }
            });
            // CRITICAL: Also remove the listener on component detach. Without
            // this, every onAttach adds a new session-destroy listener whose
            // lambda captures `component`, so detached pages are retained in
            // VaadinSession.destroyListeners until the session itself dies.
            // Each navigation leaked one page per attach cycle.
            component.addDetachListener(detachEvent -> {
                if (holder[0] != null) {
                    holder[0].remove();
                    holder[0] = null;
                }
            });
        } catch (Exception ex) {
            LOGGER.warn("Failed to register session cleanup for: " + component.getClass().getSimpleName() + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Override to perform page-specific resource cleanup.
     * Called when session is destroyed.
     * Default implementation does nothing (for pages without special resources).
     */
    default void cleanupPageResources() {
        // Override in implementing pages for specific cleanup
    }
}
