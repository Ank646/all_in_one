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
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.dependency.CssImport;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.DomainObjectManagerImpl;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.observer.DomainObjectEventType;
import de.znt.pac.domainobject.observer.DomainObjectManagerChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectManagerEventListener;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.session.PacUI;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.util.TiUtils;
import de.znt.util.data.event.WeakEventListenerList;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@CssImport(value = "./styles/components/job-list.css")
public class TiPortListComponent
    extends TiJobListComponent
{
    private static final String I18N_LABEL_JOB_LIST = "ListComponent.Label.PortList";

    private PortChangeListener portChangeListener;

    private FlexBoxLayout portListItemLayout;

    public TiPortListComponent(ArrayList<TiProcessJob> jobs, DomainObjectManager domainObjectManager)
    {
        super(jobs, domainObjectManager);
    }

    @Override
    public void initJobComponents(ArrayList<TiProcessJob> jobs, DomainObjectManager domainObjectManager)
    {
        if (portListItemLayout != null)
        {
            remove(portListItemLayout);
        }
        getItems().clear();
        portListItemLayout = new FlexBoxLayout();
        portListItemLayout.setFlexDirection(FlexDirection.COLUMN);
        portListItemLayout.setMargin(Top.L);

        Equipment equipment = getDeoManager().getGlobalBindingParameter(Equipment.class);
        for (EquipmentPortResource portResource : equipment.getPortResources())
        {
            TiProcessJob job = getProcessJob(jobs, portResource);
            TiPortListItemComponent item = new TiPortListItemComponent(portResource, job);
            item.addClickListener(e -> {
                List<TiProcessJob> allJobs = getDomainObjectManager().getAll(TiProcessJob.TYPE);
                TiProcessJob existingJob = getProcessJob(allJobs, portResource);
                TiContainer selectedContainer = item.getSelectedContainer();
                if (selectedContainer != null)
                {
                    fireEvent(new TiJobListChangeEvent(this, true, existingJob, selectedContainer, TiJobListChangeEvent.Type.CLICKED));
                }
                else
                {
                    fireEvent(new TiJobListChangeEvent(item, true, existingJob, TiJobListChangeEvent.Type.CLICKED));
                }
            });
            item.getDeleteButton().addClickListener(e -> {
                List<TiProcessJob> allJobs2 = getDomainObjectManager().getAll(TiProcessJob.TYPE);
                TiProcessJob existingJob2 = getProcessJob(allJobs2, portResource);
                fireEvent(new TiJobListChangeEvent(item, true, existingJob2, TiJobListChangeEvent.Type.DELETE_BUTTON));
            });
            addComponent(item);
            getItems().add(item);
            addDomainObjectListener(portResource.getId(), domainObjectManager);
        }
        add(portListItemLayout);
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        if (portChangeListener != null)
        {
            getDomainObjectManager().removeListener(portChangeListener);
        }
    }
    protected void addDomainObjectListener(String portResourceId, DomainObjectManager domainObjectManager)
    {
        WeakEventListenerList<DomainObjectManagerChangedEvent> eventListenerList = ((DomainObjectManagerImpl) domainObjectManager).getEventListenerList();
        try
        {
            Field field = WeakEventListenerList.class.getDeclaredField("_listeners");
            field.setAccessible(true);

            List _listeners = (List) field.get(eventListenerList);
            AtomicInteger portChangeListenerCount = new AtomicInteger();
            _listeners.forEach(listener -> {
                Object object = ((WeakReference<?>) listener).get();
                if (object instanceof PortChangeListener)
                {
                    portChangeListenerCount.getAndIncrement();
                    String id = ((PortChangeListener) object).getId();
                    if (id.equals(portResourceId))
                    {
                        portChangeListener = (PortChangeListener) object;
                    }
                }
            });
            if (portChangeListener != null)
            {
                domainObjectManager.removeListener(portChangeListener);
            }

            portChangeListener = new PortChangeListener();
            portChangeListener.setId(portResourceId);
            domainObjectManager.addListener(portChangeListener);
        }
        catch (IllegalAccessException e)
        {
            throw new RuntimeException(e);
        }
        catch (NoSuchFieldException e)
        {
            throw new RuntimeException(e);
        }
    }

    private TiProcessJob getProcessJob(List<TiProcessJob> jobs, EquipmentPortResource portResource)
    {
        AtomicReference<TiProcessJob> existingProcessJob = new AtomicReference<>();
        jobs.iterator().forEachRemaining(processJob -> {
            String currentContainerId = portResource.getCurrentContainerId();
            boolean isContainerExist = processJob.getContainers().stream().anyMatch(container -> {
                boolean foundContainer = container.getId().equals(currentContainerId);
                return foundContainer;
            });
            if (isContainerExist)
            {
                existingProcessJob.set(processJob);
            }
        });

        return existingProcessJob.get();
    }

    @Override
    public void addHeader()
    {
        add(UIUtils.createH3NativeLabel(PacAllI18n.localize(getClass(), I18N_LABEL_JOB_LIST)));
    }

    @Override
    public void addComponent(TiJobListItemComponent item)
    {
        portListItemLayout.add(item);
    }

    /**
     * Change listener whenever a Job gets added or removed
     */
    class PortChangeListener
        implements DomainObjectManagerEventListener
    {

        String id;

        public void setId(String id)
        {
            this.id = id;
        }

        public String getId()
        {
            return this.id;
        }

        @Override
        public void handle(DomainObjectManagerChangedEvent event)
        {
            if (event.getDomainObjectType().equals(TiProcessJob.TYPE))
            {
                DomainObjectEventType eventType = event.getEventType();
                TiProcessJob job = (TiProcessJob) event.getDomainObject();
                EquipmentPortResource portResource = TiUtils.findPort(getDeoManager(), job);

                if (event.getEventType() == DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_ADDED)
                {
                    PacUI.access(TiPortListComponent.this, () -> {
                        int portIndex = TiUtils.findPortIndex(getDeoManager(), portResource);
                        if (portIndex != -1)
                        {
                            Component existingObject = portListItemLayout.getComponentAt(portIndex);
                            fireEvent(new TiJobListChangeEvent((TiJobListItemComponent) existingObject, true, job, TiJobListChangeEvent.Type.ADDED));

                            portResource.notifyListeners();
                        }
                    });
                }
                else if (event.getEventType() == DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_REMOVED)
                {
                    PacUI.access(TiPortListComponent.this, () -> {
                        int portIndex = TiUtils.findPortIndex(getDeoManager(), portResource);
                        if (portIndex != -1)
                        {
                            Component existingObject = portListItemLayout.getComponentAt(portIndex);
                            String containerId = portResource.getCurrentContainerId();
                            if (containerId.equals(job.getId()))
                            {
                                fireEvent(new TiJobListChangeEvent((TiJobListItemComponent) existingObject, true, job, TiJobListChangeEvent.Type.REMOVED));

                                DomainObjects.access(() -> {
                                    portResource.setCurrentContainerId(""); //clear port
                                    portResource.setCurrentCarrierId("");
                                    portResource.notifyListeners();
                                });
                            }
                        }
                    });
                }
            }
        }
    }

    //    private TiPortListItemComponent getItemForJob(TiProcessJob job)
    //    {
    //        for (TiJobListItemComponent item : getItems())
    //        {
    //            TiProcessJob processJob = item.getJob();
    //            if (processJob != null && processJob.equals(job))
    //            {
    //                return (TiPortListItemComponent) item;
    //            }
    //        }
    //        return null;
    //    }
}
