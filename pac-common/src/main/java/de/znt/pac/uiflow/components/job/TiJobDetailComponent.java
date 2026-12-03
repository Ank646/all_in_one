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
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.tabs.TabSheetVariant;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem;
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan;
import de.znt.discretemfg.domainobject.job.ProcessJobState;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TIDocumentSet;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.discretemfg.domainobject.resource.Equipment;
import de.znt.discretemfg.uiflow.DiscreteMfgUIModelProvider;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.TiConfig;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.domainobject.DomainObjectState;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.observer.DomainObjectChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectEventListener;
import de.znt.pac.domainobject.observer.DomainObjectEventType;
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.pages.*;
import de.znt.pac.uiflow.pages.TiLossTemplateDataCollectionPage;
import de.znt.pac.uiflow.session.PacUI;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.css.Overflow;
import de.znt.pac.uiflow.util.size.Uniform;
import de.znt.ti.scenario.TiScenario;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * This component contains an action layout with buttons for different MES actions, a port selection, and a item detail section.
 */
@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiJobDetailComponent.DEO_TRIGGER_CATEGORY, sortSequence = 4)
    })
public class TiJobDetailComponent
    extends FlexBoxLayout
    implements DiscreteMfgUIModelProvider/*, ComponentExtensionRegistration<TiProcessJob>*/
{

    private static final long   serialVersionUID        = 1L;
    private static final String I18N_LABEL_LOAD_PORT    = "JobDetailComponent.Label.LoadPort";
    private static final String I18N_LABEL_SELECTED_JOB = "JobDetailComponent.Label.SelectedJob";
    private static final String I18N_BUTTON_START       = "JobDetailComponent.Button.Start";
    private static final String I18N_BUTTON_MOVE_OUT    = "JobDetailComponent.Button.MoveOut";

    public static final String EQUIPMENT_SETUP = "EquipmentSetup";
    public static final String MATERIAL_SETUP  = "MaterialSetup";
    public static final String WIP_DATA        = "WIPData";

    public static final  String DEO_TRIGGER_CATEGORY       = "WIPDataSetup";
    public static final  String DEO_TRIGGER_WIP_DATA_QUERY = "WipDataQuery";
    private static final String DEO_PARAMETER_CONTAINER    = "TiContainer";
    private              Object syncObject                 = new Object();

    private FlexBoxLayout mainLayout;
    private FlexBoxLayout heading;
    private Button        update;
    private TabSheet      tabSheet;

    private static final String CLASS_NAME = "job-detail";

    private TiJobListComponent jobListComponent;

    private TiJobDetailComponent.ProcessJobListener _processJobListener;

    private        TiProcessJob _job;
    private        Equipment    _equipment;
    private static List<Tab>    _pendingOperation;
    private        Tab          lastTab;

    private boolean isShowingNextStep = false;

    private final Log _logger = LogFactory.getLog(getClass());

    public TiJobDetailComponent(TiProcessJob job, TiContainer container, Equipment equipment, TiJobListComponent jobListComponent)
    {
        this.jobListComponent = jobListComponent;

        _job = job;
        _equipment = equipment;
        _processJobListener = new TiJobDetailComponent.ProcessJobListener();

        setClassName(CLASS_NAME);
        if (job != null)
        {
            createContent(job, container);
            job.addListener(_processJobListener);
            getContainer(job).addListener(_processJobListener);
        }
        setOverflow(Overflow.AUTO);
        setBackgroundColor("var(--lumo-tint-5pct)");
        setFlexDirection(FlexDirection.COLUMN);
        setPadding(Uniform.RESPONSIVE_M);
    }

    private TiContainer getContainer(TiProcessJob job)
    {
        Optional<TiContainer> mainContainer = job.getMainContainer();
        if (mainContainer.isPresent())
        {
            TiContainer tiContainer = mainContainer.get();
            return tiContainer;
        }
        else
        {
            String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, job.getId());
            _logger.error(localizedMessage);

            return null;
            //throw new RuntimeException(localizedMessage);
        }
    }

    /**
     * Updates the information shown in this component.
     *
     * @param job       the new job
     * @param equipment the equipment
     */
    public void update(TiProcessJob job, TiContainer container, Equipment equipment)
    {
        _pendingOperation = new ArrayList<>();
        if (_job != null && _job != job && _processJobListener != null)
        {
            _job.removeListener(_processJobListener);
            TiContainer oldContainer = getContainer(_job);
            if (oldContainer != null)
            {
                oldContainer.removeListener(_processJobListener);
            }
        }
        _job = job;
        _equipment = equipment;
        if (_processJobListener == null)
        {
            _processJobListener = new TiJobDetailComponent.ProcessJobListener();
        }

        if (job != null)
        {
            createContent(job, container);

            job.removeListener(_processJobListener);
            job.addListener(_processJobListener);
            TiContainer tiContainer = getContainer(job);
            if (tiContainer != null)
            {
                tiContainer.removeListener(_processJobListener);
                tiContainer.addListener(_processJobListener);
            }
        }
        else
        {
            removeAll();
        }
    }

    @Override
    protected void onDetach(DetachEvent detachEvent)
    {
        super.onDetach(detachEvent);
        if (_job != null && _processJobListener != null)
        {
            _job.removeListener(_processJobListener);
            TiContainer container = getContainer(_job);
            if (container != null)
            {
                container.removeListener(_processJobListener);
            }
        }
        // Fully detach TabSheet pages so their lambda-closures (captured by
        // Vaadin's pending client-response queue on tabSheet.add(tab, page))
        // release the previously-shown TiMagazineRegistrationPage /
        // TiCarrierValidationPage / TiNextStepPage instances for GC.
        disposeTabSheet();
        // Null UI-graph fields so this component no longer retains the big
        // page graph via mainLayout/heading/tabSheet.
        tabSheet = null;
        mainLayout = null;
        heading = null;
    }

    /**
     * Detach every tab content from the current TabSheet and remove each tab.
     * Must run BEFORE the enclosing component is removeAll()'d or replaced,
     * otherwise the pending beforeClientResponse entries that TabSheet.add()
     * registered against the UI will keep the content pages alive.
     */
    private void disposeTabSheet()
    {
        if (tabSheet == null)
        {
            return;
        }
        try
        {
            // Snapshot children (reverse order to minimize index shifts) then
            // remove each one. Iterating getChildren() directly during remove()
            // would be a concurrent modification.
            List<Component> children = tabSheet.getChildren().collect(Collectors.toList());
            for (Component c : children)
            {
                try
                {
                    tabSheet.remove(c);
                    c.getElement().removeFromTree();
                }
                catch (Exception ignored)
                {
                }
            }
            tabSheet.getElement().removeFromTree();

            // CRITICAL (Session-18 fix): flush pending beforeClientResponse
            // entries so the (Tab, content_page) tuples captured by
            // TabSheet.add(tab, content) are released from the UI's RootNode
            // beforeClientResponseEntries list.
            //
            // Why: tabSheet.add(tab, content) internally registers a
            // runWhenAttached lambda on the StateTree. That lambda holds
            // arg$1=Tab and arg$2=content_page strongly, and is removed
            // from the list only when it executes on a client-server
            // roundtrip. On high-SECS-activity UIs createContent() fires
            // faster than client roundtrips, so entries pile up and
            // anchor the previous TabSheet + its ~33 content pages
            // (Session-18 heap: 2,182 TabSheet, 11,728
            // BeforeClientResponseEntry, 698 TiMagazineRegistrationPage
            // across just 21 UIs).
            //
            // runExecutionsBeforeClientResponse() first drains the list
            // via flushCallbacks(), then runs each entry. The lambdas
            // operate on nodes we just detached (NullOwner), so they
            // are harmless no-ops; what matters is that the list entries
            // and their arg$1/arg$2 captures are purged, making the old
            // Tab/content_page instances GC-eligible.
            //
            // Verified in flow-server-24.9.13: method is public, called
            // under the session lock, idempotent, no visible UI effect.
            try
            {
                getUI().ifPresent(ui ->
                {
                    try
                    {
                        ui.getInternals().getStateTree()
                            .runExecutionsBeforeClientResponse();
                    }
                    catch (Throwable t)
                    {
                        // Non-critical: must not block detach / rebuild.
                    }
                });
            }
            catch (Throwable ignoredFlush)
            {
            }
        }
        catch (Exception ignored)
        {
            // Must not block detach
        }
    }

    /**
     * Initializes layout and content creation
     *
     * @param job the job to show
     */
    private void createContent(TiProcessJob job, TiContainer container)
    {
        // Properly tear down the previous TabSheet before replacing it, so
        // old TiMagazineRegistrationPage / TiCarrierValidationPage / etc.
        // instances don't stay alive via pending UI client-response lambdas.
        disposeTabSheet();
        removeAll();
        tabSheet = new TabSheet();
        tabSheet.addThemeVariants(TabSheetVariant.LUMO_BORDERED);
        tabSheet.getStyle().set("margin-top", "var(--lumo-space-l)");
        tabSheet.setWidthFull();

        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        mainLayout.addClassName(CLASS_NAME + "__customComponentLayout");
        mainLayout.add(tabSheet);

        if (container != null)
        {
            heading = new FlexBoxLayout(UIUtils.createH3NativeLabel(PacAllI18n.localize(getClass(), I18N_LABEL_SELECTED_JOB, job.getId() + " (" + container.getId() + ")")));
        }
        else
        {
            heading = new FlexBoxLayout(UIUtils.createH3NativeLabel(PacAllI18n.localize(getClass(), I18N_LABEL_SELECTED_JOB, job.getId())));
        }
        heading.setFlexDirection(FlexDirection.ROW);
        heading.setAlignItems(Alignment.CENTER);

        add(heading);
        initActionLayout(job);
        add(mainLayout);
    }

    public void deselectChildLot()
    {
        if (jobListComponent != null)
        {
            jobListComponent.deselectAllChildLots();
        }
    }

    public void addDownloadRecipeTab()
    {
        TiDownloadRecipePage content = TiDownloadRecipePage.createTiDownloadRecipePage(_job);
        addTab(content);
    }

    public void addEquipmentSetupTab(boolean isRequired)
    {
        TiEquipmentSetupPage content = TiEquipmentSetupPage.createTiEquipmentSetupPage(_job);
        if (isRequired)
        {
            Tab newTab = addTab(content, createBadge("(REQUIRED)"));

            if (_pendingOperation == null)
            {
                _pendingOperation = new ArrayList<>();
            }
            _pendingOperation.add(newTab);
        }
        else
        {
            addTab(content);
        }
    }

    public void addMaterialSetupTab(boolean isRequired)
    {
        TiMaterialSetupPage content = TiMaterialSetupPage.createTiMaterialSetupPage(_job);
        Tab newTab;
        if (isRequired)
        {
            newTab = addTab(content, createBadge("(REQUIRED)"));
        }
        else
        {
            newTab = addTab(content, createBadge(""));
        }

        if (_pendingOperation == null)
        {
            _pendingOperation = new ArrayList<>();
        }
        _pendingOperation.add(newTab);
    }

    public void addWipDataCollectionTab(boolean isRequired, TiContainer container, boolean useMainContainer)
    {
        TiWipDataCollectionPage content = TiWipDataCollectionPage.createTiWipDataCollectionPage(_job, container, useMainContainer);
        Tab newTab;
        if (isRequired)
        {
            newTab = addTab(content, createBadge("(REQUIRED)"));
        }
        else
        {
            newTab = addTab(content, createBadge(""));
        }

        if (_pendingOperation == null)
        {
            _pendingOperation = new ArrayList<>();
        }
        _pendingOperation.add(newTab);
    }

    public void addSmsWipDataCollectionTab(boolean isRequired, TiContainer container, boolean useMainContainer)
    {
        TiSmsWipDataCollectionPage content = TiSmsWipDataCollectionPage.createTiSmsWipDataCollectionPage(_job, container, useMainContainer);
        Tab newTab;
        if (isRequired)
        {
            newTab = addTab(content, createBadge("(REQUIRED)"));
        }
        else
        {
            newTab = addTab(content, createBadge(""));
        }

        if (_pendingOperation == null)
        {
            _pendingOperation = new ArrayList<>();
        }
        _pendingOperation.add(newTab);
    }

    public void addLossDataCollectionTab(TiContainer container, boolean useMainContainer)
    {
        TiLossTemplateDataCollectionPage content = TiLossTemplateDataCollectionPage.createTiLossTemplateDataCollectionPage(_job, container, useMainContainer);
        addTab(content, createBadge(""));
    }

    public void addRingWaferSetupTab(TiContainer container, boolean isRequired, boolean useMainContainer)
    {
        TiLotRingWaferRegistrationPage content = TiLotRingWaferRegistrationPage.createTiRingWaferRegistrationPage(_job, container, useMainContainer);
        Tab newTab;
        if (isRequired)
        {
            newTab = addTab(content, createBadge("(REQUIRED)"));
        }
        else
        {
            newTab = addTab(content, createBadge(""));
        }

        if (_pendingOperation == null)
        {
            _pendingOperation = new ArrayList<>();
        }
        _pendingOperation.add(newTab);
    }
    public void addTNRResidualTab(TiContainer container,boolean isRequired)
    {
        TiTNRResidualPage content = TiTNRResidualPage.createTiTNRResidualPage(_job, container);
        Tab newTab;
        if (isRequired)
        {
            newTab = addTab(content, createBadge("(REQUIRED)"));
        }
        else
        {
            newTab = addTab(content, createBadge(""));
        }

        if (_pendingOperation == null)
        {
            _pendingOperation = new ArrayList<>();
        }
        _pendingOperation.add(newTab);
    }
    public static List<Tab> getPendingOperation()
    {
        return _pendingOperation;
    }

    public void addWipOperationTab(TiContainer container, boolean useMainContainer, boolean hideTrackInButton)
    {
        TiWipBasePage content = TiWipBasePage.createTiWipOperationPage(_job, container, useMainContainer, hideTrackInButton);
        addTab(content);
    }

    public void addStartMachineTab(TiContainer container, boolean useMainContainer)
    {
        TiWipBasePage content = TiWipBasePage.createTiStartMachinePage(_job, container, useMainContainer);
        addTab(content);
    }

    public void addDefectsTab(TiContainer container, boolean useMainContainer)
    {
        TiDefectTrackingPage content = TiDefectTrackingPage.createTiDefectTrackingPage(_job, container, useMainContainer);
        addTab(content);
    }

    public void addBatchMemberRegistrationPage()
    {
        TiBatchMemberRegistrationPage content = TiBatchMemberRegistrationPage.createTiBatchMemberRegistrationPage(_job);
        Tab newTab = addTab(content, createBadge(""));

        if (_pendingOperation == null)
        {
            _pendingOperation = new ArrayList<>();
        }
        _pendingOperation.add(newTab);
    }

    public void addCarrierValidationPage(TiContainer container)
    {
        TiCarrierValidationPage content = TiCarrierValidationPage.createTiCarrierValidationPage(_job, container);
        addTab(content);
    }

    public void addMagazineRegistrationPage(TiContainer container, boolean useMainContainer)
    {
        TiMagazineRegistrationPage content = TiMagazineRegistrationPage.createTiScanMagazinePage(_job, container, useMainContainer);
        addTab(content);
    }

    public void addNextStepTab(TiContainer container, boolean useMainContainer)
    {
        TiNextStepPage content = TiNextStepPage.createTiNextStepPage(_job, container, useMainContainer);
        addTab(content);

        isShowingNextStep = true;
        content.initPostAction();
    }

    public void addDocumentSetPage(TiContainer container)
    {
        TiDocumentSetPage content = TiDocumentSetPage.createTiDocumentSetPage(_job, container);
        addTab(content);
    }

    public void addStartWaferExchangerPage()
    {
        TiStartWaferExchangerPage tiStartWaferExchangerPage = TiStartWaferExchangerPage.createTiStartWaferExchangerPage(_job);
        addTab(tiStartWaferExchangerPage);
    }

    public void addCompleteWaferExchangerPage()
    {
        TiCompleteWaferExchangerPage tiCompleteWaferExchangerPage = TiCompleteWaferExchangerPage.createTiCompleteWaferExchangerPage(_job);
        addTab(tiCompleteWaferExchangerPage);
    }

    public void addSorterPage(boolean disableSelection)
    {
        TiSorterPage tiSorterPage = TiSorterPage.createTiSorterPage(_job, _equipment, disableSelection);
        addTab(tiSorterPage);
    }

    public void addPiecePartInfoPage(TiContainer container)
    {
        TiSmsPiecePartPage content = TiSmsPiecePartPage.createTiSmsPiecePartPage(_job, container);
        addTab(content);
    }

    /**
     * Helper method for creating a badge.
     */
    public static Button createBadge(String value)
    {
        Button badge = new Button(value);
        badge.addThemeVariants(ButtonVariant.LUMO_ERROR);
        badge.getStyle().set("margin-inline-start", "var(--lumo-space-s)");
        badge.getStyle().set("font-size", "var(--lumo-font-size-xs)");
        badge.getStyle().set("--lumo-button-size", "none");
        badge.getStyle().set("background-color", "transparent");
        return badge;
    }

    private Tab addTab(TiViewFrame component, Component badge)
    {
        Tab tab = new Tab();
        tab.setLabel(component.getTabLabelText());
        tab.add(badge);
        tabSheet.add(tab, component);

        lastTab = tab;
        return tab;
    }

    private void addTab(TiViewFrame component)
    {
        Tab tab = new Tab(component.getTabLabelText());
        tabSheet.add(tab, component);
        lastTab = tab;
    }

    /**
     * Inits InputFields and Buttons
     *
     * @param job selected job
     */
    private void initActionLayout(TiProcessJob job)
    {
        initButtons(job);
    }

    public void redirectPendingOperation()
    {
        if (_pendingOperation != null && _pendingOperation.size() > 0)
        {
            for (Tab operation : _pendingOperation)
            {
                tabSheet.setSelectedTab(operation);
                break; //redirect to first tab only, so break the loop
            }
        }
        else
        {
            //if no pending task, go to last tab
            if (tabSheet.getChildren().anyMatch(tab -> tab.equals(lastTab)))
            {
                tabSheet.setSelectedTab(lastTab);
            }
            else
            {
                //tab not added
            }
        }
    }

    public void showUiBasedOnContainerState(TiProcessJob processJob, TiContainer selectedContainer, boolean hideTrackInButton)
    {
        this.isShowingNextStep = false;

        update(processJob, selectedContainer, _equipment);

        boolean dislpayRecipeDownloadPage = TiConfig.isRecipeTabDisplayEnable();
        boolean displayCarrierSetupPage = TiConfig.isCarrierSetupTabDisplayEnable();
        boolean displayDefectPage = TiConfig.isDefectTabDisplayEnable();
        boolean displayBatchMemberRegistrationPage = TiConfig.isBatchProcessingEnable();
        boolean hideBatchMemberTab = TiConfig.hideBatchProcessingTab();
        boolean hideWipDataTab = TiConfig.hideWipDataTab();
        boolean hideDocumentsTab = TiConfig.hideDocumentsTab();
        boolean displaySmsPiecePartInfoTab = TiConfig.isPiecePartTabDisplayEnable();
        boolean useMainContainer = false;
        boolean displayDocumentSet = false;

        List<TIDocumentSet> selectedContainerDoc = null;

        TiContainer container = selectedContainer;
        if (container == null)
        {
            container = getContainer(_job);
            useMainContainer = true;
        }

        if (container == null)
        {
            return;
        }

        try
        {
            displayDocumentSet = !hideDocumentsTab && !container.getDocumentSet().isEmpty();
        }
        catch (Exception e)
        {
            //do nothing
        }

        String wipFlag = container.getWIPFlag();
        boolean displayCarrierValidationPage = container.isAllowCarrierValidation();
        displayCarrierSetupPage = displayCarrierSetupPage || TiConfig.enforceCarrierAssociation(wipFlag);
        DomainObjectState containerState = container.getDOState();
        String waferSize = container.getWaferSize();
        boolean displayRingWaferRegistrationPage = TiConfig.displayRingWaferRegistrationPageTab(wipFlag, waferSize);
        boolean displayTNRResidualPage = TiConfig.displayTNRResidualPageTab(wipFlag);

        if (useMainContainer)
        {
            if (ensureAllChildOperationSame(wipFlag))
            {
                return;
            }
        }
        if (TiConfig.displaySorterUI()) // Sorter
        {
            if (containerState.equals(TiContainerState.INIT) && wipFlag.equalsIgnoreCase("MoveIn"))
            {
                //                if (container.isWaferExchangerSpec())
                //                {
                addWipOperationTab(container, useMainContainer, false);
                //                }
            }
            else if ((containerState.equals(TiContainerState.INIT) || containerState.equals(TiContainerState.TRACKED_OUT)) && wipFlag.equalsIgnoreCase("MoveOut"))
            {
                /*if (container.isWaferExchangerSpec())
                {*/
                addWipOperationTab(container, useMainContainer, false);
                //                }
            }
            else if (containerState.equals(TiContainerState.INIT) || containerState.equals(TiContainerState.TRACKED_IN) || containerState.equals(TiContainerState.ERROR))
            {
                if (TiConfig.isSorterWaferExchange())
                {
                    addStartWaferExchangerPage();
                }
                else
                {
                    addSorterPage(false);
                }
            }
            //this section display ui based on container state only
            else if (containerState.equals(TiContainerState.REMOVED) || containerState.equals(TiContainerState.MOVED_OUT) || containerState.equals(TiContainerState.ABORTED))
            {
                addNextStepTab(container, useMainContainer);
            }
            else
            {
                if (TiConfig.isSorterWaferExchange())
                {
                    addCompleteWaferExchangerPage();
                }
                else
                {
                    addSorterPage(true);
                }
            }
        }
        else // Standard process equipment
        {
            if (containerState.equals(TiContainerState.INIT) && wipFlag.equalsIgnoreCase("MoveIn"))
            {
                addWipOperationTab(container, useMainContainer, false);
            }
            else if ((containerState.equals(TiContainerState.INIT) || containerState.equals(TiContainerState.MOVED_IN)) && wipFlag.equalsIgnoreCase("TrackIn"))
            {
                boolean isMainContainerSelected = (selectedContainer == null); // Check if main container is selected
                if (displayBatchMemberRegistrationPage && isMainContainerSelected && !hideBatchMemberTab)
                {
                    addBatchMemberRegistrationPage();
                }

                if (displayRingWaferRegistrationPage)
                {
                    addRingWaferSetupTab(container, true, useMainContainer);
                }

                if (displayCarrierSetupPage)
                {
                    addMagazineRegistrationPage(container, useMainContainer);
                }

                if (displayCarrierValidationPage)
                {
                    addCarrierValidationPage(container);
                }

                if (dislpayRecipeDownloadPage)
                {
                    addDownloadRecipeTab();
                }

                if (isToolSetupModelled())
                {
                    addEquipmentSetupTab(false);
                }

                if (isMaterialSetupModelled())
                {
                    addMaterialSetupTab(isPendingSubmission(MATERIAL_SETUP));
                }

                if (displaySmsPiecePartInfoTab)
                {
                    addPiecePartInfoPage(container);
                }

                if (isWipDataModelled(container, useMainContainer) && !hideWipDataTab)
                {
                    if (TiConfig.isSmsIntegrationEnabled())
                    {
                        addSmsWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                        if (isLossTemplateModelled(container))
                        {
                            addLossDataCollectionTab(container, useMainContainer);
                        }
                    }
                    else
                    {
                        addWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                    }
                }

                if (displayTNRResidualPage)
                {
                    addTNRResidualTab(container, true);
                }

                if (displayDocumentSet)
                {
                    addDocumentSetPage(container);
                }
                addWipOperationTab(container, useMainContainer, hideTrackInButton);
            }
            else if ((containerState.equals(TiContainerState.PROCESSING) || containerState.equals(TiContainerState.TRACKED_IN) || containerState.equals(TiContainerState.TRACK_OUT)) && wipFlag.equalsIgnoreCase("TrackOut"))
            {
                if (displayRingWaferRegistrationPage)
                {
                    addRingWaferSetupTab(container, true, useMainContainer);
                }

                if (displayCarrierSetupPage)
                {
                    addMagazineRegistrationPage(container, useMainContainer);
                }

                if (displayCarrierValidationPage)
                {
                    addCarrierValidationPage(container);
                }

                if (displayDefectPage)
                {
                    addDefectsTab(container, useMainContainer);
                }

                if (displaySmsPiecePartInfoTab)
                {
                    addPiecePartInfoPage(container);
                }

                if (isWipDataModelled(container, useMainContainer) && !hideWipDataTab)
                {
                    if (TiConfig.isSmsIntegrationEnabled())
                    {
                        addSmsWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                        if (isLossTemplateModelled(container))
                        {
                            addLossDataCollectionTab(container, useMainContainer);
                        }
                    }
                    else
                    {
                        addWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                    }
                }

                if (displayTNRResidualPage)
                {
                    addTNRResidualTab(container, true);
                }

                if (displayDocumentSet)
                {
                    addDocumentSetPage(container);
                }

                addWipOperationTab(container, useMainContainer, false);
            }
            else if ((containerState.equals(TiContainerState.INIT) || containerState.equals(TiContainerState.TRACKED_OUT)) && wipFlag.equalsIgnoreCase("MoveOut"))
            {
                if (displayRingWaferRegistrationPage)
                {
                    addRingWaferSetupTab(container, true, useMainContainer);
                }

                if (displayCarrierSetupPage)
                {
                    addMagazineRegistrationPage(container, useMainContainer);
                }

                if (displayCarrierValidationPage)
                {
                    addCarrierValidationPage(container);
                }

                if (displayDefectPage)
                {
                    addDefectsTab(container, useMainContainer);
                }
                if (isWipDataModelled(container, useMainContainer) && !hideWipDataTab)
                {
                    if (TiConfig.isSmsIntegrationEnabled())
                    {
                        addSmsWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                        if (isLossTemplateModelled(container))
                        {
                            addLossDataCollectionTab(container, useMainContainer);
                        }
                    }
                    else
                    {
                        addWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                    }
                }

                if (displayTNRResidualPage)
                {
                    addTNRResidualTab(container, true);
                }

                if (displayDocumentSet)
                {
                    addDocumentSetPage(container);
                }
                addWipOperationTab(container, useMainContainer, false);

                DomainObjects.access(() -> {
                    _job.preventInfiniteLoop(true);
                });
            }
            else if (containerState.equals(TiContainerState.ERROR))
            {
                addStartMachineTab(container, useMainContainer);
            }
            else if (containerState.equals(TiContainerState.START_READY))
            {
                addStartMachineTab(container, useMainContainer);
            }
            else if (containerState.equals(TiContainerState.PROCESSING))
            {
                addStartMachineTab(container, useMainContainer);
            }
            else if (containerState.equals(TiContainerState.COMPLETED))
            {
                if (displayRingWaferRegistrationPage)
                {
                    addRingWaferSetupTab(container, true, useMainContainer);
                }

                if (displayCarrierSetupPage)
                {
                    addMagazineRegistrationPage(container, useMainContainer);
                }

                if (displayCarrierValidationPage)
                {
                    addCarrierValidationPage(container);
                }

                if (displayDefectPage)
                {
                    addDefectsTab(container, useMainContainer);
                }

                if (isWipDataModelled(container, useMainContainer) && !hideWipDataTab)
                {
                    if (TiConfig.isSmsIntegrationEnabled())
                    {
                        addSmsWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                        if (isLossTemplateModelled(container))
                        {
                            addLossDataCollectionTab(container, useMainContainer);
                        }
                    }
                    else
                    {
                        addWipDataCollectionTab(isPendingSubmission(WIP_DATA), container, useMainContainer);
                    }
                }

                if (displayTNRResidualPage)
                {
                    addTNRResidualTab(container, true);
                }

                if (displayDocumentSet)
                {
                    addDocumentSetPage(container);
                }
                addWipOperationTab(container, useMainContainer, false);
            }
            else
            {
                //this section display ui based on container state only
                if (containerState.equals(TiContainerState.REMOVED) || containerState.equals(TiContainerState.MOVED_OUT) || containerState.equals(TiContainerState.ABORTED) || containerState.equals(TiContainerState.ONHOLD))
                {
                    addNextStepTab(container, useMainContainer);
                }
            }
        }

        redirectPendingOperation();
    }

    private boolean isPopupShown = false;

    private boolean ensureAllChildOperationSame(String wipFlag)
    {
        if (isPopupShown)
        {
            return true;  // Exit early since the popup is already displayed
        }

        AtomicBoolean allSameOperation = new AtomicBoolean(true);
        _job.getContainers().forEach(c -> {
            if (!c.getWIPFlag().equals(wipFlag))
            {
                allSameOperation.set(false);
            }
        });
        if (!allSameOperation.get())
        {
            isPopupShown = true;

            String title = PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.WarnOnAction.Title");
            String message = "Not all child lots are in the same operation state. Please select individual containers to proceed with their specific actions.";
            NotificationDialog warnOnAction = NotificationDialog.createWarn(title, message);

            warnOnAction.addDetachListener(e -> isPopupShown = false);
            warnOnAction.open();

            return true;
        }
        return false;
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_WIP_DATA_QUERY, sortSequence = 5,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class)
        })
    public void wipDataModellingQuery(TiContainer container)
    {
        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, container);
        try
        {
            getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_WIP_DATA_QUERY, bindingMap);
        }
        catch (DeoExecutionException e)
        {
            throw new RuntimeException(e);
        }
    }

    private boolean isWipDataModelled(TiContainer container, boolean useMainContainer)
    {
        if (useMainContainer)
        {
            AtomicBoolean isWipDataModelled = new AtomicBoolean(false);
            _job.getContainers().forEach(singleContainer -> {
                synchronized (syncObject)
                {
                    wipDataModellingQuery(singleContainer);
                }

                String dataCollectionPlanId = singleContainer.getId() + "_" + singleContainer.getDataCollectionPlan();
                DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
                if (dataCollectionPlan != null)
                {
                    List<DataCollectionItem> dataCollectionItems = dataCollectionPlan.getDataCollectionItems();
                    isWipDataModelled.set(dataCollectionItems.size() > 0);
                }
            });

            return isWipDataModelled.get();
        }
        else
        {
            synchronized (syncObject)
            {
                    wipDataModellingQuery(container);
            }

            String dataCollectionPlanId = container.getId() + "_" + container.getDataCollectionPlan();
            DataCollectionPlan dataCollectionPlan = getDomainObjectManager().get(DataCollectionPlan.TYPE, dataCollectionPlanId);
            if (dataCollectionPlan != null)
            {
                List<DataCollectionItem> dataCollectionItems = dataCollectionPlan.getDataCollectionItems();
                return dataCollectionItems.size() > 0;
            }

            return false;
        }
    }

    private boolean isLossTemplateModelled(TiContainer container)
    {
        return !(container.getPropertyContainer().getString("LossTemplate", "").isEmpty());
    }

    private boolean isToolSetupModelled()
    {
        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(_equipment);
        String[] requiredTool = tiEquipmentWrapper.getRequiredTool();
        return requiredTool.length > 0;
    }

    private boolean isMaterialSetupModelled()
    {
        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(_equipment);
        String[] requiredMaterial = tiEquipmentWrapper.getRequiredMaterial();
        return requiredMaterial.length > 0;
    }

    private boolean isPendingSubmission(String... operation)
    {
        if (operation != null && operation.length > 0)
        {
            String op = operation[0];
            switch (op)
            {
                case EQUIPMENT_SETUP:
                    return new TiEquipmentWrapper(_equipment).isEquipmentSetupRequired();
                case MATERIAL_SETUP:
                    return new TiEquipmentWrapper(_equipment).isMaterialSetupRequired();
                case WIP_DATA:
                    return new TiEquipmentWrapper(_equipment).isWipDataRequired();
            }
        }
        return false;
    }

    public boolean isShowingNextStep()
    {
        return isShowingNextStep;
    }

    /**
     * JOB listener
     *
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
            PacUI.access(TiJobDetailComponent.this, () -> {
                Object eventSource = event.getSource();
                DomainObjectEventType eventType = event.getEventType();
                if (eventSource instanceof TiContainer && (eventType.equals("ElementRemoved") || eventType.equals("ElementAdded")))
                {
                    removeAll();
                    refresh(_job);
                }
                else if (eventType.toString().equals("Updated"))
                {
                    if (eventSource instanceof TiContainer)
                    {
                        TiContainer container = (TiContainer) eventSource;
                        /*if (container.isDOState(TiContainerState.START_READY) || container.isDOState(TiContainerState.PROCESSING) || container.isDOState(TiContainerState.COMPLETED))
                        {
                            removeAll();
                            refresh(_job);
                        }*/
                    }
                    else if (eventSource instanceof TiProcessJob)
                    {
                        /*boolean breakInfiniteLoop = ((TiProcessJob) eventSource).breakInfiniteLoop();
                        if (!breakInfiniteLoop)
                        {
                            DomainObjects.access(() -> {
                                ((TiProcessJob) eventSource).preventInfiniteLoop(false);
                            });*/
                        removeAll();
                        if (_job != null)
                        {
                            TiContainer container = null;//getContainer(_job); Set to null so that the eUI will always display base on process job
                            createContent(_job, container);
                            //                            _job.removeListener(_processJobListener);
                            //                            _job.addListener(_processJobListener);
                            //                            container.removeListener(_processJobListener);
                            //                            container.addListener(_processJobListener);
                            //
                            jobListComponent.deselectAllChildLots();
                            showUiBasedOnContainerState(_job, container, false);
                            //                        refresh(_job);
                        }
                        //                        }
                    }
                }
                else
                {
                    System.out.println("Other trigger: " + event.getSource());
                }
            });
        }
    }

    /**
     * Creates all buttons
     *
     * @param job selected job
     */
    private void initButtons(TiProcessJob job)
    {
        if (update == null)
        {
            update = UIUtils.createButton(VaadinIcon.REFRESH, ButtonVariant.LUMO_TERTIARY_INLINE);
        }
        heading.add(update);

        update.setVisible(false);

        refresh(job);
    }

    /**
     * Refreshes the button selection
     *
     * @param job the selected job
     */
    private void refresh(TiProcessJob job)
    {
        if (job.isDOState(ProcessJobState.INIT, TiContainerState.MOVED_IN))
        {
            update.setVisible(true);
        }
        else if (job.isDOState(ProcessJobState.COMPLETED, TiContainerState.TRACKED_IN))
        {
            update.setVisible(false);
        }
        else
        {
            update.setVisible(false);
        }
    }

    public Button getUpdate()
    {
        return update;
    }
}