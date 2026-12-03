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

package de.znt.services.kafka.operation;

import de.znt.pac.TimsConstant;

import java.util.LinkedHashMap;
import java.util.Map;

public class ProduceMessageRequest
{
    LinkedHashMap<String, Object> _content = new LinkedHashMap<>();
    private Map<String, String> _headers;
    private Integer _partition;

    public ProduceMessageRequest()
    {
    }

    public LinkedHashMap<String, Object> getContent()
    {
        return _content;
    }

    public void addContent(String key, Object value)
    {
        _content.put(key, value);
    }

    /**
     * Automatically increments the key/value pairs and adds them to the _content map. <br>
     * The keys are incremented in the format "key.<n>" and "value.<n>", where <n> is a sequential integer starting from 1.
     * Each call to this method will add a new key/value pair with the next available index.
     * <p>
     * For example, calling addKeyContent("name", "Alarm1") when the map is empty will result in:
     * <ul>
     *   <li>key.1 = "name"</li>
     *   <li>value.1 = "Alarm1"</li>
     * </ul>
     *
     * @param key   the key to be added, paired with the corresponding value
     * @param value the value to be added, paired with the corresponding key
     */
    public void addKeyContent(String key, Object value)
    {
        int keyCount = getKeyContentSize();
        _content.put(TimsConstant.KEY + "." + (keyCount + 1), key);
        _content.put(TimsConstant.VALUE + "." + (keyCount + 1), value);
    }

    /**
     * Returns the count of keys in the _content map that follow the pattern "key.1", "key.2", etc.
     * This method iterates through the map, incrementing the count for each sequential key found
     * until a missing key in the sequence is encountered.
     *
     * @return the number of keys that match the pattern "key.<n>" where <n> is a sequential integer starting from 1.
     */
    public int getKeyContentSize()
    {
        int keyCount = 0;
        while (_content.get(TimsConstant.KEY + "." + (keyCount + 1)) != null)
        {
            keyCount += 1;
        }

        return keyCount;
    }

    public Map<String, String> getHeaders()
    {
        return _headers;
    }

    public void setHeaders(Map<String, String> headers)
    {
        _headers = headers;
    }

    public void addHeader(String key, String value)
    {
        if (_headers == null)
        {
            _headers = new LinkedHashMap<>();
        }
        _headers.put(key, value);
    }

    public Integer getPartition()
    {
        return _partition;
    }

    public void setPartition(Integer partition)
    {
        _partition = partition;
    }
}
