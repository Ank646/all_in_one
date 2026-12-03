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

package de.znt.pac.uiflow.components.tester;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.listbox.ListBox;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.button.DisableButtonClickListener;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.session.PacUI;
import de.znt.pac.uiflow.tester.definition.ParameterDefinition;
import de.znt.pac.uiflow.tester.model.TesterModel;
import de.znt.pac.uiflow.tester.model.TesterParameter;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Left;
import de.znt.pac.uiflow.util.size.Right;
import de.znt.pac.uiflow.util.size.Top;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static de.znt.pac.uiflow.util.size.Uniform.RESPONSIVE_M;
import static java.lang.String.format;

public class TiTriggerListComponent
    extends SplitLayout
{
    private static final String BUTTON_FIRE_DEO_TRIGGER_TEXT = "TriggerListComponent.Button.FireDeoTrigger.Text";
    private final Log _logger = LogFactory.getLog(getClass());
    private final TesterModel _testerModel;
    private final HashMap<TesterParameter, AbstractField<?, ?>> _parameters = new HashMap<>();

    private static final long serialVersionUID = 1L;
    private Div lastMessageArea;
    private Checkbox checkBoxDeleteMessages;
    private Button fireDeoTriggerButton;
    private FormLayout bindingParametersForm;
    private NativeLabel triggerDescription;
    private ListBox<String> triggerList;
    private Button reloadButton;
    private ProgressBar progressBar;
    private ComboBox<String> triggerCategoryComboBox;

    /**
     * Constructor
     *
     * @param testerModel the model
     */
    public TiTriggerListComponent(TesterModel testerModel)
    {
        _testerModel = testerModel;
        setWidthFull();

        addToPrimary(buildTriggerPanel());
        addToSecondary(buildExecutionPanel());
        replaceBindingParameterTextFields();

        initClickListeners();

        setSplitterPosition(30);
        checkBoxDeleteMessages.setValue(true);
        addDetachListener(event -> testerModel.close());
        addMessage();
    }

    private void initClickListeners()
    {
        fireDeoTriggerButton.setText(PacAllI18n.localize(TriggerListComponent.class, BUTTON_FIRE_DEO_TRIGGER_TEXT));
        fireDeoTriggerButton.setIcon(VaadinIcon.SHARE.create());
        fireDeoTriggerButton.addClickListener(new DisableButtonClickListener(event -> {
            String selectedTrigger = getTriggerList().getValue();

            PacUI.access(this, () -> {
                if (checkBoxDeleteMessages.getValue())
                {
                    setLastMessage("");
                }
                progressBar.setVisible(true);
            });
            _testerModel.resetLastMessage();

            AtomicReference<Exception> executionReference = new AtomicReference<>();
            DomainObjects.access(() -> {
                try
                {
                    _testerModel.fireTrigger(selectedTrigger);
                }
                catch (Exception e)
                {
                    executionReference.set(e);
                }
            });

            Exception exception = executionReference.get();
            if (exception != null)
            {
                getLogger().debug(format("Executing tester trigger '%s' failed.", selectedTrigger), exception);
                PacUI.access(TiTriggerListComponent.this, () -> {
                    String errorMessage = exception.getLocalizedMessage();
                    Throwable cause = exception.getCause();
                    while (cause != null)
                    {
                        errorMessage = cause.getMessage();
                        cause = cause.getCause();
                    }
                    NotificationDialog.createError(PacAllI18n.localize(DisableButtonClickListener.class, "Dialog.Error.Title"), errorMessage).open();
                });
            }

            addMessage();
            PacUI.access(this, () -> progressBar.setVisible(false));
        }));
        fireDeoTriggerButton.setEnabled(false);
    }

    private FlexBoxLayout buildTriggerPanel()
    {
        reloadButton = UIUtils.createTertiaryButton(VaadinIcon.REFRESH);
        reloadButton.setWidth("max-content");
        triggerList = new ListBox<>();
        triggerList.setMinHeight("10px");
        triggerCategoryComboBox = new ComboBox<>();
        triggerCategoryComboBox.getStyle().set("margin-left", "12px");
        triggerCategoryComboBox.getStyle().set("flex-grow", "1");

        FlexBoxLayout topBar = new FlexBoxLayout(triggerCategoryComboBox, reloadButton);
        topBar.setMargin(RESPONSIVE_M);
        topBar.setFlexDirection(FlexLayout.FlexDirection.ROW);

        FlexBoxLayout triggerPanel = new FlexBoxLayout(topBar, triggerList);
        triggerPanel.setMargin(RESPONSIVE_M);
        triggerPanel.setFlexDirection(FlexLayout.FlexDirection.COLUMN);

        triggerCategoryComboBox.setItems(_testerModel.getTriggerCategoryNames());
        triggerCategoryComboBox.addValueChangeListener(e -> fillTriggerList());
        _testerModel.getFirstTriggerCategoryName().ifPresent(c -> triggerCategoryComboBox.setValue(c));

        return triggerPanel;
    }

    private FlexLayout buildExecutionPanel()
    {
        FlexBoxLayout paramsLayout = new FlexBoxLayout();
        paramsLayout.setMargin(Top.RESPONSIVE_M, Left.RESPONSIVE_M, Right.RESPONSIVE_M);
        paramsLayout.setFlexDirection(FlexLayout.FlexDirection.COLUMN);
        paramsLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        paramsLayout.setSizeFull();

        triggerDescription = new NativeLabel();
        paramsLayout.add(triggerDescription);

        bindingParametersForm = buildBindingParametersPanel();
        paramsLayout.add(bindingParametersForm);

        fireDeoTriggerButton = new Button();
        fireDeoTriggerButton.setText("Button");
        paramsLayout.add(fireDeoTriggerButton);

        checkBoxDeleteMessages = new Checkbox();
        checkBoxDeleteMessages.setLabel("Delete messages before execution");
        paramsLayout.add(checkBoxDeleteMessages);

        progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        paramsLayout.add(progressBar);

        paramsLayout.add(new Hr());

        lastMessageArea = new Div();
        lastMessageArea.setMinHeight("10px");
        lastMessageArea.getStyle().set("margin-bottom", "10px");
        paramsLayout.add(lastMessageArea);

        paramsLayout.setAlignSelf(FlexComponent.Alignment.START, fireDeoTriggerButton, checkBoxDeleteMessages);
        paramsLayout.setFlexGrow(0, triggerDescription, bindingParametersForm, fireDeoTriggerButton, checkBoxDeleteMessages);
        paramsLayout.setFlexShrink(0, triggerDescription, bindingParametersForm, fireDeoTriggerButton, checkBoxDeleteMessages);
        paramsLayout.setFlexGrow(1, lastMessageArea);

        return paramsLayout;
    }

    private FormLayout buildBindingParametersPanel()
    {
        bindingParametersForm = new FormLayout();
        bindingParametersForm.getClassNames().add("z-ParameterPanel");
        bindingParametersForm.setWidthFull();
        bindingParametersForm.setMinWidth("10px");
        bindingParametersForm.setMinHeight("10px");

        return bindingParametersForm;
    }

    private void fillTriggerList()
    {
        String category = triggerCategoryComboBox.getValue();

        _testerModel.setActiveCategory(category);

        triggerList.setItems(_testerModel.getTriggerNames());
        triggerList.addValueChangeListener(new TiTriggerListComponent.TriggerSelectionChangedListener());
    }

    private void replaceBindingParameterTextFields()
    {
        String selectedTrigger = getTriggerList().getValue();

        getLogger().debug("updateBindingParameters(): selected Trigger ID = " + selectedTrigger);
        List<TesterParameter> bindingParameters = _testerModel.getTriggerParameters(selectedTrigger);

        FormLayout bindingParameterForm = getBindingParametersPanel();
        bindingParameterForm.removeAll();
        if (selectedTrigger != null)
        {
            String text = _testerModel.getTriggerDescription(selectedTrigger);
            triggerDescription.setText(text);
            triggerDescription.getElement().getStyle().set("margin-top", "10px");
            triggerDescription.getElement().getStyle().set("color", "var(--lumo-secondary-text-color)");
            triggerDescription.setVisible(!text.isEmpty());
        }

        _parameters.clear();
        for (TesterParameter parameterInfo : bindingParameters)
        {
            getLogger().debug("updateBindingParameters(): adding binding parameter with ID " + parameterInfo.getName());

            if (parameterInfo.getFieldType() == ParameterDefinition.FieldType.TEXTAREA)
            {
                TextArea textArea = new TextArea();
                textArea.addClassName("z-bindingParameter");
                if (parameterInfo.getValue() != null)
                {
                    textArea.setValue(parameterInfo.getValue());
                }
                textArea.setLabel(parameterInfo.getName() + " (" + parameterInfo.getType() + ") " + parameterInfo.getDescription());
                textArea.setWidthFull();
                textArea.addValueChangeListener(new TiTriggerListComponent.ParameterValueChangedListener());
                bindingParameterForm.add(textArea);
                _parameters.put(parameterInfo, textArea);
            }
            else if (parameterInfo.getType().equalsIgnoreCase("Boolean"))
            {
                Checkbox chkBox = new Checkbox();
                chkBox.addClassName("z-bindingParameter");
                if (parameterInfo.getValue() != null)
                {
                    chkBox.setValue(Boolean.valueOf(parameterInfo.getValue()));
                }
                chkBox.setLabel(parameterInfo.getName() + " (" + parameterInfo.getType() + ") " + parameterInfo.getDescription());
                chkBox.setWidthFull();
                chkBox.addValueChangeListener(new TiTriggerListComponent.ParameterBooleanValueChangedListener());
                chkBox.getElement().setAttribute("title", parameterInfo.getDescription());
                bindingParameterForm.add(chkBox);
                _parameters.put(parameterInfo, chkBox);
            }
            else if (parameterInfo.getType().equalsIgnoreCase("Integer"))
            {
                NumberField numberField = new NumberField();
                numberField.addClassName("z-bindingParameter");
                if (parameterInfo.getValue() != null)
                {
                    numberField.setValue(Double.valueOf(parameterInfo.getValue()));
                }
                numberField.setLabel(parameterInfo.getName() + " (" + parameterInfo.getType() + ") " + parameterInfo.getDescription());
                numberField.setWidthFull();
                numberField.addValueChangeListener(new TiTriggerListComponent.ParameterNumberValueChangedListener());
                numberField.getElement().setAttribute("title", parameterInfo.getDescription());
                bindingParameterForm.add(numberField);
                _parameters.put(parameterInfo, numberField);
            }
            else
            {
                if (parameterInfo.getDescription().contains("Selection:"))
                {
                    List<String> option = new ArrayList<>();
                    String[] split = parameterInfo.getDescription().split(":");
                    String[] split1 = split[1].split(",");
                    for (int i = 0; i < split1.length; i++)
                    {
                        option.add(split1[i]);
                    }

                    ComboBox selection = new ComboBox();
                    selection.setItems(option);
                    selection.addClassName("z-bindingParameter");
                    if (parameterInfo.getValue() != null)
                    {
                        selection.setValue(parameterInfo.getValue());
                    }
                    selection.setLabel(parameterInfo.getName() + " (" + parameterInfo.getType() + ") " + parameterInfo.getDescription());
                    selection.setWidthFull();
                    selection.addValueChangeListener(new TiTriggerListComponent.ParameterValueChangedListener());
                    selection.getElement().setAttribute("title", parameterInfo.getDescription());
                    bindingParameterForm.add(selection);
                    _parameters.put(parameterInfo, selection);
                }
                else
                {
                    TextField textField = new TextField();
                    textField.addClassName("z-bindingParameter");
                    if (parameterInfo.getValue() != null)
                    {
                        textField.setValue(parameterInfo.getValue());
                    }
                    textField.setLabel(parameterInfo.getName() + " (" + parameterInfo.getType() + ") " + parameterInfo.getDescription());
                    textField.setWidthFull();
                    textField.addValueChangeListener(new TiTriggerListComponent.ParameterValueChangedListener());
                    textField.getElement().setAttribute("title", parameterInfo.getDescription());
                    bindingParameterForm.add(textField);
                    _parameters.put(parameterInfo, textField);
                }
            }
        }
    }

    private void addMessage()
    {
        String message = _testerModel.getLastMessage();

        PacUI.access(this, () -> {
            String innerHtml = lastMessageArea.getElement().getProperty("innerHTML");
            if (!checkBoxDeleteMessages.getValue())
            {
                setLastMessage(innerHtml + "<br/>" + new SimpleDateFormat().format(new Date()) + " Trigger: '" + getTriggerList().getValue() + "'<br/>" + message);
            }
            else
            {
                setLastMessage(message);
            }
        });
    }

    private void enableFireDeoTriggerIfTriggerIsSelected(Object selection)
    {
        boolean enabled = selection != null;

        fireDeoTriggerButton.setEnabled(enabled);
    }

    private void updateParameterValue(AbstractField<?, ?> source)
    {
        for (Map.Entry<TesterParameter, AbstractField<?, ?>> entry : _parameters.entrySet())
        {
            if (entry.getValue().equals(source))
            {
                TesterParameter parameterVM = entry.getKey();
                Object parameterValue = source.getValue();
                getLogger().debug(format("updateParameterValueOnViewModel(): update parameter '%s' with value '%s'", parameterVM.getName(), parameterValue));
                parameterVM.setValue(parameterValue + "");
            }
        }
    }

    /**
     * ValueChangeListener for trigger selection
     */
    public class TriggerSelectionChangedListener
        implements HasValue.ValueChangeListener<HasValue.ValueChangeEvent<String>>
    {
        private static final long serialVersionUID = 1L;

        @Override
        public void valueChanged(HasValue.ValueChangeEvent<String> event)
        {
            getLogger().debug("valueChange(): selection changed");
            Object selection = getTriggerList().getValue();
            replaceBindingParameterTextFields();
            enableFireDeoTriggerIfTriggerIsSelected(selection);
            setLastMessage("");
        }
    }

    /**
     * ValueChangeListener for binding parameters
     */
    public class ParameterValueChangedListener
        implements HasValue.ValueChangeListener<HasValue.ValueChangeEvent<String>>
    {
        private static final long serialVersionUID = 1L;

        @Override
        public void valueChanged(HasValue.ValueChangeEvent<String> event)
        {
            updateParameterValue((AbstractField<?, ?>) event.getHasValue());
        }
    }

    public class ParameterBooleanValueChangedListener
        implements HasValue.ValueChangeListener<HasValue.ValueChangeEvent<Boolean>>
    {
        private static final long serialVersionUID = 1L;

        @Override
        public void valueChanged(HasValue.ValueChangeEvent<Boolean> event)
        {
            updateParameterValue((AbstractField<?, ?>) event.getHasValue());
        }
    }

    public class ParameterNumberValueChangedListener
        implements HasValue.ValueChangeListener<HasValue.ValueChangeEvent<Double>>
    {
        private static final long serialVersionUID = 1L;

        @Override
        public void valueChanged(HasValue.ValueChangeEvent<Double> event)
        {
            updateParameterValue((AbstractField<?, ?>) event.getHasValue());
        }
    }

    private void setLastMessage(String message)
    {
        lastMessageArea.getElement().setProperty("innerHTML", message);
    }

    private Log getLogger()
    {
        return _logger;
    }

    public Button getReloadButton()
    {
        return reloadButton;
    }

    public ListBox<String> getTriggerList()
    {
        return triggerList;
    }

    public ComboBox<String> getTriggerCategoryComboBox()
    {
        return triggerCategoryComboBox;
    }

    public FormLayout getBindingParametersPanel()
    {
        return bindingParametersForm;
    }
}
