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

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.NativeLabel;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.pac.resources.i18n.PacAllI18n;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TiSmsPiecePartPage
    extends TiWipBasePage
    implements TiPageSessionCleanupMixin
{

    private TiProcessJob processJob;
    private TiContainer  container;

    public TiSmsPiecePartPage(TiProcessJob job, TiContainer container)
    {
        super(job, container, false);
        this.processJob = job;
        this.container = container;
        getActionLayout().setVisible(false);
        setViewContent(createParamGrid(container));
    }

//    {displayLabel, key1[, key2, ...]}  — values for all keys are joined with a colon
    private static final String[][] CONTAINER_PROPERTY_ROWS = {
        {"Device",      "Product"},
        {"Current Lot", "Id"},
        {"Login Time",  "DOStateTime_Tracked In"},
        {"Tool Qty",    "TrackInQty"},
        {"Logpoint",    "Logpoint", "Logpoint Description"},
        {"Operation",   "Operation", "Operation Description"}
    };

    private Grid<ParamRow> createParamGrid(TiContainer container)
    {
        Grid<ParamRow> grid = new Grid<>(ParamRow.class, false);
        grid.addThemeVariants(GridVariant.LUMO_COMPACT);
        grid.addColumn(ParamRow::getDescription).setHeader("Description").setFlexGrow(1);
        grid.addColumn(ParamRow::getValue).setHeader("Value").setFlexGrow(2);
        grid.setWidthFull();
        grid.setAllRowsVisible(true);

        List<ParamRow> rows = new ArrayList<>();

        for (String[] entry : CONTAINER_PROPERTY_ROWS)
        {
            String label = entry[0];
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < entry.length; i++)
            {
                String v = container.getPropertyContainer().getValueAsString(entry[i], "");
                if (!v.isBlank())
                {
                    if (sb.length() > 0) sb.append(":");
                    sb.append(formatValue(entry[i], v));
                }
            }
            if (sb.length() > 0)
            {
                rows.add(new ParamRow(label, sb.toString()));
            }
        }

        container.getParamNameInfo().stream()
            .filter(p -> !p.getPropertyContainer().getString("Description", "").isBlank()
                      && p.getParamValueArray().length > 0
                      && p.getPropertyContainer().getString("Source", "").equals("SpecLot"))
            .map(p -> new ParamRow(
                p.getPropertyContainer().getString("Description", ""),
                String.join(", ", p.getParamValueArray())))
            .forEach(rows::add);

        grid.setItems(rows);
        return grid;
    }

    private static String formatValue(String key, String value)
    {
        if (key.startsWith("DOStateTime_"))
        {
            try
            {
                long epochMs = Long.parseLong(value);
                return new SimpleDateFormat("MM/dd/yy HH:mm:ss").format(new Date(epochMs));
            }
            catch (NumberFormatException e)
            {
                return value;
            }
        }
        return value;
    }

    private static class ParamRow
    {
        private final String description;
        private final String value;

        ParamRow(String description, String value)
        {
            this.description = description;
            this.value = value;
        }

        String getDescription() { return description; }
        String getValue()       { return value; }
    }

    public static TiSmsPiecePartPage createTiSmsPiecePartPage(TiProcessJob job, TiContainer container)
    {
        return new TiSmsPiecePartPage(job, container);
    }

    @Override
    public String getTabLabelText()
    {
        return PacAllI18n.localize(TiSmsPiecePartPage.class, "TiSmsPiecePartPage.Tab.Label"); //TI_DEV: convert to I18N
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
