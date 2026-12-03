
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

public abstract class TiWfrExchQueryRequestDto<T extends TiWfrExchQueryResponseDto>
    extends CsRequest<T>
{

    private InputData _inputData = (InputData) addCsNode(new InputData());

    public InputData getInputData()
    {
        return _inputData;
    }

    public void setInputData(InputData value)
    {
        _inputData = value;
    }

    public static class InputData
        extends CsNode
    {
        public InputData()
        {
            super("__inputData");
        }

        public InputData(CsNode node)
        {
            super(node);
        }

        private CsParameter _selectionId = initChildParameter("SelectionId", true);

        public String getSelectionId()
        {
            return _selectionId.getValue();
        }

        public void setSelectionId(String value)
        {
            _selectionId.setValue(value);
        }

        private CsParameter _container = initNameChildParameter("Container", true);

        public void setContainer(String value) {
            _container.setValue(value);
        }

        public String getContainer()
        {
            return _container.getValue();
        }

        private CsParameter _selectionType = initChildParameter("SelectionType", true);

        public String getSelectionType()
        {
            return _selectionType.getValue();
        }

        public void setSelectionType(String value)
        {
            _selectionType.setValue(value);
        }

        private SplitDetail _splitDetail = null;

        public SplitDetail initSplitDetail()
        {
            if (_splitDetail == null)
            {
                _splitDetail = (SplitDetail) addCsNodeList(new SplitDetail());
            }
            return _splitDetail;
        }

        public static class SplitDetail
                implements CsSerializeable
        {
            private List<SplitDetailItem> _splitDetailItems = new ArrayList<SplitDetailItem>();

            public Iterator<SplitDetailItem> getSplitDetailItems()
            {
                return _splitDetailItems.iterator();
            }

            public SplitDetailItem addSplitDetailItem()
            {
                SplitDetailItem item = new SplitDetailItem();
                _splitDetailItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "SplitDetail";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<SplitDetailItem> listIterator = getSplitDetailItems();
                while (listIterator.hasNext())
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
                        addSplitDetailItem().parseDom((Element) item);
                    }
                }
            }

            public static class SplitDetailItem
                    extends CsNode
            {

                public SplitDetailItem()
                {

                    super("__listItem");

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
                        extends CsNode
                {
                    public ScheduleData()
                    {
                        super("ScheduleData");
                    }

                    public ScheduleData(CsNode node)
                    {
                        super(node);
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

                    private ParentNode _parentNode = (ParentNode) addCsNode(new ParentNode());

                    public ParentNode getParentNode()
                    {
                        return _parentNode;
                    }

                    public void setParentNode(ParentNode value)
                    {
                        _parentNode = value;
                    }

                    public static class ParentNode
                            extends CsNode
                    {
                        public ParentNode()
                        {
                            super("__parent");
                        }

                        public ParentNode(CsNode node)
                        {
                            super(node);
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





                    }

                }
            }
        }
    }

    private Perform _perform = (Perform) addCsNode(new Perform());

    public Perform getPerform()
    {
        return _perform;
    }

    public void setPerform(Perform value)
    {
        _perform = value;
    }

    public static class Perform
        extends CsNode
    {
        public Perform()
        {
            super("__perform");
        }

        public Perform(CsNode node)
        {
            super(node);
        }

        private CsParameter _eventName = initChildParameter("__eventName", false);

        public String getEventName()
        {
            return _eventName.getValue();
        }

        public CsParameter getEventNameCsElement()
        {
            return _eventName;
        }

        public void setEventName(String value)
        {
            _eventName.setValue(value);
        }

    }

    private RequestData _requestData = (RequestData) addCsNode(new RequestData());

    public RequestData getRequestData()
    {
        return _requestData;
    }

    public void setRequestData(RequestData value)
    {
        _requestData = value;
    }

    public static class RequestData
        extends CsNode
    {
        public RequestData()
        {
            super("__requestData");
        }

        public RequestData(CsNode node)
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

        private CsParameter _processTypeSelection = initChildParameter("ProcessTypeSelection", true);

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

        private CsParameter _selectionContainer = initChildParameter("SelectionContainer", true);

        public String getSelectionContainer()
        {
            return _selectionContainer.getValue();
        }

        public CsParameter getSelectionContainerCsElement()
        {
            return _selectionContainer;
        }

        public void setSelectionContainer(String value)
        {
            _selectionContainer.setValue(value);
        }

        private SplitDetailsTemp _splitDetail = null;

        public SplitDetailsTemp initSplitDetailsTemp()
        {
            if (this._splitDetail == null)
            {
                this._splitDetail = new SplitDetailsTemp(this.initChildNode("SplitDetailsTemp"));
            }

            return this._splitDetail;
        }

        public SplitDetailsTemp getSplitDetailsTemp() {
            return _splitDetail;
        }

        public void setSplitDetailsTemp(SplitDetailsTemp value)
        {
            _splitDetail = value;
        }

        public static class SplitDetailsTemp
                extends CsNode
        {
            public SplitDetailsTemp() {
                super("SplitDetailsTemp");
            }

            public SplitDetailsTemp(CsNode node) {
                super(node);
            }
        }

        private ItemDetail _itemDetail = null;//(ItemDetail) addCsNode(new ItemDetail());

        public ItemDetail initItemDetail()
        {
            if (this._itemDetail == null)
            {
                this._itemDetail = new ItemDetail(this.initChildNode("ItemDetail"));
            }

            return this._itemDetail;
        }

        public ItemDetail getItemDetail() {
            return _itemDetail;
        }

        public void setItemDetail(ItemDetail value)
        {
            _itemDetail = value;
        }

        public static class ItemDetail
                extends CsNode
        {
            public ItemDetail() {
                super("ItemDetail");
            }

            public ItemDetail(CsNode node) {
                super(node);
            }
        }

        private Carrier _carrier = null;

        public Carrier initCarrier()
        {
            if (this._carrier == null)
            {
                this._carrier = new Carrier(this.initChildNode("Carrier"));
            }

            return this._carrier;
        }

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

        }

        private SelectionType _selectionType = null;

        public SelectionType initSelectionType() {
            if (this._selectionType == null)
            {
                this._selectionType = new SelectionType(this.initChildNode("SelectionType"));
            }

            return this._selectionType;
        }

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

            private RequestSelectionValuesEx _requestSelectionValuesEx = (RequestSelectionValuesEx) addCsNode(new RequestSelectionValuesEx());

            public RequestSelectionValuesEx getRequestSelectionValuesEx()
            {
                return _requestSelectionValuesEx;
            }

            public void setRequestSelectionValuesEx(RequestSelectionValuesEx value)
            {
                _requestSelectionValuesEx = value;
            }

            public static class RequestSelectionValuesEx
                extends CsNode
            {
                public RequestSelectionValuesEx()
                {
                    super("__requestSelectionValuesEx");
                }

                public RequestSelectionValuesEx(CsNode node)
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

                private CsParameter _requestRecordCount = initChildParameter("__requestRecordCount", "false", false);

                public String getRequestRecordCount()
                {
                    return _requestRecordCount.getValue();
                }

                public CsParameter getRequestRecordCountCsElement()
                {
                    return _requestRecordCount;
                }

                public void setRequestRecordCount(String value)
                {
                    _requestRecordCount.setValue(value);
                }

                private CsParameter _requestRecordSetAndCount = initChildParameter("__requestRecordSetAndCount", "false", false);

                public String getRequestRecordSetAndCount()
                {
                    return _requestRecordSetAndCount.getValue();
                }

                public CsParameter getRequestRecordSetAndCountCsElement()
                {
                    return _requestRecordSetAndCount;
                }

                public void setRequestRecordSetAndCount(String value)
                {
                    _requestRecordSetAndCount.setValue(value);
                }

                private QueryParameters _queryParameters = null;

                public QueryParameters initQueryParameters()
                {
                    if (_queryParameters == null)
                    {
                        _queryParameters = (QueryParameters) addCsNodeList(new QueryParameters());
                    }
                    return _queryParameters;
                }

                public static class QueryParameters
                    implements CsSerializeable
                {
                    private List<QueryParametersItem> _queryParametersItems = new ArrayList<QueryParametersItem>();

                    public Iterator<QueryParametersItem> getQueryParametersItems()
                    {
                        return _queryParametersItems.iterator();
                    }

                    public QueryParametersItem addQueryParametersItem()
                    {
                        QueryParametersItem item = new QueryParametersItem();
                        _queryParametersItems.add(item);
                        return item;
                    }

                    @Override
                    public String getElementId()
                    {
                        return "__queryParameters";
                    }

                    @Override
                    public Element buildDom(Document xmlDoc, Element parentNode)
                    {
                        Element thisNode = xmlDoc.createElement(getElementId());
                        parentNode.appendChild(thisNode);

                        Iterator<QueryParametersItem> listIterator = getQueryParametersItems();
                        while (listIterator.hasNext())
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
                                addQueryParametersItem().parseDom((Element) item);
                            }
                        }
                    }

                    public static class QueryParametersItem
                        extends CsNode
                    {

                        public QueryParametersItem()
                        {

                            super("__parameter");

                        }

                        private CsParameter _name = initChildParameter("__name", false);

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

                        private CsParameter _value = initChildParameter("__value", false);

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

                    }

                }

            }

        }

        private WaferExchanger _waferExchanger = null;//(WaferExchanger) addCsNode(new WaferExchanger());

        public WaferExchanger initWaferExchanger()
        {
            if (this._waferExchanger == null)
            {
                this._waferExchanger = new WaferExchanger(this.initChildNode("WaferExchanger"));
            }

            return this._waferExchanger;
        }

        public WaferExchanger getWaferExchanger()
        {
            return _waferExchanger;
        }

        public void setWaferExchanger(WaferExchanger value)
        {
            _waferExchanger = value;
        }

        public static class WaferExchanger
            extends CsNode
        {
            public WaferExchanger()
            {
                super("WaferExchanger");
            }

            public WaferExchanger(CsNode node)
            {
                super(node);
            }

            private RequestSelectionValuesEx _requestSelectionValuesEx = (RequestSelectionValuesEx) addCsNode(new RequestSelectionValuesEx());

            public RequestSelectionValuesEx getRequestSelectionValuesEx()
            {
                return _requestSelectionValuesEx;
            }

            public void setRequestSelectionValuesEx(RequestSelectionValuesEx value)
            {
                _requestSelectionValuesEx = value;
            }

            public static class RequestSelectionValuesEx
                extends CsNode
            {
                public RequestSelectionValuesEx()
                {
                    super("__requestSelectionValuesEx");
                }

                public RequestSelectionValuesEx(CsNode node)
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

                private CsParameter _requestRecordCount = initChildParameter("__requestRecordCount", "false", false);

                public String getRequestRecordCount()
                {
                    return _requestRecordCount.getValue();
                }

                public CsParameter getRequestRecordCountCsElement()
                {
                    return _requestRecordCount;
                }

                public void setRequestRecordCount(String value)
                {
                    _requestRecordCount.setValue(value);
                }

                private CsParameter _requestRecordSetAndCount = initChildParameter("__requestRecordSetAndCount", "false", false);

                public String getRequestRecordSetAndCount()
                {
                    return _requestRecordSetAndCount.getValue();
                }

                public CsParameter getRequestRecordSetAndCountCsElement()
                {
                    return _requestRecordSetAndCount;
                }

                public void setRequestRecordSetAndCount(String value)
                {
                    _requestRecordSetAndCount.setValue(value);
                }

                private QueryParameters _queryParameters = null;

                public QueryParameters initQueryParameters()
                {
                    if (_queryParameters == null)
                    {
                        _queryParameters = (QueryParameters) addCsNodeList(new QueryParameters());
                    }
                    return _queryParameters;
                }

                public static class QueryParameters
                    implements CsSerializeable
                {
                    private List<QueryParametersItem> _queryParametersItems = new ArrayList<QueryParametersItem>();

                    public Iterator<QueryParametersItem> getQueryParametersItems()
                    {
                        return _queryParametersItems.iterator();
                    }

                    public QueryParametersItem addQueryParametersItem()
                    {
                        QueryParametersItem item = new QueryParametersItem();
                        _queryParametersItems.add(item);
                        return item;
                    }

                    @Override
                    public String getElementId()
                    {
                        return "__queryParameters";
                    }

                    @Override
                    public Element buildDom(Document xmlDoc, Element parentNode)
                    {
                        Element thisNode = xmlDoc.createElement(getElementId());
                        parentNode.appendChild(thisNode);

                        Iterator<QueryParametersItem> listIterator = getQueryParametersItems();
                        while (listIterator.hasNext())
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
                                addQueryParametersItem().parseDom((Element) item);
                            }
                        }
                    }

                    public static class QueryParametersItem
                        extends CsNode
                    {

                        public QueryParametersItem()
                        {

                            super("__parameter");

                        }

                        private CsParameter _name = initChildParameter("__name", false);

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

                        private CsParameter _value = initChildParameter("__value", false);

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

                    }

                }

            }

        }

    }

    public TiWfrExchQueryRequestDto()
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
