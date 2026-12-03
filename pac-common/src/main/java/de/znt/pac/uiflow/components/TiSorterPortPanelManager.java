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

import com.vaadin.flow.data.provider.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class TiSorterPortPanelManager
{
    private final List<TiSorterPortPanel> _sorterPortPanelList = new ArrayList<>();
    private final List<String>            _childLotPool        = new ArrayList<>();
    private       int                     _childLotCounter     = 1;

    public void register(TiSorterPortPanel panel)
    {
        _sorterPortPanelList.add(panel);
    }

    public List<TiSorterPortPanel.SorterPortData> getSelectedWafersFromOtherPorts(String currentPortId)
    {
        return _sorterPortPanelList.stream()
                                   .filter(p -> !p.getPortId().equals(currentPortId))
                                   .flatMap(p -> p.getSelectedWafers().stream())
                                   .collect(Collectors.toList());
    }

    public Optional<TiSorterPortPanel> getPanelByPortId(String portId)
    {
        return _sorterPortPanelList.stream()
                                   .filter(p -> p.getPortId().equals(portId))
                                   .findFirst();
    }

    public List<String> getChildLotPool()
    {
        return _childLotPool;
    }

    public String getNextUnusedChildPort()
    {
        String reusablePort = getChildLotPool().stream()
                                               .filter(port -> getAllPanels().stream()
                                                                             .flatMap(p -> p.getGrid().getDataProvider().fetch(new Query<>()))
                                                                             .noneMatch(data -> port.equals(data.getTargetLot()))
                                               )
                                               .findFirst()
                                               .orElse(null);

        String assignedPort;
        if (reusablePort != null)
        {
            assignedPort = reusablePort;
        }
        else
        {
            assignedPort = getNextNewChildLot();
        }

        return assignedPort;
    }

    public String getNextNewChildLot()
    {
        String name = "Child_" + _childLotCounter++;
        if (!_childLotPool.contains(name))
        {
            _childLotPool.add(name);
        }
        return name;
    }

    public List<TiSorterPortPanel.SorterPortData> getAllSelectedWafers()
    {
        return _sorterPortPanelList.stream()
                                   .flatMap(panel -> panel.getSelectedWafers().stream())
                                   .collect(Collectors.toList());
    }

    public List<TiSorterPortPanel> getAllPanels()
    {
        return _sorterPortPanelList;
    }

    public List<TiSorterPortPanel.SorterPortData> getAllAssignedWafers()
    {
        return getAllPanels().stream()
                             .flatMap(panel -> panel.getGrid().getDataProvider().fetch(new Query<>()))
                             .filter(data -> data.getWaferId() != null && !data.getWaferId().isEmpty() && data.getTargetLot() != null)
                             .collect(Collectors.toList());
    }

}
