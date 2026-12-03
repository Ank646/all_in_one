package de.znt.services.sapLabel.operation.schema;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StcLabel {
    @JsonProperty("d")
    private StcData data;

    public StcData getData() {
        return data;
    }

    public void setData(StcData data) {
        this.data = data;
    }

    public static class StcData {
        @JsonProperty("Printer")
        private String printer;

        @JsonProperty("ATLabel")
        private String atLabel;

        @JsonProperty("SummaryLabel")
        private String summaryLabel;

        @JsonProperty("UpperLabel")
        private String upperLabel;

        @JsonProperty("Stc")
        private List<StcItem> stc;

        @JsonProperty("labels")
        private List<Map<String, Object>> labels = new ArrayList<>();;

        public String getPrinter() {
            return printer;
        }

        public void setPrinter(String printer) {
            this.printer = printer;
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

        public List<StcItem> getStc() {
            return stc;
        }

        public void setStc(List<StcItem> stc) {
            this.stc = stc;
        }

        public List<Map<String, Object>> getLabels() {
            return labels;
        }

        public void setLabels(List<Map<String, Object>> labels) {
            this.labels = labels;
        }
    }

    public static class StcItem {
        @JsonProperty("Trackid")
        private String trackid;

        @JsonProperty("Nocopies")
        private String nocopies;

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
