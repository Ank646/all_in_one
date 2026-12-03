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

package de.znt.pac.uiflow.components.job;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEvent;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;

public class TiJobListChangeEvent
    extends ComponentEvent<Component>
{

    private static final long serialVersionUID = 1L;

    public enum Type
    {
        DELETE_BUTTON,
        CLICKED,
        REMOVED,
        ADDED
    }

    private final TiProcessJob          _job;
    private final TiContainer           _container;
    private       EquipmentPortResource _portResource;

    private final TiJobListChangeEvent.Type type;

    public TiJobListChangeEvent(TiJobListItemComponent item, boolean fromClient, TiProcessJob job, Type type)
    {
        super(item, fromClient);
        this._job = job;
        this.type = type;
        this._container = null;
        _portResource = item.getPortResource();
    }

    public TiJobListChangeEvent(TiJobListComponent jobList, boolean fromClient, TiProcessJob job, Type type)
    {
        super(jobList, fromClient);
        this._job = job;
        this.type = type;
        this._container = null;
    }

    public TiJobListChangeEvent(FlexBoxLayout jobList, boolean fromClient, TiProcessJob job, TiContainer container, Type type)
    {
        super(jobList, fromClient);
        this._job = job;
        this.type = type;
        this._container = container;
    }

    /**
     * @return ProcessJob
     */
    public TiProcessJob getJob()
    {
        return _job;
    }

    /**
     * @return JobListChangeEvent.Type
     */
    public Type getType()
    {
        return type;
    }

    /**
     * @return Container
     */
    public TiContainer getContainer()
    {
        return _container;
    }

    public EquipmentPortResource getPortResource()
    {
        return _portResource;
    }

}
