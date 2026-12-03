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

package de.znt.discretemfg.domainobject.material;

import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.job.TiProcessJobManager;
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource;
import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.domainobject.DomainObject;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.wrapper.TiItemWrapper;
import de.znt.pac.mapping.data.SortingJobTypeSchemaItem;
import de.znt.pac.uiflow.components.TiSorterPortPanel;
import de.znt.pac.uiflow.pages.TiWaferExchangerInstructionPage;
import de.znt.pac.util.TiSorterUtility;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

public class TiWorkflowManager
{
    @Autowired(required = true)
    protected DomainObjectManager _domainObjectManager;

    private final Log _logger = LogFactory.getLog(getClass());

    @PostConstruct
    protected void initialize()
    {
        _domainObjectManager.addType(TiWorkflow.TYPE);
    }

    public TiWorkflow addWorkflow(String workflow)
        throws DuplicateItemException
    {
        TiWorkflow tiWorkflow = new TiWorkflow(workflow);
        _domainObjectManager.add(tiWorkflow);

        return tiWorkflow;
    }

    public void addWorkflow(TiWorkflow workflow)
        throws DuplicateItemException
    {
        _domainObjectManager.add(workflow);
    }

    public TiWorkflow getWorkflow(String workflow)
    {
        TiWorkflow domainObject = _domainObjectManager.get(TiWorkflow.TYPE, workflow);
        return domainObject;
    }

    private int getSourcePort(List<TiSorterPortPanel.SorterPortData> dataList)
    {
        return dataList.stream()
                       .map(TiSorterPortPanel.SorterPortData::getFromPort)
                       .filter(Objects::nonNull)
                       .findFirst()
                       .map(Integer::parseInt)
                       .orElse(-1);
    }

    private String getProcessJob(List<TiSorterPortPanel.SorterPortData> dataList)
    {
        return dataList.stream()
                       .map(TiSorterPortPanel.SorterPortData::getProcessJob)
                       .filter(Objects::nonNull)
                       .findFirst()
                       .orElse(null);
    }

    private String getRecipe(List<TiSorterPortPanel.SorterPortData> dataList)
    {
        return dataList.stream()
                       .map(TiSorterPortPanel.SorterPortData::getRecipe)
                       .filter(Objects::nonNull)
                       .findFirst()
                       .orElse(null);
    }

    public void removeAllWorkflows()
    {
        List<DomainObject> list = _domainObjectManager.getAll(TiWorkflow.TYPE);
        list.stream().collect(Collectors.toList()).forEach(domainObject -> _domainObjectManager.remove(domainObject));
    }

    public void removeWorkflowsByProcessJob(String processJob)
    {
        List<TiWorkflow> list = _domainObjectManager.getAll(TiWorkflow.TYPE);
        list.stream().collect(Collectors.toList()).forEach(domainObject -> {
            if (domainObject.getProcessJob().equals(processJob))
            {
                _domainObjectManager.remove(domainObject);
            }
        });
    }

    public List<TiWorkflow> getWorkflowsByProcessJob(String processJob)
    {
        List<TiWorkflow> processJobWorkflows = new ArrayList<>();
        List<TiWorkflow> list = _domainObjectManager.getAll(TiWorkflow.TYPE);
        list.stream().collect(Collectors.toList()).forEach(domainObject -> {
            if (domainObject.getProcessJob().equals(processJob))
            {
                processJobWorkflows.add(domainObject);
            }
        });

        return processJobWorkflows;
    }

    public LinkedHashMap<String, String> getWorkflowPortCarriers(TiProcessJob processJob, List<EquipmentPortResource> portResourceList)
    {
        LinkedHashMap<String, String> portCarrierMap = new LinkedHashMap<>();

        List<TiWorkflow> list = _domainObjectManager.getAll(TiWorkflow.TYPE);

        list.stream()
            .filter(wf -> wf.getProcessJob().equals(processJob.getId()))
            .forEach(wf -> {
                int sourcePort = wf.getSourcePort();
                if (!portCarrierMap.containsKey(String.valueOf(sourcePort)))
                {
                    EquipmentPortResource sourceResource = portResourceList.stream()
                                                                           .filter(port -> port.getPtn() == sourcePort)
                                                                           .findFirst()
                                                                           .orElse(null);

                    if (sourceResource != null && sourceResource.getCurrentCarrierId() != null && !sourceResource.getCurrentCarrierId().isEmpty())
                    {
                        portCarrierMap.put(String.valueOf(sourcePort), sourceResource.getCurrentCarrierId());
                    }
                }

                int destPort = wf.getDestinationPort();
                if (destPort >= 0 && !portCarrierMap.containsKey(String.valueOf(destPort)))
                {
                    EquipmentPortResource destResource = portResourceList.stream()
                                                                         .filter(port -> port.getPtn() == destPort)
                                                                         .findFirst()
                                                                         .orElse(null);

                    if (destResource != null && destResource.getCurrentCarrierId() != null && !destResource.getCurrentCarrierId().isEmpty())
                    {
                        portCarrierMap.put(String.valueOf(destPort), destResource.getCurrentCarrierId());
                    }
                }
            });

        return portCarrierMap;
    }

