package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class GetTemplateResponse extends SmsResponseBase {

    @JsonProperty("template")
    private String templateFile;
    @JsonProperty("tmpid")
    private String templateId;
    @JsonProperty("tmprev")
    private String templateRev;
    @JsonProperty("dt")
    private String dt;
    @JsonProperty("parm")
    private List<TemplateParm> parm;

    public String getTemplateFile() {
        return templateFile;
    }

    public void setTemplateFile(String templateFile) {
        this.templateFile = templateFile;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getTemplateRev() {
        return templateRev;
    }

    public void setTemplateRev(String templateRev) {
        this.templateRev = templateRev;
    }

    public String getDt() {
        return dt;
    }

    public void setDt(String dt) {
        this.dt = dt;
    }

    public List<TemplateParm> getParm() {
        return parm;
    }

    public void setParm(List<TemplateParm> parm) {
        this.parm = parm;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TemplateParm {
        private String parmid;
        private String attr;
        private String parmrev;
        private String parmdesc;
        private String dtype;
        private String uom;
        private String len;
        private String max;
        private String req;
        private String upper;
        private String lower;
        private String pos;
        private String cal;
        private String upspec;
        private String lowspec;
        private String down;
        private String loginflg;
        private String syn;
        private String syntype;
        private String calc;
        private String alt;
        private String bat;
        private String seclev;

        public String getParmid() {
            return parmid;
        }

        public void setParmid(String parmid) {
            this.parmid = parmid;
        }

        public String getAttr() {
            return attr;
        }

        public void setAttr(String attr) {
            this.attr = attr;
        }

        public String getParmrev() {
            return parmrev;
        }

        public void setParmrev(String parmrev) {
            this.parmrev = parmrev;
        }

        public String getParmdesc() {
            return parmdesc;
        }

        public void setParmdesc(String parmdesc) {
            this.parmdesc = parmdesc;
        }

        public String getDtype() {
            return dtype;
        }

        public void setDtype(String dtype) {
            this.dtype = dtype;
        }

        public String getUom() {
            return uom;
        }

        public void setUom(String uom) {
            this.uom = uom;
        }

        public String getLen() {
            return len;
        }

        public void setLen(String len) {
            this.len = len;
        }

        public String getMax() {
            return max;
        }

        public void setMax(String max) {
            this.max = max;
        }

        public String getReq() {
            return req;
        }

        public void setReq(String req) {
            this.req = req;
        }

        public String getUpper() {
            return upper;
        }

        public void setUpper(String upper) {
            this.upper = upper;
        }

        public String getLower() {
            return lower;
        }

        public void setLower(String lower) {
            this.lower = lower;
        }

        public String getPos() {
            return pos;
        }

        public void setPos(String pos) {
            this.pos = pos;
        }

        public String getCal() {
            return cal;
        }

        public void setCal(String cal) {
            this.cal = cal;
        }

        public String getUpspec() {
            return upspec;
        }

        public void setUpspec(String upspec) {
            this.upspec = upspec;
        }

        public String getLowspec() {
            return lowspec;
        }

        public void setLowspec(String lowspec) {
            this.lowspec = lowspec;
        }

        public String getDown() {
            return down;
        }

        public void setDown(String down) {
            this.down = down;
        }

        public String getLoginflg() {
            return loginflg;
        }

        public void setLoginflg(String loginflg) {
            this.loginflg = loginflg;
        }

        public String getSyn() {
            return syn;
        }

        public void setSyn(String syn) {
            this.syn = syn;
        }

        public String getSyntype() {
            return syntype;
        }

        public void setSyntype(String syntype) {
            this.syntype = syntype;
        }

        public String getCalc() {
            return calc;
        }

        public void setCalc(String calc) {
            this.calc = calc;
        }

        public String getAlt() {
            return alt;
        }

        public void setAlt(String alt) {
            this.alt = alt;
        }

        public String getBat() {
            return bat;
        }

        public void setBat(String bat) {
            this.bat = bat;
        }

        public String getSeclev() {
            return seclev;
        }

        public void setSeclev(String seclev) {
            this.seclev = seclev;
        }
    }
}
