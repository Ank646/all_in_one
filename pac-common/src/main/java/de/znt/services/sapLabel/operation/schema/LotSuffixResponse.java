package de.znt.services.sapLabel.operation.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public class LotSuffixResponse {
    @JsonProperty("d")
    private DData d;

    public DData getD() {
        return d;
    }

    public void setD(DData d) {
        this.d = d;
    }

    public static class DData {
        @JsonProperty("__metadata")
        private Metadata metadata;

        @JsonProperty("Plant")
        private String plant;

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

        @JsonProperty("BatchSfx")
        private String batchSfx;

        @JsonProperty("labels")
        private Labels labels;

        @JsonProperty("Stc")
        private Stc stc;

        public Metadata getMetadata() {
            return metadata;
        }

        public void setMetadata(Metadata metadata) {
            this.metadata = metadata;
        }

        public String getPlant() {
            return plant;
        }

        public void setPlant(String plant) {
            this.plant = plant;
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

        public String getBatchSfx() {
            return batchSfx;
        }

        public void setBatchSfx(String batchSfx) {
            this.batchSfx = batchSfx;
        }

        public Labels getLabels() {
            return labels;
        }

        public void setLabels(Labels labels) {
            this.labels = labels;
        }

        public Stc getStc() {
            return stc;
        }

        public void setStc(Stc stc) {
            this.stc = stc;
        }
    }

    public static class Metadata {
        @JsonProperty("id")
        private String id;

        @JsonProperty("uri")
        private String uri;

        @JsonProperty("type")
        private String type;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getUri() {
            return uri;
        }

        public void setUri(String uri) {
            this.uri = uri;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }
    }

    public static class Labels {
        @JsonProperty("__deferred")
        private Deferred deferred;

        public Deferred getDeferred() {
            return deferred;
        }

        public void setDeferred(Deferred deferred) {
            this.deferred = deferred;
        }
    }

    public static class Deferred {
        @JsonProperty("uri")
        private String uri;

        public String getUri() {
            return uri;
        }

        public void setUri(String uri) {
            this.uri = uri;
        }
    }

    public static class Stc {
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