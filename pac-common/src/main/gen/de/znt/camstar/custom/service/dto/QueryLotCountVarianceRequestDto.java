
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
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public abstract class QueryLotCountVarianceRequestDto<T extends QueryLotCountVarianceResponseDto>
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

        private CsParameter _isWaferProcessing = initChildParameter("IsWaferProcessing", false);

        public String getIsWaferProcessing()
        {
            return _isWaferProcessing.getValue();
        }

        public CsParameter getIsWaferProcessingCsElement()
        {
            return _isWaferProcessing;
        }

        public void setIsWaferProcessing(String value)
        {
            _isWaferProcessing.setValue(value);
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

        private CsParameter _selectionContainer = initChildParameter("SelectionContainer", false);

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

        private TiWfrExchQueryRequestDto.InputData.SplitDetail _splitDetail = null;

        public TiWfrExchQueryRequestDto.InputData.SplitDetail initSplitDetail()
        {
            if (_splitDetail == null)
            {
                _splitDetail = (TiWfrExchQueryRequestDto.InputData.SplitDetail) addCsNodeList(new TiWfrExchQueryRequestDto.InputData.SplitDetail());
            }
            return _splitDetail;
        }

        private LotWafers _lotWafers = null;

        public LotWafers initLotWafers()
        {
            if (_lotWafers == null)
            {
                _lotWafers = (LotWafers) addCsNode(new LotWafers());
            }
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

            private GoodQty _goodQty = (GoodQty) addCsNode(new GoodQty());

            public GoodQty getGoodQty()
            {
                return _goodQty;
            }

            public void setGoodQty(GoodQty value)
            {
                _goodQty = value;
            }

            public static class GoodQty
                extends CsNode
            {
                public GoodQty()
                {
                    super("GoodQty");
                }

                public GoodQty(CsNode node)
                {
                    super(node);
                }

            }

            private NDPW _nDPW = (NDPW) addCsNode(new NDPW());

            public NDPW getNDPW()
            {
                return _nDPW;
            }

            public void setNDPW(NDPW value)
            {
                _nDPW = value;
            }

            public static class NDPW
                extends CsNode
            {
                public NDPW()
                {
                    super("NDPW");
                }

                public NDPW(CsNode node)
                {
                    super(node);
                }

            }

            private WaferNumber _waferNumber = (WaferNumber) addCsNode(new WaferNumber());

            public WaferNumber getWaferNumber()
            {
                return _waferNumber;
            }

            public void setWaferNumber(WaferNumber value)
            {
                _waferNumber = value;
            }

            public static class WaferNumber
                extends CsNode
            {
                public WaferNumber()
                {
                    super("WaferNumber");
                }

                public WaferNumber(CsNode node)
                {
                    super(node);
                }

            }

            private WaferScribeNumber _waferScribeNumber = (WaferScribeNumber) addCsNode(new WaferScribeNumber());

            public WaferScribeNumber getWaferScribeNumber()
            {
                return _waferScribeNumber;
            }

            public void setWaferScribeNumber(WaferScribeNumber value)
            {
                _waferScribeNumber = value;
            }

            public static class WaferScribeNumber
                extends CsNode
            {
                public WaferScribeNumber()
                {
                    super("WaferScribeNumber");
                }

                public WaferScribeNumber(CsNode node)
                {
                    super(node);
                }

            }

        }

    }

    public QueryLotCountVarianceRequestDto()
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
