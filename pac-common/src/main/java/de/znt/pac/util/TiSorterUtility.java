/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.pac.util;

import java.util.List;
import java.util.stream.Collectors;

public class TiSorterUtility
{
    public static String constructLoadMessageForPort(String objectType, int port)
    {
        return String.format("Please load %s cassette to port %d", objectType, port);
    }

    public static String constructUnloadMessageForPort(String objectType, int port)
    {
        return String.format("Please unload %s cassette from port %d", objectType, port);
    }

    public static String constructLoadMessageForPorts(String objectType, List<Integer> ports)
    {
        String joined = ports.stream()
                             .map(p -> "port " + p)
                             .collect(Collectors.joining(" or "));
        return String.format("Please load %s cassette to %s", objectType, joined);
    }

    public static String constructKeepSourceCarrierForPort(int sourcePortNo, String workflow)
    {
        return String.format("Please keep source cassette at port %d. It's still required for job %s", sourcePortNo, workflow);
    }
}
