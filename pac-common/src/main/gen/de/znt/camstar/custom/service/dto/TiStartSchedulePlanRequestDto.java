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

public abstract class TiStartSchedulePlanRequestDto<T extends TiStartSchedulePlanResponseDto>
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

        private CsParameter _schedulePlanInstanceId = initChildParameter("SchedulePlanInstanceId", false);

        public String getSchedulePlanInstanceId()
        {
            return _schedulePlanInstanceId.getValue();
        }

        public CsParameter getSchedulePlanInstanceIdCsElement()
        {
            return _schedulePlanInstanceId;
        }

        public void setSchedulePlanInstanceId(String value)
        {
            _schedulePlanInstanceId.setValue(value);
        }

        private SelectedLotWafers _selectedLotWafers = (SelectedLotWafers) addCsNodeList(new SelectedLotWafers());

        public SelectedLotWafers getSelectedLotWafers()
        {
            return _selectedLotWafers;
        }

        public static class SelectedLotWafers
            implements CsSerializeable
        {
            private List<SelectedLotWafersItem> _selectedLotWafersItems = new ArrayList<SelectedLotWafersItem>();

            public Iterator<SelectedLotWafersItem> getSelectedLotWafersItems()
            {
                return _selectedLotWafersItems.iterator();
            }

            public SelectedLotWafersItem addSelectedLotWafersItem()
            {
                SelectedLotWafersItem item = new SelectedLotWafersItem();
                _selectedLotWafersItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "SelectedLotWafers";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<SelectedLotWafersItem> listIterator = getSelectedLotWafersItems();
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
                        addSelectedLotWafersItem().parseDom((Element) item);
                    }
                }
            }

            public static class SelectedLotWafersItem
                extends CsNode
            {

                public SelectedLotWafersItem()
                {

                    super("__listItem");

                }

                private CsParameter _inventoryId = initChildParameter("InventoryId", false);

                public String getInventoryId()
                {
                    return _inventoryId.getValue();
                }

                public CsParameter getInventoryIdCsElement()
                {
                    return _inventoryId;
                }

                public void setInventoryId(String value)
                {
                    _inventoryId.setValue(value);
                }

                private CsParameter _nDPW = initChildParameter("NDPW", false);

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

                private CsParameter _tIWaferIdentified = initChildParameter("TI_WaferIdentified", false);

                public String getTIWaferIdentified()
                {
                    return _tIWaferIdentified.getValue();
                }

                public CsParameter getTIWaferIdentifiedCsElement()
                {
                    return _tIWaferIdentified;
                }

                public void setTIWaferIdentified(String value)
                {
                    _tIWaferIdentified.setValue(value);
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

            }

        }

        private SummaryLotWafers _summaryLotWafers = (SummaryLotWafers) addCsNodeList(new SummaryLotWafers());

        public SummaryLotWafers getSummaryLotWafers()
        {
            return _summaryLotWafers;
        }

        public static class SummaryLotWafers
            implements CsSerializeable
        {
            private List<SummaryLotWafersItem> _summaryLotWafersItems = new ArrayList<SummaryLotWafersItem>();

            public Iterator<SummaryLotWafersItem> getSummaryLotWafersItems()
            {
                return _summaryLotWafersItems.iterator();
            }

            public SummaryLotWafersItem addSummaryLotWafersItem()
            {
                SummaryLotWafersItem item = new SummaryLotWafersItem();
                _summaryLotWafersItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "SummaryLotWafers";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<SummaryLotWafersItem> listIterator = getSummaryLotWafersItems();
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
                        addSummaryLotWafersItem().parseDom((Element) item);
                    }
                }
            }

            public static class SummaryLotWafersItem
                extends CsNode
            {

                public SummaryLotWafersItem()
                {

                    super("__listItem");

                }

                private CsParameter _nDPW = initChildParameter("NDPW", false);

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

    public TiStartSchedulePlanRequestDto()
    {
        super("__service");
        setServiceType("TI_StartSchedulePlan");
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
