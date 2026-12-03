package de.znt.services.tims.schema;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;

import java.util.HashMap;
import java.util.Map;

public class TraceDataEntries {
    private Map<String, TracesData> additionalFields = new HashMap<>();

    public TraceDataEntries()
    {

    }

    @JsonAnyGetter
    public Map<String, TracesData> getAdditionalFields()
    {
        return additionalFields;
    }

    @JsonAnySetter
    public void setAdditionalField(String key, TracesData value)
    {
        this.additionalFields.put(key, value);
    }
}
