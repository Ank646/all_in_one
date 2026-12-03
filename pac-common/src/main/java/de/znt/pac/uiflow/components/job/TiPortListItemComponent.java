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

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.icon.VaadinIcon;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.pac.TiConfig;
import de.znt.pac.uiflow.component.BindableLabel;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.util.UIUtils;
import de.znt.pac.uiflow.util.size.Horizontal;
import de.znt.pac.uiflow.util.size.Top;

public class TiPortListItemComponent
    extends TiJobListItemComponent
{
    private static final String CLASS_NAME = "job-list-item";

    NativeLabel port;

    public TiPortListItemComponent(EquipmentPortResource portResource, TiProcessJob job)
    {
        super(portResource, job);
    }

    /**
     * Creates the first layout containing LotId
     */
    @Override
    protected void initFirstRow(boolean deleteButtonVisibility)
    {
        BindableLabel id = getIdLabel();
        if (id == null)
        {
            id = new BindableLabel();
            id.setClassName(CLASS_NAME + "__id");

            setIdLabel(id);
        }

        Button deleteButton = getDeleteButton();
        if (deleteButton == null)
        {
            deleteButton = UIUtils.createErrorButton(VaadinIcon.TRASH);
            deleteButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            deleteButton.addClassName(CLASS_NAME + "__delete-button");
            deleteButton.setVisible(deleteButtonVisibility);

            setDeleteButton(deleteButton);
        }

        port = new NativeLabel();
        EquipmentPortResource portResource = getPortResource();
        if (portResource != null)
        {
            port.setText(portResource.getId());

            String portResourceAlias = TiConfig.getPortResourceAlias(portResource.getId());
            if (portResourceAlias.length() > 0)
            {
                port.setText(portResourceAlias);
            }
        }
        port.setClassName(CLASS_NAME + "__id");

        FlexBoxLayout left = new FlexBoxLayout(port);
        left.setWidth("50%");
        left.setJustifyContentMode(JustifyContentMode.START);

        FlexBoxLayout right = new FlexBoxLayout(deleteButton);
        right.setWidth("50%");
        right.setJustifyContentMode(JustifyContentMode.END);

        FlexBoxLayout firstRowLayout = new FlexBoxLayout(left, right);
        firstRowLayout.setFlexDirection(FlexDirection.ROW);

        FlexBoxLayout center = new FlexBoxLayout(id);
        center.setJustifyContentMode(JustifyContentMode.START);

        FlexBoxLayout columnLayout = new FlexBoxLayout(firstRowLayout, center);
        columnLayout.setFlexDirection(FlexDirection.COLUMN);
        columnLayout.setMargin(Horizontal.RESPONSIVE_M, Top.S);
        add(columnLayout);
    }

    @Override
    protected void initStepRecipeLabel(boolean hide)
    {
        super.initStepRecipeLabel(true);
    }

    @Override
    public void initBinder(boolean displayCarrier, EquipmentPortResource portResource)
    {
        super.initBinder(true, portResource);
    }
}
