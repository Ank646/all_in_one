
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

public abstract class TiWfrExchCompleteRequestDto<T extends TiWfrExchCompleteResponseDto>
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
        extends CsNode {
        public InputData() {
            super("__inputData");
        }

        public InputData(CsNode node) {
            super(node);
        }

        private CsParameter _container = initNameChildParameter("Container", false);

        public String getContainer() {
            return _container.getValue();
        }

        public CsParameter getContainerCsElement() {
            return _container;
        }

        public void setContainer(String value) {
            _container.setValue(value);
        }

        private CsParameter _waferExchanger = initNameChildParameter("WaferExchanger", false);

        public String getWaferExchanger() {
            return _waferExchanger.getValue();
        }

        public CsParameter getWaferExchangerCsElement() {
            return _waferExchanger;
        }

        public void setWaferExchanger(String value) {
            _waferExchanger.setValue(value);
        }

        private CsParameter _computerName = initChildParameter("ComputerName", true);

        public String getComputerName() {
            return _computerName.getValue();
        }

        public CsParameter getComputerNameCsElement() {
            return _computerName;
        }

        public void setComputerName(String value) {
            _computerName.setValue(value);
        }

        private CsParameter _selectionId = initChildParameter("SelectionId", false);

        public String getSelectionId() {
            return _selectionId.getValue();
        }

        public CsParameter getSelectionIdCsElement() {
            return _selectionId;
        }

        public void setSelectionId(String value) {
            _selectionId.setValue(value);
        }

        private CsParameter _serverName = initChildParameter("ServerName", true);

        public String getServerName() {
            return _serverName.getValue();
        }

        public CsParameter getServerNameCsElement() {
            return _serverName;
        }

        public void setServerName(String value) {
            _serverName.setValue(value);
        }

        private CsParameter _wfrExchgerCancel = initChildParameter("WfrExchgerCancel", false);

        public String getWfrExchgerCancel() {
            return _wfrExchgerCancel.getValue();
        }

        public CsParameter getWfrExchgerCancelCsElement() {
            return _wfrExchgerCancel;
        }

        public void setWfrExchgerCancel(String value) {
            _wfrExchgerCancel.setValue(value);
        }

        private ItemDetail _itemDetail = (ItemDetail) addCsNodeList(new ItemDetail());

        public ItemDetail getItemDetail()
        {
            return _itemDetail;
        }

        public static class ItemDetail
                implements CsSerializeable
        {
            private List<ItemDetailItem> _itemDetailItems = new ArrayList<ItemDetailItem>();

            public Iterator<ItemDetailItem> getItemDetailItems()
            {
                return _itemDetailItems.iterator();
            }

            public ItemDetailItem addItemDetailItem()
            {
                ItemDetailItem item = new ItemDetailItem();
                _itemDetailItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "ItemDetail";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<ItemDetailItem> listIterator = getItemDetailItems();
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
                        addItemDetailItem().parseDom((Element) item);
                    }
                }
            }

            public static class ItemDetailItem
                    extends CsNode
            {

                public ItemDetailItem()
                {

                    super("__listItem");

                }

                private CsParameter _toWaferSetID = initChildParameter("ToWaferSetID", false);

                public String getToWaferSetID()
                {
                    return _toWaferSetID.getValue();
                }

                private CsParameter _splitSequence = initChildParameter("SplitSequence", false);

                public String getSplitSequence()
                {
                    return _splitSequence.getValue();
                }

                public CsParameter getSplitSequenceCsElement()
                {
                    return _splitSequence;
                }

                public void setSplitSequence(String value)
                {
                    _splitSequence.setValue(value);
                }

                public CsParameter getToWaferSetIDCsElement()
                {
                    return _toWaferSetID;
                }

                public void setToWaferSetID(String value)
                {
                    _toWaferSetID.setValue(value);
                }

                private CsParameter _toWaferScribeNumber = initChildParameter("ToWaferScribeNumber", false);

                public String getToWaferScribeNumber()
                {
                    return _toWaferScribeNumber.getValue();
                }

                public CsParameter getToWaferScribeNumberCsElement()
                {
                    return _toWaferScribeNumber;
                }

                public void setToWaferScribeNumber(String value)
                {
                    _toWaferScribeNumber.setValue(value);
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

                private CsParameter _toContainerName = initChildParameter("ToContainerName", false);

                public String getToContainerName()
                {
                    return _toContainerName.getValue();
                }

                public CsParameter getToContainerNameCsElement()
                {
                    return _toContainerName;
                }

                public void setToContainerName(String value)
                {
                    _toContainerName.setValue(value);
                }

            }

        }

        private SplitDetail _splitDetail = (SplitDetail) addCsNodeList(new SplitDetail());

        public SplitDetail getSplitDetail() {
            return _splitDetail;
        }

        public static class SplitDetail
                implements CsSerializeable {
            private List<SplitDetailItem> _splitDetailItems = new ArrayList<SplitDetailItem>();

            public Iterator<SplitDetailItem> getSplitDetailItems() {
                return _splitDetailItems.iterator();
            }

            public SplitDetailItem addSplitDetailItem() {
                SplitDetailItem item = new SplitDetailItem();
                _splitDetailItems.add(item);
                return item;
            }

            @Override
            public String getElementId() {
                return "SplitDetail";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode) {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<SplitDetailItem> listIterator = getSplitDetailItems();
                while (listIterator.hasNext()) {
                    listIterator.next().buildDom(xmlDoc, thisNode);
                }
                return thisNode;
            }

            @Override
            public void parseDom(Element parentNode) {
                NodeList childNodes = parentNode.getChildNodes();
                int length = childNodes.getLength();
                for (int index = 0; index < length; index++) {
                    Node item = childNodes.item(index);
                    if (item instanceof Element) {
                        addSplitDetailItem().parseDom((Element) item);
                    }
                }
            }

            public static class SplitDetailItem
                    extends CsNode {

                public SplitDetailItem() {

                    super("__listItem");

                }

                private CsParameter _scheduleData = initIdChildParameter("ScheduleData", true);

                public String getScheduleData() {
                    return _scheduleData.getValue();
                }

                public CsParameter getScheduleDataCsElement() {
                    return _scheduleData;
                }

                public void setScheduleData(String value) {
                    _scheduleData.setValue(value);
                }

                private CsParameter _toCarrier = initNameChildParameter("ToCarrier", false);

                public String getToCarrier() {
                    return _toCarrier.getValue();
                }

                public CsParameter getToCarrierCsElement() {
                    return _toCarrier;
                }

                public void setToCarrier(String value) {
                    _toCarrier.setValue(value);
                }

                private CsParameter _splitSequence = initChildParameter("SplitSequence", false);

                public String getSplitSequence() {
                    return _splitSequence.getValue();
                }

                public CsParameter getSplitSequenceCsElement() {
                    return _splitSequence;
                }

                public void setSplitSequence(String value) {
                    _splitSequence.setValue(value);
                }

                private CsParameter _toContainerName = initChildParameter("ToContainerName", false);

                public String getToContainerName() {
                    return _toContainerName.getValue();
                }

                public CsParameter getToContainerNameCsElement() {
                    return _toContainerName;
                }

                public void setToContainerName(String value) {
                    _toContainerName.setValue(value);
                }

                private CsParameter _toWaferSetId = initChildParameter("ToWaferSetID", false);

                public String getToWaferSetID() {
                    return _toWaferSetId.getValue();
                }

                public CsParameter getToWaferSetIDCsElement() {
                    return _toWaferSetId;
                }

                public void setToWaferSetID(String value) {
                    _toWaferSetId.setValue(value);
                }

            }

        }
    }

    private Execute _execute = (Execute) addCsNode(new Execute());

    public Execute getExecute()
    {
        return _execute;
    }

    public void setExecute(Execute value)
    {
        _execute = value;
    }

    public static class Execute
        extends CsNode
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

    }

    public TiWfrExchCompleteRequestDto()
    {
        super("__service");
        setServiceType("TI_WfrExchComplete");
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
