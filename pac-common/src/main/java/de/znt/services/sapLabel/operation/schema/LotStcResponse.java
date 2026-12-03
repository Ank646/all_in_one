package de.znt.services.sapLabel.operation.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public class LotStcResponse {
    @JsonProperty("d")
    private LotResponseData data;

    public LotResponseData getData() {
        return data;
    }

    public void setData(LotResponseData data) {
        this.data = data;
    }

    public static class LotResponseData {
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
        private Map<String, Object> labels;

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

        public Map<String, Object> getLabels() {
            return labels;
        }

        public void setLabels(Map<String, Object> labels) {
            this.labels = labels;
        }

        public StcResults getStc() {
            return stc;
        }

        public void setStc(StcResults stc) {
            this.stc = stc;
        }
    }

    public static class StcResults {
        @JsonProperty("results")
        private List<StcItem> results;

        public List<StcItem> getResults() {
            return results;
        }

        public void setResults(List<StcItem> results) {
            this.results = results;
        }
    }

    public static class StcItem {
        @JsonProperty("__metadata")
        private Map<String, Object> metadata;

        @JsonProperty("Trackid")
        private String trackid;

        @JsonProperty("Nocopies")
        private String nocopies;

        public Map<String, Object> getMetadata() {
            return metadata;
        }

        public void setMetadata(Map<String, Object> metadata) {
            this.metadata = metadata;
        }

        public String getTrackid() {
            return trackid;
        }

        public void setTrackid(String trackid) {
            this.trackid = trackid;
        }

        public String getNocopies() {
            return nocopies;
        }

        public void setNocopies(String nocopies) {
            this.nocopies = nocopies;
        }
    }
}
