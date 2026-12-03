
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

package de.znt.camstar.custom.service.dto;

import de.znt.camstar.dto.base.*;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public abstract class TiWfrExchQueryResponseDto
    extends CsResponse
{

    private ResponseData _responseData = (ResponseData) addCsNode(new ResponseData());

    public ResponseData getResponseData()
    {
        return _responseData;
    }

    public void setResponseData(ResponseData value)
    {
        _responseData = value;
    }

    public static class ResponseData
        extends CsNode
    {
        public ResponseData()
        {
            super("__responseData");
        }

        public ResponseData(CsNode node)
        {
            super(node);
        }

        private CsParameter _completionMsg = initChildParameter("CompletionMsg", false);

        public String getCompletionMsg()
        {
            return _completionMsg.getValue();
        }

        public CsParameter getCompletionMsgCsElement()
        {
            return _completionMsg;
        }

        public void setCompletionMsg(String value)
        {
            _completionMsg.setValue(value);
        }

        private CsParameter _processTypeSelection = initChildParameter("ProcessTypeSelection", false);

        public String getProcessTypeSelection()
        {
            return _processTypeSelection.getValue();
        }

        public CsParameter getProcessTypeSelectionCsElement()
        {
            return _processTypeSelection;
        }

        public void setProcessTypeSelection(String value)
        {
            _processTypeSelection.setValue(value);
        }

        private Carrier _carrier = (Carrier) addCsNode(new Carrier());

        public Carrier getCarrier()
        {
            return _carrier;
        }

        public void setCarrier(Carrier value)
        {
            _carrier = value;
        }

        public static class Carrier
            extends CsNode
        {
            public Carrier()
            {
                super("Carrier");
            }

            public Carrier(CsNode node)
            {
                super(node);
            }

            private SelectionValuesEx _selectionValuesEx = (SelectionValuesEx) addCsNode(new SelectionValuesEx());

            public SelectionValuesEx getSelectionValuesEx()
            {
                return _selectionValuesEx;
            }

            public void setSelectionValuesEx(SelectionValuesEx value)
            {
                _selectionValuesEx = value;
            }

            public static class SelectionValuesEx
                extends CsNode
            {
                public SelectionValuesEx()
                {
                    super("__selectionValuesEx");
                }

                public SelectionValuesEx(CsNode node)
                {
                    super(node);
                }

                private CsParameter _startRow = initChildParameter("__startRow", "1", false);

                public String getStartRow()
                {
                    return _startRow.getValue();
                }

                public CsParameter getStartRowCsElement()
                {
                    return _startRow;
                }

                public void setStartRow(String value)
                {
                    _startRow.setValue(value);
                }

                private CsParameter _rowSetSize = initChildParameter("__rowSetSize", "50", false);

                public String getRowSetSize()
                {
                    return _rowSetSize.getValue();
                }

                public CsParameter getRowSetSizeCsElement()
                {
                    return _rowSetSize;
                }

                public void setRowSetSize(String value)
                {
                    _rowSetSize.setValue(value);
                }

                private CsParameter _recordSetHeader = initChildParameter("__recordSetHeader", "false", false);

                public String getRecordSetHeader()
                {
                    return _recordSetHeader.getValue();
                }

                public CsParameter getRecordSetHeaderCsElement()
                {
                    return _recordSetHeader;
                }

                public void setRecordSetHeader(String value)
                {
                    _recordSetHeader.setValue(value);
                }

                private CsParameter _recordSet = initChildParameter("__recordSet", "false", false);

                public String getRecordSet()
                {
                    return _recordSet.getValue();
                }

                public CsParameter getRecordSetCsElement()
                {
                    return _recordSet;
                }

                public void setRecordSet(String value)
                {
                    _recordSet.setValue(value);
                }

            }

        }

        private SelectionContainer _selectionContainer = (SelectionContainer) addCsNode(new SelectionContainer());

        public SelectionContainer getSelectionContainer()
        {
            return _selectionContainer;
        }

        public void setSelectionContainer(SelectionContainer value)
        {
            _selectionContainer = value;
        }

        public static class SelectionContainer
            extends CsNode
        {
            public SelectionContainer()
            {
                super("SelectionContainer");
            }

            public SelectionContainer(CsNode node)
            {
                super(node);
            }

            private CsParameter _level = initNameChildParameter("__level", true);

            public String getLevel()
            {
                return _level.getValue();
            }

            public CsParameter getLevelCsElement()
            {
                return _level;
            }

            public void setLevel(String value)
            {
                _level.setValue(value);
            }

            private CsParameter _name = initChildParameter("__name", true);

            public String getName()
            {
                return _name.getValue();
            }

            public CsParameter getNameCsElement()
            {
                return _name;
            }

            public void setName(String value)
            {
                _name.setValue(value);
            }

            private CsParameter _id = initChildParameter("__Id", true);

            public String getId()
            {
                return _id.getValue();
            }

            public CsParameter getIdCsElement()
            {
                return _id;
            }

            public void setId(String value)
            {
                _id.setValue(value);
            }

        }

        private SplitDetailsTemp _splitDetailsTemp = (SplitDetailsTemp) this.addCsNodeList(new SplitDetailsTemp());

        public SplitDetailsTemp getSplitDetailsTemp()
        {
            return this._splitDetailsTemp;
        }

        public static class SplitDetailsTemp implements CsSerializeable
        {
            private List<SplitDetailsTempItem> _splitDetailsTempItems = new ArrayList();

            public SplitDetailsTemp()
            {

            }

            @Override
            public String getElementId()
            {
                return "SplitDetailsTemp";
            }

            @Override
            public void parseDom(Element parentNode)
            {
                NodeList childNodes = parentNode.getChildNodes();
                int length = childNodes.getLength();

                for(int index = 0; index < length; ++index)
                {
                    Node item = childNodes.item(index);
                    if (item instanceof Element)
                    {
                        this.addSplitDetailsTempItem().parseDom((Element)item);
                    }
                }
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(this.getElementId());
                parentNode.appendChild(thisNode);
                Iterator<SplitDetailsTempItem> listIterator = this.getSplitDetailsTempItems();

                while(listIterator.hasNext())
                {
                    ((SplitDetailsTempItem)listIterator.next()).buildDom(xmlDoc, thisNode);
                }

                return thisNode;
            }

            public Iterator<SplitDetailsTempItem> getSplitDetailsTempItems()
            {
                return this._splitDetailsTempItems.iterator();
            }

            public SplitDetailsTempItem addSplitDetailsTempItem()
            {
                SplitDetailsTempItem item = new SplitDetailsTempItem();
                this._splitDetailsTempItems.add(item);
                return item;
            }

            public static class SplitDetailsTempItem extends CsNode
            {
                private CsParameter _toContainerName = this.initChildParameter("ToContainerName", false);

                public String getToContainerName()
                {
                    return this._toContainerName.getValue();
                }

                public CsParameter getToContainerNameCsElement()
                {
                    return this._toContainerName;
                }

                public void setToContainerName(String value)
                {
                    this._toContainerName.setValue(value);
                }


                private CsParameter _toCarrier = this.initChildParameter("ToCarrier", false);

                public String getToCarrier()
                {
                    return this._toCarrier.getValue();
                }

                public CsParameter getToCarrierCsElement()
                {
                    return this._toCarrier;
                }

                public void setToCarrier(String value)
                {
                    this._toCarrier.setValue(value);
                }


                private CsParameter _splitSequence = this.initChildParameter("SplitSequence", false);

                public String getSplitSequence()
                {
                    return this._splitSequence.getValue();
                }

                public CsParameter getSplitSequenceCsElement()
                {
                    return this._splitSequence;
                }

                public void setSplitSequence(String value)
                {
                    this._splitSequence.setValue(value);
                }


                private CsParameter _toWaferSetID = this.initChildParameter("ToWaferSetID", false);

                public String getToWaferSetID()
                {
                    return this._toWaferSetID.getValue();
                }

                public CsParameter getToWaferSetIDCsElement()
                {
                    return this._toWaferSetID;
                }

                public void setToWaferSetID(String value)
                {
                    this._toWaferSetID.setValue(value);
                }


                private ScheduleData _scheduleData = (ScheduleData) addCsNode(new ScheduleData());

                public ScheduleData getScheduleData()
                {
                    return _scheduleData;
                }

                public void setScheduleData(ScheduleData value)
                {
                    _scheduleData = value;
                }

                public static class ScheduleData
                        extends CsNode {
                    public ScheduleData() {
                        super("ScheduleData");
                    }

                    public ScheduleData(CsNode node) {
                        super(node);
                    }

                    private CsParameter _id = initChildParameter("__Id", true);

                    public String getId() {
                        return _id.getValue();
                    }

                    public CsParameter getIdCsElement() {
                        return _id;
                    }

                    public void setId(String value) {
                        _id.setValue(value);
                    }

                    private ParentNode _parentNode = (ParentNode) addCsNode(new ParentNode());

                    public ParentNode getParentNode() {
                        return _parentNode;
                    }

                    public void setParentNode(ParentNode value) {
                        _parentNode = value;
                    }

                    public static class ParentNode
                            extends CsNode {
                        public ParentNode() {
                            super("__parent");
                        }

                        public ParentNode(CsNode node) {
                            super(node);
                        }

                        private CsParameter _id = initChildParameter("__Id", true);

                        public String getId() {
                            return _id.getValue();
                        }

                        public CsParameter getIdCsElement() {
                            return _id;
                        }

                        public void setId(String value) {
                            _id.setValue(value);
                        }

                        private CsParameter _name = initChildParameter("__name", true);

                        public String getName() {
                            return _name.getValue();
                        }

                        public CsParameter getNameCsElement() {
                            return _name;
                        }

                        public void setName(String value) {
                            _name.setValue(value);
                        }

                        private CsParameter _level = initNameChildParameter("__level", true);

                        public String getLevel() {
                            return _level.getValue();
                        }

                        public CsParameter getLevelCsElement() {
                            return _level;
                        }

                        public void setLevel(String value) {
                            _level.setValue(value);
                        }
                    }
                }


                public SplitDetailsTempItem()
                {
                    super("__listItem");
                }
            }
        }

        private ItemDetail _itemDetail = (ItemDetail) this.addCsNodeList(new ItemDetail());

        public ItemDetail getItemDetail()
        {
            return this._itemDetail;
        }

        public static class ItemDetail implements CsSerializeable
        {
            private List<ItemDetailItem> _listItemItems = new ArrayList();

            public ItemDetail()
            {

            }

            @Override
            public String getElementId()
            {
                return "ItemDetail";
            }

            @Override
            public void parseDom(Element parentNode)
            {
                NodeList childNodes = parentNode.getChildNodes();
                int length = childNodes.getLength();

                for(int index = 0; index < length; ++index)
                {
                    Node item = childNodes.item(index);
                    if (item instanceof Element)
                    {
                        this.addItemDetailItem().parseDom((Element)item);
                    }
                }
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(this.getElementId());
                parentNode.appendChild(thisNode);
                Iterator<ItemDetailItem> listIterator = this.getItemDetailItems();

                while(listIterator.hasNext())
                {
                    ((ItemDetailItem)listIterator.next()).buildDom(xmlDoc, thisNode);
                }

                return thisNode;
            }

            public Iterator<ItemDetailItem> getItemDetailItems()
            {
                return this._listItemItems.iterator();
            }

            public ItemDetailItem addItemDetailItem()
            {
                ItemDetailItem item = new ItemDetailItem();
                this._listItemItems.add(item);
                return item;
            }

            public static class ItemDetailItem extends CsNode
            {
                private CsParameter _waferScribeNumber = this.initChildParameter("WaferScribeNumber", false);

                public String getWaferScribeNumber()
                {
                    return this._waferScribeNumber.getValue();
                }

                public CsParameter getWaferScribeNumberCsElement()
                {
                    return this._waferScribeNumber;
                }

                public void setWaferScribeNumber(String value)
                {
                    this._waferScribeNumber.setValue(value);
                }

                private CsParameter _splitSequence = this.initChildParameter("SplitSequence", false);

                public String getSplitSequence()
                {
                    return this._splitSequence.getValue();
                }

                public CsParameter getSplitSequenceCsElement()
                {
                    return this._splitSequence;
                }

                public void setSplitSequence(String value)
                {
                    this._splitSequence.setValue(value);
                }

                private CsParameter _waferNumber = this.initChildParameter("WaferNumber", false);

                public String getWaferNumber()
                {
                    return this._waferNumber.getValue();
                }

                public CsParameter getWaferNumberCsElement()
                {
                    return this._waferNumber;
                }

                public void setWaferNumber(String value)
                {
                    this._waferNumber.setValue(value);
                }

                private CsParameter _goodQty = this.initChildParameter("GoodQty", false);

                public String getGoodQty()
                {
                    return this._goodQty.getValue();
                }

                public CsParameter getGoodQtyCsElement()
                {
                    return this._goodQty;
                }

                public void setGoodQty(String value)
                {
                    this._goodQty.setValue(value);
                }

                private CsParameter _ndpw = this.initChildParameter("NDPW", false);

                public String getNDPW()
                {
                    return this._ndpw.getValue();
                }

                public CsParameter getNDPWCsElement()
                {
                    return this._ndpw;
                }

                public void setNDPW(String value)
                {
                    this._ndpw.setValue(value);
                }

                private CsParameter _toContainerName = this.initChildParameter("ToContainerName", false);

                public String getToContainerName()
                {
                    return this._toContainerName.getValue();
                }

                public CsParameter getToContainerNameCsElement()
                {
                    return this._toContainerName;
                }

                public void setToContainerName(String value)
                {
                    this._toContainerName.setValue(value);
                }

                private CsParameter _toWaferScribeNumber = this.initChildParameter("ToWaferScribeNumber", false);

                public String getToWaferScribeNumber()
                {
                    return this._toWaferScribeNumber.getValue();
                }

                public CsParameter getToWaferScribeNumberCsElement()
                {
                    return this._toWaferScribeNumber;
                }

                public void setToWaferScribeNumber(String value)
                {
                    this._toWaferScribeNumber.setValue(value);
                }

                private CsParameter _toWaferSetID = this.initChildParameter("ToWaferSetID", false);

                public String getToWaferSetID()
                {
                    return this._toWaferSetID.getValue();
                }

                public CsParameter getToWaferSetIDCsElement()
                {
                    return this._toWaferSetID;
                }

                public void setToWaferSetID(String value)
                {
                    this._toWaferSetID.setValue(value);
                }

                public ItemDetailItem()
                {
                    super("__listItem");
                }
            }
        }

        private SelectionType _selectionType = (SelectionType) addCsNode(new SelectionType());

        public SelectionType getSelectionType()
        {
            return _selectionType;
        }

        public void setSelectionType(SelectionType value)
        {
            _selectionType = value;
        }

        public static class SelectionType
            extends CsNode
        {
            public SelectionType()
            {
                super("SelectionType");
            }

            public SelectionType(CsNode node)
            {
                super(node);
            }

            private SelectionValuesEx _selectionValuesEx = (SelectionValuesEx) addCsNode(new SelectionValuesEx());

            public SelectionValuesEx getSelectionValuesEx()
            {
                return _selectionValuesEx;
            }

            public void setSelectionValuesEx(SelectionValuesEx value)
            {
                _selectionValuesEx = value;
            }

            public static class SelectionValuesEx
                extends CsNode
            {
                public SelectionValuesEx()
                {
                    super("__selectionValuesEx");
                }

                public SelectionValuesEx(CsNode node)
                {
                    super(node);
                }

                private RecordSet _recordSet = (RecordSet)addCsNodeList(new RecordSet());

                public RecordSet getRecordSet()
                {
                    return _recordSet;
                }

                public static class RecordSet implements CsSerializeable
                {
                    private List<RecordSetItem> _recordSetItems = new ArrayList<RecordSetItem>();

                    public Iterator<RecordSetItem> getRecordSetItems()
                    {
                        return _recordSetItems.iterator();
                    }

                    public RecordSetItem addRecordSetItem()
                    {
                        RecordSetItem item = new RecordSetItem();
                        _recordSetItems.add(item);
                        return item;
                    }

                    @Override
                    public String getElementId()
                    {
                        return "__recordSet";
                    }

                    @Override
                    public Element buildDom(Document xmlDoc, Element parentNode)
                    {
                        Element thisNode = xmlDoc.createElement(getElementId());
                        parentNode.appendChild(thisNode);

                        Iterator<RecordSet.RecordSetItem> listIterator = getRecordSetItems();
                        while(listIterator.hasNext())
                        {
                            listIterator.next().buildDom(xmlDoc, thisNode);
                        }
                        return thisNode;
                    }

                    @Override
                    public void parseDom(Element parentNode)
                    {
                        NodeList childNodes = parentNode.getChildNodes();
                        int length = childNodes.getLength();
                        for (int index = 0; index < length; index++)
                        {
                            Node item = childNodes.item(index);
                            if (item instanceof Element)
                            {
                                addRecordSetItem().parseDom((Element)item);
                            }
                        }
                    }

                    public static class RecordSetItem extends CsNode
                    {
                        public RecordSetItem()
                        {
                            super("__row");
                        }

                        private CsParameter _name = initChildParameter("Name", false);

                        public String getName()
                        {
                            return _name.getValue();
                        }
                        public CsParameter getNameCsElement()
                        {
                            return _name;
                        }
                        public void setName(String value)
                        {
                            _name.setValue(value);
                        }

                        private CsParameter _value = initChildParameter("Value", false);

                        public String getValue()
                        {
                            return _value.getValue();
                        }
                        public CsParameter getValueCsElement()
                        {
                            return _value;
                        }
                        public void setValue(String value)
                        {
                            _value.setValue(value);
                        }

                        private CsParameter _label = initChildParameter("Label", false);

                        public String getLabel()
                        {
                            return _label.getValue();
                        }
                        public CsParameter getLabelCsElement()
                        {
                            return _label;
                        }
                        public void setLabel(String value)
                        {
                            _label.setValue(value);
                        }

                    }
                }
            }
        }
    }

    /**
     * Sets the exception data
     *
     * @param errorCode   to set
     * @param description to set
     * @return CsExceptionData
     */
    public final CsExceptionData setExceptionData(String errorCode, String description)
    {
        CsExceptionData origExceptionData = getExceptionData();
        CsExceptionData exceptionData = setException(errorCode, description);
        if (origExceptionData == null)
        {
            getResponseData().addCsNode(exceptionData);
        }
        return exceptionData;
    }

    public TiWfrExchQueryResponseDto()
    {
        super("__service");
        setServiceType("TI_WfrExchStart");
    }

    protected void buildDom(Document xmlDoc)
    {
        Element xmlRoot = xmlDoc.getDocumentElement();
        buildDom(xmlDoc, xmlRoot);
    }

    protected void parseDom(Document xmlDoc)
    {
        Element xmlRoot = xmlDoc.getDocumentElement();
        parseDom(xmlRoot);
    }

}
