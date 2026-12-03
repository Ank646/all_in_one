package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientResponseBase;

/**
 * Base class for all Factory API responses.
 * Contains common fields shared across all SMS/Factory API operations.
 */
public abstract class SmsResponseBase extends RestClientResponseBase {

    protected String smscode;
    protected String smserr;
    protected String reply;
    protected String command;
    protected String comment;
    protected String bad_field;

    public String getSmscode() {
        return smscode;
    }

    public void setSmscode(String smscode) {
        this.smscode = smscode;
    }

    public String getSmserr() {
        return smserr;
    }

    public void setSmserr(String smserr) {
        this.smserr = smserr;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getBad_field() {
        return bad_field;
    }

    public void setBad_field(String bad_field) {
        this.bad_field = bad_field;
    }

    /**
     * Checks if the SMS response indicates an error.
     *
     * @return true if smscode indicates an error condition
     */
    public boolean hasSmsError() {
        return smscode != null && !smscode.isEmpty() && !smscode.equals("0");
    }

    /**
     * Checks if the SMS response indicates an error.
     *
     * @return true if reply indicates an error condition (not 0)
     */
    public boolean replyNG() {
        return reply != null && !reply.isEmpty() && !reply.equals("0");
    }

    /**
     * Checks if the SMS response indicates a missing/wrong field.
     *
     * @return true if bad_field indicates an error condition
     */
    public boolean hasBadField() {
        return bad_field != null && !bad_field.isEmpty();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" +
                "smscode='" + smscode + '\'' +
                ", smserr='" + smserr + '\'' +
                ", reply='" + reply + '\'' +
                ", comment='" + comment + '\'' +
                ", successful=" + isSuccessful() +
                '}';
    }
}
