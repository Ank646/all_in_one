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

package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectState;

public class TiContainerState
    extends DomainObjectState
{
    public static final TiContainerState INIT        = new TiContainerState("Init");
    public static final TiContainerState MOVED_IN    = new TiContainerState("Moved In");
    public static final TiContainerState TRACKED_IN  = new TiContainerState("Tracked In");
    public static final TiContainerState TRACKED_OUT = new TiContainerState("Tracked Out");
    public static final TiContainerState MOVED_OUT   = new TiContainerState("Moved Out");
    public static final TiContainerState ABORTED     = new TiContainerState("Aborted");
    public static final TiContainerState PROCESSING  = new TiContainerState("Processing");
    public static final TiContainerState COMPLETED   = new TiContainerState("Completed");
    public static final TiContainerState ONHOLD      = new TiContainerState("Hold");
    public static final TiContainerState ERROR       = new TiContainerState("Error");
    public static final TiContainerState START_READY = new TiContainerState("Start Ready");
    public static final TiContainerState TRACK_OUT   = new TiContainerState("Track Out");
    public static final TiContainerState REMOVED     = new TiContainerState("Removed");

    /**
     * Constructor to create container state
     *
     * @param state of container
     */
    public TiContainerState(String state)
    {
        super(state);
    }

    public static TiContainerState valueOf(String state)
    {
        return new TiContainerState(state);
    }
}
