package de.znt.services.sms.operation;

public class MachineChangeStatusResponse extends SmsResponseBase {

    private String id;
    private String type;
    private String state;
    private String frstate;
    private String opr;
    private String xcal;
    private String startflg;
    private String stopflg;
    private String reassign;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String entityType) {
        this.type = type;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getFrstate() {
        return frstate;
    }

    public void setFrstate(String frstate) {
        this.frstate = frstate;
    }

    public String getOpr() {
        return opr;
    }

    public void setOpr(String opr) {
        this.opr = opr;
    }

    public String getXcal() {
        return xcal;
    }

    public void setXcal(String xcal) {
        this.xcal = xcal;
    }

    public String getStartflg() {
        return startflg;
    }

    public void setStartflg(String startflg) {
        this.startflg = startflg;
    }

    public String getStopflg() {
        return stopflg;
    }

    public void setStopflg(String stopflg) {
        this.stopflg = stopflg;
    }

    public String getReassign() {
        return reassign;
    }

    public void setReassign(String reassign) {
        this.reassign = reassign;
    }
}
