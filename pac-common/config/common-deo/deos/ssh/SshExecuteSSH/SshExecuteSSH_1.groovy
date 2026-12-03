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

package ssh.SshExecuteSSH

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.ti.scenario.TiOutbound_SSH
import groovy.transform.CompileStatic
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.connection.channel.direct.Session
import net.schmizz.sshj.transport.verification.PromiscuousVerifier
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.util.concurrent.TimeUnit

@CompileStatic
@Deo(description = '''
This DEO performs a SSH connection to a host and execute the command specified.<br/><br/>
''')
class SshExecuteSSH_1
{
    public static final String LOG_TAG = "[SSH] "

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
        def sshKey = parameters.get(TiOutbound_SSH.BINDING_SSH_KEY) as String
        def execCmd = parameters.get(TiOutbound_SSH.BINDING_EXEC_CMD) as String
        def timeout = parameters.getOrDefault(TiOutbound_SSH.BINDING_TIMEOUT_SEC, 10) as int

        SSHClient ssh = new SSHClient()
        ssh.addHostKeyVerifier(new PromiscuousVerifier()) // skip host key check

        ssh.connect(host, port)
        if (sshKey != null)
        {
            ssh.authPublickey(username, sshKey)
        }
        else if (password != null)
        {
            ssh.authPassword(username,password)
        }

        def result = new HashMap<String, Object>()
        Session session = ssh.startSession()
        try {
            Session.Command cmd = session.exec(execCmd) // Execute a command
            result.put(TiOutbound_SSH.BINDING_CMD_REPLY, new String(cmd.getInputStream().readAllBytes()))

            cmd.join(timeout, TimeUnit.SECONDS); // Wait for the command to finish
            result.put(TiOutbound_SSH.BINDING_EXIT_STATUS, cmd.getExitStatus())
        } finally {
            session.close()
        }
        return result
    }
}