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

package de.znt.pac.uiflow.components;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.html.Span;
import de.znt.pac.uiflow.component.BindableLabel;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;

@CssImport(value = "./styles/ti-status-block.css")
public class TiStatusBlock
    extends FlexBoxLayout
{
    private static final String PROPERTY_ID = "Id";
    private              String CLASS_NAME  = "status-block";

    NativeLabel   caption;
    BindableLabel state;
    Span          spanObject;

    public enum State
    {
        E10_STATE, COMM_STATE, CONTROL_STATE, SUB_STATE_1, SUB_STATE_2, PROCESS_STATE, ACCESS_MODE
    }

    public TiStatusBlock(String caption)
    {
        this(caption, false);
    }

    public TiStatusBlock(String caption, boolean displayChamberStatus)
    {
        setClassName(CLASS_NAME);
        getStyle().set("border", "1px solid #C0C8D1");

        this.caption = new NativeLabel(caption);
        this.caption.setClassName(CLASS_NAME + "__caption");
        add(this.caption);

        if (displayChamberStatus)
        {
            spanObject = new Span();
            spanObject.getStyle().set("cursor", "pointer");
            spanObject.setClassName(CLASS_NAME + "__state-label");

            add(spanObject);
        }
        else
        {
            state = new BindableLabel();
            state.setClassName(CLASS_NAME + "__state-label");
            add(state);
        }
    }

    public void setClassName(BindableLabel state, String cssStyle)
    {
        UI ui = UI.getCurrent();
        if (ui != null)
        {
            ui.access(() -> {
                String prevClassName = state.getClassName();
                state.removeClassName(prevClassName);
                state.setClassName(CLASS_NAME + "__state-label-" + cssStyle);
            });
        }
    }

    public void setClassName(Span state, String cssStyle)
    {
        UI ui = UI.getCurrent();
        if (ui != null)
        {
            ui.access(() -> {
                String prevClassName = state.getClassName();
                state.removeClassName(prevClassName);
                state.setClassName(CLASS_NAME + "__state-label-" + cssStyle);
            });
        }
    }

    public BindableLabel getState()
    {
        return state;
    }

    public Span getSpanObject()
    {
        return spanObject;
    }
}
