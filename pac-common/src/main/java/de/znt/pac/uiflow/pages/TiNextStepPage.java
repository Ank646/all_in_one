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

package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.html.NativeLabel;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.pac.PacConfig;
import de.znt.pac.TiCommonI18n;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.resources.i18n.PacAllI18n;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class TiNextStepPage
    extends TiWipBasePage
    implements TiPageSessionCleanupMixin
{
    private static final String PROPERTY_NEXT_STEP_DETAIL = "WIP.NextStepDetails.Properties";

    private TiProcessJob processJob;
    private TiContainer  container;

    public TiNextStepPage(TiProcessJob job, TiContainer container)
    {
        super(job, container, false);
        this.processJob = job;
        this.container = container;
        getActionLayout().setVisible(false);
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_NEXT_STEP_POST_INIT, sortSequence = 11,
        input = {
            @DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = DEO_PARAMETER_PROCESSJOB, type = TiProcessJob.class)
        })
    public void initPostAction()
    {
        TiContainer localContainer = container;
        if (localContainer == null)
        {
            localContainer = getMainContainer();
        }

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, localContainer);
        bindingMap.put(DEO_PARAMETER_PROCESSJOB, processJob);
        try
        {
            getDeoEventDispatcher().notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_NEXT_STEP_POST_INIT, bindingMap);
        }
        catch (DeoExecutionException e)
        {
            throw new RuntimeException(e);
        }
    }

    private TiContainer getMainContainer()
    {
        Optional<TiContainer> mainContainer = processJob.getMainContainer();
        if (mainContainer.isPresent())
        {
            TiContainer tiContainer = mainContainer.get();
            return tiContainer;
        }
        else
        {
            String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, processJob.getId());
            throw new RuntimeException(localizedMessage);
        }
    }

    @Override
    protected String[] getDisplayItem()
    {
        return PacConfig.getStringArrayProperty(PROPERTY_NEXT_STEP_DETAIL, "", ",");
    }

    public static TiNextStepPage createTiNextStepPage(TiProcessJob job, TiContainer container, boolean useMainContainer)
    {
        TiContainer localContainer = container;
        if (useMainContainer)
        {
            localContainer = null;
        }
        return new TiNextStepPage(job, localContainer);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiNextStepPage.class, "CommonUiPage.NextStep.Label"); //TI_DEV: convert to I18N
    }

    @Override
    protected NativeLabel createWipInstruction(String wipInstruction, TiContainer localContainer, boolean displayWipInstruction)
    {
        return super.createWipInstruction(wipInstruction, localContainer, false);
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
