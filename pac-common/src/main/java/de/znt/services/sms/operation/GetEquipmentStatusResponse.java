package de.znt.services.sms.operation;

public class GetEquipmentStatusResponse extends SmsResponseBase {

    private String id;
    private String type;
    private String state;
    private String statetype;
    private String template;
    private String templaterev;
    private String templatedate;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getStatetype() {
        return statetype;
    }

    public void setStatetype(String statetype) {
        this.statetype = statetype;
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
}
