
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

public abstract class QueryLotCountVarianceResponseDto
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

        private LotWafers _lotWafers = (LotWafers) addCsNodeList(new LotWafers());

        public LotWafers getLotWafers()
        {
            return _lotWafers;
        }

        public static class LotWafers
            implements CsSerializeable
        {
            private List<LotWafersItem> _lotWafersItems = new ArrayList<LotWafersItem>();

            public Iterator<LotWafersItem> getLotWafersItems()
            {
                return _lotWafersItems.iterator();
            }

            public LotWafersItem addLotWafersItem()
            {
                LotWafersItem item = new LotWafersItem();
                _lotWafersItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "LotWafers";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<LotWafersItem> listIterator = getLotWafersItems();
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
                        addLotWafersItem().parseDom((Element) item);
                    }
                }
            }

            public static class LotWafersItem
                extends CsNode
            {

                public LotWafersItem()
                {

                    super("LotWafers");

                }

                private CsParameter _goodQty = initChildParameter("GoodQty", true);

                public String getGoodQty()
                {
                    return _goodQty.getValue();
                }

                public CsParameter getGoodQtyCsElement()
                {
                    return _goodQty;
                }

                public void setGoodQty(String value)
                {
                    _goodQty.setValue(value);
                }

                private CsParameter _nDPW = initChildParameter("NDPW", true);

                public String getNDPW()
                {
                    return _nDPW.getValue();
                }

                public CsParameter getNDPWCsElement()
                {
                    return _nDPW;
                }

                public void setNDPW(String value)
                {
                    _nDPW.setValue(value);
                }

                private CsParameter _waferNumber = initChildParameter("WaferNumber", true);

                public String getWaferNumber()
                {
                    return _waferNumber.getValue();
                }

                public CsParameter getWaferNumberCsElement()
                {
                    return _waferNumber;
                }

                public void setWaferNumber(String value)
                {
                    _waferNumber.setValue(value);
                }

                private CsParameter _waferScribeNumber = initChildParameter("WaferScribeNumber", true);

                public String getWaferScribeNumber()
                {
                    return _waferScribeNumber.getValue();
                }

                public CsParameter getWaferScribeNumberCsElement()
                {
                    return _waferScribeNumber;
                }

                public void setWaferScribeNumber(String value)
                {
                    _waferScribeNumber.setValue(value);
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

    public QueryLotCountVarianceResponseDto()
    {
        super("__service");
        setServiceType("LotCountVariance");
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
