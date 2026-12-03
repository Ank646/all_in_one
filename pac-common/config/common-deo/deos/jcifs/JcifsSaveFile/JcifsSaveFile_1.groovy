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

package jcifs.JcifsSaveFile

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.file.FileService
import de.znt.ti.scenario.TiOutbound_FILE
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO saves the content of a specified file to a remote source.<br/><br/>
''')
class JcifsSaveFile_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    FileService fileService

    @DeoBinding
    Map parameters

    @DeoExecute
    public void execute()
    {
        def source = parameters.get(TiOutbound_FILE.BINDING_SOURCE) as String
        def filename = parameters.get(TiOutbound_FILE.BINDING_FILE_NAME) as String
        def fileContent = parameters.get(TiOutbound_FILE.BINDING_FILE_CONTENT) as byte[]
        def username = parameters.get(TiOutbound_FILE.BINDING_USER_NAME) as String
        def encryptedPassword = parameters.get(TiOutbound_FILE.BINDING_ENCRYPTED_PASSWORD) as String

        fileService.saveFile(source, filename, fileContent, username, encryptedPassword)
    }
}