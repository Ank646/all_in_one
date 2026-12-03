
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

public abstract class TiLotAddCommentsRequestDto<T extends TiLotAddCommentsResponseDto>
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

        private CsParameter _comments = initChildParameter("Comments", false);

        public String getComments()
        {
            return _comments.getValue();
        }

        public CsParameter getCommentsCsElement()
        {
            return _comments;
        }

        public void setComments(String value)
        {
            _comments.setValue(value);
        }

        private CsParameter _computerName = initChildParameter("ComputerName", false);

        public String getComputerName()
        {
            return _computerName.getValue();
        }

        public CsParameter getComputerNameCsElement()
        {
            return _computerName;
        }

        public void setComputerName(String value)
        {
            _computerName.setValue(value);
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

    }

    public TiLotAddCommentsRequestDto()
    {
        super("__service");
        setServiceType("LotAddComments");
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
