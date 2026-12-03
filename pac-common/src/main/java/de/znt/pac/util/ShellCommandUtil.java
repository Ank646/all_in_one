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

package de.znt.pac.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public class ShellCommandUtil
{
    public static Map executeShellScript(String... cmd)
        throws IOException, InterruptedException
    {
        ProcessBuilder builder = new ProcessBuilder(cmd);
        Process process = builder.start();

        String exit_code = new String();
        String comment = new String();

        // Capture exit_code and comment
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
             BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream())))
        {

            String line;
            while ((line = reader.readLine()) != null)
            {
                // Check for EXIT_CODE and COMMENT in exit_code
                if (line.startsWith("EXIT_CODE="))
                {
                    String[] parts = line.split("=", 2);
                    exit_code = parts.length > 1 ? parts[1] : "";
                }
                else if (line.startsWith("COMMENT="))
                {
                    String[] parts = line.split("=", 2);
                    comment = (parts.length > 1 ? parts[1] : "");
                }
            }
        }

        // Wait for the process to complete and get the numeric exit code
        int exitCode = process.waitFor();

        Map<String, String> results = new HashMap();
        results.put("EXITCODE", String.valueOf(exitCode));
        results.put("EXIT_CODE", exit_code);
        results.put("COMMENT", comment);

        return results;
    }
}
