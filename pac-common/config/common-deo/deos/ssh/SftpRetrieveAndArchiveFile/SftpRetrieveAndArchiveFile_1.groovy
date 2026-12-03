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

package ssh.SftpRetrieveAndArchiveFile

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.ti.scenario.TiOutbound_SSH
import groovy.transform.CompileStatic
import org.apache.commons.io.IOUtils
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import com.jcraft.jsch.Channel
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session

@CompileStatic
@Deo(description = '''
This DEO retrieve files from a host through a SFTP connection.<br/><br/>
''')
class SftpRetrieveAndArchiveFile_1
{
    public static final String LOG_TAG = "[SFTP] "

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def host = parameters.get(TiOutbound_SSH.BINDING_HOST) as String
        def port = parameters.getOrDefault(TiOutbound_SSH.BINDING_PORT, 22) as int
        def username = parameters.get(TiOutbound_SSH.BINDING_USER_NAME) as String
        def password = parameters.get(TiOutbound_SSH.BINDING_PASSWORD) as String
        def remoteDir = parameters.get(TiOutbound_SSH.BINDING_REMOTE_DIR) as String
        def remoteFiles = parameters.get(TiOutbound_SSH.BINDING_REMOTE_FILES) as List<String>
        def archiveDir = parameters.get(TiOutbound_SSH.BINDING_ARCHIVE_DIR) as String
        def sshKey = parameters.get(TiOutbound_SSH.BINDING_SSH_KEY) as String

        Session session = null
        ChannelSftp channelSftp = null

        def fileContentMap = new HashMap<String, byte[]>()
        def result = new HashMap<String, Object>()

        try {
            JSch jsch = new JSch()

            if (sshKey != null && sshKey.length() > 0)
            {
                jsch.addIdentity(sshKey)
            }

            session = jsch.getSession(username, host, port)
            if (password != null && password.length() > 0)
            {
                session.setPassword(password)
            }

            Properties config = new Properties()
            config.put("StrictHostKeyChecking", "no")
            session.setConfig(config)
            session.connect()

            Channel channel = session.openChannel("sftp")
            channel.connect()
            channelSftp = (ChannelSftp) channel

            if (remoteDir != null && remoteDir.length() > 0)
            {
                channelSftp.cd(remoteDir)
            }

            if (remoteFiles != null)
            {
                remoteFiles.each {remoteFile ->
                    InputStream inputStream = channelSftp.get(remoteFile)
                    def fileBytes = IOUtils.toByteArray(inputStream)
                    fileContentMap.put(remoteFile, fileBytes)

                    if (archiveDir != null && archiveDir.length() > 0)
                    {
                        channelSftp.rename(remoteDir + remoteFile, archiveDir + remoteFile)
                    }
                    else
                    {
                        channelSftp.rm(remoteDir + remoteFile)
                    }
                }
            }

            result.put(TiOutbound_SSH.BINDING_FILE_CONTENT, fileContentMap)
            result.put(TiOutbound_SSH.BINDING_CMD_REPLY, new String("Success"))
            result.put(TiOutbound_SSH.BINDING_EXIT_STATUS, "0")
        } catch (Exception e) {
            e.printStackTrace()
            result.put(TiOutbound_SSH.BINDING_CMD_REPLY, new String(e.getMessage()))
            result.put(TiOutbound_SSH.BINDING_EXIT_STATUS, "-1")
        } finally {
            if (channelSftp != null) {
                channelSftp.exit()
            }
            if (session != null) {
                session.disconnect()
            }
        }
        return result
    }
}