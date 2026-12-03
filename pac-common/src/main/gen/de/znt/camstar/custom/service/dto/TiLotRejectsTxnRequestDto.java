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

import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsRequest;
import de.znt.camstar.dto.base.CsSerializeable;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class TiLotRejectsTxnRequestDto<T extends TiLotRejectsTxnResponseDto>
        extends CsRequest<T>
{
    private InputData _inputData = (InputData)addCsNode(new InputData());

    public InputData getInputData()
    {
        return _inputData;
    }
    public void setInputData(InputData value)
    {
        _inputData=value;
    }

    public static class InputData extends CsNode
    {
        public InputData()
        {
            super("__inputData");
        }
        public InputData(CsNode node)
        {
            super(node);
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

            }

        }


    }

    private RequestData _requestData = (RequestData)addCsNode(new RequestData());

    public RequestData getRequestData()
    {
        return _requestData;
    }
    public void setRequestData(RequestData value)
    {
        _requestData=value;
    }

    public static class RequestData extends CsNode
    {
        public RequestData(String nodeName)
        {
            super(nodeName);
        }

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

        private Details _Details = (Details)addCsNode(new Details());

        public Details getDetails()
        {
            return _Details;
        }
        public void setDetails(Details value)
        {
            _Details=value;
        }

        public static class Details extends CsNode
        {
            public Details()
            {
                super("Details");
            }

            public Details(CsNode node)
            {
                super(node);
            }

            private RequestType _reqeustType;

            public RequestType getRequestType()
            {
                return _reqeustType;
            }

            public void setRequestType(String nodeName)
            {
                _reqeustType = (RequestType)addCsNode(new RequestType(nodeName));
            }

            public void setRequestType(RequestType value)
            {
                _reqeustType=value;
            }

            public static class RequestType extends CsNode
            {
                public RequestType(String nodeName)
                {
                    super(nodeName);
                }

                public RequestType(CsNode node)
                {
                    super(node);
                }

                private RequestSelectionValuesEx _requestSelectionValuesEx = (RequestSelectionValuesEx)addCsNode(new RequestSelectionValuesEx());

                public RequestSelectionValuesEx getRequestSelectionValuesEx()
                {
                    return _requestSelectionValuesEx;
                }
                public void setRequestSelectionValuesEx(RequestSelectionValuesEx value)
                {
                    _requestSelectionValuesEx=value;
                }

                public static class RequestSelectionValuesEx extends CsNode
                {
                    public RequestSelectionValuesEx()
                    {
                        super("__requestSelectionValuesEx");
                    }

                    public RequestSelectionValuesEx(CsNode node)
                    {
                        super(node);
                    }

                    private QueryParameters _queryParameters = (QueryParameters)addCsNodeList(new QueryParameters());
                    public QueryParameters getQueryParameters()
                    {
                        return _queryParameters;
                    }

                    public static class QueryParameters implements CsSerializeable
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
                                    addQueryParametersItem().parseDom((Element)item);
                                }
                            }
                        }

                        public static class QueryParametersItem extends CsNode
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

    }

    public TiLotRejectsTxnRequestDto()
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
