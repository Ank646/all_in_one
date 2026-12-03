package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response from lot login operation.
 * Contains device information, flags, timing info, and next logpoint.
 */
public class GetLotLoginResponse extends SmsResponseBase {

    private String devid;
    private String devtype;
    private String eq;
    @JsonProperty("slice/UOM1")
    private String slice;
    @JsonProperty("geb/UOM2")
    private String geb;
    @JsonProperty("pgeb/UOM3")
    private String pgeb;
    private String isccode;
    private String hflg;
    private String swrflg;
    private String traceflg;
    private String priorityflg;
    private String code1;
    private String code2;
    private String time;
    private String timelogpt;
    private String timelogptdesc;
    private String timeopn;
    private String timeopndesc;
    private String nxtlogpt;
    private String nxtlogptdesc;

    public String getDevid() {
        return devid;
    }

    public void setDevid(String devid) {
        this.devid = devid;
    }

    public String getDevtype() {
        return devtype;
    }

    public void setDevtype(String devtype) {
        this.devtype = devtype;
    }

    public String getSlice() {
        return slice;
    }

    public void setSlice(String slice) {
        this.slice = slice;
    }

    public String getGeb() {
        return geb;
    }

    public void setGeb(String geb) {
        this.geb = geb;
    }

    public String getPgeb() {
        return pgeb;
    }

    public void setPgeb(String pgeb) {
        this.pgeb = pgeb;
    }

    public String getIsccode() {
        return isccode;
    }

    public void setIsccode(String isccode) {
        this.isccode = isccode;
    }

    public String getHflg() {
        return hflg;
    }

    public void setHflg(String hflg) {
        this.hflg = hflg;
    }

    public String getSwrflg() {
        return swrflg;
    }

    public void setSwrflg(String swrflg) {
        this.swrflg = swrflg;
    }

    public String getTraceflg() {
        return traceflg;
    }

    public void setTraceflg(String traceflg) {
        this.traceflg = traceflg;
    }

    public String getPriorityflg() {
        return priorityflg;
    }

    public void setPriorityflg(String priorityflg) {
        this.priorityflg = priorityflg;
    }

    public String getCode1() {
        return code1;
    }

    public void setCode1(String code1) {
        this.code1 = code1;
    }

    public String getCode2() {
        return code2;
    }

    public void setCode2(String code2) {
        this.code2 = code2;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getTimelogpt() {
        return timelogpt;
    }

    public void setTimelogpt(String timelogpt) {
        this.timelogpt = timelogpt;
    }

    public String getTimelogptdesc() {
        return timelogptdesc;
    }

    public void setTimelogptdesc(String timelogptdesc) {
        this.timelogptdesc = timelogptdesc;
    }

    public String getTimeopn() {
        return timeopn;
    }

    public void setTimeopn(String timeopn) {
        this.timeopn = timeopn;
    }

    public String getTimeopndesc() {
        return timeopndesc;
    }

    public void setTimeopndesc(String timeopndesc) {
        this.timeopndesc = timeopndesc;
    }

    public String getNxtlogpt() {
        return nxtlogpt;
    }

    public void setNxtlogpt(String nxtlogpt) {
        this.nxtlogpt = nxtlogpt;
    }

    public String getNxtlogptdesc() {
        return nxtlogptdesc;
    }

    public void setNxtlogptdesc(String nxtlogptdesc) {
        this.nxtlogptdesc = nxtlogptdesc;
    }

    public String getEq() {
        return eq;
    }

    public void setEq(String eq) {
        this.eq = eq;
    }
}