    public List<TiWorkflow> buildInitialWorkflows(TiProcessJobManager tiProcessJobManager, List<EquipmentPortResource> portResourceList, List<TiSorterPortPanel.SorterPortData> portDataList, List<SortingJobTypeSchemaItem> schemaSteps)
        throws DuplicateItemException
    {
        List<TiWorkflow> workflows = new ArrayList<>();
        List<TiSorterPortPanel.SorterPortData> selected = portDataList.stream().filter(TiSorterPortPanel.SorterPortData::getIsSelected).collect(Collectors.toList());

        for (SortingJobTypeSchemaItem step : schemaSteps)
        {
            String processJob = getProcessJob(selected);
            String action = step.getName();
            String trigger = step.getTrigger().value();
            String objectType = step.getObjectType().value();
            String object = objectType;
            int sourcePort = getSourcePort(selected);
            String recipe = getRecipe(selected);

            if (trigger.equals("Once"))
            {
                List<Integer> waferSlots = selected.stream()
                                                   .map(TiSorterPortPanel.SorterPortData::getSlotNo)
                                                   .collect(Collectors.toList());

                TiWorkflow wf = new TiWorkflow(action);
                wf.setProcessJob(processJob);
                wf.setAction(action);
                wf.setTrigger(trigger);
                wf.setWaferSlots(waferSlots);
                wf.setSourcePort(sourcePort);
                wf.setDestinationPort(-1);
                wf.setRecipe(recipe);
                if (object.equalsIgnoreCase("Source"))
                {
                    wf.setDestinationPort(sourcePort);
                }

                addWorkflow(wf);
                workflows.add(wf);
            }
            else if (trigger.equals("Individual"))
            {
                Map<String, List<TiSorterPortPanel.SorterPortData>> grouped = selected.stream().collect(Collectors.groupingBy(TiSorterPortPanel.SorterPortData::getTargetLot, LinkedHashMap::new, Collectors.toList()));

                for (Map.Entry<String, List<TiSorterPortPanel.SorterPortData>> entry : grouped.entrySet())
                {
                    List<Integer> waferSlots = entry.getValue().stream()
                                                    .map(TiSorterPortPanel.SorterPortData::getSlotNo)
                                                    .collect(Collectors.toList());

                    String id = action + "_" + entry.getKey();

                    TiWorkflow wf = new TiWorkflow(id);
                    wf.setProcessJob(processJob);
                    wf.setAction(action);
                    wf.setTrigger(trigger);
                    wf.setWaferSlots(waferSlots);
                    wf.setSourcePort(getSourcePort(entry.getValue()));
                    wf.setDestinationPort(-1);
                    wf.setRecipe(recipe);
                    if (object.equalsIgnoreCase("Source"))
                    {
                        wf.setDestinationPort(sourcePort);
                    }
                    entry.getValue().forEach(slot -> {
                        String processJobId = processJob;
                        int itemSlot = slot.getFromSlotNo();
                        int toSlotNo = slot.getToSlotNo();
                        Item item = setItemSortingDetail(tiProcessJobManager, processJobId, itemSlot, toSlotNo);
                        if (item != null)
                        {
                            wf.addItem(item);
                        }
                        else
                        {
                            // Item not found
                        }
                    });

                    addWorkflow(wf);
                    workflows.add(wf);
                }
            }
        }

        return workflows;
    }

    private Item setItemSortingDetail(TiProcessJobManager tiProcessJobManager, String processJobId, int itemSlot, int toSlotNo)
    {
        Optional<TiProcessJob> processJobOptional = tiProcessJobManager.getProcessJob(processJobId);
        if (processJobOptional.isPresent())
        {
            TiProcessJob tiProcessJob = processJobOptional.get();
            Optional<TiContainer> mainContainerOptional = tiProcessJob.getMainContainer();
            if (mainContainerOptional.isPresent())
            {
                TiContainer tiContainer = mainContainerOptional.get();
                String carrierId = tiContainer.getCarrierId();
                Optional<Carrier> carrierById = tiProcessJob.getCarrierById(carrierId);
                if (carrierById.isPresent())
                {
                    Carrier carrier = carrierById.get();
                    Optional<Item> itemByInputSlot = carrier.getItemByInputSlot(itemSlot);
                    if (itemByInputSlot.isPresent())
                    {
                        Item item = itemByInputSlot.get();
                        TiItemWrapper tiItemWrapper = new TiItemWrapper(item);
                        tiItemWrapper.setSortingTargetSlot(toSlotNo);

                        return item;
                    }
                }
            }
        }

        return null;
    }

