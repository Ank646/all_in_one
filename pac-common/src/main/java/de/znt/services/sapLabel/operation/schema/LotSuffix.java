package de.znt.services.sapLabel.operation.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

public class LotSuffix {
    @JsonProperty("d")
    private DData d;

    public DData getD() {
        return d;
    }

    public void setD(DData d) {
        this.d = d;
    }

    public static class DData {
        @JsonProperty("Plant")
        private String plant;
        @JsonProperty("Stc")
        private List<Object> stc = new ArrayList<>();

        public String getPlant() {
            return plant;
        }

        public void setPlant(String plant) {
            this.plant = plant;
        }

        public List<Object> getStc() {
            return stc;
        }

        public void setStc(List<Object> stc) {
            this.stc = stc;
        }
    }
}