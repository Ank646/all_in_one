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

import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.shared.Registration;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.uiflow.DiscreteMfgUIModelProvider;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.observer.DomainObjectManagerChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectManagerEventListener;
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.binding.DomainObjectBinder;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.session.PacUI;
import de.znt.pac.uiflow.session.PacVaadinSession;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.css.Overflow;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.uiflow.util.size.Uniform;

import javax.security.auth.Subject;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@CssImport(value = "./styles/components/job-list.css")
public class TiJobListComponent
    extends FlexBoxLayout
    implements DiscreteMfgUIModelProvider
{
    private static final String I18N_OPERATOR_ID    = "ListComponent.OperatorId";
    private static final String I18N_INPUT_LOT_ID   = "ListComponent.InputLotId";
    private static final String I18N_CREATE_JOB     = "ListComponent.CreateJob";
    private static final String I18N_LABEL_JOB_LIST = "ListComponent.Label.LotList";

    private       FlexBoxLayout                jobListItemLayout;
    private       TextField                    operatorId;
    private       TextField                    inputLotId;
    private       Button                       createJob;
    private final JobChangeListener            changeListener = new JobChangeListener();
    private       List<TiJobListItemComponent> items          = new ArrayList<>();
    private       ShortcutRegistration         registration;

    private DomainObjectManager         domainObjectManager;
    private DomainObjectBinder<Equipment> binder;

    private static final String CLASS_NAME = "job-list";

    public TiJobListComponent(ArrayList<TiProcessJob> jobs, DomainObjectManager domainObjectManager)
    {
        setClassName(CLASS_NAME);
        addHeader();
        initComponents();
        this.domainObjectManager = domainObjectManager;
        initJobComponents(jobs, domainObjectManager);

        setOverflow(Overflow.AUTO);
        setWidth("20%");
        setBackgroundColor("var(--lumo-contrast-5pct)");
        setFlexDirection(FlexDirection.COLUMN);
        setPadding(Uniform.RESPONSIVE_M);
    }

    @Override
    public DomainObjectManager getDomainObjectManager()
    {
        return domainObjectManager;
    }

    public void addHeader()
    {
        add(UIUtils.createH3NativeLabel(PacAllI18n.localize(getClass(), I18N_LABEL_JOB_LIST)));
    }

    /**
     * Adds JobListItems for all ProcessJobs
     */
    public void initJobComponents(ArrayList<TiProcessJob> jobs, DomainObjectManager domainObjectManager)
    {
        jobListItemLayout = new FlexBoxLayout();
        jobListItemLayout.setFlexDirection(FlexDirection.COLUMN);
        jobListItemLayout.setMargin(Top.L);
        jobs.sort(Comparator.comparing(e -> e.getDOStateTime(e.getDOState())));
        Collections.reverse(jobs);
        for (TiProcessJob job : jobs)
        {
            TiJobListItemComponent item = new TiJobListItemComponent(job);
            item.addClickListener(e -> {
                if (item.getSelectedContainer() != null)
                {
                    fireEvent(new TiJobListChangeEvent(this, true, job, item.getSelectedContainer(), TiJobListChangeEvent.Type.CLICKED));
                }
                else
                {
                    fireEvent(new TiJobListChangeEvent(this, true, job, TiJobListChangeEvent.Type.CLICKED));
                }
            });
            item.getDeleteButton().addClickListener(e -> fireEvent(new TiJobListChangeEvent(this, true, job, TiJobListChangeEvent.Type.DELETE_BUTTON)));
            jobListItemLayout.add(item);
            items.add(item);
        }
        addDomainObjectListener(domainObjectManager);
        add(jobListItemLayout);
    }

    protected void addDomainObjectListener(DomainObjectManager domainObjectManager)
    {
        domainObjectManager.addListener(changeListener);
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);

        // CRITICAL FIX: Remove all child components BEFORE removing domain object listener
        // This breaks lambda-capture reference chains that keep TiJobListComponent alive.
        // Lambda click listeners in TiJobListItemComponent capture 'this' (TiJobListComponent),
        // preventing garbage collection of the parent page when the component detaches.
        // By calling removeAll() first, we trigger onDetach() on all child components,
        // which fires DetachEvent and allows Vaadin to clean up internal references.
        if (jobListItemLayout != null)
        {
            try {
                jobListItemLayout.removeAll();
            } catch (Exception e) {
                // Log but don't fail - let normal cleanup continue
            }
        }

        if (binder != null)
        {
            binder.setBean(null);
        }
        if (domainObjectManager != null)
        {
            domainObjectManager.removeListener(changeListener);
        }
    }

    /**
     * Listener for JobSelectionEvent. Contains a ProcessJob
     *
     * @param listener ComponentEventListener<JobSelectionEvent>
     * @return Registration
     */
    public Registration addSelectionListener(ComponentEventListener<TiJobListChangeEvent> listener)
    {
        return addListener(TiJobListChangeEvent.class, listener);
    }

    /**
     * Initializes InputField and CreateButton
     */
    private void initComponents()
    {
        Equipment equipment = getDeoManager().getGlobalBindingParameter(Equipment.class);
        binder = new DomainObjectBinder<>(equipment, this);

        operatorId = new TextField();
        operatorId.setClearButtonVisible(true);
        operatorId.setPlaceholder(PacAllI18n.localize(getClass(), I18N_OPERATOR_ID));
        operatorId.setWidth("100%");

        binder.forField(operatorId).bind(source -> {
            TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(source);
            Subject subject = PacVaadinSession.getCurrent().getUiManagerSession().getSubject();
            if (subject != null)
            {
                for (Principal principal : subject.getPrincipals())
                {
                    String loginId = principal.getName();
                    if (loginId != null && loginId.length() > 0)
                    {
                        DomainObjects.access(() -> {
                            tiEquipmentWrapper.setOperatorId(loginId);
                        });
                    }
                    break;
                }
            }
            String operatorId = tiEquipmentWrapper.getOperatorId();
            return operatorId;
        }, (equipmentObj, fieldValue) -> {
            DomainObjects.access(() -> {
                TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipmentObj);
                tiEquipmentWrapper.setOperatorId(fieldValue);
            });
        });

        createJob = UIUtils.createPrimaryButton(PacAllI18n.localize(getClass(), I18N_CREATE_JOB), VaadinIcon.PLUS);
        createJob.setWidth("50%");
        inputLotId = new TextField();
        inputLotId.setClearButtonVisible(true);
        inputLotId.setPlaceholder(PacAllI18n.localize(getClass(), I18N_INPUT_LOT_ID));
        inputLotId.setWidth("48%");
        inputLotId.addFocusListener(e -> {
            if (registration != null)
            {
                registration.remove();
            }

            registration = createJob.addClickShortcut(Key.ENTER);
        });
        inputLotId.addBlurListener(e -> {
            if (registration != null)
            {
                registration.remove();
            }
        });

        FlexBoxLayout createJobLayout = new FlexBoxLayout(operatorId, inputLotId, createJob);
        createJobLayout.setJustifyContentMode(JustifyContentMode.BETWEEN);
        createJobLayout.setFlexWrap(FlexWrap.WRAP);
        createJobLayout.setMargin(Top.L);
        add(createJobLayout);
    }

    /**
     * Change listener whenever a Job gets added or removed
     */
    class JobChangeListener
        implements DomainObjectManagerEventListener
    {
        @Override
        public void handle(DomainObjectManagerChangedEvent event)
        {
            if (event.getDomainObjectType().equals(TiProcessJob.TYPE))
            {
                TiProcessJob job = (TiProcessJob) event.getDomainObject();
                if (event.getEventType() == DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_ADDED)
                {
                    TiJobListItemComponent item = new TiJobListItemComponent((TiProcessJob) event.getDomainObject());
                    //                    item.addClickListener(e -> fireEvent(new TiJobListChangeEvent(TiJobListComponent.this, true, job, TiJobListChangeEvent.Type.CLICKED)));
                    item.addClickListener(e -> {
                        if (item.getSelectedContainer() != null)
                        {
                            fireEvent(new TiJobListChangeEvent(TiJobListComponent.this, true, job, item.getSelectedContainer(), TiJobListChangeEvent.Type.CLICKED));
                        }
                        else
                        {
                            fireEvent(new TiJobListChangeEvent(TiJobListComponent.this, true, job, TiJobListChangeEvent.Type.CLICKED));
                        }
                    });
                    item.getDeleteButton().addClickListener(e -> fireEvent(new TiJobListChangeEvent(TiJobListComponent.this, true, job, TiJobListChangeEvent.Type.DELETE_BUTTON)));
                    PacUI.access(TiJobListComponent.this, () -> {
                        jobListItemLayout.addComponentAtIndex(0, item);
                        items.add(0, item);
                        fireEvent(new TiJobListChangeEvent(TiJobListComponent.this, true, job, TiJobListChangeEvent.Type.ADDED));
                    });
                }
                else if (event.getEventType() == DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_REMOVED)
                {
                    TiJobListItemComponent item = getItemForJob(job);
                    if (item != null)
                    {
                        PacUI.access(TiJobListComponent.this, () -> {
                            jobListItemLayout.remove(item);
                            items.remove(item);
                            //                            fireEvent(new TiJobListChangeEvent(TiJobListComponent.this, true, job, TiJobListChangeEvent.Type.REMOVED));
                            fireEvent(new TiJobListChangeEvent(item, true, job, TiJobListChangeEvent.Type.REMOVED));
                        });
                    }
                    else
                    {
                        items.forEach(itm -> {
                            if (itm.getJob() == null && itm instanceof TiJobListItemComponent)
                            {
                                PacUI.access(TiJobListComponent.this, () -> {
                                    jobListItemLayout.remove(itm);
                                    items.remove(itm);
                                    //                            fireEvent(new TiJobListChangeEvent(TiJobListComponent.this, true, job, TiJobListChangeEvent.Type.REMOVED));
                                    fireEvent(new TiJobListChangeEvent(itm, true, job, TiJobListChangeEvent.Type.REMOVED));
                                });
                            }
                        });
                        if (items.isEmpty())
                        {
                            PacUI.access(TiJobListComponent.this, () -> {
                                for (TiJobListItemComponent itm : items)
                                {
                                    jobListItemLayout.remove(itm);
                                    items.remove(itm);

                                    fireEvent(new TiJobListChangeEvent(itm, true, job, TiJobListChangeEvent.Type.REMOVED));
                                }
                            });
                        }
                    }
                }
            }
        }
    }

    /**
     * Retrieve Item component for Job
     *
     * @param job the processJob
     * @return JobListItemComponent
     */
    private TiJobListItemComponent getItemForJob(TiProcessJob job)
    {
        for (TiJobListItemComponent item : items)
        {
            TiProcessJob processJob = item.getJob();
            if (processJob != null && processJob.getId().equals(job.getId()))
            {
                return item;
            }
        }
        return null;
    }

    /**
     * @return createJob
     */
    public Button getCreateJob()
    {
        return createJob;
    }

    /**
     * @return inputLotId
     */
    public TextField getInputLotId()
    {
        return inputLotId;
    }

    /**
     * Get operator ID, this operator ID should be fill in by external system,
     * if external system failed to publish the operator assignment,
     * operator is required to manual fill in
     *
     * @return operator id field
     */
    public TextField getOperatorId()
    {
        return operatorId;
    }

    /**
     * @return items
     */
    public List<TiJobListItemComponent> getItems()
    {
        return items;
    }

    /**
     * Add list item
     *
     * @param item the item to be added
     */
    public void addComponent(TiJobListItemComponent item)
    {
        jobListItemLayout.add(item);
    }

    public void deselectAllChildLots()
    {
        for (TiJobListItemComponent item : getItems())
        {
            item.deselectAllContainers();
        }
    }

    public TiJobListItemComponent getItemByPortID(Integer index)
    {
        for (TiJobListItemComponent item : items)
        {
            if (item.getPortResource().getPtn() == index)
            {
                return item;
            }
        }
        return null;
    }
}
