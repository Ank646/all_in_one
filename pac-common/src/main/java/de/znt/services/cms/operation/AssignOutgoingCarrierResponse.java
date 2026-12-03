/*
 * Copyright (c) 2026, Texas Instruments Inc.
 * All Rights Reserved.
 *
 */

package de.znt.services.cms.operation;

import com.fasterxml.jackson.annotation.JsonProperty;
import de.znt.services.restclient.operation.RestClientResponseBase;

import java.util.List;

public class AssignOutgoingCarrierResponse
    extends RestClientResponseBase
{
    @JsonProperty("msg_reply")
    private List<String> msgReply;

    @JsonProperty("status_msg_reply")
    private List<String> statusMsgReply;

    @JsonProperty("reply")
    private Integer reply;

    @JsonProperty("comment")
    private String comment;

    @JsonProperty("command")
    private String command;

    public List<String> getMsgReply()
    {
        return msgReply;
    }

    public void setMsgReply(List<String> msgReply)
    {
        this.msgReply = msgReply;
    }

    public List<String> getStatusMsgReply()
    {
        return statusMsgReply;
    }

    public void setStatusMsgReply(List<String> statusMsgReply)
    {
        this.statusMsgReply = statusMsgReply;
    }

    public Integer getReply()
    {
        return reply;
    }

    public void setReply(Integer reply)
    {
        this.reply = reply;
    }

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public String getCommand()
    {
        return command;
    }

    public void setCommand(String command)
    {
        this.command = command;
    }
}
