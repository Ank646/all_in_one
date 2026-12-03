package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LotMoveResponse extends SmsResponseBase {

    private String smscomment;
    private String hddate;
    private String mod;

    @JsonProperty("TRCODE")
    private String trcode;

    @JsonProperty("WHAMI")
    private String whami;

    @JsonProperty("ECODE")
    private String ecode;

    @JsonProperty("ERMSG")
    private String ermsg;

    @JsonProperty("USERID")
    private String userid;

    @JsonProperty("ULTERM")
    private String ulterm;

    @JsonProperty("UOPER")
    private String uoper;

    @JsonProperty("FACIL")
    private String facility;

    @JsonProperty("LOTNO")
    private String lot;

    @JsonProperty("ITYPE")
    private String itype;

    @JsonProperty("ULLEVL")
    private String ullevl;

    @JsonProperty("ULFLAG")
    private String ulflag;

    private Map<String, String> dynamicProperties = new HashMap<>();
    private List<Integer> dlineIndices = new ArrayList<>();

    @JsonAnySetter
    public void setDynamicProperty(String key, String value) {
        dynamicProperties.put(key, value);
        if (key.startsWith("DLINE.")) {
            try {
                int index = Integer.parseInt(key.substring("DLINE.".length()));
                if (!dlineIndices.contains(index)) {
                    dlineIndices.add(index);
                }
            } catch (NumberFormatException e) {
                // ignore non-numeric suffix
            }
        }
    }

    public String getDline(int index) {
        return dynamicProperties.get("DLINE." + index);
    }

    public List<String> getDlines() {
        List<String> lines = new ArrayList<>();
        for (Integer index : dlineIndices) {
            lines.add(getDline(index));
        }
        return lines;
    }

    public String getSmscomment() {
        return smscomment;
    }

    public void setSmscomment(String smscomment) {
        this.smscomment = smscomment;
    }

    public String getHddate() {
        return hddate;
    }

    public void setHddate(String hddate) {
        this.hddate = hddate;
    }

    public String getMod() {
        return mod;
    }

    public void setMod(String mod) {
        this.mod = mod;
    }

    public String getTrcode() {
        return trcode;
    }

    public void setTrcode(String trcode) {
        this.trcode = trcode;
    }

    public String getWhami() {
        return whami;
    }

    public void setWhami(String whami) {
        this.whami = whami;
    }

    public String getEcode() {
        return ecode;
    }

    public void setEcode(String ecode) {
        this.ecode = ecode;
    }

    public String getErmsg() {
        return ermsg;
    }

    public void setErmsg(String ermsg) {
        this.ermsg = ermsg;
    }

    public String getUserid() {
        return userid;
    }

    public void setUserid(String userid) {
        this.userid = userid;
    }

    public String getUlterm() {
        return ulterm;
    }

    public void setUlterm(String ulterm) {
        this.ulterm = ulterm;
    }

    public String getUoper() {
        return uoper;
    }

    public void setUoper(String uoper) {
        this.uoper = uoper;
    }

    public String getFacility() {
        return facility;
    }

    public void setFacility(String facility) {
        this.facility = facility;
    }

    public String getLot() {
        return lot;
    }

    public void setLot(String lot) {
        this.lot = lot;
    }

    public String getItype() {
        return itype;
    }

    public void setItype(String itype) {
        this.itype = itype;
    }

    public String getUllevl() {
        return ullevl;
    }

    public void setUllevl(String ullevl) {
        this.ullevl = ullevl;
    }

    public String getUlflag() {
        return ulflag;
    }

    public void setUlflag(String ulflag) {
        this.ulflag = ulflag;
    }

    public Map<String, String> getDynamicProperties() {
        return dynamicProperties;
    }

    public List<Integer> getDlineIndices() {
        return dlineIndices;
    }
}
