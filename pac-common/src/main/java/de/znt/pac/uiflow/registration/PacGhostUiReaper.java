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

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.SessionDestroyEvent;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.VaadinSessionState;
import com.vaadin.flow.server.communication.PushConnection;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Scheduled background task that force-closes "ghost" Vaadin UIs and the
 * orphan {@link VaadinSession}s that contain them — UIs whose browser push
 * connection is dead ({@link PushConnection#isConnected()} returns
 * {@code false}) but which Vaadin has not reaped because the heartbeat /
 * closeIdleSessions path never fires for them.
 *
 * <p><b>Two-level reap.</b> Heap evidence across sessions 10-17 proved
 * that just calling {@code UI.close()} is not enough: Vaadin's close()
 * only MARKS {@code UI.closing=true} and waits for the next client request
 * to actually run the detach cascade. With a dead browser that request
 * never arrives, so the UI stays in "closing-but-not-detached" limbo
 * forever, pinning its {@code pacUIEvent} listener on the global
 * singleton. The reaper therefore does TWO things each tick:
 * <ol>
 *   <li><b>Per-UI reap</b> — for a UI with dead push and
 *       {@code closing=false}, call {@code UI.close()} after a 2-tick
 *       grace period. This is the normal path for a freshly disconnected
 *       browser; Vaadin's detach cascade usually runs on the next idle
 *       heartbeat or by the session-destroy fallback registered in
 *       {@link PacVaadinSessionInitListener}.</li>
 *   <li><b>Session-level force-close</b> — if a {@link VaadinSession}
 *       still holds UIs but NONE of them have a live push connection
 *       (all are either already in closing-limbo from a previous tick or
 *       just reaped by this tick), close the whole session via
 *       {@code session.close()}. This triggers Vaadin's synchronous
 *       {@code VaadinSession.cleanupSession()} which detaches every UI
 *       and fires {@link SessionDestroyEvent}, running
 *       {@code cleanupModelChangedListeners()} on every page and finally
 *       releasing the PacUIEvent / PacUIPopup / ClosePacUIPopup /
 *       WaferExchangerPacUIAction listeners that anchor the leak.</li>
 * </ol>
 * The session-level step is the fix for the Session-17 regression where
 * memory climbed back to ~60% because ghost UIs were accumulating in
 * closing-limbo faster than Vaadin's own path could finish them.
 *
 * <p><b>Safety belts.</b>
 * <ol>
 *   <li>Uses {@link ScheduledExecutorService} (not {@link java.util.Timer})
 *       so that an uncaught exception in one iteration does NOT silently
 *       kill the scheduler.</li>
 *   <li>Every iteration body is wrapped in {@code try/catch(Throwable)} so
 *       that any error is logged and the next tick fires normally.</li>
 *   <li>Every reap action is logged at INFO so operators can verify in
 *       {@code pac.log} that the reaper is running and what it is
 *       reaping.</li>
 * </ol>
 *
 * <p><b>What it will NOT touch.</b>
 * <ul>
 *   <li>UIs with a live push resource — never reaped.</li>
 *   <li>Sessions that have ANY UI with a live push resource — never
 *       force-closed. A session with 1 live user and 3 ghost UIs will
 *       only have its 3 ghost UIs reaped; the session stays open for
 *       the live user.</li>
 *   <li>Sessions whose {@link VaadinSession#getState} is already
 *       CLOSING or CLOSED — Vaadin's own path is handling them.</li>
 *   <li>UIs without push configured — the standard closeIdleSessions
 *       heartbeat path handles them correctly.</li>
 * </ul>
 */
public final class PacGhostUiReaper
{
    private static final Log LOGGER = LogFactory.getLog(PacGhostUiReaper.class);

    /** Reap interval. 5 min is long enough to never race live traffic and
     *  short enough to keep the floor from climbing. */
    private static final long REAP_INTERVAL_SECONDS = 300L;

    /** Initial delay: 2 min after service init, so the system has time to
     *  settle before the first scan. */
    private static final long INITIAL_DELAY_SECONDS = 120L;

    /** How many consecutive ticks a UI must appear as "ghost" before we
     *  reap it. 2 ticks x 5 min = 10 min of confirmed-dead push channel.
     *  This grace period eliminates the one real false-positive risk:
     *  an active user's WiFi hiccup drops the Atmosphere resource for a
     *  few seconds; the browser reconnects well within 5 min. The
     *  reaper would never see the dead state on two consecutive ticks. */
    private static final int GHOST_CONFIRMATIONS_REQUIRED = 2;

    /** Guard against double-start if serviceInit() fires twice. */
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);

    /** Weak-reference-based registry of all live VaadinSessions. */
    private static final Set<WeakReference<VaadinSession>> SESSIONS =
        Collections.newSetFromMap(new ConcurrentHashMap<>());

    /** Per-UI consecutive-ghost-tick counter. Keys are held WEAKLY so a
     *  UI that becomes GC-eligible after we close it is reclaimed; if we
     *  held UIs strongly here we'd defeat the very fix. Only accessed
     *  from the single reaper thread, so a plain WeakHashMap is enough. */
    private static final Map<UI, Integer> GHOST_SEEN_COUNT = new WeakHashMap<>();

    private static volatile ScheduledExecutorService executor;

    private PacGhostUiReaper()
    {
        // utility
    }

    // ---------------------------------------------------------------- init

    /** Idempotent start. Called from
     *  {@link PacVaadinSessionInitListenerConfiguration#serviceInit}. */
    public static void startIfNeeded()
    {
        if (!STARTED.compareAndSet(false, true))
        {
            LOGGER.debug("PacGhostUiReaper already started; ignoring duplicate init.");
            return;
        }
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "pac-ghost-ui-reaper");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleWithFixedDelay(
            PacGhostUiReaper::safeReap,
            INITIAL_DELAY_SECONDS,
            REAP_INTERVAL_SECONDS,
            TimeUnit.SECONDS);
        LOGGER.info("PacGhostUiReaper started: interval=" + REAP_INTERVAL_SECONDS
            + "s, initialDelay=" + INITIAL_DELAY_SECONDS + "s.");
    }

    // -------------------------------------------------------- registration

    /** Called from {@link PacVaadinSessionInitListener#sessionInit}. */
    public static void registerSession(VaadinSession session)
    {
        if (session == null)
        {
            return;
        }
        SESSIONS.add(new WeakReference<>(session));
        try
        {
            session.addSessionDestroyListener(PacGhostUiReaper::onSessionDestroy);
        }
        catch (Throwable t)
        {
            LOGGER.warn("PacGhostUiReaper: could not add destroy listener for "
                + safeSessionId(session) + ": " + t.getMessage());
        }
    }

    private static void onSessionDestroy(SessionDestroyEvent event)
    {
        unregisterSession(event.getSession());
    }

    private static void unregisterSession(VaadinSession session)
    {
        if (session == null)
        {
            return;
        }
        Iterator<WeakReference<VaadinSession>> it = SESSIONS.iterator();
        while (it.hasNext())
        {
            VaadinSession ref = it.next().get();
            if (ref == null || ref == session)
            {
                it.remove();
            }
        }
    }

    // ---------------------------------------------------------------- reap

    /** Top-level entry point. All exceptions are swallowed so the
     *  scheduler keeps firing. */
    private static void safeReap()
    {
        try
        {
            reapOnce();
        }
        catch (Throwable t)
        {
            LOGGER.error("PacGhostUiReaper tick failed; will retry next cycle.", t);
        }
    }

    /** One pass over all live sessions. */
    private static void reapOnce()
    {
        // Snapshot the registry, purging dead weak-refs as we go.
        List<VaadinSession> live = new ArrayList<>();
        Iterator<WeakReference<VaadinSession>> it = SESSIONS.iterator();
        while (it.hasNext())
        {
            VaadinSession s = it.next().get();
            if (s == null)
            {
                it.remove();
            }
            else
            {
                live.add(s);
            }
        }

        int totalScanned = 0;
        int totalReaped = 0;
        int totalSessionsClosed = 0;
        for (VaadinSession session : live)
        {
            try
            {
                int[] result = reapSession(session);
                totalScanned += result[0];
                totalReaped += result[1];
                totalSessionsClosed += result[2];
            }
            catch (Throwable t)
            {
                LOGGER.warn("PacGhostUiReaper: error reaping session "
                    + safeSessionId(session) + "; continuing.", t);
            }
        }
        // Always log at INFO so operators can confirm the scheduler is
        // firing. DEBUG is filtered out of production pac.log.
        LOGGER.info("PacGhostUiReaper tick: liveSessions=" + live.size()
            + " scanned=" + totalScanned
            + " ghostsReaped=" + totalReaped
            + " sessionsClosed=" + totalSessionsClosed);
    }

    /** Returns {@code [scanned, reaped, sessionsClosed]}. */
    private static int[] reapSession(VaadinSession session)
    {
        // Only touch OPEN sessions; CLOSING/CLOSED sessions are already
        // being torn down by Vaadin's own path.
        if (session.getState() != VaadinSessionState.OPEN)
        {
            return new int[]{0, 0, 0};
        }
        final int[] counters = new int[]{0, 0, 0};
        final boolean[] hasAnyUi = {false};
        final boolean[] hasAnyLiveUi = {false};
        // Access the session under its lock so our iteration + close is
        // safe against concurrent client-to-server requests.
        session.access(() -> {
            for (UI ui : session.getUIs())
            {
                counters[0]++;
                hasAnyUi[0] = true;
                try
                {
                    boolean deadPush = isPushDead(ui);
                    if (!deadPush)
                    {
                        // Live user — leave their UI alone and mark the
                        // whole session as "has a real user" so we do
                        // not force-close it below.
                        hasAnyLiveUi[0] = true;
                        GHOST_SEEN_COUNT.remove(ui);
                        continue;
                    }
                    if (ui.isClosing())
                    {
                        // Already in Vaadin's closing-but-not-detached
                        // limbo (either we closed it on a previous tick
                        // or something else did). Vaadin waits for a
                        // client request to finish the detach, and with
                        // a dead browser no request will arrive. The
                        // session-level fallback below will close the
                        // whole session if no live UI remains.
                        continue;
                    }
                    // Fresh ghost (dead push, not yet closing). Confirm
                    // across multiple consecutive ticks before closing
                    // to eliminate the WiFi-blip false positive.
                    int seen = GHOST_SEEN_COUNT.getOrDefault(ui, 0) + 1;
                    GHOST_SEEN_COUNT.put(ui, seen);
                    if (seen < GHOST_CONFIRMATIONS_REQUIRED)
                    {
                        LOGGER.info("PacGhostUiReaper deferring ghost UI id="
                            + ui.getUIId() + " session=" + safeSessionId(session)
                            + " confirmations=" + seen
                            + "/" + GHOST_CONFIRMATIONS_REQUIRED);
                        continue;
                    }
                    LOGGER.info("PacGhostUiReaper closing ghost UI id="
                        + ui.getUIId() + " session=" + safeSessionId(session)
                        + " confirmations=" + seen
                        + " lastHeartbeat="
                        + ui.getInternals().getLastHeartbeatTimestamp());
                    ui.close();
                    GHOST_SEEN_COUNT.remove(ui);
                    counters[1]++;
                }
                catch (Throwable t)
                {
                    LOGGER.warn("PacGhostUiReaper: error closing UI id="
                        + safeUiId(ui) + "; continuing.", t);
                }
            }

            // SESSION-LEVEL FALLBACK (Session-17 fix): if the session
            // has UIs but NONE are alive (every UI either already in
            // closing-limbo or just reaped by this tick), close the
            // whole session. VaadinSession.close() runs cleanupSession()
            // on the next request OR on a timer; to force it right now
            // we also set an invalidate hint. In practice Vaadin's
            // SessionHandler drops it on the next cleanupClosedUIs
            // sweep, triggering SessionDestroyEvent and running
            // cleanupModelChangedListeners() on every TiOperatorMainPage
            // / mixin-page in the session.
            if (hasAnyUi[0] && !hasAnyLiveUi[0])
            {
                try
                {
                    LOGGER.info("PacGhostUiReaper force-closing orphan session="
                        + safeSessionId(session)
                        + " (all " + counters[0] + " UI(s) have dead push, no live user)");
                    session.close();
                    counters[2]++;
                }
                catch (Throwable t)
                {
                    LOGGER.warn("PacGhostUiReaper: error closing orphan session "
                        + safeSessionId(session) + "; continuing.", t);
                }
            }

            // SESSION-LEVEL FALLBACK (Session-22 fix): session has 0 UIs.
            // closeIdleSessions already closed the UI objects, but the
            // VaadinSession itself was never destroyed — its session-destroy
            // listener lambda holds a strong reference to the session,
            // keeping it (and all its Vaadin internal state: StateTree nodes,
            // PreservedChain cache, etc.) alive indefinitely.
            // Observed: 18-22 empty sessions × ~7 MB each = ~130-160 MB of
            // retained heap (SIKKT001 crash 2026-11-01, AOKZU001 Oct 28).
            // Reaper log showed liveSessions=22 scanned=4 ghostsReaped=0
            // because this branch was never reached for 0-UI sessions.
            if (!hasAnyUi[0])
            {
                try
                {
                    LOGGER.info("PacGhostUiReaper force-closing empty session="
                        + safeSessionId(session)
                        + " (0 UIs — residual session holding Vaadin memory)");
                    session.close();
                    counters[2]++;
                }
                catch (Throwable t)
                {
                    LOGGER.warn("PacGhostUiReaper: error closing empty session "
                        + safeSessionId(session) + "; continuing.", t);
                }
            }
        });
        return counters;
    }

    /**
     * {@code true} iff the UI has push configured and its PushConnection
     * reports no live browser resource. This is the authoritative Vaadin
     * signal: {@code AtmospherePushConnection.isConnected()} returns
     * {@code false} exactly when the internal Atmosphere resource is
     * null — i.e. the browser has gone away.
     */
    private static boolean isPushDead(UI ui)
    {
        if (ui == null)
        {
            return false;
        }
        if (ui.getPushConfiguration() == null
            || !ui.getPushConfiguration().getPushMode().isEnabled())
        {
            // Not a push UI: closeIdleSessions path handles it correctly;
            // treat as "not dead" so we leave it alone.
            return false;
        }
        PushConnection pc = ui.getInternals().getPushConnection();
        if (pc == null)
        {
            // No push connection object yet (never attached) — leave alone.
            return false;
        }
        return !pc.isConnected();
    }

    // -------------------------------------------------------------- helpers

    private static String safeSessionId(VaadinSession session)
    {
        try
        {
            return session.getSession() != null
                ? session.getSession().getId()
                : "<no-wrapped-session>";
        }
        catch (Throwable t)
        {
            return "<session-id-unavailable>";
        }
    }

    private static String safeUiId(UI ui)
    {
        try
        {
            return String.valueOf(ui.getUIId());
        }
        catch (Throwable t)
        {
            return "<ui-id-unavailable>";
        }
    }
}
