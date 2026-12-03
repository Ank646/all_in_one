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

package de.znt.services.tims;

import de.znt.services.base.Subject;

import java.util.ArrayList;
import java.util.List;

public class TimsSetting
{
    private String[] _topics;
    private String _responseTopic;
    private long _pollDurationMs;
    private final List<Subject> _subjectList = new ArrayList<>();

    public TimsSetting()
    {

    }

    public void setTopics(String[] topics) { _topics = topics; }

    public String[] getTopics() { return _topics;  }

    public void setResponseTopic(String responseTopic) { _responseTopic = responseTopic; }

    public String getResponseTopic() { return _responseTopic;  }

    public void setPollDurationMs(long pollDurationMs)
    {
        _pollDurationMs = pollDurationMs;
    }
    public long getPollDurationMs()
    {
        return _pollDurationMs;
    }
}
