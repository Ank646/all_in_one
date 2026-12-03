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

public class TiLotRejectsTxnResponseDto
    extends CsResponse
{
    private ResponseData _responseData = (ResponseData)addCsNode(new ResponseData());

    public ResponseData getResponseData()
    {
        return _responseData;
    }
    public void setResponseData(ResponseData value)
    {
        _responseData=value;
    }


    public static class ResponseData extends CsNode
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

        private Details _details = (Details)addCsNodeList(new Details());
        public Details getDetails()
        {
            return _details;
        }

        public static class Details implements CsSerializeable
        {
            private List<DetailsItem> _detailsItems = new ArrayList<DetailsItem>();

            public Iterator<DetailsItem> getDetailsItems()
            {
                return _detailsItems.iterator();
            }

            public DetailsItem addDetailsItem()
            {
                DetailsItem item = new DetailsItem();
                _detailsItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "Details";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<DetailsItem> listIterator = getDetailsItems();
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
                        addDetailsItem().parseDom((Element)item);
                    }
                }
            }

            public static class DetailsItem extends CsNode
            {

                public DetailsItem()
                {
                    super("__listItem");
                }

                private RejectCategory _rejectCategory = (RejectCategory)addCsNode(new RejectCategory());

                public RejectCategory getRejectCategory()
                {
                    return _rejectCategory;
                }
                public void setRejectCategory(RejectCategory value)
                {
                    _rejectCategory=value;
                }

                private WaferRejectType _waferRejectType = (WaferRejectType)addCsNode(new WaferRejectType());

                public WaferRejectType getWaferRejectType()
                {
                    return _waferRejectType;
                }
                public void setWaferRejectType(WaferRejectType value)
                {
                    _waferRejectType=value;
                }

                public static class RejectCategory extends CsNode
                {
                    public RejectCategory()
                    {
                        super("RejectCategory");
                    }

                    public RejectCategory(CsNode node)
                    {
                        super(node);
                    }

                    private SelectionValuesEx _selectionValuesEx = (SelectionValuesEx)addCsNode(new SelectionValuesEx());

                    public SelectionValuesEx getSelectionValuesEx()
                    {
                        return _selectionValuesEx;
                    }
                    public void setSelectionValuesEx(SelectionValuesEx value)
                    {
                        _selectionValuesEx=value;
                    }

                    public static class SelectionValuesEx extends CsNode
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

                                Iterator<RecordSetItem> listIterator = getRecordSetItems();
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

                                private CsParameter _isFrozen = initChildParameter("IsFrozen", false);

                                public String getIsFrozen()
                                {
                                    return _isFrozen.getValue();
                                }
                                public CsParameter getIsFrozenCsElement()
                                {
                                    return _isFrozen;
                                }
                                public void setIsFrozen(String value)
                                {
                                    _isFrozen.setValue(value);
                                }

                                private CsParameter _instanceId = initChildParameter("InstanceId", false);

                                public String getInstanceId()
                                {
                                    return _instanceId.getValue();
                                }
                                public CsParameter getInstanceIdCsElement()
                                {
                                    return _instanceId;
                                }
                                public void setInstanceId(String value)
                                {
                                    _instanceId.setValue(value);
                                }

                                private CsParameter _description = initChildParameter("Description", false);

                                public String getDescription()
                                {
                                    return _description.getValue();
                                }
                                public CsParameter getDescriptionCsElement()
                                {
                                    return _description;
                                }
                                public void setDescription(String value)
                                {
                                    _description.setValue(value);
                                }

                                private CsParameter _lastEditTime = initChildParameter("LastEditTime", false);

                                public String getLastEditTime()
                                {
                                    return _lastEditTime.getValue();
                                }
                                public CsParameter getLastEditTimeCsElement()
                                {
                                    return _lastEditTime;
                                }
                                public void setLastEditTime(String value)
                                {
                                    _lastEditTime.setValue(value);
                                }

                                private CsParameter _lastEditTimeGMT = initChildParameter("LastEditTimeGMT", false);

                                public String getLastEditTimeGMT()
                                {
                                    return _lastEditTimeGMT.getValue();
                                }
                                public CsParameter getLastEditTimeGMTCsElement()
                                {
                                    return _lastEditTimeGMT;
                                }
                                public void setLastEditTimeGMT(String value)
                                {
                                    _lastEditTimeGMT.setValue(value);
                                }

                                private CsParameter _lastEditedBy = initChildParameter("LastEditedBy", false);

                                public String getLastEditedBy()
                                {
                                    return _lastEditedBy.getValue();
                                }
                                public CsParameter getLastEditedByCsElement()
                                {
                                    return _lastEditedBy;
                                }
                                public void setLastEditedBy(String value)
                                {
                                    _lastEditedBy.setValue(value);
                                }
                            }
                        }
                    }
                }

                public static class WaferRejectType extends CsNode
                {
                    public WaferRejectType()
                    {
                        super("WaferRejectsType");
                    }

                    public WaferRejectType(CsNode node)
                    {
                        super(node);
                    }

                    private SelectionValuesEx _selectionValuesEx = (SelectionValuesEx)addCsNode(new SelectionValuesEx());

                    public SelectionValuesEx getSelectionValuesEx()
                    {
                        return _selectionValuesEx;
                    }
                    public void setSelectionValuesEx(SelectionValuesEx value)
                    {
                        _selectionValuesEx=value;
                    }

                    public static class SelectionValuesEx extends CsNode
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

                                Iterator<RecordSetItem> listIterator = getRecordSetItems();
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

                                private CsParameter _value = initChildParameter("Value", false);

                                public String getValue()
                                {
                                    return _value.getValue();
                                }
                                public CsParameter getValueCsElement()
                                {
                                    return _value;
                                }
                                public void setVAlue(String value)
                                {
                                    _value.setValue(value);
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
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Sets the exception data
     * @param errorCode to set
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

    public TiLotRejectsTxnResponseDto()
    {
        super("__service");
        setServiceType("LotRejectsTxn");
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
