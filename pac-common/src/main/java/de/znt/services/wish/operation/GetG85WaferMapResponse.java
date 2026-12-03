package de.znt.services.wish.operation;

import de.znt.services.restclient.operation.RestClientResponseBase;
import de.znt.services.wish.operation.schema.ReferencePointXY;
import de.znt.services.wish.operation.schema.StrpXY;

import java.util.List;

public class GetG85WaferMapResponse
        extends RestClientResponseBase
{
    private String map;

    public String getMap()
    {
        return map;
    }

    public void setMap(String map)
    {
        this.map = map;
    }
}
