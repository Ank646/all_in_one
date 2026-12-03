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
public abstract class TiLotCarriersSetupResponseDto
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

        private CsParameter _aCEMessage = initChildParameter("ACEMessage", false);

        public String getACEMessage()
        {
            return _aCEMessage.getValue();
        }
        public CsParameter getACEMessageCsElement()
        {
            return _aCEMessage;
        }
        public void setACEMessage(String value)
        {
            _aCEMessage.setValue(value);
        }

        private CsParameter _aCEStatus = initChildParameter("ACEStatus", false);

        public String getACEStatus()
        {
            return _aCEStatus.getValue();
        }
        public CsParameter getACEStatusCsElement()
        {
            return _aCEStatus;
        }
        public void setACEStatus(String value)
        {
            _aCEStatus.setValue(value);
        }

        private CurrentLotCarriers _currentLotCarriers = (CurrentLotCarriers)addCsNodeList(new CurrentLotCarriers());
        public CurrentLotCarriers getCurrentLotCarriers()
        {
            return _currentLotCarriers;
        }

        public static class CurrentLotCarriers implements CsSerializeable
        {
            private List<CurrentLotCarriersItem> _currentLotCarriersItems = new ArrayList<CurrentLotCarriersItem>();

            public Iterator<CurrentLotCarriersItem> getCurrentLotCarriersItems()
            {
                return _currentLotCarriersItems.iterator();
            }

            public CurrentLotCarriersItem addCurrentLotCarriersItem()
            {
                CurrentLotCarriersItem item = new CurrentLotCarriersItem();
                _currentLotCarriersItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "CurrentLotCarriers";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<CurrentLotCarriersItem> listIterator = getCurrentLotCarriersItems();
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
                        addCurrentLotCarriersItem().parseDom((Element)item);
                    }
                }
            }

            public static class CurrentLotCarriersItem extends CsNode
            {

                public CurrentLotCarriersItem()
                {
                    super("__listItem");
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

                private CsParameter _id = initChildParameter("__Id", false);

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

    public TiLotCarriersSetupResponseDto()
    {
        super("__service");
        setServiceType("LotCarriersSetup");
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
