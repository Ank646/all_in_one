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

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

/**
 * Registers {@link PacVaadinSessionInitListener} and starts the
 * {@link PacGhostUiReaper} on Vaadin service initialization.
 *
 * <p><b>Discovery.</b> This class is registered via the Java ServiceLoader
 * (SPI) descriptor at:
 * <pre>
 *   META-INF/services/com.vaadin.flow.server.VaadinServiceInitListener
 * </pre>
 * Vaadin's {@code VaadinService} scans every JAR on the classpath for that
 * file and instantiates the listed classes using the public no-arg
 * constructor. SPI works equally well under plain Spring, Spring Boot and
 * stand-alone deployments — PAC-OM uses plain Spring (XML contexts), so
 * the previous {@code @AutoConfiguration} / {@code @Bean} wiring was
 * silently ignored and {@link #serviceInit} never ran.
 *
 * <p>This init path is critical because it is the ONLY place where the
 * server:
 * <ul>
 *   <li>Attaches our per-session {@link PacVaadinSessionInitListener} that
 *       hooks session destroy and configures the servlet-session idle
 *       timeout.</li>
 *   <li>Starts the scheduled {@link PacGhostUiReaper} that force-closes
 *       Vaadin UIs whose browser push channel is dead — the only reliable
 *       way to break the global-singleton listener leak traced in heap
 *       sessions 10-15.</li>
 * </ul>
 */
public class PacVaadinSessionInitListenerConfiguration implements VaadinServiceInitListener
{
    private static final Log LOGGER =
        LogFactory.getLog(PacVaadinSessionInitListenerConfiguration.class);

    /** Public no-arg constructor required by Java ServiceLoader. */
    public PacVaadinSessionInitListenerConfiguration()
    {
    }

    @Override
    public void serviceInit(ServiceInitEvent event)
    {
        LOGGER.info("PacVaadinSessionInitListenerConfiguration.serviceInit():"
            + " registering session init listener and starting ghost-UI reaper.");
        event.getSource().addSessionInitListener(new PacVaadinSessionInitListener());
        // Start the scheduled ghost-UI reaper. See PacGhostUiReaper javadoc:
        // Vaadin's onDetach() does not fire for UIs whose browser push
        // channel died silently, so listeners on the global PacUIEvent
        // singleton accumulate forever. The reaper force-closes those UIs
        // on a 5-min cadence, which triggers detach + listener cleanup.
        PacGhostUiReaper.startIfNeeded();
    }
}
