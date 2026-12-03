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

package de.znt.pac.uiflow.pages;

import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.ActionDialog;

public class TiCompleteWaferExchangerPage
    extends TiStartWaferExchangerPage
    implements TiPageSessionCleanupMixin
{

    public TiCompleteWaferExchangerPage(TiProcessJob job)
    {
        super(job);
    }

    @Override
    protected void registerActionListener()
    {
        cancel.addClickListener(event -> {
            ActionDialog dialog = ActionDialog.createWarn(PacAllI18n.localize(TiWipBasePage.class, "CommonUiPage.AbortOperation.Label"), PacAllI18n.localize(TiWipBasePage.class, "TiWipBasePage.AbortContainer.Message", getContainer().getId()));
            dialog.hideReject();
            dialog.getConfirm().addClickListener(l -> {
                cancelWaferExchanger();
            });
            dialog.open();
        });
    }

    @Override
    protected void populateUIFromData()
    {
        super.populateUIFromData();
    }

    @Override
    public void querySelectionType()
    {
        // Do nothing
    }

    @Override
    protected void updateTabSheet(boolean readOnly)
    {
        super.updateTabSheet(true); //TI_DEV: override parent class
    }

    @Override
    protected void changeWaferExchangerOperation(String operation)
    {
        super.changeWaferExchangerOperation(PacAllI18n.localize(TiCompleteWaferExchangerPage.class, "TiCompleteWaferExchangerPage.WaferExchanger.Success")); //TI_DEV: convert to I18N
    }

    public static TiCompleteWaferExchangerPage createTiCompleteWaferExchangerPage(TiProcessJob job)
    {
        return new TiCompleteWaferExchangerPage(job);
    }

    public String getTabLabelText()
    {
        return PacAllI18n.localize("TiCompleteWaferExchangerPage.Tab.Label");
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
