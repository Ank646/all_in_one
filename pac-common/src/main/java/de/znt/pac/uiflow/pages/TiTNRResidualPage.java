package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiLotBinProcess;
import de.znt.pac.OpcenterConstant;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.DeoConstant;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.UIModelProvider;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiNavigationLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.pac.uiflow.model.TiUIModel;
import de.znt.pac.uiflow.navigation.NavigationItem;
import de.znt.pac.uiflow.registration.VaadinUserInterfaceRegistration;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.dialog.SnackBar;
import de.znt.pac.uiflow.util.UIUtils;
import com.vaadin.flow.component.notification.Notification;
import de.znt.pac.uiflow.util.size.Top;
//import de.znt.pac.util.TiUtils;
import de.znt.pac.util.TiUtils;
import de.znt.ti.scenario.TiScenario;
import de.znt.util.error.ErrorManager;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@NavigationItem(icon = VaadinIcon.STOCK, title = "TNR Residual Reject")
@Route(value = "tnrResidualReject", layout = TiNavigationLayout.class, registerAtStartup = false)
@DeoProvider(id = TiOperatorMainPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
        categories = {@DeoCategory(id = TiTNRResidualPage.DEO_TRIGGER_CATEGORY, sortSequence = 5)
        })
public class TiTNRResidualPage
        extends TiViewFrame
        implements UIModelProvider, TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_CATEGORY                       = "TNRResidualReject";
    private static final String DEO_TRIGGER_SUBMIT                         = "Submit";
    private static final String DEO_TRIGGER_VERIFY_RESIDUAL                = "VerifyResidual";
    private final String           CLASS_NAME = "tnr-residual-reject";

    private TiUIModel    _model;
    private TiProcessJob _job       = null;
    private TiContainer  _container = null;
    private FlexBoxLayout mainLayout;
    private TextField fullReelsCountsField;
    private TextField totalVisionRejectField;
    private TextField partialUnitInReelsField;
    private TextField residualLotNumberField;
    private Button submitButton;

    public TiTNRResidualPage()
    {
        this(VaadinUserInterfaceRegistration.getUserInterfaceModel(TiUIModel.class));
    }

    public TiTNRResidualPage(TiUIModel model)
    {
        this._model = model;
        setId(CLASS_NAME);
        setViewContent(createContent());
    }

    public TiTNRResidualPage(TiProcessJob job, TiContainer container)
    {
        _job = job;
        _container = container;
        setId(CLASS_NAME);
        setViewContent(createContent());
    }

    public static TiTNRResidualPage createTiTNRResidualPage(TiProcessJob job, TiContainer container)
    {
        return new TiTNRResidualPage(job, container);
    }

    private Component createContent()
    {
        mainLayout = new FlexBoxLayout();
        mainLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        TiUtils.applyMainLayoutMargin(mainLayout);

        fullReelsCountsField = new TextField();
        fullReelsCountsField.setPlaceholder("Enter Full Reel Quantity (Prime Lot)");
        fullReelsCountsField.setWidth("250px");
        fullReelsCountsField.setValueChangeMode(ValueChangeMode.EAGER);
        fullReelsCountsField.setRequired(true);
        fullReelsCountsField.setRequiredIndicatorVisible(true);
        fullReelsCountsField.setAllowedCharPattern("[0-9]");

        totalVisionRejectField = new TextField();
        totalVisionRejectField.setPlaceholder("Enter Total Vision Reject");
        totalVisionRejectField.setWidth("250px");
        totalVisionRejectField.setValueChangeMode(ValueChangeMode.EAGER);
        totalVisionRejectField.setRequired(true);
        totalVisionRejectField.setRequiredIndicatorVisible(true);
        totalVisionRejectField.setAllowedCharPattern("[0-9]");

        partialUnitInReelsField = new TextField();
        partialUnitInReelsField.setPlaceholder("Enter Partial Unit in Reels (Unprocessed Qty)");
        partialUnitInReelsField.setWidth("250px");
        partialUnitInReelsField.setValueChangeMode(ValueChangeMode.EAGER);
        partialUnitInReelsField.setRequired(true);
        partialUnitInReelsField.setRequiredIndicatorVisible(true);
        partialUnitInReelsField.setAllowedCharPattern("[0-9]");

        residualLotNumberField = new TextField();
        residualLotNumberField.setPlaceholder("Enter Residual Lot ID");
        residualLotNumberField.setWidth("250px");
        residualLotNumberField.setValueChangeMode(ValueChangeMode.EAGER);

        if (_container != null)
        {
            Integer fullReelQty = _container.getFullReelQty();
            if (fullReelQty > 0)
            {
                fullReelsCountsField.setValue(String.valueOf(fullReelQty));
            }

            Integer totalVisionReject = _container.getTotalVisionReject();
            if (totalVisionReject >= 0)
            {
                totalVisionRejectField.setValue(String.valueOf(totalVisionReject));
            }

            Integer tiUnprocessedQty = _container.getTiUnprocessedQty();
            if (tiUnprocessedQty >= 0)
            {
                partialUnitInReelsField.setValue(String.valueOf(tiUnprocessedQty));
            }

            String tiResidueLot = _container.getTiResidueLot();
            if (!tiResidueLot.isEmpty())
            {
                residualLotNumberField.setValue(tiResidueLot);
            }
        }

        fullReelsCountsField.addValueChangeListener(event -> {
            if (_container != null)
            {
                String value = event.getValue();
                int qty = value.isEmpty() ? 0 : Integer.parseInt(value);
                DomainObjects.access(() -> {
                    _container.setFullReelQty(qty);
                    _container.setTNRResidualCompleted(false);
                });
            }
        });

        totalVisionRejectField.addValueChangeListener(event -> {
            if (_container != null)
            {
                String value = event.getValue();
                int qty = value.isEmpty() ? 0 : Integer.parseInt(value);
                DomainObjects.access(() -> {
                    _container.setTotalVisionReject(qty);
                    _container.setTNRResidualCompleted(false);
                });
            }
        });

        partialUnitInReelsField.addValueChangeListener(event -> {
            if (_container != null)
            {
                String value = event.getValue();
                int qty = value.isEmpty() ? 0 : Integer.parseInt(value);
                DomainObjects.access(() -> {
                    _container.setTiUnprocessedQty(qty);
                    _container.setTNRResidualCompleted(false);
                });
            }
        });

        residualLotNumberField.addValueChangeListener(event -> {
            if (_container != null)
            {
                String value = event.getValue();
                DomainObjects.access(() -> {
                    _container.setTiResidueLot(value);
                    _container.setTNRResidualCompleted(false);
                });
            }
        });

        FormLayout formLayout = new FormLayout();
        formLayout.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        formLayout.addFormItem(fullReelsCountsField, "Full Reel Quantity (Prime Lot)");
        formLayout.addFormItem(totalVisionRejectField, "Total Vision Reject");
        formLayout.addFormItem(partialUnitInReelsField, "Partial Unit in Reels (Unprocessed Qty)");
        formLayout.addFormItem(residualLotNumberField, "Residual Lot ID");

        submitButton = UIUtils.createPrimaryButton(PacAllI18n.localize(TiTNRResidualPage.class, "CommonUiPage.Submit.Label"));
        submitButton.addClickListener(event -> {
            try
            {
                triggerSubmit();
                SnackBar snackBar = SnackBar.createSuccess(
                    PacAllI18n.localize(TiTNRResidualPage.class, "CommonUiPage.Success.Title"),
                    PacAllI18n.localize(TiTNRResidualPage.class, "TiTNRResidualPage.Submit.Success"),
                    Notification.Position.BOTTOM_END);
                snackBar.setDuration(3000);
                snackBar.open();
            }
            catch (Exception exception)
            {
                handleException(PacAllI18n.localize(TiTNRResidualPage.class, "CommonUiPage.ErrorOnAction.Title"), exception);
            }
        });

        FlexBoxLayout actionLayout = new FlexBoxLayout();
        actionLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        actionLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        actionLayout.setMargin(Top.L);
        actionLayout.add(submitButton);

        mainLayout.add(formLayout, actionLayout);
        return mainLayout;
    }

    public TiContainer getContainer()
    {
        if (_container != null)
        {
            return _container;
        }
        else
        {
            Optional<TiContainer> mainContainer = _job.getMainContainer();
            if (mainContainer.isPresent())
            {
                TiContainer tiContainer = mainContainer.get();
                return tiContainer;
            }
            else
            {
                String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, _job.getId());
                throw new RuntimeException(localizedMessage);
            }
        }
    }

    private void handleException(String title, Throwable th)
    {
        ErrorManager.handleError(th, this);
        Throwable rootCause = TiUtils.getExceptionRootCause(th);
        String message = rootCause.getMessage();
        NotificationDialog errorOnAction = NotificationDialog.createError(title, message);
        errorOnAction.open();
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT, sortSequence = 0,
            input = {@DeoParameter(id = DeoConstant.PARAM_TI_CONTAINER, type = TiContainer.class)})
    public void triggerSubmit()
            throws DeoExecutionException
    {
        boolean hasError = false;

        if (fullReelsCountsField.getValue().isEmpty())
        {
            fullReelsCountsField.setInvalid(true);
            fullReelsCountsField.setErrorMessage("Full Reel Quantity (Prime Lot) is required");
            hasError = true;
        }
        else
        {
            fullReelsCountsField.setInvalid(false);
        }

        if (totalVisionRejectField.getValue().isEmpty())
        {
            totalVisionRejectField.setInvalid(true);
            totalVisionRejectField.setErrorMessage("Total Vision Reject is required");
            hasError = true;
        }
        else
        {
            totalVisionRejectField.setInvalid(false);
        }

        if (partialUnitInReelsField.getValue().isEmpty())
        {
            partialUnitInReelsField.setInvalid(true);
            partialUnitInReelsField.setErrorMessage("Partial Unit in Reels (Unprocessed Qty) is required");
            hasError = true;
        }
        else
        {
            partialUnitInReelsField.setInvalid(false);
        }

        residualLotNumberField.setInvalid(false);

        if (hasError)
        {
            throw new DeoExecutionException("Please fill in all required fields before submitting");
        }

        boolean hasResidualLotNumber = !residualLotNumberField.getValue().isEmpty();

        TiContainer residualLot = null;
        if (hasResidualLotNumber)
        {
            try
            {
                residualLot = triggerResidualLot();
            }
            catch (DeoExecutionException exception)
            {
                residualLotNumberField.setInvalid(true);
                residualLotNumberField.setErrorMessage("Residual Lot ID '" + residualLotNumberField.getValue() + "' does not exist in MES");
                throw exception;
            }
        }

        String residualLotNumber = residualLotNumberField.getValue();
        DomainObjects.access(() -> _container.setTiResidueLot(residualLotNumber));
        DomainObjects.access(() -> _container.setTNRResidualCompleted(true));

        int residualLotQty = hasResidualLotNumber ? residualLot.getQty().intValue() : 0;
        int fullReelsCounts = Integer.parseInt(fullReelsCountsField.getValue());
        int tiSpq = Integer.parseInt(_container.getPropertyContainer().getString("TI_SPQ", "0"));
        int containerQty = _container.getQty().intValue();
        int reelQty = fullReelsCounts * tiSpq;
        int totalVisionReject = Integer.parseInt(totalVisionRejectField.getValue());
        int primePartialQtyCounts = containerQty - reelQty;
        int partialUnitInReels = Integer.parseInt(partialUnitInReelsField.getValue());
        int acceptableQty = reelQty + primePartialQtyCounts + residualLotQty - totalVisionReject - partialUnitInReels;
        final int trackoutQty = residualLotQty >= totalVisionReject
            ? acceptableQty + totalVisionReject + partialUnitInReels - residualLotQty
            : acceptableQty + partialUnitInReels;

        DomainObjects.access(() -> _container.setTNRTrackOutQty(trackoutQty));

        if (reelQty > containerQty)
        {
            throw new DeoExecutionException("Full Reel Quantity " + fullReelsCounts + " x TI_SPQ " + tiSpq + " = " + reelQty + " exceeds container Qty " + containerQty);
        }

        for (TiLotBinProcess lotBinProcess : _container.getLotBinProcess())
        {
            if (OpcenterConstant.MES_BIN_ACCEPTABLE.equals(lotBinProcess.getBinCategory()))
            {
                DomainObjects.access(() -> lotBinProcess.setBinQty(String.valueOf(acceptableQty)));
                DomainObjects.access(() -> _container.setAcceptableQty(acceptableQty));
                break;
            }
        }

        if (totalVisionReject > containerQty)
        {
            throw new DeoExecutionException("Total Vision Reject " + totalVisionReject + " exceeds container Qty " + containerQty);
        }

        for (TiLotBinProcess lotBinProcess : _container.getLotBinProcess())
        {
            if (OpcenterConstant.MES_BIN_VISION_REJ.equals(lotBinProcess.getRejectType()))
            {
                DomainObjects.access(() -> lotBinProcess.setBinQty(String.valueOf(totalVisionReject)));
                break;
            }
        }

        DomainObjects.access(() -> _container.setFullReelQty(fullReelsCounts));
        DomainObjects.access(() -> _container.setTotalVisionReject(totalVisionReject));
        DomainObjects.access(() -> _container.setTiUnprocessedQty(partialUnitInReels));
        DomainObjects.access(() -> _container.setResidualLotQty(residualLotQty));

        Map<String, Object> bindingMap = new HashMap<>();
        Map<String, Object> parameters = new HashMap<>();
        bindingMap.put(DeoConstant.PARAM_TI_CONTAINER, _container);
        getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT, bindingMap);
    }
    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_VERIFY_RESIDUAL, sortSequence = 1,
            input = {
                    @DeoParameter(id = DeoConstant.PARAM_RESIDUAL_LOT_NUMBER, type = String.class)}
                        , result = @DeoParameter(id = DeoConstant.PARAM_CONTAINER_ID, type = TiContainer.class))
    public TiContainer triggerResidualLot()
            throws DeoExecutionException
    {
        Map<String, Object> bindingMap = new HashMap<>();

        bindingMap.put(DeoConstant.PARAM_RESIDUAL_LOT_NUMBER, residualLotNumberField.getValue());
        return (TiContainer) getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_VERIFY_RESIDUAL, bindingMap);
    }

    @Override
    public String getTabLabelText() {
        return PacAllI18n.localize(TiStartWaferExchangerPage.class, "CommonUiPage.TNRResidual.Label");
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
