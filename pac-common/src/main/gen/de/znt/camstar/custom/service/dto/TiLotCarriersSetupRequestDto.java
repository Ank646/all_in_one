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
public class TiLotCarriersSetupRequestDto<T extends TiLotCarriersSetupResponseDto>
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

        private CsParameter _container = initNameChildParameter("Container", false);

        public String getContainer()
        {
            return _container.getValue();
        }
        public CsParameter getContainerCsElement()
        {
            return _container;
        }
        public void setContainer(String value)
        {
            _container.setValue(value);
        }

        private CsParameter _selectionId = initChildParameter("SelectionId", false);

        public String getSelectionId()
        {
            return _selectionId.getValue();
        }
        public CsParameter getSelectionIdCsElement()
        {
            return _selectionId;
        }
        public void setSelectionId(String value)
        {
            _selectionId.setValue(value);
        }

        private Carriers _carriers = (Carriers)addCsNodeList(new Carriers());
        public Carriers getCarriers()
        {
            return _carriers;
        }

        public static class Carriers implements CsSerializeable
        {
            private List<CarriersItem> _carriersItems = new ArrayList<CarriersItem>();

            public Iterator<CarriersItem> getCarriersItems()
            {
                return _carriersItems.iterator();
            }

            public CarriersItem addCarriersItem()
            {
                CarriersItem item = new CarriersItem();
                _carriersItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "Carriers";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<CarriersItem> listIterator = getCarriersItems();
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
                        addCarriersItem().parseDom((Element)item);
                    }
                }
            }

            public static class CarriersItem extends CsNode
            {
                public CarriersItem()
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
            }
        }
    }

    private Perform _perform = (Perform)addCsNode(new Perform());

    public Perform getPerform()
    {
        return _perform;
    }

    public void setPerform(Perform value)
    {
        _perform=value;
    }

    public static class Perform extends CsNode
    {
        public Perform()
        {
            super("__perform");
        }
        public Perform(CsNode node)
        {
            super(node);
        }

        private CsParameter _eventName = initChildParameter("__eventName", "ResolveSelectionId", false);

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

    private Execute _execute = (Execute)addCsNode(new Execute());

    public Execute getExecute()
    {
        return _execute;
    }

    public void setExecute(Execute value)
    {
        _execute=value;
    }

    public static class Execute extends CsNode
    {
        public Execute()
        {
            super("__execute");
        }
        public Execute(CsNode node)
        {
            super(node);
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

        private CsParameter _currentLotCarriers = initChildParameter("CurrentLotCarriers", false);

        public String getCurrentLotCarriers()
        {
            return _currentLotCarriers.getValue();
        }
        public CsParameter getCurrentLotCarriersCsElement()
        {
            return _currentLotCarriers;
        }
        public void setCurrentLotCarriers(String value)
        {
            _currentLotCarriers.setValue(value);
        }
    }

    public TiLotCarriersSetupRequestDto()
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
