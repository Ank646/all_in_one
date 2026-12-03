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

package de.znt.services.atwish.operation;

import de.znt.services.atwish.operation.schema.Frame;
import de.znt.services.restclient.operation.RestClientResponseBase;

import java.util.List;

public class GetFrameIdsResponse
    extends RestClientResponseBase
{
    private String result;
    private int status;
    private List<Frame> frames;

    public String getResult()
    {
        return result;
    }

    public void setResult(String result)
    {
        this.result = result;
    }

    public int getStatus()
    {
        return status;
    }

    public void setStatus(int status)
    {
        this.status = status;
    }

    public List<Frame> getFrames()
    {
        return frames;
    }

    public void setFrames(List<Frame> frames)
    {
        this.frames = frames;
    }
}