    /*private int[] checkAvailablePortByJob(List<EquipmentPortResource> portResourceList)
    {
        List<Integer> emptyPort = new ArrayList();
        portResourceList.forEach(portResource -> {
            String currentCarrierId = portResource.getCurrentCarrierId();
            if (currentCarrierId.length() == 0)
            {
                emptyPort.add(portResource.getPtn());
            }
        });
        return emptyPort.stream().mapToInt(Integer::intValue).toArray();
    }*/

    public TiWorkflow getCurrentWorkflow()
    {
        List<TiWorkflow> all = _domainObjectManager.getAll(TiWorkflow.TYPE);
        if (all.size() > 0)
        {
            return (TiWorkflow) all.get(0);
        }

        return null;
    }

    public List<TiWorkflow> getWorkflows()
    {
        List<TiWorkflow> all = _domainObjectManager.getAll(TiWorkflow.TYPE);
        if (all.size() > 0)
        {
            return all;
        }

        return null;
    }

    public List<TiWorkflow> getPendingWorkflows()
    {
        List<TiWorkflow> all = _domainObjectManager.getAll(TiWorkflow.TYPE);
        return all;
    }

    public List<TiWaferExchangerInstructionPage.PortInfo> processNextWorkflow(EquipmentPortResolver portResolver, List<EquipmentPortResource> allPorts, TiProcessJobManager tiProcessJobManager)
    {
        List<TiWaferExchangerInstructionPage.PortInfo> messageList = new ArrayList<>();
        TiWorkflow workflow = getCurrentWorkflow();
        if (workflow == null)
        {
            for (EquipmentPortResource port : allPorts)
            {
                String currentCarrierId = port.getCurrentCarrierId();
                if (currentCarrierId != null && !currentCarrierId.isEmpty())
                {
                    String message = TiSorterUtility.constructUnloadMessageForPort("carrier", port.getPtn());
                    if (!isMessageExist(messageList, message))
                    {
                        messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Waiting", port.getPtn()));
                    }
                }
            }

            return messageList;
        }

        List<TiWorkflow> pendingWorkflows = getPendingWorkflows();
        for (TiWorkflow tiWorkflow : pendingWorkflows)
        {
            int sourcePortNo = tiWorkflow.getSourcePort();
            int destPortNo = tiWorkflow.getDestinationPort();

            boolean isSamePort = sourcePortNo == destPortNo;

            EquipmentPortResource sourceResource = portResolver.resolve(sourcePortNo);
            EquipmentPortResource targetResource = (destPortNo >= 0) ? portResolver.resolve(destPortNo) : null;

            boolean hasSourceCarrier = sourceResource != null && (sourceResource.getCurrentCarrierId() != null && sourceResource.getCurrentCarrierId().length() > 0);
            boolean hasTargetCarrier = targetResource != null && (targetResource.getCurrentCarrierId() != null && targetResource.getCurrentCarrierId().length() > 0);

            if (isSamePort)
            {
                if (!hasSourceCarrier)
                {
                    String message = TiSorterUtility.constructLoadMessageForPort("source", sourcePortNo);
                    if (!isMessageExist(messageList, message))
                    {
                        messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Waiting", sourcePortNo));
                    }
                }
                else
                {
                    if (!isSourcePortStillNeeded(sourcePortNo))
                    {
                        String message = TiSorterUtility.constructUnloadMessageForPort("source", sourcePortNo);
                        if (!isMessageExist(messageList, message))
                        {
                            messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Waiting", sourcePortNo));
                        }
                    }
                    else
                    {
                        if (hasSourceCarrier)
                        {
                            String message = TiSorterUtility.constructKeepSourceCarrierForPort(sourcePortNo, getNextWorkflowIdUsingSource(sourcePortNo));
                            if (!isMessageExist(messageList, message))
                            {
                                messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Information", sourcePortNo));
                            }
                        }
                        else
                        {
                            String message = TiSorterUtility.constructLoadMessageForPort("source", sourcePortNo);
                            if (!isMessageExist(messageList, message))
                            {
                                messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Waiting", sourcePortNo));
                            }
                        }
                    }
                }
            }
            else
            {
                // Source handling
                if (!hasSourceCarrier)
                {
                    String message = TiSorterUtility.constructLoadMessageForPort("source", sourcePortNo);
                    if (!isMessageExist(messageList, message))
                    {
                        messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Waiting", sourcePortNo));
                    }
                }
                else
                {
                    if (!isSourcePortStillNeeded(sourcePortNo))
                    {
                        String message = TiSorterUtility.constructUnloadMessageForPort("source", sourcePortNo);
                        if (!isMessageExist(messageList, message))
                        {
                            messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Waiting", sourcePortNo));
                        }
                    }
                    else
                    {
                        String message = TiSorterUtility.constructKeepSourceCarrierForPort(sourcePortNo, getNextWorkflowIdUsingSource(sourcePortNo));
                        if (!isMessageExist(messageList, message))
                        {
                            messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), message, "Information", sourcePortNo));
                        }
                    }
                }

