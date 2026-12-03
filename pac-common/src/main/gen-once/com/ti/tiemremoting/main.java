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

package com.ti.tiemremoting;

import java.net.MalformedURLException;
import java.net.URL;

public class main
{
    public static void main(String[] args)
    {
        try
        {
            TIEMRemotingWsmx_Service service = new TIEMRemotingWsmx_Service(new URL("http://localhost:8088/mockTIEMRemoting.wsmx?WSDL"));
            TIEMRemotingWsmx tiemRemoting = service.getTIEMRemotingWsmx();
            String result = tiemRemoting.convertProberMapToNamMap("strDierun", "strWaferNo", "strProber", "strEGMapDrive","strDestDrive", "strConnWEPC", "strConnTDS", "strAccBin1", "strAccBin2", true, "strRenameDierun", true, true, "strAugustechMap", "strInspMapName", "strInspMapPath", true, "strTesterID", true, "strScribe");
            String test = result;
        }
        catch (MalformedURLException e)
        {
            throw new RuntimeException(e);
        }
    }
}
