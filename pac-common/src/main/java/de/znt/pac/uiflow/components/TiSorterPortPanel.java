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

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.ComboBoxVariant;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.dialog.DialogVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.HeaderRow;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeLabel;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.theme.lumo.LumoIcon;
import de.znt.discretemfg.domainobject.material.Carrier;
import de.znt.discretemfg.domainobject.material.Item;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.discretemfg.domainobject.material.TiContainerState;
import de.znt.pac.domainobject.wrapper.TiItemWrapper;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.dialog.NotificationDialog;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.navigation.bar.TitleBar;
import de.znt.pac.uiflow.util.UIUtils;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@CssImport(value = "./styles/ti-slot-mapping-dialog.css")
public class TiSorterPortPanel
    extends VerticalLayout
{
    private       Grid<SorterPortData>     _grid = new Grid<>(SorterPortData.class);
    private final String                   _portId;
    private       TiSorterPortPanelManager _panelManager;

    public TiSorterPortPanel(String portId, Carrier carrier, TiContainer tiContainer, int startSlot, int endSlot, Consumer<TiSorterPortPanel> onCreateChild, boolean disableSelection)
    {
        setHeight(null);
        //        setWidth("calc(33.33% - 10px)");
        setPadding(false);

        this._portId = portId;

        _grid.setId(portId);
        List<SorterPortData> dataList = new ArrayList<>();

        for (int i = startSlot; i <= endSlot; i++)
        {
            String waferId = "";
            String processJob = "";

            if (carrier != null)
            {
                Optional<Item> optItem = carrier.getItemByInputSlot(i);
                if (optItem.isPresent())
                {
                    Item item = optItem.get();
                    waferId = item.getScribeId();
                    processJob = tiContainer.getDOParent().getId();

                    SorterPortData sorterPortData = new SorterPortData(item);
                    sorterPortData.isSelected = false;
                    sorterPortData.slotNo = i;
                    sorterPortData.waferId = waferId;
                    sorterPortData.setProcessJob(processJob);
                    dataList.add(sorterPortData);
                }
            }
        }

        _grid.setItems(dataList);
        _grid.setAllRowsVisible(true);

        _grid.setClassNameGenerator(item -> {
            if (item.getTargetLot() != null)
            {
                return "Message-Warning"; // Blue: assigned out
            }
            else if (item.getFromPort() != null && !_portId.equals(item.getFromPort()))
            {
                return "Message-Success"; // Green: assigned in
            }
            return null;
        });

        _grid.removeAllColumns();

        String keyAll = PacAllI18n.localize("TiSorterPortPanel.All.Label");
        // Checkbox column
        boolean visible = !disableSelection;
        Grid.Column<SorterPortData> checkCol = _grid.addColumn(
            new ComponentRenderer<>(this::getCheckRow)
        ).setHeader(keyAll).setAutoWidth(true).setFlexGrow(0).setSortable(false).setKey(keyAll);
        checkCol.setVisible(visible);

        // Other columns with correct header method
        Grid.Column<SorterPortData> slotCol = _grid.addColumn(SorterPortData::getSlotNo)
                                                   .setHeader(PacAllI18n.localize("TiSorterPortPanel.Slot.Label")).setAutoWidth(true).setFlexGrow(0);

        Grid.Column<SorterPortData> waferIdCol = _grid.addColumn(SorterPortData::getWaferId)
                                                      .setHeader(PacAllI18n.localize("TiSorterPortPanel.WaferId.Label")).setAutoWidth(true).setFlexGrow(1).setWidth("100%").setResizable(true);

        String childColHeader = PacAllI18n.localize("TiSorterPortPanel.ChildPort.Label");
        Grid.Column<SorterPortData> childPortCol = _grid.addColumn(
            new ComponentRenderer<>(item -> {
                ComboBox<String> comboBox = new ComboBox<>();
                comboBox.setItems(_panelManager.getChildLotPool());
                comboBox.setPlaceholder("");
                comboBox.setClearButtonVisible(true);
                String targetLot = item.getTargetLot();
                comboBox.setValue(targetLot);
                comboBox.setWidth("130px");
                comboBox.addThemeVariants(ComboBoxVariant.LUMO_SMALL);

                comboBox.addValueChangeListener(event -> {
                    String value = event.getValue();
                    item.setTargetLot(value);
                    if (targetLot == null || targetLot.isEmpty())
                    {
                        item.clearData();
                    }

                    ((ListDataProvider<SorterPortData>) _grid.getDataProvider()).refreshItem(item);
                });

                Button assignBtn = new Button(LumoIcon.ORDERED_LIST.create());
                assignBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
                assignBtn.getStyle().set("padding", "0").set("margin-left", "5px");

                assignBtn.addClickListener(e -> {
                    new TiSlotMappingDialog(dataList, item).open();
                });

                if (tiContainer.isState(TiContainerState.COMPLETED))
                {
                    assignBtn.setVisible(false);
                }

                HorizontalLayout layout = new HorizontalLayout(comboBox, assignBtn);
                layout.setPadding(false);
                layout.setSpacing(false);
                layout.setAlignItems(Alignment.CENTER);

                return layout;
            })
        ).setHeader(childColHeader).setAutoWidth(true).setFlexGrow(0).setResizable(true);

        // Add "Select All" checkbox to the header
        HeaderRow headerRow = _grid.getHeaderRows().get(0);
        Checkbox checkAllBox = getCheckAll();
        headerRow.getCell(checkCol).setComponent(checkAllBox);

        Button assignButton = new Button(LumoIcon.PLUS.create());
        assignButton.setEnabled(true);
        assignButton.addThemeVariants(ButtonVariant.LUMO_ICON);
        assignButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        assignButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        assignButton.setTooltipText(PacAllI18n.localize("TiSorterPortPanel.Assign.Button"));
        assignButton.addClickListener(e -> {
            if (_panelManager == null)
            {
                return;
            }

            List<SorterPortData> selected = _panelManager.getAllSelectedWafers();

            if (selected.isEmpty())
            {
                return;
            }

            String childPort = _panelManager.getNextUnusedChildPort();

            // Assign selected rows to this child port
            for (SorterPortData slot : selected)
            {
                slot.setTargetLot(childPort);
                slot.fromSlotNo = slot.slotNo;
                slot.toSlotNo = slot.slotNo;
                //                slot.isSelected = false;
            }

            for (TiSorterPortPanel panel : _panelManager.getAllPanels())
            {
                ((ListDataProvider<SorterPortData>) panel.getGrid().getDataProvider()).refreshAll();
            }

        });

        FlexBoxLayout childColLayout = new FlexBoxLayout(new NativeLabel(childColHeader), assignButton);
        childColLayout.setJustifyContentMode(JustifyContentMode.BETWEEN);
        childColLayout.setFlexDirection(FlexLayout.FlexDirection.ROW);
        childColLayout.setAlignItems(Alignment.CENTER);
        //        childColLayout.setSpacing(Horizontal.XS);
        //        childColLayout.setPadding(Horizontal.XS);
        //        childColLayout.setWidthFull();

        headerRow.getCell(childPortCol).setComponent(childColLayout);

        _grid.setSizeFull();
        _grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        _grid.addThemeVariants(GridVariant.LUMO_COLUMN_BORDERS);
        _grid.addThemeVariants(GridVariant.LUMO_COMPACT);
        add(_grid);
    }

    public List<SorterPortData> getSelectedWafers()
    {
        List<SorterPortData> selectedWaferList = new ArrayList<>();
        _grid.getDataProvider().fetch(new Query<>()).forEach(data -> {
            String targetLot = data.getTargetLot();
            if (data.getIsSelected() && !data.getWaferId().isEmpty() && (targetLot == null || targetLot.length() == 0))
            {
                String fromPort = data.getFromPort();
                if (fromPort == null || fromPort.length() == 0)
                {
                    data.setFromPort(_portId);
                }
                selectedWaferList.add(data);
            }

        });
        return selectedWaferList;
    }

    public String getPortId()
    {
        return _portId;
    }

    public void setPanelManager(TiSorterPortPanelManager panelManager)
    {
        _panelManager = panelManager;
    }

    private Checkbox getCheckRow(SorterPortData sorterPortData)
    {
        Checkbox checkbox = sorterPortData.getCheckbox();

        if (checkbox == null)
        {
            boolean isAlreadyAssigned = sorterPortData.getWaferId() != null &&
                                        !sorterPortData.getWaferId().isEmpty() &&
                                        sorterPortData.getTargetLot() != null;

            checkbox = new Checkbox(isAlreadyAssigned);
            checkbox.setEnabled(!isAlreadyAssigned);

            checkbox.addValueChangeListener(event -> {
                if (!isAlreadyAssigned)
                {
                    sorterPortData.isSelected = event.getValue();
                }
            });

            sorterPortData.setCheckbox(checkbox);

            if (isAlreadyAssigned)
            {
                sorterPortData.setSelected();
            }
        }

        return checkbox;
    }

    private Checkbox getCheckAll()
    {
        Checkbox checkAll = new Checkbox("");
        checkAll.addValueChangeListener(event -> {
            boolean selected = event.getValue();
            ListDataProvider<SorterPortData> provider = (ListDataProvider<SorterPortData>) _grid.getDataProvider();

            Collection<SorterPortData> providerItems = provider.getItems();

            provider.refreshAll();

            providerItems.forEach(data -> {
                boolean waferIdNotNull = data.getWaferId() != null;
                boolean waferIdNotEmpty = !data.getWaferId().isEmpty();
                boolean targetLotIsNull = data.getTargetLot() == null;
                boolean isAssignable = waferIdNotNull &&
                                       waferIdNotEmpty &&
                                       targetLotIsNull;
                data.isSelected = selected && isAssignable;
                Checkbox checkbox = data.getCheckbox();
                if (checkbox != null && checkbox.isEnabled())
                {
                    checkbox.setValue(data.isSelected);
                }
            });
        });

        return checkAll;
    }

    public Grid<SorterPortData> getGrid()
    {
        return _grid;
    }

    public void setGrid(Grid<SorterPortData> grid)
    {
        this._grid = grid;
    }

    public static class SorterPortData
    {
        public  boolean  isSelected;
        public  int      slotNo;
        public  String   waferId;
        public  String   processJob;
        public  String   fromPort;
        public  String   targetLot;
        public  int      fromSlotNo;
        public  int      toSlotNo;
        public  String   sortingJob;
        public  String   recipe;
        public  Item     item;
        private Checkbox checkbox;

        public void setCheckbox(Checkbox checkbox)
        {
            this.checkbox = checkbox;
        }

        public Checkbox getCheckbox()
        {
            return this.checkbox;
        }

        public SorterPortData(Item item)
        {
            this.item = item;
        }

        public boolean getIsSelected()
        {
            return isSelected;
        }

        public void setSelected()
        {
            isSelected = true;
        }

        public int getSlotNo()
        {
            return slotNo;
        }

        public String getWaferId()
        {
            return waferId;
        }

        public String getProcessJob()
        {
            return processJob;
        }

        public void setProcessJob(String processJob)
        {
            this.processJob = processJob;
        }

        public String getFromPort()
        {
            return fromPort;
        }

        public void setFromPort(String fromPort)
        {
            this.fromPort = fromPort;
        }

        public String getTargetLot()
        {
            String sortingTargetLot = new TiItemWrapper(item).getSortingTargetLot();
            if (sortingTargetLot != null && sortingTargetLot.length() > 0)
            {
                targetLot = sortingTargetLot;
            }
            return targetLot;
        }

        public void setTargetLot(String targetLot)
        {
            this.targetLot = targetLot;
        }

        public void updateItemWithSortingTargetLot()
        {
            new TiItemWrapper(item).setSortingTargetLot(targetLot);
        }

        public int getFromSlotNo()
        {
            return fromSlotNo;
        }

        public int getToSlotNo()
        {
            return toSlotNo;
        }

        public void clearData()
        {
            toSlotNo = 0;
            fromSlotNo = 0;
        }

        public void setSortingJob(String sortingJob)
        {
            this.sortingJob = sortingJob;
        }

        public String getSortingJob()
        {
            return this.sortingJob;
        }

        public void setRecipe(String recipe)
        {
            this.recipe = recipe;
        }

        public String getRecipe()
        {
            return this.recipe;
        }
    }

    public class TiSlotMappingDialog
        extends Dialog
    {

        private final Grid<SorterPortData> sourceGrid = new Grid<>();
        private final Grid<TargetSlot>     targetGrid = new Grid<>();

        private       SorterPortData       selectedSource = null;
        private final List<SorterPortData> sourceWafers;
        private final List<TargetSlot>     targetSlots    = new ArrayList<>();

        public TiSlotMappingDialog(List<SorterPortData> allPortData, SorterPortData clickedItem)
        {
            setModal(true);
            setDraggable(false);
            setResizable(false);
            setCloseOnEsc(false);
            setCloseOnOutsideClick(false);
            setWidth("900px");
            //            setHeightFull();-

            String targetLot = clickedItem.getTargetLot();
            sourceWafers = allPortData.stream()
                                      .filter(data -> targetLot.equals(data.getTargetLot()))
                                      .collect(Collectors.toList());

            List<Integer> validSlotNos = allPortData.stream()
                                                    .filter(data -> targetLot.equals(data.getTargetLot()))
                                                    .map(SorterPortData::getSlotNo)
                                                    .collect(Collectors.toList());

            Map<Integer, TargetSlot> slotMap = new HashMap<>();
            for (int i = 1; i <= 25; i++)
            {
                TargetSlot slot = new TargetSlot(i);
                targetSlots.add(slot);
                slotMap.put(i, slot);
            }

            for (SorterPortData wafer : sourceWafers)
            {
                if (wafer.getToSlotNo() > 0)
                {
                    TargetSlot slot = slotMap.get(wafer.getToSlotNo());
                    if (slot != null)
                    {
                        slot.assign(wafer);
                    }
                }
            }

            TitleBar titleBar = new TitleBar("Assign Target Slot");
            titleBar.setWidthFull();
            titleBar.getStyle().set("flex-shrink", "0");
            UIUtils.setTheme("zTheme", titleBar);

            HorizontalLayout content = createContent();
            content.setHeightFull();

            VerticalLayout dialogLayout = new VerticalLayout(content);
            dialogLayout.setDefaultHorizontalComponentAlignment(Alignment.CENTER);
            dialogLayout.setSizeFull();

            Div mainLayout = new Div(titleBar, dialogLayout);
            mainLayout.setSizeFull();
            mainLayout.getStyle().set("display", "flex");
            mainLayout.getStyle().set("flex-direction", "column");

            add(mainLayout);
            addThemeVariants(DialogVariant.LUMO_NO_PADDING);

            getFooter().add(createFooter());
        }

        private HorizontalLayout createContent()
        {
            HorizontalLayout layout = new HorizontalLayout();
            layout.setSizeFull();
            layout.setSpacing(true);
            layout.setPadding(true);

            // Source grid
            sourceGrid.setAllRowsVisible(true);
            sourceGrid.setItems(sourceWafers);
            sourceGrid.addColumn(SorterPortData::getSlotNo).setHeader("Source Slot").setAutoWidth(true);
            sourceGrid.addColumn(SorterPortData::getWaferId).setHeader("Wafer ID").setAutoWidth(true);
            sourceGrid.setSelectionMode(Grid.SelectionMode.SINGLE);

            sourceGrid.setClassNameGenerator(source -> {
                if (source == selectedSource)
                {
                    return "highlighted-source";
                }
                return null;
            });

            sourceGrid.addSelectionListener(event -> {
                SorterPortData oldSelection = selectedSource;
                selectedSource = event.getFirstSelectedItem().orElse(null);

                if (oldSelection != null)
                {
                    sourceGrid.getDataProvider().refreshItem(oldSelection);
                }
                if (selectedSource != null)
                {
                    sourceGrid.getDataProvider().refreshItem(selectedSource);
                }
                targetGrid.getDataProvider().refreshAll();
            });

            // Target grid
            targetGrid.setAllRowsVisible(true);
            targetGrid.setItems(targetSlots);
            targetGrid.addColumn(TargetSlot::getSlotNoLabel).setHeader("Target Slot").setAutoWidth(true);
            targetGrid.addColumn(TargetSlot::getAssignedWaferId).setHeader("Assigned Wafer").setAutoWidth(true);
            targetGrid.setSelectionMode(Grid.SelectionMode.NONE);

            targetGrid.setClassNameGenerator(target -> {
                if (target.isAssigned())
                {
                    return "assigned-slot";
                }
                return null;
            });

            targetGrid.addItemClickListener(event -> {
                if (selectedSource == null)
                {
                    NotificationDialog.createInfo("No Wafer Selected", "Please select a wafer first.").open();
                    return;
                }

                TargetSlot clicked = event.getItem();
                if (clicked.isAssigned())
                {
                    NotificationDialog.createError("Slot Occupied", "Target slot " + clicked.slotNo + " is already assigned.").open();
                    return;
                }

                // unassign old slot
                targetSlots.forEach(slot -> {
                    if (slot.getAssigned() == selectedSource)
                    {
                        slot.unassign();
                    }
                });

                clicked.assign(selectedSource);
                selectedSource.toSlotNo = clicked.slotNo;
                targetGrid.getDataProvider().refreshAll();
            });

            layout.add(sourceGrid, targetGrid);
            layout.setFlexGrow(1, sourceGrid, targetGrid);
            return layout;
        }

        private Component createFooter()
        {
            Button ok = new Button("OK", e -> {
                close();
            });
            ok.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            HorizontalLayout footer = new HorizontalLayout(ok);
            footer.setWidthFull();
            footer.setJustifyContentMode(JustifyContentMode.END);
            footer.setPadding(false);
            footer.setMargin(false);
            return footer;
        }

        private class TargetSlot
        {
            private final int            slotNo;
            private       SorterPortData assigned;

            public TargetSlot(int slotNo)
            {
                this.slotNo = slotNo;
            }

            public String getSlotNoLabel()
            {
                return "Slot " + slotNo;
            }

            public String getAssignedWaferId()
            {
                return assigned != null ? assigned.getWaferId() : "";
            }

            public void assign(SorterPortData data)
            {
                this.assigned = data;
            }

            public void unassign()
            {
                this.assigned = null;
            }

            public boolean isAssigned()
            {
                return assigned != null;
            }

            public SorterPortData getAssigned()
            {
                return assigned;
            }
        }
    }
}

