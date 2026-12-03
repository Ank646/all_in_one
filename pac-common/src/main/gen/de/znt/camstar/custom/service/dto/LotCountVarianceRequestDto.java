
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

public abstract class LotCountVarianceRequestDto<T extends LotCountVarianceResponseDto>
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

        private CsParameter _container = initNameChildParameter("Container", true);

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

        private CsParameter _processType = initNameChildParameter("ProcessType", true);

        public String getProcessType()
        {
            return _processType.getValue();
        }

        public CsParameter getProcessTypeCsElement()
        {
            return _processType;
        }

        private CsParameter _varianceApprovedBy = initChildParameter("VarianceApprovedBy", true);

        public void setVarianceApprovedBy(String value)
        {
            _varianceApprovedBy.setValue(value);
        }

        public String getVarianceApprovedBy()
        {
            return _varianceApprovedBy.getValue();
        }

        public CsParameter getVarianceApprovedByCsElement()
        {
            return _varianceApprovedBy;
        }

        private CsParameter _comments = initChildParameter("Comments", true);

        public void setComments(String value)
        {
            _comments.setValue(value);
        }

        public String getComments()
        {
            return _comments.getValue();
        }

        public CsParameter getCommentsCsElement()
        {
            return _comments;
        }

        public void setProcessType(String value)
        {
            _processType.setValue(value);
        }

        private CsParameter _taskContainer = initNameChildParameter("TaskContainer", true);

        public String getTaskContainer()
        {
            return _taskContainer.getValue();
        }

        public CsParameter getTaskContainerCsElement()
        {
            return _taskContainer;
        }

        public void setTaskContainer(String value)
        {
            _taskContainer.setValue(value);
        }

        private CsParameter _varianceReason = initNameChildParameter("VarianceReason", true);

        public String getVarianceReason()
        {
            return _varianceReason.getValue();
        }

        public CsParameter getVarianceReasonCsElement()
        {
            return _varianceReason;
        }

        public void setVarianceReason(String value)
        {
            _varianceReason.setValue(value);
        }

        private CsParameter _newQty = initChildParameter("NewQty", true);

        public String getNewQty()
        {
            return _newQty.getValue();
        }

        public CsParameter getNewQtyCsElement()
        {
            return _newQty;
        }

        public void setNewQty(String value)
        {
            _newQty.setValue(value);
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

        private WafersDetails _wafersDetails = null;

        public WafersDetails initWafersDetails()
        {
            if (_wafersDetails == null)
            {
                _wafersDetails = (WafersDetails) addCsNodeList(new WafersDetails());
            }
            return _wafersDetails;
        }

        public static class WafersDetails
            implements CsSerializeable
        {
            private List<WafersDetailsItem> _wafersDetailsItems = new ArrayList<WafersDetailsItem>();

            public Iterator<WafersDetailsItem> getWafersDetailsItems()
            {
                return _wafersDetailsItems.iterator();
            }

            public WafersDetailsItem addWafersDetailsItem()
            {
                WafersDetailsItem item = new WafersDetailsItem();
                _wafersDetailsItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "WafersDetails";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<WafersDetailsItem> listIterator = getWafersDetailsItems();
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
                        addWafersDetailsItem().parseDom((Element) item);
                    }
                }
            }

            public static class WafersDetailsItem
                extends CsNode
            {

                public WafersDetailsItem()
                {

                    super("__listItem");

                }

                private CsParameter _varianceQty = initChildParameter("VarianceQty", true);

                public String getVarianceQty()
                {
                    return _varianceQty.getValue();
                }

                public CsParameter getVarianceQtyCsElement()
                {
                    return _varianceQty;
                }

                public void setVarianceQty(String value)
                {
                    _varianceQty.setValue(value);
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

        private CsParameter _aCEMessage = initChildParameter("ACEMessage", true);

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

        private CsParameter _aCEStatus = initChildParameter("ACEStatus", true);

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

        private WIPMsgMgr _wIPMsgMgr = null;

        public WIPMsgMgr initWIPMsgMgr()
        {
            if (_wIPMsgMgr == null)
            {
                _wIPMsgMgr = new WIPMsgMgr(initChildNode("WIPMsgMgr"));
            }
            return _wIPMsgMgr;
        }

        public void setWIPMsgMgr(WIPMsgMgr value)
        {
            _wIPMsgMgr = value;
        }

        public static class WIPMsgMgr
            extends CsNode
        {
            public WIPMsgMgr()
            {
                super("WIPMsgMgr");
            }

            public WIPMsgMgr(CsNode node)
            {
                super(node);
            }

            private WIPMsgs _wIPMsgs = (WIPMsgs) addCsNode(new WIPMsgs());

            public WIPMsgs getWIPMsgs()
            {
                return _wIPMsgs;
            }

            public void setWIPMsgs(WIPMsgs value)
            {
                _wIPMsgs = value;
            }

            public static class WIPMsgs
                extends CsNode
            {
                public WIPMsgs()
                {
                    super("WIPMsgs");
                }

                public WIPMsgs(CsNode node)
                {
                    super(node);
                }

                private AcknowledgementRequired _acknowledgementRequired = (AcknowledgementRequired) addCsNode(new AcknowledgementRequired());

                public AcknowledgementRequired getAcknowledgementRequired()
                {
                    return _acknowledgementRequired;
                }

                public void setAcknowledgementRequired(AcknowledgementRequired value)
                {
                    _acknowledgementRequired = value;
                }

                public static class AcknowledgementRequired
                    extends CsNode
                {
                    public AcknowledgementRequired()
                    {
                        super("AcknowledgementRequired");
                    }

                    public AcknowledgementRequired(CsNode node)
                    {
                        super(node);
                    }

                }

                private MsgAcknowledged _msgAcknowledged = (MsgAcknowledged) addCsNode(new MsgAcknowledged());

                public MsgAcknowledged getMsgAcknowledged()
                {
                    return _msgAcknowledged;
                }

                public void setMsgAcknowledged(MsgAcknowledged value)
                {
                    _msgAcknowledged = value;
                }

                public static class MsgAcknowledged
                    extends CsNode
                {
                    public MsgAcknowledged()
                    {
                        super("MsgAcknowledged");
                    }

                    public MsgAcknowledged(CsNode node)
                    {
                        super(node);
                    }

                }

                private MsgText _msgText = (MsgText) addCsNode(new MsgText());

                public MsgText getMsgText()
                {
                    return _msgText;
                }

                public void setMsgText(MsgText value)
                {
                    _msgText = value;
                }

                public static class MsgText
                    extends CsNode
                {
                    public MsgText()
                    {
                        super("MsgText");
                    }

                    public MsgText(CsNode node)
                    {
                        super(node);
                    }

                }

                private PasswordRequired _passwordRequired = (PasswordRequired) addCsNode(new PasswordRequired());

                public PasswordRequired getPasswordRequired()
                {
                    return _passwordRequired;
                }

                public void setPasswordRequired(PasswordRequired value)
                {
                    _passwordRequired = value;
                }

                public static class PasswordRequired
                    extends CsNode
                {
                    public PasswordRequired()
                    {
                        super("PasswordRequired");
                    }

                    public PasswordRequired(CsNode node)
                    {
                        super(node);
                    }

                }

                private WIPMsgDetails _wIPMsgDetails = (WIPMsgDetails) addCsNode(new WIPMsgDetails());

                public WIPMsgDetails getWIPMsgDetails()
                {
                    return _wIPMsgDetails;
                }

                public void setWIPMsgDetails(WIPMsgDetails value)
                {
                    _wIPMsgDetails = value;
                }

                public static class WIPMsgDetails
                    extends CsNode
                {
                    public WIPMsgDetails()
                    {
                        super("WIPMsgDetails");
                    }

                    public WIPMsgDetails(CsNode node)
                    {
                        super(node);
                    }

                }

            }

        }

    }

    public LotCountVarianceRequestDto()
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
