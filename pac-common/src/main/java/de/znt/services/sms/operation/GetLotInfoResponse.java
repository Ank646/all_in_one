package de.znt.services.sms.operation;

/**
 * Response from lot info query.
 * Contains comprehensive lot information including device, recipe, template, and state data.
 */
public class GetLotInfoResponse extends SmsResponseBase {

    // Lot information fields
    private String lotnum;
    private String devid;
    private String devtype;
    private String numslice;
    private String numGEBs;
    private String numPGEBs;
    private String logpt;
    private String logptdesc;
    private String eq;
    private String eqsta;
    private String eqstate;
    private String nopn;
    private String opn;
    private String opndesc;
    private String opntype;
    private String eqtype;
    private String sublot;
    private String specid;
    private String specrev;
    private String specdt;
    private String template;
    private String templaterev;
    private String templatedt;
    private String recipe;
    private String reciperev;
    private String recipedt;
    private String decisionid;
    private String decisiondt;
    private String photo;
    private String lossid;
    private String lossrev;
    private String lossdt;
    private String lotstate;
    private String hflg;
    private String swrflg;
    private String priorityflg;
    private String traceflg;
    private String code1;
    private String code2;
    private String code3;
    private String code4;
    private String code5;
    private String comtflg;
    private String loginflg;
    private String spcflg;
    private String lotcumage;
    private String logptcumage;

    public String getLotnum() {
        return lotnum;
    }

    public void setLotnum(String lotnum) {
        this.lotnum = lotnum;
    }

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

    public String getNumslice() {
        return numslice;
    }

    public void setNumslice(String numslice) {
        this.numslice = numslice;
    }

    public String getNumGEBs() {
        return numGEBs;
    }

    public void setNumGEBs(String numGEBs) {
        this.numGEBs = numGEBs;
    }

    public String getNumPGEBs() {
        return numPGEBs;
    }

    public void setNumPGEBs(String numPGEBs) {
        this.numPGEBs = numPGEBs;
    }

    public String getLogpt() {
        return logpt;
    }

    public void setLogpt(String logpt) {
        this.logpt = logpt;
    }

    public String getLogptdesc() {
        return logptdesc;
    }

    public void setLogptdesc(String logptdesc) {
        this.logptdesc = logptdesc;
    }

    public String getEq() {
        return eq;
    }

    public void setEq(String eq) {
        this.eq = eq;
    }

    public String getEqsta() {
        return eqsta;
    }

    public void setEqsta(String eqsta) {
        this.eqsta = eqsta;
    }

    public String getEqstate() {
        return eqstate;
    }

    public void setEqstate(String eqstate) {
        this.eqstate = eqstate;
    }

    public String getNopn() {
        return nopn;
    }

    public void setNopn(String nopn) {
        this.nopn = nopn;
    }

    public String getOpn() {
        return opn;
    }

    public void setOpn(String opn) {
        this.opn = opn;
    }

    public String getOpndesc() {
        return opndesc;
    }

    public void setOpndesc(String opndesc) {
        this.opndesc = opndesc;
    }

    public String getOpntype() {
        return opntype;
    }

    public void setOpntype(String opntype) {
        this.opntype = opntype;
    }

    public String getEqtype() {
        return eqtype;
    }

    public void setEqtype(String eqtype) {
        this.eqtype = eqtype;
    }

    public String getSublot() {
        return sublot;
    }

    public void setSublot(String sublot) {
        this.sublot = sublot;
    }

    public String getSpecid() {
        return specid;
    }

    public void setSpecid(String specid) {
        this.specid = specid;
    }

    public String getSpecrev() {
        return specrev;
    }

    public void setSpecrev(String specrev) {
        this.specrev = specrev;
    }

    public String getSpecdt() {
        return specdt;
    }

    public void setSpecdt(String specdt) {
        this.specdt = specdt;
    }

    public String getTemplate() {
        return template;
    }

    public void setTemplate(String template) {
        this.template = template;
    }

    public String getTemplaterev() {
        return templaterev;
    }

    public void setTemplaterev(String templaterev) {
        this.templaterev = templaterev;
    }

    public String getTemplatedt() {
        return templatedt;
    }

    public void setTemplatedt(String templatedt) {
        this.templatedt = templatedt;
    }

    public String getRecipe() {
        return recipe;
    }

    public void setRecipe(String recipe) {
        this.recipe = recipe;
    }

    public String getReciperev() {
        return reciperev;
    }

    public void setReciperev(String reciperev) {
        this.reciperev = reciperev;
    }

    public String getRecipedt() {
        return recipedt;
    }

    public void setRecipedt(String recipedt) {
        this.recipedt = recipedt;
    }

    public String getDecisionid() {
        return decisionid;
    }

    public void setDecisionid(String decisionid) {
        this.decisionid = decisionid;
    }

    public String getDecisiondt() {
        return decisiondt;
    }

    public void setDecisiondt(String decisiondt) {
        this.decisiondt = decisiondt;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public String getLossid() {
        return lossid;
    }

    public void setLossid(String lossid) {
        this.lossid = lossid;
    }

    public String getLossrev() {
        return lossrev;
    }

    public void setLossrev(String lossrev) {
        this.lossrev = lossrev;
    }

    public String getLossdt() {
        return lossdt;
    }

    public void setLossdt(String lossdt) {
        this.lossdt = lossdt;
    }

    public String getLotstate() {
        return lotstate;
    }

    public void setLotstate(String lotstate) {
        this.lotstate = lotstate;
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

    public String getPriorityflg() {
        return priorityflg;
    }

    public void setPriorityflg(String priorityflg) {
        this.priorityflg = priorityflg;
    }

    public String getTraceflg() {
        return traceflg;
    }

    public void setTraceflg(String traceflg) {
        this.traceflg = traceflg;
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

    public String getCode3() {
        return code3;
    }

    public void setCode3(String code3) {
        this.code3 = code3;
    }

    public String getCode4() {
        return code4;
    }

    public void setCode4(String code4) {
        this.code4 = code4;
    }

    public String getCode5() {
        return code5;
    }

    public void setCode5(String code5) {
        this.code5 = code5;
    }

    public String getComtflg() {
        return comtflg;
    }

    public void setComtflg(String comtflg) {
        this.comtflg = comtflg;
    }

    public String getLoginflg() {
        return loginflg;
    }

    public void setLoginflg(String loginflg) {
        this.loginflg = loginflg;
    }

    public String getSpcflg() {
        return spcflg;
    }

    public void setSpcflg(String spcflg) {
        this.spcflg = spcflg;
    }

    public String getLotcumage() {
        return lotcumage;
    }

    public void setLotcumage(String lotcumage) {
        this.lotcumage = lotcumage;
    }

    public String getLogptcumage() {
        return logptcumage;
    }

    public void setLogptcumage(String logptcumage) {
        this.logptcumage = logptcumage;
    }
}
