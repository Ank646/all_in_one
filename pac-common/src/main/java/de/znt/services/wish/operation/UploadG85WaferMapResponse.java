package de.znt.services.wish.operation;

import de.znt.services.restclient.operation.RestClientResponseBase;

public class UploadG85WaferMapResponse
        extends RestClientResponseBase
{
    private String message;

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }
}
