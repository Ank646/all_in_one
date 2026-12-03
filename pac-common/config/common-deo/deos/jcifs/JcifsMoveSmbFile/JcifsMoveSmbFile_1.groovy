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

package jcifs.JcifsMoveSmbFile

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.file.FileService
import groovy.transform.CompileStatic
import jcifs.smb.SmbFile
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO moves a SMB file from a source directory to a destination directory.<br/><br/>
''')
class JcifsMoveSmbFile_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "FileService")
    FileService fileService

    @DeoBinding(id = "Parameters")
    Map<SmbFile, SmbFile> parameters

    @DeoExecute
    public void execute()
    {
        def source = parameters.get(DeoConstant.PARAM_SOURCE) as SmbFile
        def destination = parameters.get(DeoConstant.PARAM_DESTINATION) as SmbFile

        fileService.moveSmbFile(source, destination)
    }
}