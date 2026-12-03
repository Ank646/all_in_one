package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Response from device info query (SMF05 command).
 * Contains comprehensive device information including summary mappings.
 */
public class DeviceInfoResponse_SMF05 extends SmsResponseBase {

    // Header fields
    private String hddate;
    private String mod;
    private String TRANCODE;
    private String SCWHAMI;
    private String MSGCODE;
    private String ERRORMSG;
    private String REQUEST;
    private String FACILITY;
    private String ITEMID;
    private String ITEMTYPE;
    private String REVISION;
    private String ECNUMBER;
    private String EFFDATE;
    private String STATUS;
    private String CLCAT;
    private String EPC;

    // Routing and control fields
    @JsonProperty("ROUTING")
    private String deviceRouting;
    private String CNTRLVL;
    private String AUTOOBS;
    private String OBSDATE;
    private String DMDFLG;
    private String INTRNXFR;
    private String INTRNSIT;
    private String ALIAS;
    private String MKTALIAS;
    private String BARLNTH;
    private String BARWDTH;
    private String BARSLICE;
    private String SCHDFLAG;

    // Hidden fields
    private String HIDN1;
    private String HIDN2;
    private String HIDN3;
    private String HIDN4;
    private String HIDN5;
    private String HIDN6;

    // Convenience fields (lowercase from API)
    private String mfg_grp;
    private String tech;
    private String prod_grp;
    private String family;
    private String prod_line;
    @JsonProperty("routing")
    private String routing;

    // Mapped summary fields (SUMMHD -> SUMMCD)
    private Map<String, String> mapped = new LinkedHashMap<>();

    // Temporary storage for indexed fields during deserialization
    @JsonIgnore
    private Map<String, String> summhdValues = new HashMap<>();
    @JsonIgnore
    private Map<String, String> summcdValues = new HashMap<>();

    /**
     * Captures any unmapped JSON properties during deserialization.
     * Specifically handles SUMMHD.X and SUMMCD.X indexed fields to build the mapped field.
     */
    @JsonAnySetter
    public void handleUnknownProperty(String key, Object value) {
        if (value == null) {
            return;
        }
        String strValue = value.toString();

        if (key.startsWith("SUMMHD.")) {
            String index = key.substring(7); // Extract index after "SUMMHD."
            summhdValues.put(index, strValue);
            buildMappedIfComplete(index);
        } else if (key.startsWith("SUMMCD.")) {
            String index = key.substring(7); // Extract index after "SUMMCD."
            summcdValues.put(index, strValue);
            buildMappedIfComplete(index);
        }
        // Other unmapped fields are ignored
    }

    /**
     * Builds the mapped entry if both SUMMHD and SUMMCD values exist for the given index.
     */
    private void buildMappedIfComplete(String index) {
        String header = summhdValues.get(index);
        String code = summcdValues.get(index);
        if (header != null && code != null) {
            mapped.put(header, code);
        }
    }

    // Getters and setters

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

    public String getTRANCODE() {
        return TRANCODE;
    }

    public void setTRANCODE(String TRANCODE) {
        this.TRANCODE = TRANCODE;
    }

    public String getSCWHAMI() {
        return SCWHAMI;
    }

    public void setSCWHAMI(String SCWHAMI) {
        this.SCWHAMI = SCWHAMI;
    }

    public String getMSGCODE() {
        return MSGCODE;
    }

    public void setMSGCODE(String MSGCODE) {
        this.MSGCODE = MSGCODE;
    }

    public String getERRORMSG() {
        return ERRORMSG;
    }

    public void setERRORMSG(String ERRORMSG) {
        this.ERRORMSG = ERRORMSG;
    }

    public String getREQUEST() {
        return REQUEST;
    }

    public void setREQUEST(String REQUEST) {
        this.REQUEST = REQUEST;
    }

    public String getFACILITY() {
        return FACILITY;
    }

    public void setFACILITY(String FACILITY) {
        this.FACILITY = FACILITY;
    }

    public String getITEMID() {
        return ITEMID;
    }

    public void setITEMID(String ITEMID) {
        this.ITEMID = ITEMID;
    }

    public String getITEMTYPE() {
        return ITEMTYPE;
    }

    public void setITEMTYPE(String ITEMTYPE) {
        this.ITEMTYPE = ITEMTYPE;
    }

    public String getREVISION() {
        return REVISION;
    }

    public void setREVISION(String REVISION) {
        this.REVISION = REVISION;
    }

    public String getECNUMBER() {
        return ECNUMBER;
    }

    public void setECNUMBER(String ECNUMBER) {
        this.ECNUMBER = ECNUMBER;
    }

    public String getEFFDATE() {
        return EFFDATE;
    }

