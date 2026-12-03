package de.znt.services.sapLabel.operation.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public class StcLabelResponse {
    @JsonProperty("d")
    private StcLabelResponseData data;

    public StcLabelResponseData getData() {
        return data;
    }

    public void setData(StcLabelResponseData data) {
        this.data = data;
    }

    public static class StcLabelResponseData {
        @JsonProperty("__metadata")
        private Map<String, Object> metadata;

        @JsonProperty("Message")
        private String message;

        @JsonProperty("Printer")
        private String printer;

        @JsonProperty("LotNumber")
        private String lotNumber;

        @JsonProperty("ATLabel")
        private String atLabel;

        @JsonProperty("SummaryLabel")
        private String summaryLabel;

        @JsonProperty("UpperLabel")
        private String upperLabel;

        @JsonProperty("CustLabelId")
        private String custLabelId;

        @JsonProperty("labels")
        private LabelsResults labels;

        @JsonProperty("Stc")
        private StcResults stc;

        public Map<String, Object> getMetadata() {
            return metadata;
        }

        public void setMetadata(Map<String, Object> metadata) {
            this.metadata = metadata;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public String getPrinter() {
            return printer;
        }

        public void setPrinter(String printer) {
            this.printer = printer;
        }

        public String getLotNumber() {
            return lotNumber;
        }

        public void setLotNumber(String lotNumber) {
            this.lotNumber = lotNumber;
        }

        public String getAtLabel() {
            return atLabel;
        }

        public void setAtLabel(String atLabel) {
            this.atLabel = atLabel;
        }

        public String getSummaryLabel() {
            return summaryLabel;
        }

        public void setSummaryLabel(String summaryLabel) {
            this.summaryLabel = summaryLabel;
        }

        public String getUpperLabel() {
            return upperLabel;
        }

        public void setUpperLabel(String upperLabel) {
            this.upperLabel = upperLabel;
        }

        public String getCustLabelId() {
            return custLabelId;
        }

        public void setCustLabelId(String custLabelId) {
            this.custLabelId = custLabelId;
        }

        public LabelsResults getLabels() {
            return labels;
        }

        public void setLabels(LabelsResults labels) {
            this.labels = labels;
        }

        public StcResults getStc() {
            return stc;
        }

        public void setStc(StcResults stc) {
            this.stc = stc;
        }
    }

    public static class LabelsResults {
        @JsonProperty("results")
        private List<Label> results;

        public List<Label> getResults() {
            return results;
        }

        public void setResults(List<Label> results) {
            this.results = results;
        }
    }

    public static class Label {
        @JsonProperty("__metadata")
        private Map<String, Object> metadata;

        @JsonProperty("StcKey")
        private String stcKey;

        @JsonProperty("LabelType")
        private String labelType;

        @JsonProperty("LabelString")
        private String labelString;

        public Map<String, Object> getMetadata() {
            return metadata;
        }

        public void setMetadata(Map<String, Object> metadata) {
            this.metadata = metadata;
        }

        public String getStcKey() {
            return stcKey;
        }

        public void setStcKey(String stcKey) {
            this.stcKey = stcKey;
        }

        public String getLabelType() {
            return labelType;
        }

        public void setLabelType(String labelType) {
            this.labelType = labelType;
        }

        public String getLabelString() {
            return labelString;
        }

        public void setLabelString(String labelString) {
            this.labelString = labelString;
        }
    }

    public static class StcResults {
        @JsonProperty("results")
        private List<Object> results;

        public List<Object> getResults() {
            return results;
        }

        public void setResults(List<Object> results) {
            this.results = results;
        }
    }
}
