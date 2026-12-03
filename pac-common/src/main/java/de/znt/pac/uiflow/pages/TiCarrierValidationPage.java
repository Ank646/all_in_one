package de.znt.pac.uiflow.pages;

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

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.data.provider.DataCommunicator;
import com.vaadin.flow.data.provider.ListDataProvider;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.Carrier;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoParameter;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.deo.annotations.DeoTrigger;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.ti.scenario.TiScenario;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@DeoProvider(id = TiCarrierValidationPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = {@DeoCategory(id = TiCarrierValidationPage.DEO_TRIGGER_CATEGORY, sortSequence = 4)
    })
public class TiCarrierValidationPage extends TiMagazineRegistrationPage implements TiPageSessionCleanupMixin
{
    public static final  String DEO_TRIGGER_PROVIDER               = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY               = "CarrierValidation";
    private static final String DEO_TRIGGER_SUBMIT                 = "Submit";

    private static final String DEO_PARAMETER_CONTAINER     = "TiContainer";
    private static final String DEO_PARAMETER_MAGAZINE_LIST = "MagazineList";
    private static final String DEO_PARAMETER_WAFERRING_LIST = "WaferRingList";

    public TiCarrierValidationPage(TiProcessJob job, TiContainer container)
    {
        super(job, container);
    }

    public static TiCarrierValidationPage createTiCarrierValidationPage(TiProcessJob job, TiContainer container)
    {
        return new TiCarrierValidationPage(job, container);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiCarrierValidationPage.class, "TiCarrierValidationPage.ValidateCarrier.label");
    }

    @Override
    protected void submitMagazine(TiContainer container, Grid<Carrier> localCarrierGrid, Grid<Carrier> localWaferRingGrid)
        throws DeoExecutionException
    {
        triggerSubmitMagazineId();
    }

    @DeoTrigger(category = DEO_TRIGGER_CATEGORY, id = DEO_TRIGGER_SUBMIT, sortSequence = 0,
        input = {@DeoParameter(id = DEO_PARAMETER_CONTAINER, type = TiContainer.class),
                 @DeoParameter(id = DEO_PARAMETER_MAGAZINE_LIST, type = ArrayList.class),
                 @DeoParameter(id = DEO_PARAMETER_WAFERRING_LIST, type = ArrayList.class)})
    public void triggerSubmitMagazineId()
        throws DeoExecutionException
    {
        ListDataProvider<Carrier> dataProviderCarrier = (ListDataProvider<Carrier>) getCarrierGrid().getDataProvider();
        ArrayList<Carrier> magazineArrayList = new ArrayList<>(dataProviderCarrier.getItems());

        ListDataProvider<Carrier> dataProviderWaferRing = (ListDataProvider<Carrier>) getWaferRingGrid().getDataProvider();
        ArrayList<Carrier> waferRingArrayList = new ArrayList<>(dataProviderWaferRing.getItems());

        Map<String, Object> bindingMap = new HashMap<>();
        bindingMap.put(DEO_PARAMETER_CONTAINER, getContainer());
        bindingMap.put(DEO_PARAMETER_MAGAZINE_LIST, magazineArrayList);
        bindingMap.put(DEO_PARAMETER_WAFERRING_LIST, waferRingArrayList);
        getDeoEventDispatcher().notifyEvent(DEO_TRIGGER_PROVIDER, DEO_TRIGGER_CATEGORY, DEO_TRIGGER_SUBMIT, bindingMap);
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
