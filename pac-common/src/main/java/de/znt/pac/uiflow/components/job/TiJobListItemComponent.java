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
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.selection.SingleSelect;
import com.vaadin.flow.shared.Registration;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.Carrier;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.discretemfg.uiflow.DiscreteMfgUIModelProvider;
import de.znt.pac.PacConfig;
import de.znt.pac.TiConfig;
import de.znt.pac.domainobject.observer.DomainObjectChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectEventListener;
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.binding.DomainObjectBinder;
import de.znt.pac.uiflow.component.BindableLabel;
import de.znt.pac.uiflow.components.TiStatusBlock;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.session.PacUI;
import de.znt.pac.uiflow.util.LumoStyles;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Bottom;
import de.znt.pac.uiflow.util.size.Horizontal;
import de.znt.pac.uiflow.util.size.Top;
import de.znt.pac.uiflow.util.size.Vertical;
import de.znt.pac.util.TiUtils;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A custom component holding information about a processJob.
 */
public class TiJobListItemComponent
    extends FlexBoxLayout
    implements DiscreteMfgUIModelProvider
{

    private static final long serialVersionUID = 1L;

    private BindableLabel id;
    private BindableLabel containerStateLabel;
    private BindableLabel wipOperationLabel;
    private BindableLabel stepLabel;
    private BindableLabel recipeRevLabel;
    private BindableLabel stateTimeLabel;
    private Button        deleteButton;
    private TiStatusBlock resourceState;
    private TiStatusBlock portState;
    private TiStatusBlock accessMode;

    private static final String I18N_STEP       = "JobListItemComponent.Step";
    private static final String I18N_RECIPE_REV = "JobListItemComponent.RecipeRev";

    private       TiProcessJob                            _job;
    private final Binder<TiProcessJob>                    _binder = new Binder<>(TiProcessJob.class);
    private       DomainObjectBinder<EquipmentPortResource> _portBinder;

    private static final String CLASS_NAME        = "job-list-item";
    private static final String PATTERN_DATE_TIME = PacConfig.getStringProperty("UI.DateFormat", "dd-MMM-YYYY HH:mm:ss");

    private final TiJobListItemComponent.ProcessJobListener         _listener           = new TiJobListItemComponent.ProcessJobListener();
    private final TiJobListItemComponent.PortResourceChangeListener _portChangeListener = new TiJobListItemComponent.PortResourceChangeListener();

    private EquipmentPortResource _portResource;

    private VerticalLayout    containerListLayout;
    private Grid<TiContainer> containerGrid;
    private Registration      containerGridClickRegistration;
    private NativeLabel       childLotTitle;
    private TiContainer       selectedContainer;

    /**
     * Initialize an empty port object
     */
    public TiJobListItemComponent(EquipmentPortResource portResource, TiProcessJob job)
    {
        _job = job;
        _portResource = portResource;
        _portResource.addListener(_portChangeListener);
        _portBinder = new DomainObjectBinder<>(_portResource, this);

        containerGrid = new Grid<>(TiContainer.class, false);

        if (job != null)
        {
            initFirstRow(true);
            initStepRecipeLabel(false);
            initStateRow();
            initPortStateRow();

            initBinder(false, _portResource);
        }
        else
        {
            initFirstRow(false);
            initStepRecipeLabel(false);
            initStateRow();
            initPortStateRow();

            initEmptyBinder();
        }

        setWidthFull();
        addClassName(CLASS_NAME);
        setFlexDirection(FlexDirection.COLUMN);
        setMargin(Vertical.S);
    }

    public TiJobListItemComponent(TiProcessJob job)
    {
        _job = job;

        initFirstRow(true);
        initStepRecipeLabel(false);
        initStateRow();

        setWidthFull();
        addClassName(CLASS_NAME);
        setFlexDirection(FlexDirection.COLUMN);
        setMargin(Vertical.S);

        //delete can only be done if the lot has not started or aborted
        boolean allowDelete = job.isDOState(TiContainerState.INIT, TiContainerState.MOVED_OUT, TiContainerState.COMPLETED, TiContainerState.ABORTED, TiContainerState.ONHOLD);
        deleteButton.setVisible(allowDelete);

        containerListLayout = new VerticalLayout();
        containerListLayout.setPadding(false);
        containerListLayout.setSpacing(false);
        containerGrid = new Grid<>(TiContainer.class, false);

        childLotTitle = new NativeLabel("Child Lots");
        childLotTitle.setClassName(CLASS_NAME + "__id");
        childLotTitle.getStyle().set("font-size", "12px");
        childLotTitle.getStyle().set("padding-left", "10px");
        if (_job.getContainers().size() > 1 && TiConfig.displayChildLotList())
        {
            containerGrid.setVisible(true);
            childLotTitle.setVisible(true);
        }
        else
        {
            containerGrid.setVisible(false);
            childLotTitle.setVisible(false);
        }

        containerListLayout.add(childLotTitle, containerGrid);
        add(containerListLayout);

        initBinder(false, null);
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        if (_portBinder != null) {
            _portBinder.setBean(null);
        }
        if (_job != null)
        {
            _job.removeListener(_listener);
        }
        if (_portResource != null)
        {
            _portResource.removeListener(_portChangeListener);
        }
    }

    protected void initPortStateRow()
    {
        if (_portResource != null)
        {
            if (TiConfig.displayPortResourceState())
            {
                resourceState = new TiStatusBlock("");
                resourceState.setWidthFull();
                String e10State = _portResource.getResourceState();
                String cssStyle = TiConfig.getTiStatusBlockCssStyle(String.valueOf(TiStatusBlock.State.E10_STATE), e10State);
                resourceState.getState().setText(e10State);
                resourceState.getState().setClassName("status-block__state-label-" + cssStyle.toLowerCase());
                add(resourceState);

                _portBinder.forField(resourceState.getState()).bind(source -> {
                    String state = _portResource.getResourceState();
                    String style = TiConfig.getTiStatusBlockCssStyle(String.valueOf(TiStatusBlock.State.E10_STATE), state);
                    resourceState.getState().setClassName("status-block__state-label-" + style.toLowerCase());

                    return state;
                }, null);
            }

            if (TiConfig.displayPortEquipmentState())
            {
                portState = new TiStatusBlock("");
                portState.setWidthFull();
                String equipmentState = new TiEquipmentResourceWrapper(_portResource).getPortTransferState();
                String cssStyle = equipmentState.replace(" ", "-").toLowerCase();
                portState.getState().setText(equipmentState);
                portState.getState().setClassName("status-block__state-label-" + cssStyle);
                add(portState);

                _portBinder.forField(portState.getState()).bind(source -> {
                    String state = new TiEquipmentResourceWrapper(_portResource).getPortTransferState();
                    String style = state.replace(" ", "-").toLowerCase();
                    portState.getState().setClassName("status-block__state-label-" + style);

                    return state;
                }, null);
            }

            if (TiConfig.displayAccessMode())
            {
                accessMode = new TiStatusBlock("");
                accessMode.setWidthFull();
                String mode = new TiEquipmentResourceWrapper(_portResource).getAccessMode();
                String cssStyle = mode.replace(" ", "-").toLowerCase();
                accessMode.getState().setText(mode);
                accessMode.getState().setClassName("status-block__state-label-" + cssStyle);
                add(accessMode);

                _portBinder.forField(accessMode.getState()).bind(source -> {
                    String state = new TiEquipmentResourceWrapper(_portResource).getAccessMode();
                    String style = mode.replace(" ", "-").toLowerCase();
                    accessMode.getState().setClassName("status-block__state-label-" + style);

                    return state;
                }, null);
            }
        }
    }

    /**
     * Display empty list item content
     */
    public void initEmptyBinder()
    {
        id.setText("");
        if (TiConfig.displayLotState())
        {
            containerStateLabel.setClassName(CLASS_NAME + "__state-label");
            containerStateLabel.setText("");
        }
        else
        {
            wipOperationLabel.setClassName(CLASS_NAME + "__state-label");
            wipOperationLabel.setText("");
        }
        stepLabel.setText("-");
        recipeRevLabel.setText("-:-");
        stateTimeLabel.setText("-");

        refreshChildContainers();
    }

    public void deselectAllContainers()
    {
        if (containerGrid != null)
        {
            containerGrid.deselectAll();
        }
        selectedContainer = null;
    }

    private void refreshChildContainers()
    {
        if (_job != null && _job.getContainers().size() > 1 && TiConfig.displayChildLotList())
        {
            containerGrid.setItems(_job.getContainers());
            containerGrid.getDataProvider().refreshAll();
            containerGrid.setVisible(true);
            childLotTitle.setVisible(true);
        }
        else
        {
            containerGrid.setItems(Collections.emptyList());
            containerGrid.getDataProvider().refreshAll();
            containerGrid.setVisible(false);
            if (childLotTitle != null)
            {
                childLotTitle.setVisible(false);
            }
        }
    }

    private Optional<TiJobListComponent> findParentTiJobListComponent(Component component)
    {
        if (component instanceof TiJobListComponent)
        {
            return Optional.of((TiJobListComponent) component);
        }

        return component.getParent().flatMap(this::findParentTiJobListComponent);
    }

    public TiContainer getSelectedContainer()
    {
        return selectedContainer;
    }

    /**
     * @author dbreuer
     */
    private class ProcessJobListener
            implements DomainObjectEventListener
    {

        /**
         * @see de.znt.util.data.event.EventListener#handle(de.znt.util.data.event.Event)
         **/
        @Override
        public void handle(DomainObjectChangedEvent event)
        {
            PacUI.access(TiJobListItemComponent.this, () -> {
                TiProcessJob source = (TiProcessJob) event.getSource();
                _job = null;
                List<TiProcessJob> jobs = getDomainObjectManager().getAll(TiProcessJob.TYPE);
                jobs.forEach(j -> {
                    if (j.getId().equals(source.getId()))
                    {
                        _job = j;
                    }
                });
                if (_job != null && _portResource != null)
                {
                    String currentContainerId = _portResource.getCurrentContainerId();
                    boolean isContainerExist = _job.getContainers().stream()
                        .anyMatch(container -> container.getId().equals(currentContainerId));
                    if (!isContainerExist)
                    {
                        _job = null;
                    }
                }

                _binder.setBean(_job);

                if (_job != null && _job.getContainers().size() > 1 && TiConfig.displayChildLotList())
                {
                    containerGrid.setItems(_job.getContainers());
                    containerGrid.getDataProvider().refreshAll();
                    containerGrid.setVisible(true);
                    childLotTitle.setVisible(true);

                    //delete can only be done if the lot has not started or aborted
                    boolean allowDelete = TiUtils.isLotValidToRemove(source);
                    deleteButton.setVisible(allowDelete);

                    //reset UI selection state
                    TiJobListItemComponent.this.removeClassName("job-list-item__focused");
                    TiJobListItemComponent.this.setClassName("job-list-item");
                }
                else
                {
                    containerGrid.setItems(Collections.emptyList());
                    containerGrid.getDataProvider().refreshAll();
                    containerGrid.setVisible(false);
                    if (childLotTitle != null)
                    {
                        childLotTitle.setVisible(false);
                    }

                    //                    deleteButton.setVisible(false);
                    //delete can only be done if the lot has not started or aborted
                    boolean allowDelete = TiUtils.isLotValidToRemove(source);
                    deleteButton.setVisible(allowDelete);
                }
            });
        }
    }

    /**
     * Creates the first layout containing LotId
     */
    protected void initFirstRow(boolean deleteButtonVisibility)
    {
        id = new BindableLabel();
        id.setClassName(CLASS_NAME + "__id");
        deleteButton = UIUtils.createErrorButton(VaadinIcon.TRASH);
        deleteButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        deleteButton.addClassName(CLASS_NAME + "__delete-button");
        deleteButton.setVisible(deleteButtonVisibility);

        FlexBoxLayout left = new FlexBoxLayout(id);
        left.setWidth("50%");
        left.setJustifyContentMode(JustifyContentMode.START);
        FlexBoxLayout right = new FlexBoxLayout(deleteButton);
        right.setWidth("50%");
        right.setJustifyContentMode(JustifyContentMode.END);

        FlexBoxLayout firstRowLayout = new FlexBoxLayout(left, right);
        firstRowLayout.setFlexDirection(FlexDirection.ROW);
        firstRowLayout.setMargin(Horizontal.RESPONSIVE_M, Top.S);
        add(firstRowLayout);
    }

    /**
     * Creates the layout containing the MaterialLabel
     */
    protected void initStepRecipeLabel(boolean hide)
    {
        stepLabel = buildProcessJobListItemLabel();
        stepLabel.setTitle(PacAllI18n.localize(this.getClass(), I18N_STEP));
        recipeRevLabel = buildProcessJobListItemLabel();
        recipeRevLabel.setTitle(PacAllI18n.localize(this.getClass(), I18N_RECIPE_REV));

        if (!hide)
        {
            FlexBoxLayout step = createRow(stepLabel);
            FlexBoxLayout recipe = createRow(recipeRevLabel);
            add(step, recipe);
        }
    }

    private FlexBoxLayout createRow(Component component)
    {
        FlexBoxLayout layout = new FlexBoxLayout(component);
        layout.setFlexDirection(FlexDirection.ROW);
        layout.setJustifyContentMode(JustifyContentMode.START);
        layout.setMargin(Horizontal.RESPONSIVE_M);
        return layout;
    }

    /**
     * Creates the layout containing the StartTime and ProcessState
     */
    private void initStateRow()
    {
        stateTimeLabel = buildProcessJobListItemLabel();
        stateTimeLabel.setClassName(CLASS_NAME + "__label");

        FlexBoxLayout left = new FlexBoxLayout(stateTimeLabel);
        left.setWidth("70%");
        left.setJustifyContentMode(JustifyContentMode.START);
        FlexBoxLayout right = null;

        if (TiConfig.displayLotState())
        {
            containerStateLabel = buildProcessJobListItemLabel();
            containerStateLabel.addClassName(CLASS_NAME + "__state-label");

            right = new FlexBoxLayout(containerStateLabel);
        }
        else
        {
            wipOperationLabel = buildWipOperationLabel();
            wipOperationLabel.addClassName(CLASS_NAME + "__state-label");

            right = new FlexBoxLayout(wipOperationLabel);
        }

        right.setWidth("30%");
        right.setJustifyContentMode(JustifyContentMode.END);

        FlexBoxLayout thirdRowLayout = new FlexBoxLayout(left, right);
        thirdRowLayout.setFlexDirection(FlexDirection.ROW);
        thirdRowLayout.setMargin(Horizontal.RESPONSIVE_M, Bottom.S);
        add(thirdRowLayout);
    }

    private BindableLabel buildWipOperationLabel()
    {
        return buildProcessJobListItemLabel();
    }

    /**
     * Creates the binder for the TiProcessJob
     */
    public void initBinder(boolean displayCarrier, EquipmentPortResource portResource)
    {
        _job.removeListener(_listener);
        _job.addListener(_listener);

        if (containerListLayout == null)
        {
            containerListLayout = new VerticalLayout();
            containerListLayout.setPadding(false);
            containerListLayout.setSpacing(false);

            childLotTitle = new NativeLabel("Child Lots");
            childLotTitle.setClassName(CLASS_NAME + "__id");
            childLotTitle.getStyle().set("font-size", "12px");
            childLotTitle.getStyle().set("padding-left", "10px");

            containerListLayout.add(childLotTitle, containerGrid);
            add(containerListLayout);
        }

        if (displayCarrier)
        {
            _binder.forField(id).bind(source -> {
                List<Carrier> carriers = source.getCarriers();
                if (portResource != null && portResource.getCurrentCarrierId().length() > 0)
                {
                    for (int i = 0; i < carriers.size(); i++)
                    {
                        if (carriers.get(i).getId() == portResource.getCurrentCarrierId())
                        {
                            return carriers.get(i).getId() + " " + source.getId();
                        }
                    }
                }
                if (carriers.size() > 0)
                {
                    return carriers.get(0).getId() + " " + source.getId();
                }

                return source.getId();
            }, null);
        }
        else
        {
            _binder.bind(id, "id");
        }

        if (TiConfig.displayLotState())
        {
            _binder.forField(containerStateLabel).bind(source -> {
                if (source.getContainers().size() > 0)
                {
                    String doState = source.getContainers().stream().findFirst().get().getDOState().toString().toLowerCase();
                    containerStateLabel.setClassName(CLASS_NAME + "__state-label");
                    containerStateLabel.addClassName(CLASS_NAME + "__state-label-" + doState.replace(" ", "_"));
                    addClassName(CLASS_NAME + "__" + doState.replace(" ", "_"));
                    return doState;
                }

                return "";
            }, null);
        }
        else
        {
            _binder.forField(wipOperationLabel).bind(source -> {
                if (source.getContainers().size() > 0)
                {
                    TiContainer tiContainer = source.getContainers().stream().findFirst().get();
                    String wipOperation = tiContainer.getFormattedWIPFlagText().toString().toLowerCase();
                    wipOperationLabel.setClassName(CLASS_NAME + "__state-label");
                    wipOperationLabel.addClassName(CLASS_NAME + "__state-label-" + wipOperation.replace(" ", "_"));
                    addClassName(CLASS_NAME + "__" + wipOperation.replace(" ", "_"));
                    return wipOperation;
                }

                return "";
            }, null);
        }

        _binder.forField(stepLabel).bind(source -> {
            List<TiContainer> lots = source.getContainers();
            if (lots.size() > 0)
            {
                TiContainer lot = lots.get(0);
                if (lot.getStep().equals(""))
                {
                    return "-";
                }
                return lot.getStep();
            }
            return "-";
        }, null);

        _binder.forField(recipeRevLabel).bind(source -> {
            List<TiContainer> lots = source.getContainers();
            if (lots.size() > 0)
            {
                TiContainer lot = lots.get(0);
                String recipe = lot.getRecipe();
                if (recipe == null || recipe.equals(""))
                {
                    recipe = "-";
                }
                if (TiConfig.isSmsIntegrationEnabled()){
                    return recipe;
                } else {
                    String rev = lot.getRecipeRevision();
                    if (rev == null) {
                        rev = "-";
                    }
                    return recipe + ":" + rev;
                }
            }
            return "-:-";
        }, null);

        _binder.forField(stateTimeLabel).bind(p -> new SimpleDateFormat(PATTERN_DATE_TIME).format(p.getDOStateDate(p.getDOState())), null);
        _binder.setBean(_job);

        containerGrid.setAllRowsVisible(true);
        containerGrid.setMaxHeight("200px");
        clearGridColumns();
        containerGrid.addColumn(TiContainer::getId);
        containerGrid.addComponentColumn(container -> {
            if (TiConfig.displayLotState())
            {
                String doState = container.getDOState().toString().toLowerCase();
                BindableLabel childContainerStateLabel = buildProcessJobListItemLabel();
                childContainerStateLabel.setClassName(CLASS_NAME + "__state-label");
                childContainerStateLabel.addClassName(CLASS_NAME + "__state-label-" + doState.replace(" ", "_"));
                childContainerStateLabel.setText(doState);
                return childContainerStateLabel;
            }
            else
            {
                String wipOperation = container.getFormattedWIPFlagText().toString().toLowerCase();
                BindableLabel childWipOperationLabel = buildWipOperationLabel();
                childWipOperationLabel.setClassName(CLASS_NAME + "__state-label");
                childWipOperationLabel.addClassName(CLASS_NAME + "__state-label-" + wipOperation.replace(" ", "_"));
                childWipOperationLabel.setText(wipOperation);
                return childWipOperationLabel;
            }
        });
        if (containerGridClickRegistration != null)
        {
            containerGridClickRegistration.remove();
        }
        containerGridClickRegistration = containerGrid.addItemClickListener(tiContainerItemClickEvent -> {
            if (tiContainerItemClickEvent.isFromClient())
            {
                SingleSelect<Grid<TiContainer>, TiContainer> singleSelect = containerGrid.asSingleSelect();
                if (singleSelect.isEmpty())
                {
                    selectedContainer = null;
                }
                else
                {
                    TiContainer value = singleSelect.getValue();
                    selectedContainer = value;
                }
            }
        });

        refreshChildContainers();
    }

    /**
     * Clears all columns from the container grid to prevent duplicates on re-initialization
     */
    private void clearGridColumns()
    {
        containerGrid.removeAllColumns();
    }

    /**
     * Utility method to create a bindable styled label
     *
     * @return BindableLabel
     */
    private BindableLabel buildProcessJobListItemLabel()
    {
        BindableLabel label = new BindableLabel();
        label.addClassName(LumoStyles.Size.M);
        return label;
    }

    /**
     * @return processJobStateLabel
     */
    public BindableLabel getContainerStateLabel()
    {
        return containerStateLabel;
    }

    /**
     * @return wipOperationLabel
     */
    public BindableLabel getWipOperationLabel()
    {
        return wipOperationLabel;
    }

    /**
     * @return stepLabel
     */
    public BindableLabel getStepLabel()
    {
        return stepLabel;
    }

    /**
     * @return stateTimeLabel
     */
    public BindableLabel getStateTimeLabel()
    {
        return stateTimeLabel;
    }

    /**
     * @return deleteButton
     */
    public Button getDeleteButton()
    {
        return deleteButton;
    }

    /**
     * @return job
     */
    public TiProcessJob getJob()
    {
        return _job;
    }

    public BindableLabel getIdLabel()
    {
        return id;
    }

    public void setIdLabel(BindableLabel label)
    {
        id = label;
    }

    public void setDeleteButton(Button deleteButton)
    {
        this.deleteButton = deleteButton;
    }

    public EquipmentPortResource getPortResource()
    {
        return _portResource;
    }

    private class PortResourceChangeListener
        implements DomainObjectEventListener
    {
        @Override
        public void handle(DomainObjectChangedEvent event)
        {
            PacUI.access(TiJobListItemComponent.this, () -> {
                EquipmentPortResource portResource = (EquipmentPortResource) event.getSource();
                List<TiProcessJob> jobs = getDomainObjectManager().getAll(TiProcessJob.TYPE);
                TiProcessJob source = getProcessJob(jobs, portResource);
                _binder.setBean(source);
                _job = source;
                if (_job == null)
                {
                    initEmptyBinder();

                    //reset UI selection state
                    TiJobListItemComponent.this.removeClassName("job-list-item__focused");
                    TiJobListItemComponent.this.setClassName("job-list-item");
                }
                else
                {
                    initBinder(false, portResource);
                }

                if (_job != null && _job.getContainers().size() > 1 && TiConfig.displayChildLotList())
                {
                    containerGrid.setItems(_job.getContainers());
                    containerGrid.getDataProvider().refreshAll();
                    containerGrid.setVisible(true);
                    childLotTitle.setVisible(true);
                }
                else
                {
                    containerGrid.setItems(Collections.emptyList());
                    containerGrid.getDataProvider().refreshAll();
                    containerGrid.setVisible(false);
                    if (childLotTitle != null)
                    {
                        childLotTitle.setVisible(false);
                    }
                }

                if (source == null)
                {
                    deleteButton.setVisible(false);
                }
                else
                {
                    //delete can only be done if the lot has not started or aborted
                    boolean allowDelete = TiUtils.isLotValidToRemove(source);
                    deleteButton.setVisible(allowDelete);
                }
            });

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
}