    public void setEFFDATE(String EFFDATE) {
        this.EFFDATE = EFFDATE;
    }

    public String getSTATUS() {
        return STATUS;
    }

    public void setSTATUS(String STATUS) {
        this.STATUS = STATUS;
    }

    public String getCLCAT() {
        return CLCAT;
    }

    public void setCLCAT(String CLCAT) {
        this.CLCAT = CLCAT;
    }

    public String getEPC() {
        return EPC;
    }

    public void setEPC(String EPC) {
        this.EPC = EPC;
    }

    public String getDeviceRouting() {
        return deviceRouting;
    }

    public void setDeviceRouting(String deviceRouting) {
        this.deviceRouting = deviceRouting;
    }

    public String getCNTRLVL() {
        return CNTRLVL;
    }

    public void setCNTRLVL(String CNTRLVL) {
        this.CNTRLVL = CNTRLVL;
    }

    public String getAUTOOBS() {
        return AUTOOBS;
    }

    public void setAUTOOBS(String AUTOOBS) {
        this.AUTOOBS = AUTOOBS;
    }

    public String getOBSDATE() {
        return OBSDATE;
    }

    public void setOBSDATE(String OBSDATE) {
        this.OBSDATE = OBSDATE;
    }

    public String getDMDFLG() {
        return DMDFLG;
    }

    public void setDMDFLG(String DMDFLG) {
        this.DMDFLG = DMDFLG;
    }

    public String getINTRNXFR() {
        return INTRNXFR;
    }

    public void setINTRNXFR(String INTRNXFR) {
        this.INTRNXFR = INTRNXFR;
    }

    public String getINTRNSIT() {
        return INTRNSIT;
    }

    public void setINTRNSIT(String INTRNSIT) {
        this.INTRNSIT = INTRNSIT;
    }

    public String getALIAS() {
        return ALIAS;
    }

    public void setALIAS(String ALIAS) {
        this.ALIAS = ALIAS;
    }

    public String getMKTALIAS() {
        return MKTALIAS;
    }

    public void setMKTALIAS(String MKTALIAS) {
        this.MKTALIAS = MKTALIAS;
    }

    public String getBARLNTH() {
        return BARLNTH;
    }

    public void setBARLNTH(String BARLNTH) {
        this.BARLNTH = BARLNTH;
    }

    public String getBARWDTH() {
        return BARWDTH;
    }

    public void setBARWDTH(String BARWDTH) {
        this.BARWDTH = BARWDTH;
    }

    public String getBARSLICE() {
        return BARSLICE;
    }

    public void setBARSLICE(String BARSLICE) {
        this.BARSLICE = BARSLICE;
    }

    public String getSCHDFLAG() {
        return SCHDFLAG;
    }

    public void setSCHDFLAG(String SCHDFLAG) {
        this.SCHDFLAG = SCHDFLAG;
    }

    public String getHIDN1() {
        return HIDN1;
    }

    public void setHIDN1(String HIDN1) {
        this.HIDN1 = HIDN1;
    }

    public String getHIDN2() {
        return HIDN2;
    }

    public void setHIDN2(String HIDN2) {
        this.HIDN2 = HIDN2;
    }

    public String getHIDN3() {
        return HIDN3;
    }

    public void setHIDN3(String HIDN3) {
        this.HIDN3 = HIDN3;
    }

    public String getHIDN4() {
        return HIDN4;
    }

    public void setHIDN4(String HIDN4) {
        this.HIDN4 = HIDN4;
    }

    public String getHIDN5() {
        return HIDN5;
    }

    public void setHIDN5(String HIDN5) {
        this.HIDN5 = HIDN5;
    }

    public String getHIDN6() {
        return HIDN6;
    }

    public void setHIDN6(String HIDN6) {
        this.HIDN6 = HIDN6;
    }

    public String getMfg_grp() {
        return mfg_grp;
    }

    public void setMfg_grp(String mfg_grp) {
        this.mfg_grp = mfg_grp;
    }

    public String getTech() {
        return tech;
    }

    public void setTech(String tech) {
        this.tech = tech;
    }

    public String getProd_grp() {
        return prod_grp;
    }

    public void setProd_grp(String prod_grp) {
        this.prod_grp = prod_grp;
    }

    public String getFamily() {
        return family;
    }

    public void setFamily(String family) {
        this.family = family;
    }

    public String getProd_line() {
        return prod_line;
    }

    public void setProd_line(String prod_line) {
        this.prod_line = prod_line;
    }

    public String getRouting() {
        return routing;
    }

    public void setRouting(String routing) {
        this.routing = routing;
    }

    public Map<String, String> getMapped() {
        return mapped;
    }

    public void setMapped(Map<String, String> mapped) {
        this.mapped = mapped;
    }
}
