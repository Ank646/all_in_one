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

package de.znt.services.emap.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;
import java.util.ArrayList;
import java.util.List;

public class SplitStripRequest
    extends RestClientRequestBase<SplitStripResponse>
{
    public static final String RESOURCE_PATH = "/stripmap";

    private String action;
    private String srcLot;
    private String destLot;
    private String areaLogpt;
    private String sender;
    private boolean debug;
    private List<String> stripList = new ArrayList<>();

    public SplitStripRequest()
    {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH + "?" + generateParams();
        setResourcePath(resourcePath);
    }

    @Override
    public String getContent()
    {
        String content = "[";
        for (int i = 0; i < stripList.size(); i++)
        {
            String stripId = stripList.get(i);
            content += "\"" + stripId + "\",";
        }
        content = content.substring(0, content.length() - 1);
        content += "]";
        return content;
    }

    @Override
    public String toString()
    {
        return super.toString() + "{" +
               "action='" + action + '\'' +
               ", srcLot='" + srcLot + '\'' +
               ", destLot='" + destLot + '\'' +
               ", areaLogpt='" + areaLogpt + '\'' +
               ", sender='" + sender + '\'' +
               ", debug=" + debug +
               '}';
    }

    @Override
    protected String generateParams()
    {
        return "action=" + action +
               "&srcLot=" + srcLot +
               "&destLot=" + destLot +
               "&areaLogpt=" + areaLogpt +
               "&sender=" + sender +
               "&debug=" + debug;
    }

    public String getAction()
    {
        return action;
    }

    public void setAction(String action)
    {
        this.action = action;
    }

    public String getSrcLot()
    {
        return srcLot;
    }

    public void setSrcLot(String srcLot)
    {
        this.srcLot = srcLot;
    }

    public String getDestLot()
    {
        return destLot;
    }

    public void setDestLot(String destLot)
    {
        this.destLot = destLot;
    }

    public String getAreaLogpt()
    {
        return areaLogpt;
    }

    public void setAreaLogpt(String areaLogpt)
    {
        this.areaLogpt = areaLogpt;
    }

    public String getSender()
    {
        return sender;
    }

    public void setSender(String sender)
    {
        this.sender = sender;
    }

    public boolean isDebug()
    {
        return debug;
    }

    public void setDebug(boolean debug)
    {
        this.debug = debug;
    }

    public List<String> getStripList()
    {
        return stripList;
    }

    public void setStripList(List<String> stripList)
    {
        this.stripList = stripList;
    }
}
