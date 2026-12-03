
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

import de.znt.camstar.dto.base.CsExceptionData;
import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsResponse;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public abstract class LotCountVarianceResponseDto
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

        private WIPMsgMgr _wIPMsgMgr = (WIPMsgMgr) addCsNode(new WIPMsgMgr());

        public WIPMsgMgr getWIPMsgMgr()
        {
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

            private CsParameter _wIPMsgs = initChildParameter("WIPMsgs", true);

            public String getWIPMsgs()
            {
                return _wIPMsgs.getValue();
            }

            public CsParameter getWIPMsgsCsElement()
            {
                return _wIPMsgs;
            }

            public void setWIPMsgs(String value)
            {
                _wIPMsgs.setValue(value);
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

    public LotCountVarianceResponseDto()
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
