package de.znt.services.sapLabel.operation.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

public class LotStc {
    @JsonProperty("d")
    private LotData data;

    public LotData getData() {
        return data;
    }

    public void setData(LotData data) {
        this.data = data;
    }

    public static class LotData {
        @JsonProperty("LotNumber")
        private String lotNumber;

        @JsonProperty("Stc")
        private List<Object> stc = new ArrayList<>();

        public String getLotNumber() {
            return lotNumber;
        }

        public void setLotNumber(String lotNumber) {
            this.lotNumber = lotNumber;
        }

        public List<Object> getStc() {
            return stc;
        }

        public void setStc(List<Object> stc) {
            this.stc = stc;
        }
    }
}
