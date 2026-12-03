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

package de.znt.pac.domainobject.wrapper;

import de.znt.discretemfg.domainobject.material.Item;
import de.znt.oistarter.logging.Log;
import de.znt.oistarter.logging.LogFactory;
import de.znt.pac.domainobject.DomainObjects;

import java.util.List;

public class TiItemWrapper
{
    public static final String TRACK_IN_SELECTION    = "TrackInSelection";
    public static final String CONTAINER_ID          = "ContainerId";
    public static final String SUBSTRATE_LOCATION_ID = "SubstrateLocationId";
    public static final String SORTING_TARGET_LOT    = "SortingTargetLot";
    public static final String SORTING_TARGET_SLOT   = "SortingTargetSlot";
    public static final String NDPW                  = "NDPW";

    private        Item _item;
    private static Log  _logger = LogFactory.getLog(TiItemWrapper.class);

    public static final String STRIP_ROW_COUNT                 = "StripRowCount";
    public static final String STRIP_COLUMN_COUNT              = "StripColumnCount";
    public static final String STRIP_CELL_STATUS               = "StripCellStatus";
    public static final String STRIP_CELL_STATUS_GOOD_COUNT    = "StripCellStatusGoodCount";
    public static final String STRIP_CELL_STATUS_UNKNOWN_COUNT = "StripCellStatusUnknownCount";
    public static final String STRIP_CELL_STATUS_DEFECT_COUNT  = "StripCellStatusDefectCount";
    public static final String TOTAL_STRIP_COUNT               = "TotalStripCount";
    public static final String OLD_ITEM_ID                     = "OldItemId";
    public static final String ID                              = "Id";
    public static final String DUMMY_QTY                       = "DummyQty";
    public static final String GOOD_BIN_COUNT                  = "GoodBinCount";

    public static final String CURRENT_CHAMBER    = "CurrentChamber";
    public static final String CHAMBER_SEQUENCE   = "ChamberSequence";
    public static final String EXPECTED_SCRIBE_ID = "ExpectedScribeId";

    public TiItemWrapper(Item item)
    {
        _item = item;
    }

    private void setStringProperty(String key, String value)
    {
        if (value == null)
        {
            _logger.warn("WARNING: [" + _item.getId() + "]: Set string property key '" + key + "' value is null");
            value = "";
        }
        else
        {
            _logger.info("[" + _item.getId() + "]: Set string property key '" + key + "' value to '" + value + "'");
        }
        String finalValue = value;
        DomainObjects.access(() -> {
            _item.getPropertyContainer().setString(key, finalValue);
        });
    }

    private String getStringProperty(String key, String defaultValue)
    {
        return _item.getPropertyContainer().getString(key, defaultValue);
    }

