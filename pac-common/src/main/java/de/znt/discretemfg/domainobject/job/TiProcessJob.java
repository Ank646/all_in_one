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

package de.znt.discretemfg.domainobject.job;

import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan;
import de.znt.discretemfg.domainobject.material.*;
import de.znt.discretemfg.domainobject.recipe.Recipe;
import de.znt.pac.domainobject.DomainObject;
import de.znt.pac.domainobject.DomainObjectType;
import de.znt.pac.domainobject.filter.FilterAllDomainObjects;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.filter.FilterDomainObjectById;
import de.znt.pac.domainobject.filter.FilterDomainObjectsSelectAll;
import de.znt.pac.mapping.annotation.Schema;
import de.znt.pac.mapping.annotation.SchemaComponent;
import de.znt.pac.mapping.annotation.SchemaItem;
import de.znt.pac.mapping.data.SchemaItemType;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Schema(id = "DomainObject", component = @SchemaComponent(id = "TiProcessJob", description = "Schema component for a TiProcessJob domain object"))
public final class TiProcessJob
    extends ProcessingData
{
    @SchemaItem(id = TiProcessJob.ATTR_BATCH_CONTAINER_I_DS, itemType = SchemaItemType.STRING_ARRAY)
    private static final String ATTR_BATCH_CONTAINER_I_DS = "BatchContainerIDs";

    private static final String ATTR_CURRENT_EQUIPMENTS = "CurrentEquipments";

    private static final long serialVersionUID = 1L;

    public static final DomainObjectType TYPE = new DomainObjectType("TiProcessJob");

    public static final String START_EPOCH    = "StartEpoch";
    public static final String CONTROL_JOB_ID = "ControlJobId";
    public static final String BREAK_UI_LOOP  = "BreakUILoop";
    public static final String PJCJ_SUFFIX    = "PJCJSuffix";

    /**
     * Constructor
     *
     * @param id Id of the process job
     */
    public TiProcessJob(String id)
    {
        super(id, TYPE);
        initializeReferenceList(TiContainer.TYPE);
        initializeReferenceList(Recipe.TYPE);
        initializeReferenceList(Carrier.TYPE);
        initializeReferenceList(DataCollectionPlan.TYPE);
        initializeReferenceList(ProcessingData.TYPE);
        initializeReferenceList(TiErrorHandler.TYPE);
    }

    /**
     * Default Constructor for persistence
     */
    public TiProcessJob()
    {
        super();
    }

    /**
     * Sets process job state
     *
     * @param state to set
     */
    public void setState(ProcessJobState state)
    {
        setDOState(state);
    }

    /**
     * Provides information if job is in requested state
     *
     * @param state to request for
     * @return true if current state is one of the requested state
     */
    public boolean isState(ProcessJobState... state)
    {
        return isDOState(state);
    }

    /**
     * Sets the job and its containers to state aborted
     *
     * @param dateToSet the process end time to set on the Domain Objects
     */
    public void setAborted(Date dateToSet)
    {
        logInfo("setAborted: " + dateToSet.toString());
        setProcessEndTime(dateToSet);
        setState(ProcessJobState.ABORTED);
        for (TiContainer container : getContainers())
        {
            container.setProcessEndTime(dateToSet);
            container.setState(TiContainerState.ABORTED);
            container.setWIPFlagSelection(-1);
        }
    }

    /**
     * Sets the Process job and its containers to state completed.
     *
     * @param dateToSet the process end time to set on the Domain Objects
     */
    public void setCompleted(Date dateToSet)
    {
        logInfo("setCompleted: " + dateToSet.toString());
        setProcessEndTime(dateToSet);
        setState(ProcessJobState.COMPLETED);
        for (TiContainer container : getContainers())
        {
            container.setProcessEndTime(dateToSet);
            container.setState(TiContainerState.COMPLETED);
        }
    }

    /**
     * Adds a container id to the batch container list
     *
     * @param containerId to add
     */
    public void addBatchContainerId(String containerId)
    {
        logInfo("addBatchContainerId: " + containerId);

        String[] containerIdArray = getBatchContainerIds();
        List<String> containerIdList = new ArrayList<String>(Arrays.asList(containerIdArray));
        if (!containerIdList.contains(containerId))
        {
            containerIdList.add(containerId);
            String[] result = containerIdList.toArray(containerIdArray);
            logInfo("addBatchContainerId: " + Arrays.toString(result));
            getPropertyContainer().setStringArray(ATTR_BATCH_CONTAINER_I_DS, result);
        }
        else
        {
            logInfo("addBatchContainerId don't add container twice: " + Arrays.toString(containerIdArray));
        }
    }

    /**
     * Provides list of batch container IDs
     *
     * @return String[]
     */
    public String[] getBatchContainerIds()
    {
        return getPropertyContainer().getStringArray(ATTR_BATCH_CONTAINER_I_DS, new String[0]);
    }

    /**
     * Adds a container id to the batch container list
     *
     * @param equipment to add
     */
    public void addCurrentEquipment(String equipment)
    {
        logInfo("addCurrentEquipment: " + equipment);

        String[] equipmentArray = getBatchContainerIds();
        List<String> equipments = new ArrayList<String>(Arrays.asList(equipmentArray));
        if (!equipments.contains(equipment))
        {
            equipments.add(equipment);
            String[] result = equipments.toArray(equipmentArray);
            logInfo("addCurrentEquipment: " + Arrays.toString(result));
            getPropertyContainer().setStringArray(ATTR_CURRENT_EQUIPMENTS, result);
        }
        else
        {
            logInfo("addCurrentEquipment don't add equipment twice: " + Arrays.toString(equipmentArray));
        }
    }

    /**
     * Adds a container id to the batch container list
     *
     * @param equipment to add
     */
    public void removeCurrentEquipment(String equipment)
    {
        logInfo("removeCurrentEquipment: " + equipment);

        String[] equipmentArray = getBatchContainerIds();
        List<String> equipments = new ArrayList<String>(Arrays.asList(equipmentArray));
        if (equipments.contains(equipment))
        {
            equipments.remove(equipment);
            String[] result = equipments.toArray(equipmentArray);
            logInfo("removeCurrentEquipment: " + Arrays.toString(result));
            getPropertyContainer().setStringArray(ATTR_CURRENT_EQUIPMENTS, result);
        }
    }

    /**
     * Provides list of batch container IDs
     *
     * @return String[]
     */
    public String[] getCurrentEquipments()
    {
        return getPropertyContainer().getStringArray(ATTR_CURRENT_EQUIPMENTS, new String[0]);
    }

    /**
     * Checks if the job is holding an item that is in state ABORTED and is requiredTracking.
     *
     * @return true if job contains an item that is in state ABORTED, false otherwhise
     */
    public boolean hasAbortedItem()
    {
        return getItems().stream().filter(item -> item.isState(ItemState.ABORTED) && (item.isRequireTracking())).count() > 0;
    }

    /**
     * Checks if the job is holding an item that is in state INIT and is requiredTracking.
     *
     * @return true if job contains an item that is in state INIT, false otherwise
     */
    public boolean hasUnprocessedItem()
    {
        return getItems().stream().filter(item -> item.isState(ItemState.INIT) && (item.isRequireTracking())).count() > 0;
    }

    /**
     * Checks if the job is holding an item that is in state PROCESSING and is requiredTracking.
     *
     * @return true if job contains an item that is in state PROCESSING, false otherwise
     */
    public boolean hasProcessingItem()
    {
        return getItems().stream().filter(item -> item.isState(ItemState.PROCESSING) && (item.isRequireTracking())).count() > 0;
    }

    /**
     * Sets items with provided state to state aborted.
     *
     * @param state the Itemstate the item has to be in to be set to aborted
     */
    public void setItemsToAborted(ItemState state)
    {
        logInfo("setItemsToAborted in state: " + state.toString());
        getItems().stream().forEach(item -> {
            if (item.isState(state))
            {
                item.setState(ItemState.ABORTED);
            }
        });
    }

    /**
     * Adds a recipe to the process job.
     *
     * @param recipe to add
     */
    public void addRecipe(Recipe recipe)
    {
        addReference(recipe);
    }

    /**
     * Removes a recipe from the process job
     *
     * @param recipe to remove
     * @return Removed recipe
     */
    public Recipe removeRecipe(Recipe recipe)
    {
        return removeReference(recipe);
    }

    /**
     * Retrieves a Recipe object based on the given RMS recipe name.
     * <p>
     * This method fetches the Recipe object corresponding to the provided RMS recipe name
     * by looking up the recipe within the reference set of Recipe objects.
     * </p>
     *
     * @param rmsRecipeName the name of the RMS recipe to retrieve
     * @return the Recipe object associated with the specified RMS recipe name, or {@code null} if not found
     */
    public Recipe getRecipe(String rmsRecipeName)
    {
        List<DomainObject> referenceList = getReferenceList(Recipe.TYPE);
        AtomicReference<Recipe> recipe = new AtomicReference<>();
        referenceList.forEach(it -> {
            if (it.getId().equals(rmsRecipeName))
            {
                recipe.set((Recipe) it);
            }
        });

        return recipe.get();
    }

    /**
     * Adds a carrier to the process job
     *
     * @param carrier to add
     */
    public void addCarrier(Carrier carrier)
    {
        addReference(carrier);
    }

    /**
     * Provides a list of carriers filtered by the given Filter
     *
     * @param filter to select the carriers
     * @return a list of carriers filtered by the given filter
     */
    public List<Carrier> getCarriers(FilterDomainObject<Carrier> filter)
    {
        return getAll(filter, Carrier.TYPE);
    }

    /**
     * Provides a carriers optional for the given carrier id
     *
     * @param carrierId id of the carrier
     * @return Optional of the found carrier or Optional.empty if no carrier was found
     */
    public Optional<Carrier> getCarrierById(String carrierId)
    {
        return getCarriers().stream().filter(carrier -> carrier.getId().equals(carrierId)).findFirst();
    }

    /**
     * Provides a list of all carriers
     *
     * @return list of carrier Domain Objects
     */
    public List<Carrier> getCarriers()
    {
        return getAll(new FilterDomainObjectsSelectAll<Carrier>(), Carrier.TYPE);
    }

    /**
     * Removes a carrier from the process job
     *
     * @param carrier to remove
     * @return Removed carrier
     */
    public Carrier removeCarrier(Carrier carrier)
    {
        return removeReference(carrier);
    }

    /**
     * Removes all carrier from the process job
     */
    public void removeAllCarrier()
    {
        List<Carrier> carriers = getCarriers();

        for (Carrier carrier : carriers)
        {
            removeReference(carrier);
        }
    }

    /**
     * Adds a container to the process job
     *
     * @param container to add
     */
    public void addContainer(TiContainer container)
    {
        addReference(container);
    }

    /**
     * Removes a container from the process job
     *
     * @param container to remove
     * @return Removed container
     */
    public TiContainer removeContainer(TiContainer container)
    {
        logInfo("removeContainer: " + container.getId());
        return removeReference(container);
    }

    /**
     * Get a list of recipes assigned to the process job
     *
     * @param filter to select the recipes
     * @return List of selected recipes
     */
    public List<Recipe> getRecipes(FilterDomainObject<Recipe> filter)
    {
        return getAll(filter, Recipe.TYPE);
    }

    /**
     * Provides an Optional Recipe for the given recipe ID
     *
     * @param recipeId to request
     * @return Optional of the recipe or Optional.emtpy() if no item was found
     */
    public Optional<Recipe> getRecipeById(String recipeId)
    {
        return getRecipes().stream().filter(item -> item.getId().equals(recipeId)).findFirst();
    }

    /**
     * Get a list of recipes assigned to the process job
     *
     * @return List of recipes
     */
    public List<Recipe> getRecipes()
    {
        return getRecipes(new FilterDomainObjectsSelectAll<>());
    }

    /**
     * Get a list of containers assigned to the process job
     *
     * @param filter to select the containers
     * @return List of selected containers
     */
    public List<TiContainer> getContainers(FilterDomainObject<TiContainer> filter)
    {
        return getAll(filter, TiContainer.TYPE);
    }

    /**
     * Provides a list of all containers
     *
     * @return List of all containers
     */
    public List<TiContainer> getContainers()
    {
        return getContainers(new FilterDomainObjectsSelectAll<>());
    }

    /**
     * Provides the container that holds the item with the given itemId
     *
     * @return Optional of container that holds the item with the given itemId
     */
    public Optional<TiContainer> getContainerByItemId(String itemId)
    {
        return getContainers().stream()
            .filter(container -> container.getItems().stream().anyMatch(item -> item.getId().equals(itemId)))
            .findFirst();
    }

    /**
     * Provides the container that holds the item with the given itemId
     *
     * @return Optional of container that holds the item with the given itemId
     */
    public Optional<TiContainer> getContainerById(String containerId)
    {
        return getContainers().stream().filter(TiContainer -> TiContainer.getId().equalsIgnoreCase(containerId)).findFirst();
    }

    /**
     * Adds a data collection plan that is used for the process job.
     * If there's already a data collection plan with the same name it is replaced by the new one.
     *
     * @param dataCollectionPlan to set
     */
    public void addDataCollectionPlan(DataCollectionPlan dataCollectionPlan)
    {
        List<DataCollectionPlan> dataCollectionPlanList = getDataCollectionPlans(new FilterDomainObjectById<DataCollectionPlan>(dataCollectionPlan.getId()));
        if (dataCollectionPlanList.isEmpty())
        {
            addReference(dataCollectionPlan);
        }
        else
        {
            removeReference(dataCollectionPlanList.get(0));
            addReference(dataCollectionPlan);
            logInfo("Removed and add duplicate Data Collection Plan: " + dataCollectionPlan.getId());
        }
    }

    /**
     * Provides a filtered list of data collection plans
     *
     * @param filter to use
     * @return List of data collection plans that matches the filter
     */
    public List<DataCollectionPlan> getDataCollectionPlans(FilterDomainObject<?> filter)
    {
        return (List<DataCollectionPlan>) getAll(filter, DataCollectionPlan.TYPE);
    }

    /**
     * Provides a list of data collection plans
     *
     * @return List of data collection plans
     */
    public List<DataCollectionPlan> getDataCollectionPlans()
    {
        return getDataCollectionPlans(new FilterDomainObjectsSelectAll<DataCollectionPlan>());
    }

    /**
     * Provides the DataCollectionPlan for a given Id
     *
     * @param planId id of the DataCollectionPlan
     * @return Optional of the found DataCollectionPlan
     */
    public Optional<DataCollectionPlan> getDataCollectionPlanById(String planId)
    {
        List<DataCollectionPlan> plans = getDataCollectionPlans(new FilterDomainObjectById<DataCollectionPlan>(planId));
        return plans.stream().findFirst();
    }

    /**
     * Provides a List of DataCollectionPlans that shall be executed for a given transaction
     *
     * @param transaction name of the DataCollectionPlans to get
     * @return List of the found DataCollectionPlans
     */
    public List<DataCollectionPlan> getDataCollectionPlansByTransaction(String transaction)
    {
        return getDataCollectionPlans().stream().filter(plan -> plan.containsTransaction(transaction)).collect(Collectors.toList());
    }

    /**
     * Returns the item from the job with the given slot number .
     *
     * @param slotNo slot number of the requested item
     * @return Optional of the item if an item was found, Optional.empty otherwise
     */
    public Optional<Item> getItemBySlot(int slotNo)
    {
        List<TiContainer> containers = getAll(new FilterDomainObjectsSelectAll<TiContainer>(), TiContainer.TYPE);
        for (TiContainer TiContainer : containers)
        {
            if (TiContainer.getItemByInputSlot(slotNo).isPresent())
            {
                return TiContainer.getItemByInputSlot(slotNo);
            }
        }
        return Optional.empty();

    }

    /**
     * Searches all containers of the process job for a item with the given Id
     *
     * @param itemId to search for
     * @return Item Domain Object with given Id
     */
    public Optional<Item> getItemById(String itemId)
    {
        return getContainers().stream()
            .flatMap(container -> container.getItems().stream())
            .filter(item -> item.getId().equals(itemId))
            .findFirst();
    }

    /**
     * Returns the items of all containers of the process job using the given filter Domain Object.
     *
     * @param filter to search for items
     * @return List<Item> list of items matching the filter
     */
    public List<Item> getItems(FilterDomainObject<Item> filter)
    {
        List<Item> items = new ArrayList<>();
        List<TiContainer> containerList = getContainers();

        for (TiContainer container : containerList)
        {
            items.addAll(container.getItems(filter));
        }

        return items;
    }

    /**
     * Returns all items that are in the containers of the process job
     *
     * @return List<Item> list of items
     */
    public List<Item> getItems()
    {
        return getItems(new FilterDomainObjectsSelectAll<>());
    }

    /**
     * Create and add Container
     *
     * @param id of the Container
     * @return Container
     */
    public TiContainer addContainer(String id)
    {
        TiContainer container = new TiContainer(id);
        addContainer(container);
        return container;
    }

    /**
     * Create and add Carrier
     *
     * @param id of the Carrier
     * @return Carrier
     */
    public Carrier addCarrier(String id)
    {
        Carrier carrier = new Carrier(id);
        addCarrier(carrier);
        return carrier;
    }

    /**
     * Create and add recipe
     *
     * @param id of the recipe
     * @return Recipe
     */
    public Recipe addRecipe(String id)
    {
        Recipe recipe = new Recipe(id);
        addRecipe(recipe);
        return recipe;
    }

    /**
     * Create and add an empty data collection plan
     *
     * @param id of the plan
     * @return DataCollectionPlan
     */
    public DataCollectionPlan addDataCollectionPlan(String id)
    {
        DataCollectionPlan dcp = new DataCollectionPlan(id);
        addDataCollectionPlan(dcp);
        return dcp;
    }

    /**
     * Retrieves the main container from the list of containers, if available.
     * If no coantainers are present, returns an empty Optional.
     *
     * @return An Optional containing the main container if present, or an empty Optional if no containers exist.
     */
    public Optional<TiContainer> getMainContainer()
    {
        if (getContainers().isEmpty())
        {
            return Optional.empty();
        }
        else
        {
            TiContainer tiContainer = getContainers().get(0);
            return Optional.ofNullable(tiContainer);
        }
    }

    /**
     * Sets the TIMS start epoch time.
     * <p>
     * This method logs the provided start epoch time since the Unix epoch (January 1, 1970, 00:00:00 GMT) and sets it in the property container
     * using the key {@code START_EPOCH}.
     * </p>
     *
     * @param startEpoch the start epoch time in milliseconds
     */
    public void setTimsStartEpochTime(long startEpoch)
    {
        logInfo("setStartEpoch: '" + startEpoch);
        getPropertyContainer().setLong(START_EPOCH, startEpoch);
    }

    /**
     * Gets the TIMS start epoch time.
     * <p>
     * This method retrieves the start epoch time since the Unix epoch (January 1, 1970, 00:00:00 GMT) from the property container using the key
     * {@code START_EPOCH}. If the value is not found, it returns 0.
     * </p>
     *
     * @return the start epoch time in milliseconds, or 0 if not found
     */
    public long getTimsStartEpochTime()
    {
        return getPropertyContainer().getLong(START_EPOCH, 0l);
    }

    /**
     * Sets the control job ID.
     *
     * @param controlJobId The control job ID to set.
     */
    public void setControlJobId(String controlJobId)
    {
        logInfo("setControlJobId: '" + controlJobId);
        getPropertyContainer().setString(CONTROL_JOB_ID, controlJobId);
    }

    /**
     * Retrieves the control job ID.
     *
     * @return The control job ID as a string. Returns an empty string if not set.
     */
    public String getControlJobId()
    {
        return getPropertyContainer().getString(CONTROL_JOB_ID, "");
    }

    /**
     * Indicates whether the UI loop should be broken to prevent an infinite loop.
     *
     * @return {@code true} if the loop should be broken, {@code false} otherwise.
     */
    public boolean breakInfiniteLoop()
    {
        return getPropertyContainer().getBoolean(BREAK_UI_LOOP, false);
    }

    /**
     * Sets the flag to prevent an infinite UI loop.
     *
     * @param b {@code true} to break the loop, {@code false} to allow it to continue.
     */
    public void preventInfiniteLoop(boolean b)
    {
        getPropertyContainer().setBoolean(BREAK_UI_LOOP, b);
    }

    /**
     * Sets the error handlers by replacing all existing ones with the provided handlers.
     *
     * @param errorHandler One or more error handler names to set.
     */
    public void setErrorHandler(String... errorHandler)
    {
        removeAllErrorHandler();
        for (String handler : errorHandler)
        {
            addReference(new TiErrorHandler(handler));
        }
    }

    /**
     * Add one or more specific error handler.
     *
     * @param errorHandler One or more error handler names to set.
     */
    public void addErrorHandler(String... errorHandler)
    {
        for (String handler : errorHandler)
        {
            if (getErrorHandler(handler).isEmpty())
            {
                addReference(new TiErrorHandler(handler));
            }
        }
    }

    /**
     * Remove one or more specific error handler.
     *
     * @param errorHandler One or more error handler names to remove.
     */
    public void removeErrorHandler(String... errorHandler)
    {
        for (String handler : errorHandler)
        {
            if (!getErrorHandler(handler).isEmpty())
            {
                removeReference(getErrorHandler(handler).get());
            }
        }
    }

    /**
     * Removes all existing error handlers.
     */
    private void removeAllErrorHandler()
    {
        List<TiErrorHandler> all = getAll(new FilterAllDomainObjects(), TiErrorHandler.TYPE);
        all.forEach(errorHandler -> {
            removeReference(errorHandler);
        });
    }

    /**
     * Retrieves all configured error handlers.
     *
     * @return A list of {@link TiErrorHandler} instances currently configured.
     */
    public List<TiErrorHandler> getErrorHandlers()
    {
        return getAll(new FilterAllDomainObjects(), TiErrorHandler.TYPE);
    }

    /**
     * Retrieves a specific error handler by its ID, if available.
     *
     * @param errorHandler The ID of the error handler to retrieve.
     * @return An {@link Optional} containing the {@link TiErrorHandler} if found, or empty if not found.
     */
    public Optional<TiErrorHandler> getErrorHandler(String errorHandler)
    {
        List<TiErrorHandler> result = getAll(new FilterDomainObjectById<TiErrorHandler>(errorHandler), TiErrorHandler.TYPE);
        return result.stream().findFirst();
    }

    /**
     * Check if a specific error handler by its ID is defined.
     *
     * @param errorHandler The ID of the error handler to retrieve.
     * @return An {@link Boolean} returning {@code "true"} if found, or {@code "false"} if not found.
     */
    public Boolean isErrorHandlerSet(String errorHandler)
    {
        if (getErrorHandler(errorHandler).isEmpty())
        {
            return false;
        }
        else
        {
            return true;
        }
    }

    /**
     * Sets the ProcessJob/ControlJob suffix.
     *
     * @param suffix The suffix to set.
     */
    public void setPjCjSuffix(String suffix)
    {
        getPropertyContainer().setString(PJCJ_SUFFIX, suffix);
    }

    /**
     * Retrieves the ProcessJob/ControlJob suffix.
     *
     * @return The suffix as a string, or an empty string if not set.
     */
    public String getPjCjSuffix()
    {
        return getPropertyContainer().getString(PJCJ_SUFFIX, "");
    }

    public void incrementEquipmentThruput(String equipmentId, Integer qty, Integer qty2)
    {
        Integer currentQty = getPropertyContainer().getInteger("EquipmentThruputQty-" + equipmentId, 0);
        Integer currentQty2 = getPropertyContainer().getInteger("EquipmentThruputQty2-" + equipmentId, 0);
        getPropertyContainer().setInteger("EquipmentThruputQty-" + equipmentId, currentQty + qty);
        getPropertyContainer().setInteger("EquipmentThruputQty2-" + equipmentId, currentQty2 + qty2);
    }

    public Integer getEquipmentThruputQty(String equipmentId)
    {
        return getPropertyContainer().getInteger("EquipmentThruputQty-" + equipmentId, 0);
    }

    public Integer getEquipmentThruputQty2(String equipmentId)
    {
        return getPropertyContainer().getInteger("EquipmentThruputQty2-" + equipmentId, 0);
    }

    public void addChildEquipmentId(String childEquipmentId)
    {
        setChildEquipmentIds(getPropertyContainer().getString("ChildEqpValidationList", ""), childEquipmentId);
    }

    public void setChildEquipmentIds(String... childEquipmentIds)
    {
        String childEquipmentList = "";
        for (String childEquipmentId : childEquipmentIds)
        {
            if (childEquipmentId.length() > 0)
            {
                childEquipmentList = childEquipmentList + "," + childEquipmentId;
            }
        }
        getPropertyContainer().setString("ChildEqpValidationList", childEquipmentList.substring(1));
    }

    public List<String> getChildEquipmentIds()
    {
        return Arrays.stream(getPropertyContainer().getString("ChildEqpValidationList", "").split(",")).collect(Collectors.toList());
    }
}
