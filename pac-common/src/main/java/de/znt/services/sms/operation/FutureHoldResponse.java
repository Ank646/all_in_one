package de.znt.services.sms.operation;

public class FutureHoldResponse extends SmsResponseBase {

    private String smscomment;
    private String lot;
    private String facility;

    public String getSmscomment() {
        return smscomment;
    }

    public void setSmscomment(String smscomment) {
        this.smscomment = smscomment;
    }

    public String getLot() {
        return lot;
    }

    public void setLot(String lot) {
        this.lot = lot;
    }

    public String getFacility() {
        return facility;
    }

    public void setFacility(String facility) {
        this.facility = facility;
    }
}
