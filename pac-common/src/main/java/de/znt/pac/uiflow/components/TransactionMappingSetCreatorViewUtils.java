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

package de.znt.pac.uiflow.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import de.znt.pac.uiflow.model.TiUIModel;
import de.znt.pac.uiflow.util.UIUtils;

import java.util.List;

public class TransactionMappingSetCreatorViewUtils
    extends TiViewUtils
{
    public static void createDialogRemoveSourceSchema(TiUIModel uiModel, List<String> sourceSchemaData, String sourceSchema, Grid<String> sourceGrid, TextField mappingSetNameTxt, TextField targetSchemaSelect, Button okBtn,
                                                      Select<String> ddlScenario)
    {
        Button btnRemove = UIUtils.createPrimaryButton("Remove");
        Dialog dialog = showConfirmationDialog("Remove Source Schema", "Please confirm to remove. (" + sourceSchema + ")", btnRemove);

        btnRemove.addClickListener(event -> {
            sourceSchemaData.remove(sourceSchema);
            sourceGrid.getDataProvider().refreshAll();
            dialog.close();

            if (isValidInput(mappingSetNameTxt, sourceGrid, targetSchemaSelect, ddlScenario))
            {
                okBtn.setEnabled(true);
            }
            else
            {
                okBtn.setEnabled(false);
            }
        });

        dialog.open();
    }
}
