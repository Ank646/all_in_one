/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package de.znt.services.restclient.operation;

import jakarta.ws.rs.core.MediaType;
import java.nio.charset.Charset;
import java.util.Map;

public abstract class RestClientRequestBase<T extends RestClientResponseBase>
{
    private MediaType mediaType;
    private String    resourcePath;
    private Charset   charset = Charset.forName("UTF-8");
    private String    fileName;

    public void setMediaType(MediaType mediaType)
    {
        this.mediaType = mediaType;
    }

    public String getMediaType()
    {
        return mediaType.getType() + "/" + mediaType.getSubtype();
    }

    public String getResourcePath()
    {
        return resourcePath;
    }

    public void setResourcePath(String resourcePath)
    {
        this.resourcePath = resourcePath;
    }

    public Charset getCharset()
    {
        return charset;
    }

    public String getContent()
    {
        return "";
    }

    @Override
    public String toString()
    {
        return this.getClass().getSimpleName() + "{" +
               "mediaType=" + mediaType +
               ", resourcePath='" + resourcePath + '\'' +
               ", charset=" + charset +
               '}';
    }

    protected String generateParams()
    {
        return "";
    }

    public Map<String, Object> getFormData()
    {
        return null;
    }

    public String getFileName()
    {
        return fileName;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    public void appendIfNotEmpty(StringBuilder builder, String separator, String key, String value, String endString)
    {
        if (value != null && !value.isEmpty())
        {
            if (builder.length() > 0)
            {
                builder.append(separator);
            }
            builder.append(key).append(value).append(endString);
        }
    }
}
