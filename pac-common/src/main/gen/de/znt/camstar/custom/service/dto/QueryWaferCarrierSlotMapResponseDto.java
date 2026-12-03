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

package de.znt.camstar.custom.service.dto;

import de.znt.camstar.dto.base.*;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public abstract class QueryWaferCarrierSlotMapResponseDto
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

        private AssignedCarrier _assignedCarrier = (AssignedCarrier) addCsNode(new AssignedCarrier());

        public AssignedCarrier getAssignedCarrier()
        {
            return _assignedCarrier;
        }

        public void setAssignedCarrier(AssignedCarrier value)
        {
            _assignedCarrier = value;
        }

        public static class AssignedCarrier
            extends CsNode
        {
            public AssignedCarrier()
            {
                super("AssignedCarrier");
            }

            public AssignedCarrier(CsNode node)
            {
                super(node);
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

        private Containers _containers = (Containers) addCsNodeList(new Containers());

        public Containers getContainers()
        {
            return _containers;
        }

        public static class Containers
            implements CsSerializeable
        {
            private List<ContainersItem> _containersItems = new ArrayList<ContainersItem>();

            public Iterator<ContainersItem> getContainersItems()
            {
                return _containersItems.iterator();
            }

            public ContainersItem addContainersItem()
            {
                ContainersItem item = new ContainersItem();
                _containersItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "Containers";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<ContainersItem> listIterator = getContainersItems();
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
                        addContainersItem().parseDom((Element) item);
                    }
                }
            }

            public static class ContainersItem
                extends CsNode
            {

                public ContainersItem()
                {

                    super("Lot");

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

                private CsParameter _waferNumber = initChildParameter("WaferNumber", false);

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

                private CsParameter _waferScribeNumber = initChildParameter("WaferScribeNumber", false);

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

                private CsParameter _waferSequence = initChildParameter("WaferSequence", false);

                public String getWaferSequence()
                {
                    return _waferSequence.getValue();
                }

                public CsParameter getWaferSequenceCsElement()
                {
                    return _waferSequence;
                }

                public void setWaferSequence(String value)
                {
                    _waferSequence.setValue(value);
                }

                private CsParameter _ndpw = initChildParameter("NDPW", false);

                public String getNDPW()
                {
                    return _ndpw.getValue();
                }

                public CsParameter getNDPWCsElement()
                {
                    return _ndpw;
                }

                public void setNDPW(String value)
                {
                    _ndpw.setValue(value);
                }

                private Parent _parent = null;

                public Parent initParent()
                {
                    if (_parent == null)
                    {
                        _parent = new Parent(initChildNode("__parent"));
                    }
                    return _parent;
                }

                public void setParent(Parent value)
                {
                    _parent = value;
                }

                public static class Parent
                    extends CsNode
                {
                    public Parent()
                    {
                        super("__parent");
                    }

                    public Parent(CsNode node)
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

                private Container _container = (Container) addCsNode(new Container());

                public Container getContainer()
                {
                    return _container;
                }

                public void setContainer(Container value)
                {
                    _container = value;
                }

                public static class Container
                    extends CsNode
                {
                    public Container()
                    {
                        super("Container");
                    }

                    public Container(CsNode node)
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

        private SlotMapSelection _slotMapSelection = (SlotMapSelection) addCsNodeList(new SlotMapSelection());

        public SlotMapSelection getSlotMapSelection()
        {
            return _slotMapSelection;
        }

        public static class SlotMapSelection
            implements CsSerializeable
        {
            private List<SlotMapSelectionItem> _slotMapSelectionItems = new ArrayList<SlotMapSelectionItem>();

            public Iterator<SlotMapSelectionItem> getSlotMapSelectionItems()
            {
                return _slotMapSelectionItems.iterator();
            }

            public SlotMapSelectionItem addSlotMapSelectionItem()
            {
                SlotMapSelectionItem item = new SlotMapSelectionItem();
                _slotMapSelectionItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "SlotMapSelection";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<SlotMapSelectionItem> listIterator = getSlotMapSelectionItems();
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
                        addSlotMapSelectionItem().parseDom((Element) item);
                    }
                }
            }

            public static class SlotMapSelectionItem
                extends CsNode
            {

                public SlotMapSelectionItem()
                {

                    super("SlotMapDetails");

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

                private CsParameter _slotNumber = initChildParameter("SlotNumber", false);

                public String getSlotNumber()
                {
                    return _slotNumber.getValue();
                }

                public CsParameter getSlotNumberCsElement()
                {
                    return _slotNumber;
                }

                public void setSlotNumber(String value)
                {
                    _slotNumber.setValue(value);
                }

                private CsParameter _status = initChildParameter("Status", false);

                public String getStatus()
                {
                    return _status.getValue();
                }

                public CsParameter getStatusCsElement()
                {
                    return _status;
                }

                public void setStatus(String value)
                {
                    _status.setValue(value);
                }

                private CsParameter _waferNumber = initChildParameter("WaferNumber", false);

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

                private CsParameter _waferScribeNumber = initChildParameter("WaferScribeNumber", false);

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

                private Parent _parent = null;

                public Parent initParent()
                {
                    if (_parent == null)
                    {
                        _parent = new Parent(initChildNode("__parent"));
                    }
                    return _parent;
                }

                public void setParent(Parent value)
                {
                    _parent = value;
                }

                public static class Parent
                    extends CsNode
                {
                    public Parent()
                    {
                        super("__parent");
                    }

                    public Parent(CsNode node)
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

                }

                private Lot _lot = (Lot) addCsNode(new Lot());

                public Lot getLot()
                {
                    return _lot;
                }

                public void setLot(Lot value)
                {
                    _lot = value;
                }

                public static class Lot
                    extends CsNode
                {
                    public Lot()
                    {
                        super("Lot");
                    }

                    public Lot(CsNode node)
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

    public QueryWaferCarrierSlotMapResponseDto()
    {
        super("__service");
        setServiceType("CarrierAssignSlotMap");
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
