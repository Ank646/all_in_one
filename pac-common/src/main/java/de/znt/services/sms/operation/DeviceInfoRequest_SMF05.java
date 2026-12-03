package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class DeviceInfoRequest_SMF05 extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(DeviceInfoRequest_SMF05.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;

    //Required
    private String itemid;
    private String request;

    //Optional
    private String itemtype;
    private String revision;
    private String ecnumber;
    private String password;
    private String copyfac;
    private String copydev;
    private String copyrev;
    private String copypln;
    private String copyfin;
    private String findactive;
    private String facility;
    private String sitecode;

    public DeviceInfoRequest_SMF05(String lotId, String itemid, String request) {
        this.lotId = lotId;
        this.itemid = itemid;
        this.request = request;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/SMF05";
        setResourcePath(resourcePath);
    }

    public String getLotId() {
        return lotId;
    }

    public void setLotId(String lotId) {
        this.lotId = lotId;
    }

    public String getItemid() {
        return itemid;
    }

    public void setItemid(String itemid) {
        this.itemid = itemid;
    }

    public String getRequest() {
        return request;
    }

    public void setRequest(String request) {
        this.request = request;
    }

    public String getItemtype() {
        return itemtype;
    }

    public void setItemtype(String itemtype) {
        this.itemtype = itemtype;
    }

    public String getRevision() {
        return revision;
    }

    public void setRevision(String revision) {
        this.revision = revision;
    }

    public String getEcnumber() {
        return ecnumber;
    }

    public void setEcnumber(String ecnumber) {
        this.ecnumber = ecnumber;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getCopyfac() {
        return copyfac;
    }

    public void setCopyfac(String copyfac) {
        this.copyfac = copyfac;
    }

    public String getCopydev() {
        return copydev;
    }

    public void setCopydev(String copydev) {
        this.copydev = copydev;
    }

    public String getCopyrev() {
        return copyrev;
    }

    public void setCopyrev(String copyrev) {
        this.copyrev = copyrev;
    }

    public String getCopypln() {
        return copypln;
    }

    public void setCopypln(String copypln) {
        this.copypln = copypln;
    }

    public String getCopyfin() {
        return copyfin;
    }

    public void setCopyfin(String copyfin) {
        this.copyfin = copyfin;
    }

    public String getFindactive() {
        return findactive;
    }

    public void setFindactive(String findactive) {
        this.findactive = findactive;
    }

    public String getFacility() {
        return facility;
    }

    public void setFacility(String facility) {
        this.facility = facility;
    }

    public String getSitecode() {
        return sitecode;
    }

    public void setSitecode(String sitecode) {
        this.sitecode = sitecode;
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"itemid\":\"").append(itemid).append("\"");
        content.append(", \"request\":\"").append(request).append("\"");

        if (itemtype != null && !itemtype.isEmpty()) {
            content.append(", \"itemtype\":\"").append(itemtype).append("\"");
        }

        if (revision != null && !revision.isEmpty()) {
            content.append(", \"revision\":\"").append(revision).append("\"");
        }

        if (ecnumber != null && !ecnumber.isEmpty()) {
            content.append(", \"ecnumber\":\"").append(ecnumber).append("\"");
        }

        if (password != null && !password.isEmpty()) {
            content.append(", \"password\":\"").append(password).append("\"");
        }

        if (copyfac != null && !copyfac.isEmpty()) {
            content.append(", \"copyfac\":\"").append(copyfac).append("\"");
        }

        if (copydev != null && !copydev.isEmpty()) {
            content.append(", \"copydev\":\"").append(copydev).append("\"");
        }

        if (copyrev != null && !copyrev.isEmpty()) {
            content.append(", \"copyrev\":\"").append(copyrev).append("\"");
        }

        if (copypln != null && !copypln.isEmpty()) {
            content.append(", \"copypln\":\"").append(copypln).append("\"");
        }

        if (findactive != null && !findactive.isEmpty()) {
            content.append(", \"findactive\":\"").append(findactive).append("\"");
        }

        if (facility != null && !facility.isEmpty()) {
            content.append(", \"FACILITY\":\"").append(facility).append("\"");
        }

        if (sitecode != null && !sitecode.isEmpty()) {
            content.append(", \"SITECODE\":\"").append(sitecode).append("\"");
        }

        content.append("}");
        return content.toString();
    }
}
