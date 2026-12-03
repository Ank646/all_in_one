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

import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsRequest;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public abstract class QueryWaferCarrierSlotMapRequestDto<T extends QueryWaferCarrierSlotMapResponseDto>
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

        private CsParameter _assignedCarrier = initChildParameter("AssignedCarrier", false);

        public String getAssignedCarrier()
        {
            return _assignedCarrier.getValue();
        }

        public CsParameter getAssignedCarrierCsElement()
        {
            return _assignedCarrier;
        }

        public void setAssignedCarrier(String value)
        {
            _assignedCarrier.setValue(value);
        }

        private CsParameter _containers = initChildParameter("Containers", false);

        public String getContainers()
        {
            return _containers.getValue();
        }

        public CsParameter getContainersCsElement()
        {
            return _containers;
        }

        public void setContainers(String value)
        {
            _containers.setValue(value);
        }

        private LotWafers _lotWafers = (LotWafers) addCsNode(new LotWafers());

        public LotWafers getLotWafers()
        {
            return _lotWafers;
        }

        public void setLotWafers(LotWafers value)
        {
            _lotWafers = value;
        }

        public static class LotWafers
            extends CsNode
        {
            public LotWafers()
            {
                super("LotWafers");
            }

            public LotWafers(CsNode node)
            {
                super(node);
            }

            private CsParameter _container = initChildParameter("Container", false);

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

        }

        private SlotMapSelection _slotMapSelection = (SlotMapSelection) addCsNode(new SlotMapSelection());

        public SlotMapSelection getSlotMapSelection()
        {
            return _slotMapSelection;
        }

        public void setSlotMapSelection(SlotMapSelection value)
        {
            _slotMapSelection = value;
        }

        public static class SlotMapSelection
            extends CsNode
        {
            public SlotMapSelection()
            {
                super("SlotMapSelection");
            }

            public SlotMapSelection(CsNode node)
            {
                super(node);
            }

            private CsParameter _lot = initChildParameter("Lot", false);

            public String getLot()
            {
                return _lot.getValue();
            }

            public CsParameter getLotCsElement()
            {
                return _lot;
            }

            public void setLot(String value)
            {
                _lot.setValue(value);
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

        }

    }

    public QueryWaferCarrierSlotMapRequestDto()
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