                // Target handling
                int firstAvailablePort = getFirstAvailablePort(portResolver, messageList);
                if (firstAvailablePort == -1)
                {
                    allPorts.forEach(port -> {
                        String currentContainerId = port.getCurrentContainerId();
                        Optional<TiProcessJob> processJobByContainerId = tiProcessJobManager.getProcessJobByContainerId(currentContainerId);
                        if (processJobByContainerId.isPresent())
                        {
                            TiProcessJob tiProcessJob = processJobByContainerId.get();
                            Boolean pendingCarrierRemoved = tiProcessJob.getPropertyContainer().getBoolean("PendingCarrierRemoved", false);
                            if (pendingCarrierRemoved)
                            {
                                String targetMessage = TiSorterUtility.constructUnloadMessageForPort("target", port.getPtn());
                                if (!messageList.contains(targetMessage))
                                {
                                    messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), targetMessage, "Waiting", port.getPtn()));
                                }

                                targetMessage = TiSorterUtility.constructLoadMessageForPort("target", port.getPtn());
                                if (!messageList.contains(targetMessage))
                                {
                                    messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), targetMessage, "Waiting", port.getPtn()));
                                }

                                DomainObjects.access(() -> {
                                    tiWorkflow.setDestinationPort(port.getPtn());
                                });
                            }
                        }
                    });
                }
                 firstAvailablePort = getFirstAvailablePort(portResolver, messageList);
                if (firstAvailablePort > -1)
                {
                    destPortNo = firstAvailablePort;/*
                    String targetMessage = hasTargetCarrier
                        ? TiSorterUtility.constructUnloadMessageForPort("target", destPortNo)
                        : TiSorterUtility.constructLoadMessageForPort("target", firstAvailablePort);*/
                    if (!hasTargetCarrier)
                    {
                        String targetMessage = TiSorterUtility.constructLoadMessageForPort("target", firstAvailablePort);
                        if (!messageList.contains(targetMessage))
                        {
                            messageList.add(new TiWaferExchangerInstructionPage.PortInfo(String.valueOf(messageList.size() + 1), targetMessage, "Waiting", destPortNo));
                        }

                        int finalFirstAvailablePort = firstAvailablePort;
                        DomainObjects.access(() -> {
                            tiWorkflow.setDestinationPort(finalFirstAvailablePort);
                        });
                    }
                }
            }
        }

        return messageList;
    }

    private boolean isMessageExist(List<TiWaferExchangerInstructionPage.PortInfo> messageList, String message)
    {
        return messageList.stream().anyMatch(portInfo -> portInfo.getSequence().equals(message));
    }

    private int getFirstAvailablePort(EquipmentPortResolver portResolver, List<TiWaferExchangerInstructionPage.PortInfo> messageList)
    {
        Set<Integer> reservedPtnSet = messageList.stream()
                                                 .map(TiWaferExchangerInstructionPage.PortInfo::getPtn)
                                                 .collect(Collectors.toSet());

        EquipmentPortResource[] equipmentPortResources = portResolver.emptyPort();
        for (EquipmentPortResource portResource : equipmentPortResources)
        {
            int ptn = portResource.getPtn();
            if (!reservedPtnSet.contains(ptn))
            {
                return ptn;
            }
        }

        return -1;
    }

    private String getNextWorkflowIdUsingSource(int sourcePort)
    {
        for (TiWorkflow wf : getWorkflows())
        {
            if (wf.getSourcePort() == sourcePort)
            {
                return wf.getId();
            }
        }
        return "?";
    }

    private boolean isSourcePortStillNeeded(int sourcePort)
    {
        for (TiWorkflow wf : getWorkflows())
        {
            if (wf.getSourcePort() == sourcePort)
            {
                return true;
            }
        }
        return false;
    }

    public void completeCurrentWorkflow()
    {
        TiWorkflow currentWorkflow = getCurrentWorkflow();
        if (currentWorkflow != null)
        {
            if (currentWorkflow.isDOState(TiContainerState.COMPLETED))
            {
                DomainObjects.access(() -> {
                    _domainObjectManager.remove(currentWorkflow);
                });
            }
        }
    }

    public interface EquipmentPortResolver
    {
        EquipmentPortResource resolve(int portNo);

        EquipmentPortResource[] emptyPort();
    }

}