    private void setBooleanProperty(String key, boolean value)
    {
        _logger.info("[" + _item.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _item.getPropertyContainer().setBoolean(key, value);
    }

    private boolean getBooleanProperty(String key, boolean defaultValue)
    {
        return _item.getPropertyContainer().getBoolean(key, defaultValue);
    }

    private void setIntegerProperty(String key, int value)
    {
        _logger.info("[" + _item.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _item.getPropertyContainer().setInteger(key, value);
    }

    private int getIntegerProperty(String key, int defaultValue)
    {
        return _item.getPropertyContainer().getInteger(key, defaultValue);
    }

    private void setLongProperty(String key, long value)
    {
        _logger.info("[" + _item.getId() + "]: Set key '" + key + "' value to '" + value + "'");
        _item.getPropertyContainer().setLong(key, value);
    }

    private Long getLongProperty(String key, Long defaultValue)
    {
        return _item.getPropertyContainer().getLong(key, defaultValue);
    }

    public Integer getStripRowCount()
    {
        return getIntegerProperty(STRIP_ROW_COUNT, 0);
    }

    public void setStripRowCount(Integer stripRowCount)
    {
        setIntegerProperty(STRIP_ROW_COUNT, stripRowCount);
    }

    public Integer getStripColumnCount()
    {
        return getIntegerProperty(STRIP_COLUMN_COUNT, 0);
    }

    public void setStripColumnCount(Integer stripColumnCount)
    {
        setIntegerProperty(STRIP_COLUMN_COUNT, stripColumnCount);
    }

    private static int[] convertToIntArray(Integer[] integerArray)
    {
        int[] intArray = new int[integerArray.length];
        for (int i = 0; i < integerArray.length; i++)
        {
            intArray[i] = integerArray[i]; // Unboxing
        }
        return intArray;
    }

    public int[] getStripCellStatus()
    {
        return _item.getPropertyContainer().getIntegerArray(STRIP_CELL_STATUS, new int[0]);
    }

    /**
     * Value 0 = Good <br>
     * Value 1 = Unknown <br>
     * Value 2 = Defect <br>
     *
     * @param stripCellStatus
     */
    public void setStripCellStatus(int[] stripCellStatus)
    {
        _item.getPropertyContainer().setIntegerArray(STRIP_CELL_STATUS, stripCellStatus);

        int goodCount = 0;
        int unknownCount = 0;
        int defectCount = 0;
        for (int i = 0; i < stripCellStatus.length; i++)
        {
            int status = stripCellStatus[i];
            if (status == 0)
            {
                goodCount += 1;
            }
            else if (status == 1)
            {
                unknownCount += 1;
            }
            else if (status == 2)
            {
                defectCount += 1;
            }
        }
        setStripCellStatusGoodCount(goodCount);
        setStripCellStatusUnknownCount(unknownCount);
        setStripCellStatusDefectCount(defectCount);
        setTotalStripCount(goodCount + unknownCount + defectCount);
    }

    public void setStripCellStatus(Integer[] stripCellStatus)
    {
        setStripCellStatus(convertToIntArray(stripCellStatus));
    }

    public void setStripCellStatus(List<Integer> stripCellStatus)
    {
        setStripCellStatus(convertToIntArray(stripCellStatus.toArray(new Integer[0])));
    }

    public Integer getStripCellStatusGoodCount()
    {
        return getIntegerProperty(STRIP_CELL_STATUS_GOOD_COUNT, 0);
    }

    public void setStripCellStatusGoodCount(Integer stripCellStatusGoodCount)
    {
        setIntegerProperty(STRIP_CELL_STATUS_GOOD_COUNT, stripCellStatusGoodCount);
    }

    public Integer getStripCellStatusUnknownCount()
    {
        return getIntegerProperty(STRIP_CELL_STATUS_UNKNOWN_COUNT, 0);
    }

    public void setStripCellStatusUnknownCount(Integer stripCellStatusUnknownCount)
    {
        setIntegerProperty(STRIP_CELL_STATUS_UNKNOWN_COUNT, stripCellStatusUnknownCount);
    }

    public Integer getStripCellStatusDefectCount()
    {
        return getIntegerProperty(STRIP_CELL_STATUS_DEFECT_COUNT, 0);
    }

    public void setStripCellStatusDefectCount(Integer stripCellStatusDefectCount)
    {
        setIntegerProperty(STRIP_CELL_STATUS_DEFECT_COUNT, stripCellStatusDefectCount);
    }

    public Integer getTotalStripCount()
    {
        return getIntegerProperty(TOTAL_STRIP_COUNT, 0);
    }

    public void setTotalStripCount(Integer totalStripCount)
    {
        setIntegerProperty(TOTAL_STRIP_COUNT, totalStripCount);
    }

    public void setTrackInSelected(boolean selected)
    {
        setBooleanProperty(TRACK_IN_SELECTION, selected);
    }

    public boolean isTrackInSelection()
    {
        return getBooleanProperty(TRACK_IN_SELECTION, false);
    }

    public String getOldItemId()
    {
        return getStringProperty(OLD_ITEM_ID, "");
    }

    public void setOldItemId(String oldItemId)
    {
        setStringProperty(OLD_ITEM_ID, oldItemId);
    }

    public void setId(String id)
    {
        setStringProperty(ID, id);
    }

    public Integer getDummyQty()
    {
        return Integer.parseInt(getStringProperty(DUMMY_QTY, "0"));
    }

    public void setDummyQty(String dummyQty)
    {
        setStringProperty(DUMMY_QTY, dummyQty);
    }

    public Integer getGoodBinCount()
    {
        return getIntegerProperty(GOOD_BIN_COUNT, 0);
    }

    public void setGoodBinCount(int goodBinCount)
    {
        setIntegerProperty(GOOD_BIN_COUNT, goodBinCount);
    }

    /**
     * Sets the container ID (typically the lot ID).
     *
     * @param lotId The lot ID to set as the container ID.
     */
    public void setContainerId(String lotId)
    {
        setStringProperty(CONTAINER_ID, lotId);
    }

    /**
     * Retrieves the container ID.
     *
     * @return The container ID as a string. Returns an empty string if not set.
     */
    public String getContainerId()
    {
        return getStringProperty(CONTAINER_ID, "");
    }

    /**
     * Sets the substrate location ID.
     *
     * @param substrateLocationId The substrate location ID to set.
     */
    public void setSubstrateLocationId(String substrateLocationId)
    {
        setStringProperty(SUBSTRATE_LOCATION_ID, substrateLocationId);
    }

    /**
     * Retrieves the substrate location ID.
     *
     * @return The substrate location ID as a string. Returns an empty string if not set.
     */
    public String getSubstrateLocationId()
    {
        return getStringProperty(SUBSTRATE_LOCATION_ID, "");
    }

    /**
     * Sets the current processing chamber.
     *
     * @return The current processing chamber as a string. Returns an empty string if not set.
     */
    public void setCurrentChamber(String chamber)
    {
        setStringProperty(CURRENT_CHAMBER, chamber);
        if (chamber != "")
        {
            if (getStringProperty(CHAMBER_SEQUENCE, "") == "")
            {
                setStringProperty(CHAMBER_SEQUENCE, chamber);
            }
            else
            {
                setStringProperty(CHAMBER_SEQUENCE, getStringProperty(CHAMBER_SEQUENCE, "") + "," + chamber);
            }
        }
    }

    /**
     * Retrieves the current processing chamber.
     *
     * @return The current processing chamber as a string. Returns an empty string if not set.
     */
    public String getCurrentChamber()
    {
        return getStringProperty(CURRENT_CHAMBER, "");
    }

    /**
     * Retrieves the chamber processing sequence.
     *
     * @return chamber processing sequence as a string array.
     */
    public String[] getChamberSequence()
    {
        return getStringProperty(CHAMBER_SEQUENCE, "").split(",");
    }

    /**
     * Sets the expected scribe ID.
     *
     * @param expectedScribeId The expected scribe ID to set.
     */
    public void setExpectedScribeId(String expectedScribeId)
    {
        setStringProperty(EXPECTED_SCRIBE_ID, expectedScribeId);
    }

    /**
     * Retrieves the expected scribe ID.
     *
     * @return The expceted scribe ID, or an empty string if not set.
     */
    public String getExpectedScribeId()
    {
        return getStringProperty(EXPECTED_SCRIBE_ID, "");
    }

    public void setSortingTargetLot(String targetLot)
    {
        setStringProperty(SORTING_TARGET_LOT, targetLot);
    }

    public String getSortingTargetLot()
    {
        return getStringProperty(SORTING_TARGET_LOT, "");
    }

    public void setSortingTargetSlot(int toSlotNo)
    {
        setIntegerProperty(SORTING_TARGET_SLOT, toSlotNo);
    }

    public int getSortingTargetSlot()
    {
        return getIntegerProperty(SORTING_TARGET_SLOT, -1);
    }

    public String getSortingTargetSlot(String format)
    {
        int targetSlot = getSortingTargetSlot();
        return String.format(format, targetSlot);
    }

    public void setNDPW(String ndpw)
    {
        setStringProperty(NDPW, ndpw);
    }

    public String getNDPW()
    {
        return getStringProperty(NDPW, "0");
    }
}
