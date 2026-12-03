package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DeviceInfoResponse_SMF06 extends SmsResponseBase {

    private String hddate;
    private String mod;

    @JsonProperty("TRANCODE")
    private String trancode;

    @JsonProperty("SCWHAMI")
    private String scwhami;

    @JsonProperty("MSGCODE")
    private String msgcode;

    @JsonProperty("MESSAGE")
    private String message;

    @JsonProperty("REQUEST")
    private String request;

    @JsonProperty("FACILITY")
    private String facility;

    @JsonProperty("ITEMID")
    private String itemid;

    @JsonProperty("ITEMTYPE")
    private String itemtype;

    @JsonProperty("ALIAS")
    private String alias;

    @JsonProperty("MKTALIAS")
    private String mktalias;

    @JsonProperty("ITEMDATA")
    private String itemdata;

    @JsonProperty("HEADING")
    private String heading;

    @JsonProperty("CLCATNAM")
    private String clcatnam;

    @JsonProperty("CLCAT")
    private String clcat;

    @JsonProperty("CLCATYP")
    private String clcatyp;

    @JsonProperty("EPCNAM")
    private String epcnam;

    @JsonProperty("EPC")
    private String epc;

    @JsonProperty("RTGNAM")
    private String rtgnam;

    @JsonProperty("RTGID")
    private String rtgid;

    @JsonProperty("RTGTYP")
    private String rtgtyp;

    @JsonProperty("HIDN1")
    private String hidn1;

    @JsonProperty("HIDN2")
    private String hidn2;

    @JsonProperty("HIDN3")
    private String hidn3;

    @JsonProperty("HIDN4")
    private String hidn4;

    @JsonProperty("HIDN5")
    private String hidn5;

    @JsonProperty("HIDN6")
    private String hidn6;

    @JsonProperty("HIDN7")
    private String hidn7;

    @JsonProperty("HIDN8")
    private String hidn8;

    @JsonIgnore
    private Map<String, String> additionalProperties = new LinkedHashMap<>();

    @JsonIgnore
    private Map<String, Map<String, String>> mappedInfo;

    @JsonAnySetter
    public void setAdditionalProperty(String key, Object value) {
        additionalProperties.put(key, value != null ? value.toString() : null);
    }

    public Map<String, String> getAdditionalProperties() {
        return additionalProperties;
    }

    /**
     * Returns normalized consolidation info.
     * Transforms indexed fields like CONNM1.0, CONID1.0, CONTY1.0, CONNM2.0, CONID2.0, CONTY2.0
     * into a map structure:
     * {
     *   "0": { "CONNM1": "...", "CONID1": "...", "CONTY1": "...", "CONNM2": "...", "CONID2": "...", "CONTY2": "..." },
     *   "1": { "CONNM1": "...", "CONID1": "...", "CONTY1": "...", "CONNM2": "...", "CONID2": "...", "CONTY2": "..." },
     *   ...
     * }
     */
    public Map<String, Map<String, String>> getMappedInfo() {
        if (mappedInfo == null) {
            mappedInfo = new LinkedHashMap<>();
            Pattern pattern = Pattern.compile("^(CONNM1|CONID1|CONTY1|CONNM2|CONID2|CONTY2)\\.(\\d+)$");

            for (Map.Entry<String, String> entry : additionalProperties.entrySet()) {
                Matcher matcher = pattern.matcher(entry.getKey());
                if (matcher.matches()) {
                    String fieldName = matcher.group(1);
                    String index = matcher.group(2);

                    mappedInfo.computeIfAbsent(index, k -> new LinkedHashMap<>())
                            .put(fieldName, entry.getValue());
                }
            }
        }
        return mappedInfo;
    }

    // Getters and Setters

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

    public String getTrancode() {
        return trancode;
    }

    public void setTrancode(String trancode) {
        this.trancode = trancode;
    }

    public String getScwhami() {
        return scwhami;
    }

    public void setScwhami(String scwhami) {
        this.scwhami = scwhami;
    }

    public String getMsgcode() {
        return msgcode;
    }

    public void setMsgcode(String msgcode) {
        this.msgcode = msgcode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRequest() {
        return request;
    }

    public void setRequest(String request) {
        this.request = request;
    }

    public String getFacility() {
        return facility;
    }

    public void setFacility(String facility) {
        this.facility = facility;
    }

    public String getItemid() {
        return itemid;
    }

    public void setItemid(String itemid) {
        this.itemid = itemid;
    }

    public String getItemtype() {
        return itemtype;
    }

    public void setItemtype(String itemtype) {
        this.itemtype = itemtype;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public String getMktalias() {
        return mktalias;
    }

    public void setMktalias(String mktalias) {
        this.mktalias = mktalias;
    }

    public String getItemdata() {
        return itemdata;
    }

    public void setItemdata(String itemdata) {
        this.itemdata = itemdata;
    }

    public String getHeading() {
        return heading;
    }

    public void setHeading(String heading) {
        this.heading = heading;
    }

    public String getClcatnam() {
        return clcatnam;
    }

    public void setClcatnam(String clcatnam) {
        this.clcatnam = clcatnam;
    }

    public String getClcat() {
        return clcat;
    }

    public void setClcat(String clcat) {
        this.clcat = clcat;
    }

    public String getClcatyp() {
        return clcatyp;
    }

    public void setClcatyp(String clcatyp) {
        this.clcatyp = clcatyp;
    }

    public String getEpcnam() {
        return epcnam;
    }

    public void setEpcnam(String epcnam) {
        this.epcnam = epcnam;
    }

    public String getEpc() {
        return epc;
    }

    public void setEpc(String epc) {
        this.epc = epc;
    }

    public String getRtgnam() {
        return rtgnam;
    }

    public void setRtgnam(String rtgnam) {
        this.rtgnam = rtgnam;
    }

    public String getRtgid() {
        return rtgid;
    }

    public void setRtgid(String rtgid) {
        this.rtgid = rtgid;
    }

    public String getRtgtyp() {
        return rtgtyp;
    }

    public void setRtgtyp(String rtgtyp) {
        this.rtgtyp = rtgtyp;
    }

    public String getHidn1() {
        return hidn1;
    }

    public void setHidn1(String hidn1) {
        this.hidn1 = hidn1;
    }

    public String getHidn2() {
        return hidn2;
    }

    public void setHidn2(String hidn2) {
        this.hidn2 = hidn2;
    }

    public String getHidn3() {
        return hidn3;
    }

    public void setHidn3(String hidn3) {
        this.hidn3 = hidn3;
    }

    public String getHidn4() {
        return hidn4;
    }

    public void setHidn4(String hidn4) {
        this.hidn4 = hidn4;
    }

    public String getHidn5() {
        return hidn5;
    }

    public void setHidn5(String hidn5) {
        this.hidn5 = hidn5;
    }

    public String getHidn6() {
        return hidn6;
    }

    public void setHidn6(String hidn6) {
        this.hidn6 = hidn6;
    }

    public String getHidn7() {
        return hidn7;
    }

    public void setHidn7(String hidn7) {
        this.hidn7 = hidn7;
    }

    public String getHidn8() {
        return hidn8;
    }

    public void setHidn8(String hidn8) {
        this.hidn8 = hidn8;
    }
}
