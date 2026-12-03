package jcifs.JcifsCheckFolderExistence

import de.znt.services.file.FileService
import de.znt.ti.scenario.TiOutbound_FILE
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*

@CompileStatic
@Deo(description='''
This DEO validate a specified folder existence from a remote source.
''')
class JcifsCheckFolderExistence_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    FileService fileService

    @DeoBinding
    Map parameters

    @DeoExecute(result = "Result")
    public boolean execute()
    {
        def source = parameters.get(TiOutbound_FILE.BINDING_SOURCE) as String
        def username = parameters.get(TiOutbound_FILE.BINDING_USER_NAME) as String
        def encryptedPassword = parameters.get(TiOutbound_FILE.BINDING_ENCRYPTED_PASSWORD) as String

        return fileService.isFolderExists(source,username,encryptedPassword)
    }
}