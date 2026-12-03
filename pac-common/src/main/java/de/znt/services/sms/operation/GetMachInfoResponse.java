package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonAnySetter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Response from machine info query.
 * Contains equipment details, PM state, template info, and equipment groups.
 * Handles dynamic eqgrp.{count} keys where count is based on numeq value.
 */
public class GetMachInfoResponse extends SmsResponseBase {

    private String eq;
    private String type;
    private String state;
    private String cap;
    private String time;
    private String mixflag;
    private String BLWflag;
    private String MTTR;
    private String MTBF;
    private String due;
    private String DDBPm;
    private String template;
    private String templaterev;
    private String templatedate;
    private String numeq;
    private String PMstate;

    // Captures dynamic eqgrp.* keys
    private Map<String, String> dynamicProperties = new HashMap<>();

    // List of equipment groups in order
    private List<String> eqgrpList = new ArrayList<>();

    public String getEq() {
        return eq;
    }

    public void setEq(String eq) {
        this.eq = eq;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getCap() {
        return cap;
    }

    public void setCap(String cap) {
        this.cap = cap;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getMixflag() {
        return mixflag;
    }

    public void setMixflag(String mixflag) {
        this.mixflag = mixflag;
    }

    public String getBLWflag() {
        return BLWflag;
    }

    public void setBLWflag(String BLWflag) {
        this.BLWflag = BLWflag;
    }

    public String getMTTR() {
        return MTTR;
    }

    public void setMTTR(String MTTR) {
        this.MTTR = MTTR;
    }

    public String getMTBF() {
        return MTBF;
    }

    public void setMTBF(String MTBF) {
        this.MTBF = MTBF;
    }

    public String getDue() {
        return due;
    }

    public void setDue(String due) {
        this.due = due;
    }

    public String getDDBPm() {
        return DDBPm;
    }

    public void setDDBPm(String DDBPm) {
        this.DDBPm = DDBPm;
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

    public String getTemplatedate() {
        return templatedate;
    }

    public void setTemplatedate(String templatedate) {
        this.templatedate = templatedate;
    }

    public String getNumeq() {
        return numeq;
    }

    public void setNumeq(String numeq) {
        this.numeq = numeq;
    }

    public String getPMstate() {
        return PMstate;
    }

    public void setPMstate(String PMstate) {
        this.PMstate = PMstate;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    @JsonAnySetter
    public void setDynamicProperty(String key, String value) {
        dynamicProperties.put(key, value);

        // Collect eqgrp values into the list
        if (key.startsWith("eqgrp.")) {
            addEqgrpInOrder(key, value);
        }
    }

    /**
     * Adds eqgrp value to the list in the correct order based on index.
     */
    private void addEqgrpInOrder(String key, String value) {
        try {
            int index = Integer.parseInt(key.substring(6)) - 1; // "eqgrp.1" -> index 0
            // Expand list if needed
            while (eqgrpList.size() <= index) {
                eqgrpList.add(null);
            }
            eqgrpList.set(index, value);
        } catch (NumberFormatException e) {
            // Ignore if not a valid eqgrp.{number} format
        }
    }

    public Map<String, String> getDynamicProperties() {
        return dynamicProperties;
    }

    /**
     * Gets all equipment groups as a list.
     * The list is ordered by eqgrp.1, eqgrp.2, etc.
     * @return list of equipment group values
     */
    public List<String> getEqgrpList() {
        return eqgrpList;
    }

    /**
     * Gets a specific equipment group by index (1-based).
     * @param index 1-based index (eqgrp.1 = index 1)
     * @return the equipment group value or null if not found
     */
    public String getEqgrp(int index) {
        return dynamicProperties.get("eqgrp." + index);
    }
}
