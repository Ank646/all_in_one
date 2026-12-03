package de.znt.pac.uiflow.model;

import java.util.ArrayList;
import java.util.List;

public class SplitItem
{

    private String          splitSequence;
    private String          scheduleData;
    private String          toLotId;
    private String          toCarrier;
    private String          id;

    private String parentNodeId;
    private String parentNodeName;
    private String parentNodeLevel;
    private List<SplitItem> childWafers;

    public SplitItem()
    {

    }

    public SplitItem(String id, String splitSequence, String scheduleData, String toLotId, String toCarrier)
    {
        this.id = id;
        this.splitSequence = splitSequence;
        this.scheduleData = scheduleData;
        this.toLotId = toLotId;
        this.toCarrier = toCarrier;
        this.childWafers = new ArrayList<>();
    }

    public SplitItem(String id, String itemId, String itemNumber)
    {
        this.id = id;
        this.splitSequence = itemId;  // Reusing splitSequence field for itemId for simplicity
        this.scheduleData = itemNumber; // Reusing scheduleData field for itemNumber for simplicity
        this.childWafers = null; // Child items do not have their own children
    }

    public String getSplitSequence()
    {
        return splitSequence;
    }

    public void setSplitSequence(String splitSequence)
    {
        this.splitSequence = splitSequence;
    }

    public String getScheduleData()
    {
        return scheduleData;
    }

    public void setScheduleData(String scheduleData)
    {
        this.scheduleData = scheduleData;
    }

    public String getToLotId()
    {
        return toLotId;
    }

    public void setToLotId(String toLotId)
    {
        this.toLotId = toLotId;
    }

    public String getToCarrier()
    {
        return toCarrier;
    }

    public void setToCarrier(String toCarrier)
    {
        this.toCarrier = toCarrier;
    }

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public List<SplitItem> getChildWafers()
    {
        return childWafers;
    }

    public void setChildWafers(List<SplitItem> childWafers)
    {
        this.childWafers = childWafers;
    }

    @Override
    public String toString()
    {
        return String.join(", ", id, splitSequence, scheduleData, toLotId, toCarrier);
    }

    public String getParentNodeId() {
        return parentNodeId;
    }

    public void setParentNodeId(String parentNodeId) {
        this.parentNodeId = parentNodeId;
    }

    public String getParentNodeName() {
        return parentNodeName;
    }

    public void setParentNodeName(String parentNodeName) {
        this.parentNodeName = parentNodeName;
    }

    public String getParentNodeLevel() {
        return parentNodeLevel;
    }

    public void setParentNodeLevel(String parentNodeLevel) {
        this.parentNodeLevel = parentNodeLevel;
    }
}
