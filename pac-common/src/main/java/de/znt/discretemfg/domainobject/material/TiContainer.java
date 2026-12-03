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
import de.znt.discretemfg.domainobject.material.opcenter.OpcenterContainer;
import de.znt.discretemfg.domainobject.material.opcenter.filter.FilterDomainObjectByRequireTracking;
import de.znt.discretemfg.domainobject.recipe.Recipe;
import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.TiConfig;
import de.znt.pac.domainobject.DomainObjectType;
import de.znt.pac.domainobject.DomainObjects;
import de.znt.pac.domainobject.filter.*;
import de.znt.pac.domainobject.wrapper.TiItemWrapper;
import de.znt.pac.mapping.annotation.Schema;
import de.znt.pac.mapping.annotation.SchemaComponent;
import de.znt.services.camstar.MesTransaction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.zip.DataFormatException;

@Schema(id = "DomainObject", component = @SchemaComponent(id = "TiContainer", description = "Schema component for a TiContainer domain object"))
public final class TiContainer
    extends ProcessingData
    implements OpcenterContainer
{

    public static final  String TRACK_IN_QTY                      = "TrackInQty";
    public static final  String TRACK_OUT_QTY                     = "TrackOutQty";
    public static final  String REQUIRE_TRACK_IN_QTY              = "RequireTrackInQty";
    public static final  String IS_ITEM_PROCESSING                = "IsItemProcessing";
    public static final  String WIP_FLAG_SELECTION                = "WIPFlagSelection";
    public static final  String TRANSLATED_WIP_FLAG_SELECTION     = "TranslatedWIPFlagSelection";
    public static final  String PROCESSING_EQUIPMENT              = "ProcessingEquipment";
    public static final  String EQUIPMENT_SELECTION               = "EquipmentSelection";
    public static final  String PREVIOUS_STEP                     = "PreviousStep";
    public static final  String PREVIOUS_WORKFLOW                 = "PreviousWorkflow";
    public static final  String OPERATOR_ID                       = "OperatorId";
    private static final String ATTR_STYLE                        = "DOStyle";
    private static final String ATTR_TRANSACTION_RESULT           = "TransactionResult_";
    public static final  String ITEM_PROCESS_COUNT                = "ItemProcessCount";
    public static final  String TOTAL_STRIP_PROCESS_COUNT         = "TotalStripProcessCount";
    public static final  String TOTAL_STRIP_PROCESS_GOOD_COUNT    = "TotalStripProcessGoodCount";
    public static final  String TOTAL_STRIP_PROCESS_UNKNOWN_COUNT = "TotalStripProcessUnknownCount";
    public static final  String TOTAL_STRIP_PROCESS_DEFECT_COUNT  = "TotalStripProcessDefectCount";
    public static final  String WAFER_SIZE                        = "WaferSize";
    public static final  String TI_WAFER_THICKNESS                = "TI_WaferThickness";
    public static final  String TI_ORIGINAL_FACTORY               = "TI_OriginalFactory";
    public static final  String DUMMY_QTY                         = "DummyQty";
    public static final  String PROCESS_AREA                      = "TI_ProcessArea";
    public static final  String IS_SOURCE_LOT                     = "TI_IsSourceLot";
    public static final  String TARGET_LOTS                       = "TargetLots";
    public static final  String WAFER_FLAT                        = "WAFER_FLAT";
    public static final  String QTY_TO_CONSUME                    = "QtyToConsume";
    public static final  String UNITS_PER_STRIP                   = "UnitsPerStrip";
    public static final  String NUMBER_OF_ROWS                    = "NumberOfRows";
    public static final  String NUMBER_OF_COLS                    = "NumberOfCols";
    public static final  String ALLOW_CARRIER_VALIDATION          = "AllowCarrierValidation";
    public static final  String PAC_TOTAL_DIES                    = "PAC_TotalDies";
    public static final  String PAC_CURRENT_DIE                   = "PAC_CurrentDie";
    public static final  String NO_OF_SOURCE_PN                   = "NoOfSourcePN";
    public static final  String TI_NO_OF_SOURCE_PN                = "TI_NoOfSourcePN";
    public static final  String EMAP_PROCESS_STRIP_COUNT          = "EmapProcessStripCount";
    public static final  String VALIDATE_STRIP_COUNT              = "ValidateStripCount";
    public static final  String TI_IS_WAFER_EX_SPEC               = "TI_IsWaferExSpec";
    public static final  String PROCESS_JOB_ID                    = "ProcessJobId";
    public static final  String SCRIBE_EXPRESSION                 = "ScribeExpression";
    public static final  String FAB_LETTER                        = "FabLetter";
    public static final  String FAB_LOT_NUMBER                    = "FabLotNumber";

    public static final String TI_ALLOW_NO_MAP = "TI_AllowNoMap";
    public static final String TI_FACTORY_PROCESS                  = "TI_FactoryProcess";

    private static final long serialVersionUID = 1L;

    public static final DomainObjectType TYPE = new DomainObjectType("TiContainer");

    /**
     * Default Constructor for persistence
     */
    public TiContainer()
    {
        super();
    }

    /**
     * Constructor
     *
     * @param id
     */
    public TiContainer(String id)
    {
        super(id, TYPE);
        initializeReferenceList(Item.TYPE);
        initializeReferenceList(TiLotRejects.TYPE);
        initializeReferenceList(TiLotWaferRing.TYPE);
        initializeReferenceList(TiLotBinProcess.TYPE);
        initializeReferenceList(TIDocumentSet.TYPE);
        initializeReferenceList(TiErrorHandler.TYPE);
        initializeReferenceList(TIParamNameInfo.TYPE);
        initializeReferenceList(TiSubRecipe.TYPE);
        //init require recipe
        //init require tool and material
    }

    private void setStringProperty(String key, String value)
    {
        if (value == null)
        {
            logWarn("WARNING: [" + getId() + "]: Set string property key '" + key + "' value is null");
            value = "";
        }
        else
        {
            logInfo("[" + getId() + "]: Set string property key '" + key + "' value to '" + value + "'");
        }
        getPropertyContainer().setString(key, value);
    }

    private String getStringProperty(String key, String defaultValue)
    {
        return getPropertyContainer().getString(key, defaultValue);
    }

    private void setBooleanProperty(String key, boolean value)
    {
        logInfo("[" + getId() + "]: Set key '" + key + "' value to '" + value + "'");
        getPropertyContainer().setBoolean(key, value);
    }

    private boolean getBooleanProperty(String key, boolean defaultValue)
    {
        return getPropertyContainer().getBoolean(key, defaultValue);
    }

    private void setIntegerProperty(String key, int value)
    {
        logInfo("[" + getId() + "]: Set key '" + key + "' value to '" + value + "'");
        getPropertyContainer().setInteger(key, value);
    }

    private int getIntegerProperty(String key, int defaultValue)
    {
        return getPropertyContainer().getInteger(key, defaultValue);
    }

    private void setLongProperty(String key, long value)
    {
        logInfo("[" + getId() + "]: Set key '" + key + "' value to '" + value + "'");
        getPropertyContainer().setLong(key, value);
    }

    private Long getLongProperty(String key, Long defaultValue)
    {
        return getPropertyContainer().getLong(key, defaultValue);
    }

    private void setStringArrayProperty(String key, String[] value)
    {
        logInfo("[" + getId() + "]: Set string array property key '" + key + "' value to '" + value + "'");
        getPropertyContainer().setStringArray(key, value);
    }

    private String[] getStringArrayProperty(String key, String[] defaultValue)
    {
        return getPropertyContainer().getStringArray(key, defaultValue);
    }

    /**
     * Sets the style for the
     *
     * @param style for the object
     */
    public void setStyle(String style)
    {
        logInfo("setStyle: " + style);
        DomainObjects.access(() -> {
            setStringProperty(ATTR_STYLE, style);
        });

    }

    /**
     * Provides the style of the object
     *
     * @return
     */
    public String getStyle()
    {
        return getStringProperty(ATTR_STYLE, null);
    }

    /**
     * Sets the transaction result for a certain transaction
     *
     * @param transaction name of the transaction
     * @param result      the transaction result
     */
    public void setTransactionResult(String transaction, String result)
    {
        transaction = transaction.toUpperCase();
        logInfo("setTransactionResult: " + transaction + " = " + result);
        String transactionAttr = ATTR_TRANSACTION_RESULT + transaction;
        DomainObjects.access(() -> {
            setStringProperty(transactionAttr, result);
        });

    }

    /**
     * Sets the transaction result for a certain transaction
     *
     * @param transaction camstar transaction
     * @param result      the transaction result
     */
    public void setTransactionResult(MesTransaction transaction, String result)
    {
        setTransactionResult(transaction.toString(), result);
    }

    /**
     * Provides the transaction result of a given transaction
     *
     * @param transaction transaction name to get the result for
     */
    public String getTransactionResult(String transaction)
    {
        return getStringProperty(ATTR_TRANSACTION_RESULT + transaction.toUpperCase(), "");
    }

    /**
     * Provides the transaction result of a given transaction
     *
     * @param transaction the camstar transaction to get the result for
     */
    public String getTransactionResult(MesTransaction transaction)
    {
        return getTransactionResult(transaction.toString());
    }

    /**
     * Adds an item to the container
     *
     * @param item to add
     */
    public void addItem(Item item)
    {
        addReference(item);
    }

    /**
     * Removes an item from the container
     *
     * @param item to remove
     */
    public Item removeItem(Item item)
    {
        return removeReference(item);
    }

    /**
     * Removes all items from the container
     */
    public void removeAllItems()
    {
        getItems().forEach(item -> removeItem(item));
    }

    /**
     * Provides the item(Optional) in the container with the given itemId
     *
     * @param itemId id of the item
     * @return Optional of the item if item was found, Optional.empty if item was not found
     */
    public Optional<Item> getItemById(String itemId)
    {
        return getItems().stream().filter(item -> item.getId().equals(itemId)).findFirst();
    }

    /**
     * Provides the item(Optional) in the container with the given input slot number.
     *
     * @param slot slot number of the item
     * @return Optional of the item if item was found, Optional.empty if item was not found
     */
    public Optional<Item> getItemByInputSlot(int slot)
    {
        return getItems().stream().filter(item -> item.getInputSlotNo() == slot).findFirst();
    }

    /**
     * Provides the item(Optional) in the container with the given scribe ID.
     *
     * @param scribeId from the item
     * @return Optional of the item if item was found, Optional.empty if item was not found
     */
    public Optional<Item> getItemByScribeId(String scribeId)
    {
        return getItems().stream().filter(item -> scribeId.contentEquals(item.getScribeId())).findFirst();
    }

    /**
     * Provides list of items selected by the filter
     *
     * @param filter to select the items
     * @return List of selected items
     */
    public List<Item> getItems(FilterDomainObject<Item> filter)
    {
        return getAll(filter, Item.TYPE);
    }

    /**
     * Provides list of all items
     *
     * @return List of selected items
     */
    public List<Item> getItems()
    {
        return getItems(new FilterDomainObjectsSelectAll<Item>());
    }

    /**
     * Check if all items are processed (State = Completed)
     *
     * @return boolean
     */
    public boolean isAllItemsProcessed()
    {
        List<Item> items = getItems();
        for (Item item : items)
        {
            if (!item.isDOState(TiContainerState.COMPLETED))
            {
                logInfo("[isAllItemsProcessed] Found item '" + item.getId() + "' is not processed in container : '" + getId() + "'");
                return false;
            }
        }
        logInfo("[isAllItemsProcessed] All items are processed in container : '" + getId() + "'");
        return true;
    }

    /**
     * Sets container state
     *
     * @param state to set
     */
    public void setState(TiContainerState state)
    {
        setDOState(state);
    }

    /**
     * Verifies if the container is in requested state
     *
     * @param state to request for
     * @return true if current state is one of the requested state
     */
    public boolean isState(TiContainerState... state)
    {
        return isDOState(state);
    }

    /**
     * Provides next item which is selected to process and still not processed (state is INIT)
     *
     * @param ascending true, search next item from bottom to top. false, search from top to bottom
     * @return next item, null if no more items found
     */
    public Item getNextProcessableItem(boolean ascending)
    {
        FilterDomainObjectByRequireTracking<Item> filter = new FilterDomainObjectByRequireTracking<Item>(true, ItemState.INIT);
        return getNextItem(ascending, filter);
    }

    /**
     * Provides next item which is already processing (state is PROCESSING)
     *
     * @param ascending true, search next item from bottom to top. false, search from top to bottom
     * @return next item, null if no more items found
     */
    public Item getNextProcessingItem(boolean ascending)
    {
        FilterDomainObjectsByStates<Item> filter = new FilterDomainObjectsByStates<Item>(ItemState.PROCESSING);
        return getNextItem(ascending, filter);
    }

    /**
     * Provides last item which has been finished (state is COMPLETED)
     *
     * @param ascending true, search next item from bottom to top. false, search from top to bottom
     * @return next item, null if no more items found
     */
    public Item getLastProcessedItem(boolean ascending)
    {
        FilterDomainObjectsByStates<Item> filter = new FilterDomainObjectsByStates<Item>(ItemState.COMPLETED);
        return getNextItem(!ascending, filter);
    }

    /**
     * Provides next item selected by the filter
     *
     * @param ascending true, search from bottom to top. false, search from top to bottom (by input position)
     * @param filter    to select the items
     * @return next item which matches the criteria, null if no item found
     */
    public Item getNextItem(boolean ascending, FilterDomainObject<Item> filter)
    {
        List<Item> itemList = getItems(filter);
        if (itemList.size() > 0)
        {
            if (ascending)
            {
                return itemList.get(0);
            }

            return itemList.get(itemList.size() - 1);
        }
        return null;
    }

    /**
     * Create and add an item to the container
     *
     * @param id of the item to create and add
     * @return the item
     */
    public Item addItem(String id)
    {
        Item item = new Item(id);
        addItem(item);
        return item;
    }

    public TiProcessJob getProcessJob()
    {
        return getDOParent();
    }

    /**
     * Add lot rejects domain object to Container
     *
     * @param lotRejects to add
     */
    public void addLotRejects(TiLotRejects lotRejects)
        throws DuplicateItemException
    {
        addUniqueReference(lotRejects);
    }

    /**
     * Remove lot rejects domain object from Container
     *
     * @param lotRejects to remove
     */
    public void removeLotRejects(TiLotRejects lotRejects)
    {
        removeReference(lotRejects);
    }

    /**
     * Provides the LotRejects(Optional) in the container with the given lotRejectsId
     *
     * @param lotRejectsId id of the item
     * @return Optional of the lotRejects if lotRejects was found, Optional.empty if lotRejects was not found
     */
    public Optional<TiLotRejects> getLotRejectsById(String lotRejectsId)
    {
        List<TiLotRejects> result = getAll(new FilterDomainObjectById<TiLotRejects>(lotRejectsId), TiLotRejects.TYPE);
        return result.stream().findFirst();
    }

    /**
     * Provides list of LotRejects selected by the filter
     *
     * @param filter to select the LotRejects
     * @return List of selected LotRejects
     */
    public List<TiLotRejects> getLotRejects(FilterDomainObject<TiLotRejects> filter)
    {
        return getAll(filter, TiLotRejects.TYPE);
    }

    /**
     * Provides list of all LotRejects
     *
     * @return List of selected LotRejects
     */
    public List<TiLotRejects> getLotRejects()
    {
        return getLotRejects(new FilterDomainObjectsSelectAll<TiLotRejects>());
    }

    /**
     * Removes all LotRejects from the container
     */
    public void removeAllLotRejects()
    {
        getLotRejects().forEach(lotRejects -> removeLotRejects(lotRejects));
    }

    /**
     * Add lot wafer ring domain object to Container
     *
     * @param lotWaferRing to add
     */
    public void addLotWaferRing(TiLotWaferRing lotWaferRing)
        throws DuplicateItemException
    {
        addUniqueReference(lotWaferRing);
    }

    /**
     * Remove lot wafer ring domain object from Container
     *
     * @param lotWaferRing to remove
     */
    public void removeLotWaferRing(TiLotWaferRing lotWaferRing)
    {
        removeReference(lotWaferRing);
    }

    /**
     * Provides the LotWaferRing(Optional) in the container with the given lotWaferRingId
     *
     * @param lotWaferRingId id of the item
     * @return Optional of the lotWaferRing if lotWaferRing was found, Optional.empty if lotWaferRing was not found
     */
    public Optional<TiLotWaferRing> getLotWaferRingById(String lotWaferRingId)
    {
        return getLotWaferRing().stream().filter(ring -> ring.getId().equals(lotWaferRingId)).findFirst();
    }

    /**
     * Provides list of LotWaferRing selected by the filter
     *
     * @param filter to select the LotWaferRing
     * @return List of selected LotWaferRing
     */
    public List<TiLotWaferRing> getLotWaferRing(FilterDomainObject<TiLotWaferRing> filter)
    {
        return getAll(filter, TiLotWaferRing.TYPE);
    }

    /**
     * Provides list of all LotWaferRing
     *
     * @return List of selected LotWaferRing
     */
    public List<TiLotWaferRing> getLotWaferRing()
    {
        return getLotWaferRing(new FilterDomainObjectsSelectAll<TiLotWaferRing>());
    }

    /**
     * Removes all LotWaferRing from the container
     */
    public void removeAllLotWaferRing()
    {
        getLotWaferRing().forEach(lotWaferRing -> removeLotWaferRing(lotWaferRing));
    }

    /**
     * Add lot bin in process domain object to Container
     *
     * @param lotBinProcess to add
     */
    public void addLotBinProcess(TiLotBinProcess lotBinProcess)
        throws DuplicateItemException
    {
        addUniqueReference(lotBinProcess);
    }

    /**
     * Remove lot bin in process domain object from Container
     *
     * @param lotBinProcess to remove
     */
    public void removeLotBinProcess(TiLotBinProcess lotBinProcess)
    {
        removeReference(lotBinProcess);
    }

    /**
     * Provides the LotBinProcess(Optional) in the container with the given lotBinProcessId
     *
     * @param lotBinProcessId id of the lot bin process
     * @return Optional of the lotBinProcess if found, Optional.empty if not found
     */
    public Optional<TiLotBinProcess> getLotBinProcessById(String lotBinProcessId)
    {
        return getLotBinProcess().stream().filter(bin -> bin.getId().equals(lotBinProcessId)).findFirst();
    }

    /**
     * Provides list of LotBinProcess selected by the filter
     *
     * @param filter to select the LotBinProcess
     * @return List of selected LotBinProcess
     */
    public List<TiLotBinProcess> getLotBinProcess(FilterDomainObject<TiLotBinProcess> filter)
    {
        return getAll(filter, TiLotBinProcess.TYPE);
    }

    /**
     * Provides list of all LotBinProcess
     *
     * @return List of selected LotBinProcess
     */
    public List<TiLotBinProcess> getLotBinProcess()
    {
        return getLotBinProcess(new FilterDomainObjectsSelectAll<TiLotBinProcess>());
    }

    /**
     * Removes all LotBinProcess from the container
     */
    public void removeAllLotBinProcess()
    {
        getLotBinProcess().forEach(lotBinProcess -> removeLotBinProcess(lotBinProcess));
    }

    public void setWIPFlagSelection(int wipFlagSelection)
    {
        setIntegerProperty(WIP_FLAG_SELECTION, wipFlagSelection);
        setStringProperty(TRANSLATED_WIP_FLAG_SELECTION, getWIPFlag());
    }

    public int getWIPFlagSelection()
    {
        return getIntegerProperty(WIP_FLAG_SELECTION, 0);
    }

    public String getWIPFlag()
    {
        int wipFlagSelection = getWIPFlagSelection();
        switch (wipFlagSelection)
        {
            case -1:
                return "Error";
            case 5:
                return "MoveIn";
            case 0:
                return "Completed";
            case 1:
                return "TrackIn";
            case 3:
                return "TrackOut";
            case 4:
                return "MoveOut";
            case 98: // Decide by PAC
                return "NotInWip";
            case 99: // Decide by PAC
                return "OnHold";
            default:
                return "Invalid WIPFlagSelection";
        }
    }

    public String getFormattedWIPFlagText()
    {
        int wipFlagSelection = getWIPFlagSelection();
        switch (wipFlagSelection)
        {
            case -1:
                return "Error";
            case 5:
                return "Move In";
            case 0:
                return "Completed";
            case 1:
                return "Track In";
            case 3:
                return "Track Out";
            case 4:
                return "Move Out";
            case 98: // Decide by PAC
                return "Not In WIP";
            case 99: // Decide by PAC
                return "On Hold";
            default:
                return "Invalid WIPFlagSelection";
        }
    }

    public String getWIPDataServiceNameByWipFlag()
    {
        int wipFlagSelection = getWIPFlagSelection();
        switch (wipFlagSelection)
        {
            case 1:
                return "TrackInLot";
            case 3:
                return "TrackOutLot";
            case 4:
                return "LotMoveOut";
            default:
                return "";
        }
    }

    public void updateContainerStatus(TiContainerState state)
    {
        setDOState(state);
    }

    public boolean isCancelTrackInRequired()
    {
        int wipFlagSelection = getWIPFlagSelection();
        switch (wipFlagSelection)
        {
            case 5:
            case 1:
                return false;
            case 3:
                return true;
            case 4:
            default:
                return false;
        }
    }

    public void setProcessingEquipment(String processingEquipment)
    {
        setStringProperty(PROCESSING_EQUIPMENT, processingEquipment);
    }

    public String getProcessingEquipment()
    {
        return getStringProperty(PROCESSING_EQUIPMENT, "");
    }

    public String getCurrentProcessingEquipment()
    {
        int wipFlagSelection = getWIPFlagSelection();
        if (wipFlagSelection == 3)
        {
            return getProcessingEquipment();
        }

        return null;
    }

    /**
     * Set equipment selection according to Opcenter modeling
     *
     * @param equipmentSelection the equipment selection in String
     */
    public void setEquipmentSelection(String equipmentSelection)
    {
        setStringProperty(EQUIPMENT_SELECTION, equipmentSelection);
    }

    /**
     * Get current equipment selection for valid process equipment
     *
     * @return equipment selection in String
     */
    public String getEquipmentSelection()
    {
        return getStringProperty(EQUIPMENT_SELECTION, "");
    }

    public String getPreviousStep()
    {
        return getStringProperty(PREVIOUS_STEP, "");
    }

    public void setPreviousStep(String prevStep)
    {
        setStringProperty(PREVIOUS_STEP, prevStep);
    }

    public String getPreviousWorkflow()
    {
        return getStringProperty(PREVIOUS_WORKFLOW, "");
    }

    public void setPreviousWorkflow(String prevWorkflow)
    {
        setStringProperty(PREVIOUS_WORKFLOW, prevWorkflow);
    }

    public Integer getItemProcessCount()
    {
        return getIntegerProperty(ITEM_PROCESS_COUNT, 0);
    }

    public void setItemProcessCount(Integer itemProcessCount)
    {
        setIntegerProperty(ITEM_PROCESS_COUNT, itemProcessCount);
    }

    public void increaseItemProcessCount()
    {
        Integer itemProcessCount = getItemProcessCount();
        setItemProcessCount(itemProcessCount + 1);
    }

    public Integer getTotalStripProcessCount()
    {
        return getIntegerProperty(TOTAL_STRIP_PROCESS_COUNT, 0);
    }

    public void setTotalStripProcessCount(Integer totalStripProcessCount)
    {
        setIntegerProperty(TOTAL_STRIP_PROCESS_COUNT, totalStripProcessCount);
    }

    public void updateTotalStripProcessCount(Integer currentStripProcessGoodCount, Integer currentStripProcessUnknownCount, Integer currentStripProcessDefectCount, Integer currentStripProcessCount)
    {
        Integer totalStripProcessGoodCount = getTotalStripProcessGoodCount();
        setTotalStripProcessGoodCount(totalStripProcessGoodCount + currentStripProcessGoodCount);

        Integer totalStripProcessUnknownCount = getTotalStripProcessUnknownCount();
        setTotalStripProcessUnknownCount(totalStripProcessUnknownCount + currentStripProcessUnknownCount);

        Integer totalStripProcessDefectCount = getTotalStripProcessDefectCount();
        setTotalStripProcessDefectCount(totalStripProcessDefectCount + currentStripProcessDefectCount);

        Integer totalStripProcessCount = getTotalStripProcessCount();
        setTotalStripProcessCount(totalStripProcessCount + currentStripProcessCount);
    }

    public Integer getTotalStripProcessGoodCount()
    {
        return getIntegerProperty(TOTAL_STRIP_PROCESS_GOOD_COUNT, 0);
    }

    public void setTotalStripProcessGoodCount(Integer totalStripProcessGoodCount)
    {
        setIntegerProperty(TOTAL_STRIP_PROCESS_GOOD_COUNT, totalStripProcessGoodCount);
    }

    public Integer getTotalStripProcessUnknownCount()
    {
        return getIntegerProperty(TOTAL_STRIP_PROCESS_UNKNOWN_COUNT, 0);
    }

    public void setTotalStripProcessUnknownCount(Integer totalStripProcessUnknownCount)
    {
        setIntegerProperty(TOTAL_STRIP_PROCESS_UNKNOWN_COUNT, totalStripProcessUnknownCount);
    }

    public Integer getTotalStripProcessDefectCount()
    {
        return getIntegerProperty(TOTAL_STRIP_PROCESS_DEFECT_COUNT, 0);
    }

    public void setTotalStripProcessDefectCount(Integer totalStripProcessDefectCount)
    {
        setIntegerProperty(TOTAL_STRIP_PROCESS_DEFECT_COUNT, totalStripProcessDefectCount);
    }

    /**
     * Get operator id
     *
     * @return
     */
    public String getOperatorId()
    {
        return getStringProperty(OPERATOR_ID, "");
    }

    /**
     * Set operator id
     *
     * @param operatorId the operator id to be persist
     */
    public void setOperatorId(String operatorId)
    {
        setStringProperty(OPERATOR_ID, operatorId);
    }

    /**
     * Retrieves the Recipe object associated with the current process job.
     * <p>
     * This method fetches the recipe name using {@code getRecipe()}, obtains the parent
     * process job using {@code getDOParent()}, and retrieves the Recipe object from
     * the process job using the retrieved recipe name.
     * </p>
     *
     * @return the Recipe object associated with the current process job
     */
    public Recipe getRecipeObjectFromProcessJob()
    {
        String recipeName = getRecipe();
        TiProcessJob processJob = getDOParent();
        Recipe recipe = processJob.getRecipe(recipeName);

        return recipe;
    }

    /**
     * Retrieves the length of the recipe body in bytes.
     * <p>
     * This method fetches the Recipe object associated with the current process job
     * using {@code getRecipeObjectFromProcessJob()}, obtains the recipe body as a byte array,
     * and returns the length of this byte array.
     * </p>
     *
     * @return the length of the recipe body in bytes
     * @throws NullPointerException if the Recipe object or the recipe body is null
     */
    public int getRecipeBodyLength() throws DataFormatException {
        Recipe recipeObjectFromProcessJob = getRecipeObjectFromProcessJob();
        byte[] recipeBody;
        if (recipeObjectFromProcessJob != null) {
            recipeBody = recipeObjectFromProcessJob.getRecipeBody();
        }
        else {
            recipeBody = new byte[0];
        }
        return recipeBody.length;
    }

    /**
     * Checks whether track-in by item is required.
     * <p>
     * This method retrieves the value of the {@code IS_ITEM_PROCESSING} property and returns {@code true}
     * if the property's value is "true" (case insensitive), otherwise it returns {@code false}. If the property
     * is not set, it defaults to "false".
     * </p>
     *
     * @return {@code true} if track-in by item is required, {@code false} otherwise
     */
    public boolean isItemProcessing()
    {
        return getStringProperty(IS_ITEM_PROCESSING, "false").equalsIgnoreCase("true");
    }

    public void setItemProcessing(String itemProcessing)
    {
        setStringProperty(IS_ITEM_PROCESSING, itemProcessing);
    }

    /**
     * Checks whether the track-in quantity is required.
     * <p>
     * This method retrieves the value of the {@code REQUIRE_TRACK_IN_QTY} property and returns {@code true}
     * if the property's value is "true" (case insensitive), otherwise it returns {@code false}. If the property
     * is not set, it defaults to "false".
     * </p>
     *
     * @return {@code true} if track-in quantity is required, {@code false} otherwise
     */
    public boolean isRequiredTrackInQty()
    {
        return getStringProperty(REQUIRE_TRACK_IN_QTY, "false").equalsIgnoreCase("true");
    }

    /**
     * Sets the track-out quantity.
     * <p>
     * This method sets the {@code TRACK_OUT_QTY} property in the property container with the specified
     * integer value representing the track-out quantity.
     * </p>
     *
     * @param trackOutQty the track-out quantity to be set
     */
    public void setTrackOutQty(int trackOutQty)
    {
        setIntegerProperty(TRACK_OUT_QTY, trackOutQty);
    }

    /**
     * Sets the track-in quantity.
     * <p>
     * This method sets the {@code TRACK_IN_QTY} property in the property container with the specified
     * integer value representing the track-in quantity.
     * </p>
     *
     * @param trackInQty the track-in quantity to be set
     */
    public void setTrackInQty(int trackInQty)
    {
        setIntegerProperty(TRACK_IN_QTY, trackInQty);
    }

    /**
     * Retrieves the track-in quantity.
     * <p>
     * This method attempts to retrieve the {@code TRACK_IN_QTY} property from the property container.
     * If the property is not set (i.e., it returns -1), the method determines the track-in quantity
     * based on the shop floor configuration. If the shop floor is configured as {@code ASSEMBLY},
     * it retrieves the quantity using {@code getQty()}; otherwise, it uses {@code getQty2()} for {@code BUMP}.
     * </p>
     *
     * @return the track-in quantity, either from the property or calculated based on the shop floor configuration
     */
    public int getTrackInQty()
    {
        Integer trackInQty = getIntegerProperty(TRACK_IN_QTY, -1);
        if (trackInQty == -1)
        {
            if (TiConfig.getShopFloor().equals(TiConfig.ASSEMBLY))
            {
                trackInQty = getQty().intValue(); //AT
            }
            else
            {
                trackInQty = getQty2().intValue(); //BUMP
            }
        }

        return trackInQty;
    }

    /**
     * Retrieves the track-out quantity.
     * <p>
     * This method attempts to retrieve the value of the {@code TRACK_OUT_QTY} property from the property container.
     * If the property is not set, it returns -1 by default.
     * </p>
     *
     * @return the track-out quantity, or -1 if the property is not set
     */
    public int getTrackOutQty()
    {
        return getIntegerProperty(TRACK_OUT_QTY, -1);
    }

    /**
     * Clears the track-in selections for all items.
     * <p>
     * This method iterates over all items retrieved by {@code getItems()} and sets their
     * track-in selection status to {@code false}. The operation is performed within a
     * domain object access block to ensure proper transaction management.
     * </p>
     */
    public void clearTrackInItemSelections()
    {
        getItems().forEach(it -> {
            DomainObjects.access(() -> {
                new TiItemWrapper(it).setTrackInSelected(false);
            });
        });
    }

    /**
     * Retrieves the IDs of items that are selected for track-in.
     * <p>
     * This method iterates over all items retrieved by {@code getItems()} and collects the IDs of
     * items that are currently selected for track-in. The IDs are returned as a list of strings.
     * </p>
     *
     * @return a list of item IDs that are selected for track-in
     */
    public List<String> getTrackInSelection()
    {
        List selectedItemId = new ArrayList<String>();
        getItems().forEach(it -> {
            if (new TiItemWrapper(it).isTrackInSelection())
            {
                selectedItemId.add(it.getId());
            }
        });

        return selectedItemId;
    }

    /**
     * Sets the track-in selection status to {@code true} for all items.
     * <p>
     * This method iterates over all items retrieved by {@code getItems()} and sets their
     * track-in selection status to {@code true}. The operation is performed within a
     * domain object access block to ensure proper transaction management.
     * </p>
     */
    public void setAllTrackInItemSelection()
    {
        getItems().forEach(it -> {
            DomainObjects.access(() -> {
                new TiItemWrapper(it).setTrackInSelected(true);
            });
        });
    }

    public String getWaferSize()
    {
        return getStringProperty(WAFER_SIZE, "");
    }

    public void setWaferSize(String waferSize)
    {
        setStringProperty(WAFER_SIZE, waferSize);
    }

    public String getTiWaferThickness()
    {
        return getStringProperty(TI_WAFER_THICKNESS, "");
    }

    public void setTiWaferThickness(String waferThickness)
    {
        setStringProperty(TI_WAFER_THICKNESS, waferThickness);
    }

    public String getTiOriginalFactory()
    {
        return getStringProperty(TI_ORIGINAL_FACTORY, "");
    }

    public void setTiOriginalFactory(String originalFactory)
    {
        setStringProperty(TI_ORIGINAL_FACTORY, originalFactory);
    }

    public Integer getDummyQty()
    {
        return Integer.valueOf(getStringProperty(DUMMY_QTY, "0"));
    }

    public void setDummyQty(Integer dummyQty)
    {
        setStringProperty(DUMMY_QTY, String.valueOf(dummyQty));
    }

    public String getProcessArea()
    {
        return getStringProperty(PROCESS_AREA, "");
    }

    public String getNoOfSourcePn()
    {
        return getStringProperty(NO_OF_SOURCE_PN, "0");
    }

    public String getTiNoOfSourcePn()
    {
        return getStringProperty(TI_NO_OF_SOURCE_PN, "1");
    }

    public String getTotalDies()
    {
        return getStringProperty(PAC_TOTAL_DIES, "1");
    }

    public void setTotalDies(String totalDies)
    {
        setStringProperty(PAC_TOTAL_DIES, totalDies);
    }

    public String getCurrentDie()
    {
        return getStringProperty(PAC_CURRENT_DIE, "1");
    }

    public void setCurrentDie(String currentDie)
    {
        setStringProperty(PAC_CURRENT_DIE, currentDie);
    }

    public void setProcessStripCount(String stripCount)
    {
        setStringProperty(EMAP_PROCESS_STRIP_COUNT, stripCount);
    }

    public String getProcessStripCount()
    {
        String count = getStringProperty(EMAP_PROCESS_STRIP_COUNT, "-1");
        return count;
    }

    public void setValidateStripCount(String operation, String stripCount)
    {
        setStringProperty(operation + VALIDATE_STRIP_COUNT, stripCount);
    }

    public String getValidateStripCount(String operation)
    {
        String count = getStringProperty(operation + VALIDATE_STRIP_COUNT, "-1");
        return count;
    }

    public boolean isSourceLot()
    {
        return Boolean.valueOf(getStringProperty(IS_SOURCE_LOT, "false"));
    }

    public boolean isWaferExchangerSpec()
    {
        String isWaferExchangerSpec = getStringProperty(TI_IS_WAFER_EX_SPEC, "False");
        return isWaferExchangerSpec.equalsIgnoreCase("True");
    }

    public boolean isAllowNoMap()
    {
        String isAllowNoMap = getStringProperty(TI_ALLOW_NO_MAP, "False");
        return isAllowNoMap.equalsIgnoreCase("True");
    }

    public void setTargetLots(List<String> targetLots)
    {
        setStringArrayProperty(TARGET_LOTS, targetLots.toArray(new String[0]));
    }

    public List<String> getTargetLots()
    {
        return Arrays.asList(getStringArrayProperty(TARGET_LOTS, new String[0]));
    }

    public String getWaferFlat()
    {
        return getStringProperty(WAFER_FLAT, null);
    }

    public int getQtyToConsume()
    {
        return getIntegerProperty(QTY_TO_CONSUME, 0);
    }

    public void setQtyToConsume(int qtyToConsume)
    {
        setIntegerProperty(QTY_TO_CONSUME, qtyToConsume);
    }

    public Integer getUnitsPerStrip()
    {
        return Integer.valueOf(getStringProperty(UNITS_PER_STRIP, "0"));
    }

    public Integer getNumberOfRows()
    {
        return Integer.valueOf(getStringProperty(NUMBER_OF_ROWS, "0"));
    }

    public Integer getNumberOfCols()
    {
        return Integer.valueOf(getStringProperty(NUMBER_OF_COLS, "0"));
    }

    public void setAllowCarrierValidation(String value)
    {
        setStringProperty(ALLOW_CARRIER_VALIDATION, value);
    }

    public boolean isAllowCarrierValidation()
    {
        String allowCarrierValidation = getStringProperty(ALLOW_CARRIER_VALIDATION, "false");
        return allowCarrierValidation.equalsIgnoreCase("true");
    }

    public boolean isCarrierAssociationCompleted()
    {
        return getBooleanProperty(getWIPFlag() + ".CarrierAssociationCompleted", false);
    }

    public void setCarrierAssociationCompleted()
    {
        setBooleanProperty(getWIPFlag() + ".CarrierAssociationCompleted", true);
    }

    /**
     * Initialize an document set to the container
     */
    public void initializeDocumentSet()
    {
        initializeReferenceList(TIDocumentSet.TYPE);
    }

    /**
     * Adds an document set to the container
     *
     * @param documentSet to add
     */
    public void addDocumentSet(TIDocumentSet documentSet)
    {
        addReference(documentSet);
    }

    /**
     * Removes an item from the container
     *
     * @param documentSet to remove
     */
    public TIDocumentSet removeDocumentSet(TIDocumentSet documentSet)
    {
        return removeReference(documentSet);
    }

    /**
     * Removes all document set from the container
     */
    public void removeAllDocumentSet()
    {
        getDocumentSet().forEach(document -> removeDocumentSet(document));
    }

    public List<TIDocumentSet> getDocumentSet(FilterDomainObject<TIDocumentSet> filter)
    {
        return getAll(filter, TIDocumentSet.TYPE);
    }

    /**
     * Provides list of all Document Set
     *
     * @return List of selected Document Set
     */
    public List<TIDocumentSet> getDocumentSet()
    {
        return getDocumentSet(new FilterDomainObjectsSelectAll<TIDocumentSet>());
    }

    /**
     * Provides the DocumentSet(Optional) in the container with the given documentSetId
     *
     * @param documentSetId id of the item
     * @return Optional of the Document Set if documentSet was found, Optional.empty if documentSet was not found
     */
    public Optional<TIDocumentSet> getDocumentSetById(String documentSetId)
    {
        return getDocumentSet().stream().filter(doc -> doc.getId().equals(documentSetId)).findFirst();
    }

    /**
     * Retrieves the process job ID.
     *
     * @return The process job ID as a string. Returns an empty string if not set.
     */
    public String getProcessJobId()
    {
        return getStringProperty(PROCESS_JOB_ID, "");
    }

    /**
     * Sets the process job ID.
     *
     * @param processJobId The process job ID to set.
     */
    public void setProcessJobId(String processJobId)
    {
        setStringProperty(PROCESS_JOB_ID, processJobId);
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
        all.forEach(errorHandler -> removeReference(errorHandler));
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
     * Sets the scribe expression.
     *
     * @param scribeExpression The scribe expression to set.
     */
    public void setScribeExpression(String scribeExpression)
    {
        setStringProperty(SCRIBE_EXPRESSION, scribeExpression);
    }

    /**
     * Retrieves the scribe expression.
     *
     * @return The scribe expression as a string, or an empty string if not set.
     */
    public String getScribeExpression()
    {
        return getStringProperty(SCRIBE_EXPRESSION, "");
    }

    /**
     * Sets the fab letter.
     *
     * @param fabLetter The fab letter to set.
     */
    public void setFabLetter(String fabLetter)
    {
        setStringProperty(FAB_LETTER, fabLetter);
    }

    /**
     * Retrieves the fab letter.
     *
     * @return The fab letter as a string, or an empty string if not set.
     */
    public String getFabLetter()
    {
        return getStringProperty(FAB_LETTER, "");
    }

    /**
     * Retrieves the fab lot number.
     *
     * @return The fab lot number as a string, or an empty string if not set.
     */
    public String getFabLotNumber()
    {
        return getStringProperty(FAB_LOT_NUMBER, "");
    }

    /**
     * Adds an ParamNameInfo set to the container
     *
     * @param paramNameInfo to add
     */
    public void addParamNameInfo(TIParamNameInfo paramNameInfo)
    {
        addReference(paramNameInfo);
    }

    /**
     * Removes an paramNameInfo from the container
     *
     * @param paramNameInfo to remove
     */
    public TIParamNameInfo removeParamNameInfo(TIParamNameInfo paramNameInfo)
    {
        return removeReference(paramNameInfo);
    }

    /**
     * Removes all ParamNameInfo set from the container
     */
    public void removeAllParamNameInfo()
    {
        getParamNameInfo().forEach(paramNameInfo -> removeParamNameInfo(paramNameInfo));
    }

    public List<TIParamNameInfo> getParamNameInfo(FilterDomainObject<TIParamNameInfo> filter)
    {
        return getAll(filter, TIParamNameInfo.TYPE);
    }

    /**
     * Provides list of all ParamNameInfo
     *
     * @return List of selected ParamNameInfo
     */
    public List<TIParamNameInfo> getParamNameInfo()
    {
        return getParamNameInfo(new FilterDomainObjectsSelectAll<TIParamNameInfo>());
    }

    /**
     * Provides the ParamNameInfo(Optional) in the container with the given paramNameInfoId
     *
     * @param paramNameInfoId id of the item
     * @return Optional of the ParamNameInfo if ParamNameInfo was found, Optional.empty if ParamNameInfo was not found
     */
    public Optional<TIParamNameInfo> getParamNameInfoById(String paramNameInfoId)
    {
        return getParamNameInfo().stream().filter(info -> info.getId().equals(paramNameInfoId)).findFirst();
    }

    /**
     * Adds an SubRecipe set to the container
     *
     * @param subRecipe to add
     */
    public void addSubRecipe(TiSubRecipe subRecipe)
    {
        addReference(subRecipe);
    }

    /**
     * Removes an subRecipe from the container
     *
     * @param subRecipe to remove
     */
    public TiSubRecipe removeSubRecipe(TiSubRecipe subRecipe)
    {
        return removeReference(subRecipe);
    }

    /**
     * Removes all SubRecipe set from the container
     */
    public void removeAllSubRecipes()
    {
        getSubRecipe().forEach(subRecipe -> removeSubRecipe(subRecipe));
    }

    public List<TiSubRecipe> getSubRecipe(FilterDomainObject<TiSubRecipe> filter)
    {
        return getAll(filter, TiSubRecipe.TYPE);
    }

    /**
     * Provides list of all SubRecipe
     *
     * @return List of selected SubRecipe
     */
    public List<TiSubRecipe> getSubRecipe()
    {
        return getSubRecipe(new FilterDomainObjectsSelectAll<TiSubRecipe>());
    }

    /**
     * Provides the SubRecipe(Optional) in the container with the given subRecipeId
     *
     * @param subRecipeId id of the item
     * @return Optional of the SubRecipe if SubRecipe was found, Optional.empty if SubRecipe was not found
     */
    public Optional<TiSubRecipe> getSubRecipeById(String subRecipeId)
    {
        return getSubRecipe().stream().filter(recipe -> recipe.getId().equals(subRecipeId)).findFirst();
    }

    public Integer getFactoryProcess()
    {
        return getIntegerProperty(TI_FACTORY_PROCESS, 0);
    }
    public void setFactoryProcess(Integer factoryProcess)
    {
        setIntegerProperty(TI_FACTORY_PROCESS, factoryProcess);
    }

    public void setLossDataCollectionPlan(String lossDataCollectionPlanName)
    {
        setStringProperty("LossDataCollectionPlanName", lossDataCollectionPlanName);
    }

    public String getLossDataCollectionPlan(){
        return getStringProperty("LossDataCollectionPlanName", "");
    }

    public boolean getLotWaferRingSetupCompleted()
    {
        return getBooleanProperty("LotWaferRingSetupCompleted", false);
    }

    public void setLotWaferRingSetupCompleted(boolean completed)
    {
        setBooleanProperty("LotWaferRingSetupCompleted", completed);
    }

    public String getAllowRejectsInProcess()
    {
        return getStringProperty("AllowRejectsInProcess", "false");
    }

    public void setAllowRejectsInProcess(String AllowRejectsInProcess)
    {
        setStringProperty("AllowRejectsInProcess",AllowRejectsInProcess);
    }

    public String getAllowBinsInProcess()
    {
        return getStringProperty("AllowBinsInProcess", "false");
    }

    public void setAllowBinsInProcess(String AllowBinsInProcess)
    {
        setStringProperty("AllowBinsInProcess",AllowBinsInProcess);
    }

    public Integer getTiUnprocessedQty()
    {
        return getIntegerProperty("TI_UnprocessedQty", 0);
    }

    public void setTiUnprocessedQty(Integer tiUnprocessedQty)
    {
        setIntegerProperty("TI_UnprocessedQty", tiUnprocessedQty);
    }

    public String getTiResidueLot()
    {
        return getStringProperty("TI_ResidueLot", "");
    }

    public void setTiResidueLot(String tiResidueLot)
    {
        setStringProperty("TI_ResidueLot", tiResidueLot);
    }

    public Integer getTiUnitLossQty()
    {
        return getIntegerProperty("TIUnitLossQty", 0);
    }

    public void setTiUnitLossQty(Integer tiUnitLossQty)
    {
        setIntegerProperty("TIUnitLossQty", tiUnitLossQty);
    }

    public Integer getFullReelQty()
    {
        return getIntegerProperty("FullReelsCounts", 0);
    }

    public void setFullReelQty(Integer fullReelQty)
    {
        setIntegerProperty("FullReelsCounts", fullReelQty);
    }

    public Integer getTotalVisionReject()
    {
        return getIntegerProperty("TotalVisionReject", 0);
    }

    public void setTotalVisionReject(Integer totalVisionReject)
    {
        setIntegerProperty("TotalVisionReject", totalVisionReject);
    }
    public boolean getTNRResidualCompleted()
    {
        return getBooleanProperty("TNRResidualCompleted", false);
    }
    public void setTNRResidualCompleted(boolean completed)
    {
        setBooleanProperty("TNRResidualCompleted", completed);
    }
    public boolean getLotBinsInProcessCompleted()
    {
        return getBooleanProperty("LotBinsInProcessCompleted", false);
    }
    public void setLotBinsInProcessCompleted(boolean completed)
    {
        setBooleanProperty("LotBinsInProcessCompleted", completed);
    }
    public void setAcceptableQty(Integer acceptableQty) { setIntegerProperty("AcceptableQty", acceptableQty);}
    public Integer getAcceptableQty() { return getIntegerProperty("AcceptableQty",0); };
    public void setResidualLotQty (Integer residualLotQty) { setIntegerProperty("ResidualLotQty", residualLotQty); }
    public Integer getResidualLotQty() { return getIntegerProperty ("ResidualLotQty",0); }
    public void setTNRTrackOutQty(Integer tnrTrackOutQty) {setIntegerProperty("TNRTrackOutQty", tnrTrackOutQty);}
    public Integer getTNRTrackOutQty() {return getIntegerProperty("TNRTrackOutQty", 0);}
}
