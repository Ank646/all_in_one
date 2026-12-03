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

package jcifs.JcifsTransferFile

import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.file.FileService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.text.SimpleDateFormat

@CompileStatic
@Deo(description = '''
This DEO handles file transfer and archiving operations.<br/><br/>
The process involves the following steps:
<ul>
    <li>Transferring the file from the source directory to the destination directory</li>
    <li>If the transfer fails, throwing a localized error message</li>
    <li>If the transfer succeeds, moving the files to an archive with a timestamped name</li>
</ul>
''')
class JcifsTransferFile_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "FileService")
    FileService fileService

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        def source = parameters.get(DeoConstant.PARAM_SOURCE) as String
        def destination = parameters.get(DeoConstant.PARAM_DESTINATION) as String

        File sourceDirectory = new File(source);
        File destinationDirectory = new File(destination);

        def success = fileService.transferFile(sourceDirectory.toPath(), destinationDirectory.toPath())

        if (!success)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.JCIFSTRANSFERFILE_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }

        moveToArchive(logger, destination)
    }

    public static void moveToArchive(Log logger, String sourceFolderPath)
    {
        File folder = new File(sourceFolderPath);

        if (!folder.isDirectory())
        {
            logger.warn("Invalid directory path provided.");
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmsss")
        Date date = new Date(System.currentTimeMillis())

        String today = sdf.format(date);

        File[] files = folder.listFiles()

        if (files != null)
        {
            Arrays.stream(files)
                  .filter(File::isFile)
                  .forEach(file -> {
                      String fileNameWithoutExtension = file.getName().substring(0, file.getName().lastIndexOf("."))

                      String fileExtension = file.getName().substring(file.getName().lastIndexOf("."))

                      String newFileName = fileNameWithoutExtension + "_" + today + fileExtension

                      Path sourcePath = Paths.get(file.getAbsolutePath())
                      Path destinationPath = Paths.get(folder.getAbsolutePath(), newFileName)

                      try
                      {
                          Files.move(sourcePath, destinationPath);
                          logger.info("File " + file.getName() + " renamed to " + newFileName)
                      }
                      catch (IOException e)
                      {
                          logger.warn("Failed to rename file: " + e.getMessage())
                      }
                  });
        }
        else
        {
            logger.warn("No files found in the directory.")
        }

    }
}