/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

package eap.EapUploadPacApplicationPackage

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.restclient.TiRestClientService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapUploadPacApplicationPackage_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiRestClientService PacOmRestClient

    @DeoExecute
    public void execute()
    {
        // 1. Fix the URL format (Note the 'file:///' and forward slashes)
        // Using a local file to simulate a URL download
        URL url = new URL("file:///D:/PAC-Dev/fe-coat-tel-lithius-pro-ap/target/fe-coat-tel-lithius-pro-ap-1.1.0.zar")

        // 2. Create the temp file
        File tempFile = File.createTempFile("fe-coat-tel-lithius-pro-ap-1.1.0", ".zar")

        // 3. Open stream safely (Groovy 'withStream' auto-closes the stream!)
        url.openStream().withStream {inputStream ->
            Files.copy(inputStream, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }

        // 4. Send
        PacOmRestClient.sendPostMultipartFormData_deployment(
            "application/fe-coat-tel-lithius-pro-ap/version",
            Charset.defaultCharset(),
            tempFile
        )
    }
}