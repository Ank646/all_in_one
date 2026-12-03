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

package jcifs.JcifFilePoller

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.mapping.MappingManager
import de.znt.services.file.FileService
import de.znt.ti.scenario.TiInbound_FILE
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO processes the mapping of schema components and handles file transfers using SMB (Server Message Block) shares.<br/><br/>
The DEO performs the following steps:
<ul>
  <li>Retrieves source and destination schema components.</li>
  <li>Extracts remote path, username, and password for SMB operations.</li>
  <li>Checks if the remote path, local path, username, and password are valid.</li>
  <li>If valid, generates SMB file mappings using <b>fileService.generateSmbFile</b> and delegate the request to the FILE inbound trigger.</li>
  <li>If any of the paths or credentials are invalid, logs a warning message and does nothing.</li>
</ul>
''')
class JcifFilePoller_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "SchemaName")
    private String schemaName

    @DeoBinding(id = "SourceSchemaComponentName")
    private String sourceSchemaComponentName

    @DeoBinding(id = "DestinationSchemaComponentName")
    private String destinationSchemaComponentName

    @DeoBinding(id = "FileService")
    FileService fileService

    @DeoBinding(id = "TiInbound_FILE")
    TiInbound_FILE tiInbound

    @DeoExecute
    public void execute()
    {
        def sourceSchemaComponent = mappingManager.getSchemaComponentByName(schemaName, sourceSchemaComponentName)
        def sourceDetails = sourceSchemaComponent == null || sourceSchemaComponent.getSchemaItems().size() == 0 ? null : sourceSchemaComponent.getSchemaItems().get(0)

        def destinationSchemaComponent = mappingManager.getSchemaComponentByName(schemaName, destinationSchemaComponentName)
        def destinationDetails = destinationSchemaComponent == null || destinationSchemaComponent.getSchemaItems().size() == 0 ? null : destinationSchemaComponent.getSchemaItems().get(0)

        String remotePath = sourceDetails == null ? null : sourceDetails.getName()
        String username = sourceDetails == null ? null : sourceDetails.getUnit()
        String password = sourceDetails == null ? null : sourceDetails.getDescription()
        String localPath = destinationDetails == null ? null : destinationDetails.getName()
        String localPathUsername = sourceDetails == null ? null : sourceDetails.getUnit()
        String localPathPassword = sourceDetails == null ? null : sourceDetails.getDescription()

        if (remotePath != null && localPath != null && username != null && password != null && localPathUsername != null && localPathPassword != null)
        {
            def smbFile = fileService.generateSmbFile(remotePath, localPath, username, localPathUsername, password, localPathPassword)

            tiInbound.handleFilePoller(smbFile)
        }
        else
        {
            logger.warn("Do nothing due to incorrect mapping")
        }



        /*        // Start the file monitoring thread
                FileMonitorThread fileMonitorThread = new FileMonitorThread(remotePath, localPath, username, password)
                fileMonitorThread.start()

                // Add shutdown hook to gracefully stop the thread
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    fileMonitorThread.interrupt()
                    try {
                        fileMonitorThread.join()
                    } catch (InterruptedException e) {
                        e.printStackTrace()
                    }
                    logger.warn("File monitoring thread stopped.")
                }));*/
    }

}